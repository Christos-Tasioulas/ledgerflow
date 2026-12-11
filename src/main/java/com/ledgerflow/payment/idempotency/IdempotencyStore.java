package com.ledgerflow.payment.idempotency;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IdempotencyStore {

    private static final Duration DEFAULT_TTL = Duration.ofHours(24);

    private final IdempotencyKeyRepository repository;

    public sealed interface ReservationOutcome {
        record Acquired(IdempotencyKey record) implements ReservationOutcome {}
        record Existing(IdempotencyKey record) implements ReservationOutcome {}
    }

    /**
     * Attempts to insert and immediately commit an IN_PROGRESS reservation in its own
     * short transaction. If another request already owns (organizationId, idempotencyKey),
     * catches DataIntegrityViolationException and returns the existing record.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ReservationOutcome tryReserve(
            UUID organizationId,
            String idempotencyKey,
            String requestMethod,
            String requestPath,
            String requestHash) {

        Instant now = Instant.now();

        // Fast-path check before attempting insert
        var existingOpt = repository.findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey);
        if (existingOpt.isPresent()) {
            IdempotencyKey existing = existingOpt.get();
            if (!existing.getExpiresAt().isBefore(now)) {
                return new ReservationOutcome.Existing(existing);
            }
            // Expired key: remove and flush so the new reservation can reuse the key
            repository.delete(existing);
            repository.flush();
        }

        IdempotencyKey fresh = IdempotencyKey.builder()
                .id(UUID.randomUUID())
                .organizationId(organizationId)
                .idempotencyKey(idempotencyKey)
                .requestMethod(requestMethod)
                .requestPath(requestPath)
                .requestHash(requestHash)
                .status(IdempotencyStatus.IN_PROGRESS)
                .expiresAt(now.plus(DEFAULT_TTL))
                .build();

        try {
            IdempotencyKey saved = repository.saveAndFlush(fresh);
            return new ReservationOutcome.Acquired(saved);
        } catch (DataIntegrityViolationException ex) {
            // Lost the race on uq_idempotency_org_key — fetch the committed winner
            IdempotencyKey winner = repository
                    .findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey)
                    .orElseThrow(() -> ex);
            return new ReservationOutcome.Existing(winner);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(UUID recordId, int responseStatus, String responseBodyJson) {
        IdempotencyKey record = repository.findById(recordId)
                .orElseThrow(() -> new IllegalStateException("Idempotency record missing: " + recordId));
        record.setStatus(IdempotencyStatus.COMPLETED);
        record.setResponseStatus(responseStatus);
        record.setResponseBody(responseBodyJson);
        repository.save(record);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID recordId, Integer responseStatus, String responseBodyJson) {
        repository.findById(recordId).ifPresent(record -> {
            record.setStatus(IdempotencyStatus.FAILED);
            record.setResponseStatus(responseStatus);
            record.setResponseBody(responseBodyJson);
            repository.save(record);
        });
    }
}
