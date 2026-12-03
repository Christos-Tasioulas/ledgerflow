package com.ledgerflow.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Java record
public record CreateOrganizationRequest (
        @NotBlank(message = "Organization name is required")
        @Size(max = 150)
        String name,

        @NotBlank(message = "Tax ID is required")
        @Size(max = 50)
        String taxId,

        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be an uppercase 3-letter code")
        String currency
) {}
