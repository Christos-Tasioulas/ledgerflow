package com.ledgerflow.organization;

import com.ledgerflow.organization.dto.CreateOrganizationRequest;
import com.ledgerflow.organization.dto.OrganizationResponse;
import java.util.List;
import java.util.UUID;

public interface OrganizationService {

    OrganizationResponse create(CreateOrganizationRequest request);

    OrganizationResponse getById(UUID id);

    OrganizationResponse getByTaxId(String taxId);

    boolean existsByTaxId(String taxId);

    List<OrganizationResponse> findAll();
}
