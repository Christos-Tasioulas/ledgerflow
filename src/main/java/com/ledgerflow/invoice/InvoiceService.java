package com.ledgerflow.invoice;

import com.ledgerflow.invoice.dto.CreateInvoiceRequest;
import com.ledgerflow.invoice.dto.InvoiceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public interface InvoiceService {

    InvoiceResponse create(CreateInvoiceRequest request);

    InvoiceResponse issueInvoice(UUID organizationId, UUID invoiceId);

    InvoiceResponse voidInvoice(UUID organizationId, UUID invoiceId);

    InvoiceResponse getById(UUID id);

    InvoiceResponse getByIdAndOrganizationId(UUID id, UUID organizationId);

    InvoiceResponse getDetailByIdAndOrganizationId(UUID id, UUID organizationId);

    InvoiceResponse getByOrganizationIdAndInvoiceNumber(UUID organizationId, String invoiceNumber);

    boolean existsByOrganizationIdAndInvoiceNumber(UUID organizationId, String invoiceNumber);

    Page<InvoiceResponse> findAllByOrganizationId(UUID organizationId, Pageable pageable);

    Page<InvoiceResponse> findAllByOrganizationIdAndStatus(
            UUID organizationId, InvoiceStatus status, Pageable pageable);

    Page<InvoiceResponse> findAllByOrganizationIdAndCustomerId(
            UUID organizationId, UUID customerId, Pageable pageable);

    Page<InvoiceResponse> findAllByOrganizationIdAndDueDateBeforeAndStatus(
            UUID organizationId, LocalDate cutoffDate, InvoiceStatus status, Pageable pageable);
}
