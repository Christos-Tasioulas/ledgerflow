package com.ledgerflow.invoice;

import com.ledgerflow.invoice.dto.CreateInvoiceRequest;
import com.ledgerflow.invoice.dto.InvoiceResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Validated
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping
    public ResponseEntity<InvoiceResponse> create(@Valid @RequestBody CreateInvoiceRequest request) {
        InvoiceResponse created = invoiceService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{organizationId}/invoice/{invoiceId}/issue")
    public ResponseEntity<InvoiceResponse> issueInvoice(
            @PathVariable UUID organizationId,
            @PathVariable UUID invoiceId) {
        InvoiceResponse issued = invoiceService.issueInvoice(organizationId, invoiceId);
        return ResponseEntity.ok().body(issued);
    }

    @PostMapping("/{organizationId}/invoice/{invoiceId}/void")
    public ResponseEntity<InvoiceResponse> voidInvoice(
            @PathVariable UUID organizationId,
            @PathVariable UUID invoiceId) {
        InvoiceResponse voided = invoiceService.voidInvoice(organizationId, invoiceId);
        return ResponseEntity.ok().body(voided);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getById(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID organizationId,
            @RequestParam(defaultValue = "false") boolean detail) {
        if (organizationId != null && detail) {
            return ResponseEntity.ok(invoiceService.getDetailByIdAndOrganizationId(id, organizationId));
        }
        if (organizationId != null) {
            return ResponseEntity.ok(invoiceService.getByIdAndOrganizationId(id, organizationId));
        }
        return ResponseEntity.ok(invoiceService.getById(id));
    }

    @GetMapping("/by-number")
    public ResponseEntity<InvoiceResponse> getByOrganizationIdAndInvoiceNumber(
            @RequestParam @NotNull(message = "Organization ID is required") UUID organizationId,
            @RequestParam @NotBlank(message = "Invoice number is required") String invoiceNumber) {
        return ResponseEntity.ok(
                invoiceService.getByOrganizationIdAndInvoiceNumber(organizationId, invoiceNumber));
    }

    @GetMapping("/exists")
    public ResponseEntity<Boolean> existsByOrganizationIdAndInvoiceNumber(
            @RequestParam @NotNull(message = "Organization ID is required") UUID organizationId,
            @RequestParam @NotBlank(message = "Invoice number is required") String invoiceNumber) {
        return ResponseEntity.ok(
                invoiceService.existsByOrganizationIdAndInvoiceNumber(organizationId, invoiceNumber));
    }

    @GetMapping
    public ResponseEntity<Page<InvoiceResponse>> findAll(
            @RequestParam @NotNull(message = "Organization ID is required") UUID organizationId,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffDate,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        if (cutoffDate != null && status != null) {
            return ResponseEntity.ok(invoiceService.findAllByOrganizationIdAndDueDateBeforeAndStatus(
                    organizationId, cutoffDate, status, pageable));
        }
        if (customerId != null) {
            return ResponseEntity.ok(invoiceService.findAllByOrganizationIdAndCustomerId(
                    organizationId, customerId, pageable));
        }
        if (status != null) {
            return ResponseEntity.ok(invoiceService.findAllByOrganizationIdAndStatus(
                    organizationId, status, pageable));
        }
        return ResponseEntity.ok(invoiceService.findAllByOrganizationId(organizationId, pageable));
    }
}