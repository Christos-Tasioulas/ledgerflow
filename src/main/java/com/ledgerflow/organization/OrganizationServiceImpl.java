package com.ledgerflow.organization;

import com.ledgerflow.organization.dto.CreateOrganizationRequest;
import com.ledgerflow.organization.dto.OrganizationResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;

    @Override
    @Transactional
    public OrganizationResponse create(CreateOrganizationRequest request) {
        Organization saved = organizationRepository.saveAndFlush(toEntity(request));
        return toResponse(saved);
    }

    @Override
    public OrganizationResponse getById(UUID id) {
        Organization org = organizationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Organization not found: " + id));
        return toResponse(org);
    }

    @Override
    public OrganizationResponse getByTaxId(String taxId) {
        Organization org = organizationRepository.findByTaxId(taxId)
                .orElseThrow(() -> new EntityNotFoundException("Organization Tax ID not found: " + taxId));
        return toResponse(org);
    }

    @Override
    public boolean existsByTaxId(String taxId) {
        return organizationRepository.existsByTaxId(taxId);
    }

    @Override
    public List<OrganizationResponse> findAll() {
        return organizationRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public Page<OrganizationResponse> findAll(Pageable pageable) {
        return organizationRepository.findAll(pageable)
                .map(this::toResponse);
    }

    private Organization toEntity(CreateOrganizationRequest dto) {
        Organization entity = new Organization();
        entity.setName(dto.name().trim());
        entity.setTaxId(dto.taxId().trim());

        if (dto.currency() != null && !dto.currency().isBlank()) {
            entity.setCurrency(dto.currency().trim().toUpperCase());
        }

        return entity;
    }

    private OrganizationResponse toResponse(Organization entity) {
        return new OrganizationResponse(
                entity.getId(),
                entity.getName(),
                entity.getTaxId(),
                entity.getCurrency() != null ? entity.getCurrency().trim() : null,
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}