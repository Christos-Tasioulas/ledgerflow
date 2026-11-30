package com.ledgerflow.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Optional<Customer> findByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);

    boolean existsByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);

    Page<Customer> findAllByOrganizationId(UUID organizationId, Pageable pageable);

    List<Customer> findAllByOrganizationId(UUID organizationId);
}
