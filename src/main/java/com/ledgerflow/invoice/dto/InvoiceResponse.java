package com.ledgerflow.invoice.dto;

import com.ledgerflow.invoice.InvoiceStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record InvoiceResponse(
        UUID id,
        UUID organizationId,
        UUID customerId,
        String invoiceNumber,
        InvoiceStatus status,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        String currency,
        LocalDate dueDate,
        Instant createdAt,
        Instant updatedAt
) {}
