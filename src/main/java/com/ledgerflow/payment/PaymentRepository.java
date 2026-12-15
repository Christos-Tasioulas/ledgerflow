package com.ledgerflow.payment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    Optional<Payment> findByOrganization_IdAndPaymentReference(UUID organizationId, String paymentReference);

    @EntityGraph(attributePaths = {"invoice"})
    Page<Payment> findAllByOrganization_IdAndInvoice_Id(UUID organizationId, UUID invoiceId, Pageable pageable);

    @EntityGraph(attributePaths = {"invoice"})
    Page<Payment> findAllByOrganization_IdAndStatus(UUID organizationId, PaymentStatus status, Pageable pageable);
}