package com.ledgerflow.invoice;

import com.ledgerflow.common.MoneyFormatter;
import com.ledgerflow.customer.Customer;
import com.ledgerflow.customer.CustomerRepository;
import com.ledgerflow.invoice.dto.CreateInvoiceRequest;
import com.ledgerflow.invoice.dto.InvoiceResponse;
import com.ledgerflow.organization.Organization;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;

    @Override
    @Transactional
    public InvoiceResponse create(CreateInvoiceRequest request) {
        Customer customer = customerRepository
                .findByIdAndOrganizationId(request.customerId(), request.organizationId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Customer " + request.customerId() + " not found for organization " + request.organizationId()));

        String normalizedNumber = request.invoiceNumber().trim();
        if (invoiceRepository.existsByOrganization_IdAndInvoiceNumber(request.organizationId(), normalizedNumber)) {
            throw new DataIntegrityViolationException(
                    "Invoice number " + normalizedNumber + " already exists in organization " + request.organizationId());
        }

        Invoice saved = invoiceRepository.saveAndFlush(toEntity(request, customer, normalizedNumber));
        return toResponse(saved);
    }

    @Override
    @Transactional
    public InvoiceResponse issueInvoice(UUID organizationId, UUID invoiceId) {
        Invoice invoice = invoiceRepository.findByIdAndOrganization_Id(invoiceId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Invoice " + invoiceId + " not found in organization " + organizationId));

        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only DRAFT invoices can be issued; current status: " + invoice.getStatus());
        }

        invoice.setStatus(InvoiceStatus.ISSUED);
        return toResponse(invoice);
    }

    @Override
    @Transactional
    public InvoiceResponse voidInvoice(UUID organizationId, UUID invoiceId) {
        Invoice invoice = invoiceRepository.findByIdAndOrganizationIdForUpdate(invoiceId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Invoice not found in organization: " + invoiceId));

        InvoiceStatus currentStatus = invoice.getStatus();
        if (currentStatus == InvoiceStatus.VOID) {
            throw new IllegalStateException("Invoice is already VOID");
        }
        if (currentStatus == InvoiceStatus.PAID || currentStatus == InvoiceStatus.PARTIALLY_PAID) {
            throw new IllegalStateException(
                    "Cannot void invoice in status: " + currentStatus);
        }

        BigDecimal paidAmount = invoice.getPaidAmount() != null
                ? invoice.getPaidAmount()
                : BigDecimal.ZERO;
        if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException(
                    "Cannot void invoice with recorded payments");
        }

        invoice.setStatus(InvoiceStatus.VOID);
        Invoice saved = invoiceRepository.save(invoice);
        return toResponse(saved);
    }

    @Override
    public InvoiceResponse getById(UUID id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Invoice not found: " + id));
        return toResponse(invoice);
    }

    @Override
    public InvoiceResponse getByIdAndOrganizationId(UUID id, UUID organizationId) {
        Invoice invoice = invoiceRepository.findByIdAndOrganization_Id(id, organizationId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Invoice " + id + " not found in organization " + organizationId));
        return toResponse(invoice);
    }

    @Override
    public InvoiceResponse getDetailByIdAndOrganizationId(UUID id, UUID organizationId) {
        Invoice invoice = invoiceRepository.findDetailByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Invoice " + id + " not found in organization " + organizationId));
        return toResponse(invoice);
    }

    @Override
    public InvoiceResponse getByOrganizationIdAndInvoiceNumber(UUID organizationId, String invoiceNumber) {
        String normalizedNumber = invoiceNumber.trim();
        Invoice invoice = invoiceRepository.findByOrganization_IdAndInvoiceNumber(organizationId, normalizedNumber)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Invoice number " + normalizedNumber + " not found in organization " + organizationId));
        return toResponse(invoice);
    }

    @Override
    public boolean existsByOrganizationIdAndInvoiceNumber(UUID organizationId, String invoiceNumber) {
        return invoiceRepository.existsByOrganization_IdAndInvoiceNumber(organizationId, invoiceNumber.trim());
    }

    @Override
    public Page<InvoiceResponse> findAllByOrganizationId(UUID organizationId, Pageable pageable) {
        return invoiceRepository.findAllByOrganization_Id(organizationId, pageable)
                .map(this::toResponse);
    }

    @Override
    public Page<InvoiceResponse> findAllByOrganizationIdAndStatus(
            UUID organizationId, InvoiceStatus status, Pageable pageable) {
        return invoiceRepository.findAllByOrganization_IdAndStatus(organizationId, status, pageable)
                .map(this::toResponse);
    }

    @Override
    public Page<InvoiceResponse> findAllByOrganizationIdAndCustomerId(
            UUID organizationId, UUID customerId, Pageable pageable) {
        return invoiceRepository.findAllByOrganization_IdAndCustomer_Id(organizationId, customerId, pageable)
                .map(this::toResponse);
    }

    @Override
    public Page<InvoiceResponse> findAllByOrganizationIdAndDueDateBeforeAndStatus(
            UUID organizationId, LocalDate cutoffDate, InvoiceStatus status, Pageable pageable) {
        return invoiceRepository.findAllByOrganization_IdAndDueDateBeforeAndStatus(
                        organizationId, cutoffDate, status, pageable)
                .map(this::toResponse);
    }

    private Invoice toEntity(CreateInvoiceRequest dto, Customer customer, String normalizedNumber) {
        Organization org = customer.getOrganization();
        String resolvedCurrency = (dto.currency() != null && !dto.currency().isBlank())
                ? dto.currency().trim().toUpperCase()
                : org.getCurrency().trim();

        Invoice invoice = new Invoice();
        invoice.setOrganization(org);
        invoice.setCustomer(customer);
        invoice.setInvoiceNumber(normalizedNumber);
        invoice.setStatus(InvoiceStatus.DRAFT);
        invoice.setTotalAmount(dto.totalAmount());
        invoice.setPaidAmount(BigDecimal.ZERO);
        invoice.setCurrency(resolvedCurrency);
        invoice.setDueDate(dto.dueDate());
        return invoice;
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getOrganization().getId(),
                invoice.getCustomer().getId(),
                invoice.getInvoiceNumber(),
                invoice.getStatus(),
                MoneyFormatter.toDisplayAmount(invoice.getTotalAmount()),
                MoneyFormatter.toDisplayAmount(invoice.getPaidAmount()),
                invoice.getCurrency() != null ? invoice.getCurrency().trim() : null,
                invoice.getDueDate(),
                invoice.getCreatedAt(),
                invoice.getUpdatedAt()
        );
    }
}