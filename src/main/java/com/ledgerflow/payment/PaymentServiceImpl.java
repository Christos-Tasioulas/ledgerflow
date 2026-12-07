package com.ledgerflow.payment;

import com.ledgerflow.common.MoneyFormatter;
import com.ledgerflow.invoice.Invoice;
import com.ledgerflow.invoice.InvoiceRepository;
import com.ledgerflow.invoice.InvoiceStatus;
import com.ledgerflow.organization.Organization;
import com.ledgerflow.organization.OrganizationRepository;
import com.ledgerflow.payment.dto.CreatePaymentRequest;
import com.ledgerflow.payment.dto.PaymentResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrganizationRepository organizationRepository;
    private final InvoiceRepository invoiceRepository;

    @Override
    @Transactional
    public PaymentResponse recordPayment(CreatePaymentRequest request) {
        UUID orgId = request.organizationId();
        String normalizedRef = request.paymentReference().trim();

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new EntityNotFoundException("Organization not found: " + orgId));

        paymentRepository.findByOrganization_IdAndPaymentReference(orgId, normalizedRef)
                .ifPresent(existing -> {
                    throw new IllegalStateException("Duplicate payment reference for organization: " + normalizedRef);
                });

        // Swap to a pessimistic write lock (findByIdAndOrganization_IdForUpdate) once added to InvoiceRepository
        Invoice invoice = invoiceRepository.findById(request.invoiceId())
                .filter(inv -> inv.getOrganization().getId().equals(orgId))
                .orElseThrow(() -> new EntityNotFoundException("Invoice not found in organization: " + request.invoiceId()));

        validateInvoicePayable(invoice);

        String resolvedCurrency = (request.currency() != null && !request.currency().isBlank())
                ? request.currency().trim().toUpperCase()
                : organization.getCurrency().trim().toUpperCase();

        validateCurrencyMatch(resolvedCurrency, invoice.getCurrency());

        Payment payment = toEntity(request, organization, invoice, normalizedRef, resolvedCurrency);
        // Settle immediately in Task 1 flow; if keeping PENDING until webhook/confirmation, defer paidAt & balance update
        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setPaidAt(Instant.now());

        Payment savedPayment = paymentRepository.save(payment);
        applyPaymentToInvoice(invoice, savedPayment.getAmount());

        return toResponse(savedPayment);
    }

    @Override
    public PaymentResponse getPaymentById(UUID organizationId, UUID paymentId) {
        Payment payment = paymentRepository.findByIdAndOrganization_Id(paymentId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException("Payment not found: " + paymentId));
        return toResponse(payment);
    }

    @Override
    public PaymentResponse getPaymentByReference(UUID organizationId, String paymentReference) {
        String normalizedRef = paymentReference.trim();
        Payment payment = paymentRepository.findByOrganization_IdAndPaymentReference(organizationId, normalizedRef)
                .orElseThrow(() -> new EntityNotFoundException("Payment not found for reference: " + normalizedRef));
        return toResponse(payment);
    }

    @Override
    public Page<PaymentResponse> getPaymentsByInvoice(UUID organizationId, UUID invoiceId, Pageable pageable) {
        return paymentRepository.findAllByOrganization_IdAndInvoice_Id(organizationId, invoiceId, pageable)
                .map(this::toResponse);
    }

    @Override
    public Page<PaymentResponse> getPaymentsByStatus(UUID organizationId, PaymentStatus status, Pageable pageable) {
        return paymentRepository.findAllByOrganization_IdAndStatus(organizationId, status, pageable)
                .map(this::toResponse);
    }

    private void validateInvoicePayable(Invoice invoice) {
        InvoiceStatus status = invoice.getStatus();
        if (status == InvoiceStatus.DRAFT || status == InvoiceStatus.VOID || status == InvoiceStatus.PAID) {
            throw new IllegalStateException("Cannot record payment for invoice in status: " + status);
        }
    }

    private void validateCurrencyMatch(String paymentCurrency, String invoiceCurrency) {
        String normalizedInvoiceCurrency = invoiceCurrency != null ? invoiceCurrency.trim().toUpperCase() : "";
        if (!Objects.equals(paymentCurrency, normalizedInvoiceCurrency)) {
            throw new IllegalArgumentException(
                    "Payment currency (" + paymentCurrency + ") does not match invoice currency (" + normalizedInvoiceCurrency + ")"
            );
        }
    }

    private void applyPaymentToInvoice(Invoice invoice, BigDecimal paymentAmount) {
        BigDecimal total = invoice.getTotalAmount();
        BigDecimal currentPaid = invoice.getPaidAmount() != null ? invoice.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal newPaid = currentPaid.add(paymentAmount);

        if (newPaid.compareTo(total) > 0) {
            throw new IllegalArgumentException("Payment exceeds remaining invoice balance");
        }

        invoice.setPaidAmount(newPaid);

        if (newPaid.compareTo(total) == 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }
    }

    private Payment toEntity(
            CreatePaymentRequest dto,
            Organization org,
            Invoice invoice,
            String normalizedReference,
            String resolvedCurrency
    ) {
        Payment entity = new Payment();
        entity.setOrganization(org);
        entity.setInvoice(invoice);
        entity.setPaymentReference(normalizedReference);
        entity.setAmount(dto.amount());
        entity.setCurrency(resolvedCurrency);
        entity.setPaymentMethod(dto.paymentMethod());
        return entity;
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrganization().getId(),
                payment.getInvoice().getId(),
                payment.getPaymentReference(),
                MoneyFormatter.toDisplayAmount(payment.getAmount()),
                payment.getCurrency() != null ? payment.getCurrency().trim() : null,
                payment.getStatus(),
                payment.getPaymentMethod(),
                payment.getPaidAt(),
                payment.getFailureReason(),
                payment.getVersion(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}