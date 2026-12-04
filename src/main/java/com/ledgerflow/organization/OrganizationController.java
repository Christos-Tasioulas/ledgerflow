package com.ledgerflow.organization;

import com.ledgerflow.organization.dto.CreateOrganizationRequest;
import com.ledgerflow.organization.dto.OrganizationResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
@Validated
public class OrganizationController {

    private final OrganizationService organizationService;

    @PostMapping
    public ResponseEntity<OrganizationResponse> create(@Valid @RequestBody CreateOrganizationRequest request) {
        OrganizationResponse created = organizationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizationResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(organizationService.getById(id));
    }

    @GetMapping
    public ResponseEntity<List<OrganizationResponse>> findAll(
            @RequestParam(required = false) String taxId) {
        if (taxId != null && !taxId.isBlank()) {
            return ResponseEntity.ok(List.of(organizationService.getByTaxId(taxId)));
        }
        return ResponseEntity.ok(organizationService.findAll());
    }

    @GetMapping("/exists")
    public ResponseEntity<Boolean> existsByTaxId(
            @RequestParam @NotBlank(message = "Tax ID is required") String taxId) {
        return ResponseEntity.ok(organizationService.existsByTaxId(taxId));
    }
}
