package com.ledgerflow.payment;

import com.ledgerflow.payment.dto.CreatePaymentRequest;
import com.ledgerflow.payment.dto.PaymentResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@Validated
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentResponse> recordPayment(@Valid @RequestBody CreatePaymentRequest request) {
        PaymentResponse created = paymentService.recordPayment(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/organizations/{organizationId}/{paymentId}")
                .buildAndExpand(created.organizationId(), created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/organizations/{organizationId}/{paymentId}")
    public ResponseEntity<PaymentResponse> getPaymentById(
            @PathVariable UUID organizationId,
            @PathVariable UUID paymentId) {
        return ResponseEntity.ok(paymentService.getPaymentById(organizationId, paymentId));
    }

    @GetMapping("/organizations/{organizationId}/by-reference")
    public ResponseEntity<PaymentResponse> getPaymentByReference(
            @PathVariable UUID organizationId,
            @RequestParam("reference") @NotBlank String paymentReference) {
        return ResponseEntity.ok(paymentService.getPaymentByReference(organizationId, paymentReference));
    }

    @GetMapping("/organizations/{organizationId}/invoice/{invoiceId}")
    public ResponseEntity<Page<PaymentResponse>> getPaymentsByInvoice(
            @PathVariable UUID organizationId,
            @PathVariable UUID invoiceId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(paymentService.getPaymentsByInvoice(organizationId, invoiceId, pageable));
    }

    @GetMapping("/organizations/{organizationId}")
    public ResponseEntity<Page<PaymentResponse>> getPaymentsByStatus(
            @PathVariable UUID organizationId,
            @RequestParam PaymentStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(paymentService.getPaymentsByStatus(organizationId, status, pageable));
    }
}