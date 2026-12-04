package com.ledgerflow.customer;

import com.ledgerflow.customer.dto.CreateCustomerRequest;
import com.ledgerflow.customer.dto.CustomerResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Validated
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        CustomerResponse created = customerService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponse> getById(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID organizationId) {
        if (organizationId != null) {
            return ResponseEntity.ok(customerService.getByIdAndOrganizationId(id, organizationId));
        }
        return ResponseEntity.ok(customerService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<CustomerResponse>> findAllByOrganization(
            @RequestParam @NotNull(message = "Organization ID is required") UUID organizationId,
            @RequestParam(required = false) String email,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        if (email != null && !email.isBlank()) {
            CustomerResponse single = customerService.getByOrganizationIdAndEmail(organizationId, email);
            return ResponseEntity.ok(new org.springframework.data.domain.PageImpl<>(
                    java.util.List.of(single), pageable, 1));
        }
        return ResponseEntity.ok(customerService.findAllByOrganizationId(organizationId, pageable));
    }

    @GetMapping("/exists")
    public ResponseEntity<Boolean> existsByOrganizationIdAndEmail(
            @RequestParam @NotNull(message = "Organization ID is required") UUID organizationId,
            @RequestParam @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email) {
        return ResponseEntity.ok(customerService.existsByOrganizationIdAndEmail(organizationId, email));
    }
}