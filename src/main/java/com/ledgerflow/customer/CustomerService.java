package com.ledgerflow.customer;

import com.ledgerflow.customer.dto.CreateCustomerRequest;
import com.ledgerflow.customer.dto.CustomerResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface CustomerService {

    CustomerResponse create(CreateCustomerRequest request);

    CustomerResponse getById(UUID id);

    CustomerResponse getByIdAndOrganizationId(UUID id, UUID organizationId);

    CustomerResponse getByOrganizationIdAndEmail(UUID organizationId, String email);

    boolean existsByOrganizationIdAndEmail(UUID organizationId, String email);

    Page<CustomerResponse> findAllByOrganizationId(UUID organizationId, Pageable pageable);

    List<CustomerResponse> findAllByOrganizationId(UUID organizationId);
}
