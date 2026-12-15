package com.ledgerflow.invoice;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    Optional<Invoice> findByOrganization_IdAndInvoiceNumber(UUID organizationId, String invoiceNumber);

    boolean existsByOrganization_IdAndInvoiceNumber(UUID organizationId, String invoiceNumber);

    @EntityGraph(attributePaths = {"customer"})
    Page<Invoice> findAllByOrganization_Id(UUID organizationId, Pageable pageable);

    @EntityGraph(attributePaths = {"customer"})
    Page<Invoice> findAllByOrganization_IdAndStatus(
            UUID organizationId, InvoiceStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"customer"})
    Page<Invoice> findAllByOrganization_IdAndCustomer_Id(
            UUID organizationId, UUID customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"customer"})
    Page<Invoice> findAllByOrganization_IdAndDueDateBeforeAndStatus(
            UUID organizationId, LocalDate cutoffDate, InvoiceStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "organization"})
    @Query("SELECT i FROM Invoice i WHERE i.id = :id AND i.organization.id = :organizationId")
    Optional<Invoice> findDetailByIdAndOrganizationId(
            @Param("id") UUID id, @Param("organizationId") UUID organizationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id AND i.organization.id = :organizationId")
    Optional<Invoice> findByIdAndOrganizationIdForUpdate(
            @Param("id") UUID id, @Param("organizationId") UUID organizationId);
}