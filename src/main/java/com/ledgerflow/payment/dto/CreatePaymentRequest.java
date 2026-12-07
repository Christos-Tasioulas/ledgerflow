package com.ledgerflow.payment.dto;

import com.ledgerflow.payment.PaymentMethod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record CreatePaymentRequest(
        @NotNull(message = "organizationId is required")
        UUID organizationId,

        @NotNull(message = "invoiceId is required")
        UUID invoiceId,

        @NotBlank(message = "paymentReference is required")
        @Size(max = 100, message = "paymentReference must be at most 100 characters")
        String paymentReference,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.0001", message = "amount must be greater than zero")
        BigDecimal amount,

        @NotBlank(message = "currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter ISO code")
        String currency,

        @NotNull(message = "paymentMethod is required")
        PaymentMethod paymentMethod
) {
}