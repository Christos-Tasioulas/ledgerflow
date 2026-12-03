package com.ledgerflow.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateCustomerRequest(
        @NotNull(message = "Organization ID is required")
        UUID organizationId,

        @NotBlank(message = "Customer name is required")
        @Size(max = 150, message = "Customer name must be at most 150 characters")
        String name,

        @NotBlank(message = "Customer email is required")
        @Email(message = "Customer email must be valid")
        @Size(max = 255, message = "Customer email must be at most 255 characters")
        String email,

        @Size(max = 50, message = "VAT number must be at most 50 characters")
        String vatNumber
) {
}
