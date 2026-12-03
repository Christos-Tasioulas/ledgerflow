package com.ledgerflow.organization.dto;

import java.time.Instant;
import java.util.UUID;

// Java record
public record OrganizationResponse (
        UUID id,
        String name,
        String taxId,
        String currency,
        Instant createdAt,
        Instant updatedAt
) {}
