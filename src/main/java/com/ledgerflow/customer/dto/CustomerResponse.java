package com.ledgerflow.customer.dto;

import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        UUID organizationId,
        String name,
        String email,
        String vatNumber,
        Instant createdAt,
        Instant updatedAt
) {
}
