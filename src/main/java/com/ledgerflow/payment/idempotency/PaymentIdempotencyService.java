package com.ledgerflow.payment.idempotency;

import com.ledgerflow.payment.PaymentService;
import com.ledgerflow.payment.dto.CreatePaymentRequest;
import com.ledgerflow.payment.dto.PaymentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;

@Service
@RequiredArgsConstructor
public class PaymentIdempotencyService {

    private final IdempotencyStore idempotencyStore;
    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public ResponseEntity<PaymentResponse> recordPayment(
            CreatePaymentRequest request,
            String idempotencyKey,
            String requestMethod,
            String requestPath) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            PaymentResponse created = paymentService.recordPayment(request);
            return createdResponse(created);
        }

        String normalizedKey = idempotencyKey.trim();
        if (normalizedKey.length() > 128) {
            throw new IllegalArgumentException("Idempotency-Key must not exceed 128 characters");
        }

        String requestHash = RequestHashUtil.hashPaymentRequest(request);

        IdempotencyStore.ReservationOutcome outcome = idempotencyStore.tryReserve(
                request.organizationId(),
                normalizedKey,
                requestMethod,
                requestPath,
                requestHash
        );

        return switch (outcome) {
            case IdempotencyStore.ReservationOutcome.Existing(IdempotencyKey existing) ->
                    handleExisting(existing, requestHash);
            case IdempotencyStore.ReservationOutcome.Acquired(IdempotencyKey reserved) ->
                    executeAndComplete(reserved, request);
        };
    }

    private ResponseEntity<PaymentResponse> handleExisting(IdempotencyKey existing, String incomingHash) {
        if (!existing.getRequestHash().equals(incomingHash)) {
            throw new IllegalStateException(
                    "Idempotency-Key already used with a different request payload: " + existing.getIdempotencyKey());
        }

        return switch (existing.getStatus()) {
            case COMPLETED -> {
                PaymentResponse cached = deserializeResponse(existing.getResponseBody());
                int status = existing.getResponseStatus() != null
                        ? existing.getResponseStatus()
                        : HttpStatus.CREATED.value();
                yield ResponseEntity.status(status)
                        .location(buildLocation(cached))
                        .body(cached);
            }
            case IN_PROGRESS -> throw new IllegalStateException(
                    "Payment request is already in progress for Idempotency-Key: " + existing.getIdempotencyKey());
            case FAILED -> throw new IllegalStateException(
                    "Previous payment attempt failed for Idempotency-Key: " + existing.getIdempotencyKey());
        };
    }

    private ResponseEntity<PaymentResponse> executeAndComplete(
            IdempotencyKey reserved,
            CreatePaymentRequest request) {
        try {
            // Runs inside PaymentServiceImpl.recordPayment's @Transactional + PESSIMISTIC_WRITE lock
            PaymentResponse created = paymentService.recordPayment(request);
            String bodyJson = serializeResponse(created);
            idempotencyStore.markCompleted(reserved.getId(), HttpStatus.CREATED.value(), bodyJson);
            return createdResponse(created);
        } catch (RuntimeException ex) {
            idempotencyStore.markFailed(reserved.getId(), null, null);
            throw ex;
        }
    }

    private ResponseEntity<PaymentResponse> createdResponse(PaymentResponse created) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(buildLocation(created))
                .body(created);
    }

    private URI buildLocation(PaymentResponse created) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/payments/organizations/{organizationId}/{paymentId}")
                .buildAndExpand(created.organizationId(), created.id())
                .toUri();
    }

    private String serializeResponse(PaymentResponse response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to serialize PaymentResponse", e);
        }
    }

    private PaymentResponse deserializeResponse(String responseBody) {
        try {
            return objectMapper.readValue(responseBody, PaymentResponse.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to deserialize cached PaymentResponse", e);
        }
    }
}