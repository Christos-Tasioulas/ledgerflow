package com.ledgerflow.payment.idempotency;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class IdempotencyCleanupJob {

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final Clock clock;

    @Value("${ledgerflow.idempotency.cleanup.enabled:true}")
    private boolean cleanupEnabled;

    @Scheduled(cron = "${ledgerflow.idempotency.cleanup.cron:0 15 * * * *}")
    @Transactional
    public int purgeExpiredKeys() {
        if (!cleanupEnabled) {
            return 0;
        }
        Instant cutoff = Instant.now(clock);
        int deletedCount = idempotencyKeyRepository.deleteExpiredKeys(cutoff);
        if (deletedCount > 0) {
            log.info("Deleted {} expired idempotency_keys records prior to {}", deletedCount, cutoff);
        }
        return deletedCount;
    }
}
