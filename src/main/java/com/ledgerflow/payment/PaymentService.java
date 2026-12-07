package com.ledgerflow.payment;

import com.ledgerflow.payment.dto.CreatePaymentRequest;
import com.ledgerflow.payment.dto.PaymentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PaymentService {

    /*
    * Persists a new payment and updates invoice balance/status (ISSUED -> PARTIALLY_PAID -> PAID).
    * */
    PaymentResponse recordPayment(CreatePaymentRequest request);

    /*
     * Fetches one payment strictly within the caller's organization.
     * */
    PaymentResponse getPaymentById(UUID organizationId, UUID paymentId);

    /*
    * Looks up a payment by business/external reference within a tenant.
    * */
    PaymentResponse getPaymentByReference(UUID organizationId, String paymentReference);

    /*
    * Lists all payments for a specific invoice within an organization.
    * */
    Page<PaymentResponse> getPaymentsByInvoice(UUID organizationId, UUID invoiceId, Pageable pageable);

    /*
    * Lists payments within an organization filtered by PaymentStatus.
    * */
    Page<PaymentResponse> getPaymentsByStatus(UUID organizationId, PaymentStatus status, Pageable pageable);
}