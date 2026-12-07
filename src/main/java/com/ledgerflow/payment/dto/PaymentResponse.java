package com.ledgerflow.payment.dto;

import com.ledgerflow.payment.PaymentMethod;
import com.ledgerflow.payment.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID organizationId,
        UUID invoiceId,
        String paymentReference,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        PaymentMethod paymentMethod,
        Instant paidAt,
        String failureReason,
        Long version,
        Instant createdAt,
        Instant updatedAt
) {
}
