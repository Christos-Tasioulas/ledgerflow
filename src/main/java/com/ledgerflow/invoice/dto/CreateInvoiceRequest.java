package com.ledgerflow.invoice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateInvoiceRequest(
        @NotNull(message = "Organization ID is required")
        UUID organizationId,

        @NotNull(message = "Customer ID is required")
        UUID customerId,

        @NotBlank(message = "Invoice number is required")
        @Size(max = 50, message = "Invoice number must be at most 50 characters")
        String invoiceNumber,

        @NotNull(message = "Total amount is required")
        @Positive(message = "Total amount must be greater than zero")
        BigDecimal totalAmount,

        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be an uppercase 3-letter code")
        String currency,

        @NotNull(message = "Due date is required")
        LocalDate dueDate
) {}
