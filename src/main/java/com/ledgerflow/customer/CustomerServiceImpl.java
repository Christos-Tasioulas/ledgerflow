package com.ledgerflow.customer;

import com.ledgerflow.customer.dto.CreateCustomerRequest;
import com.ledgerflow.customer.dto.CustomerResponse;
import com.ledgerflow.organization.Organization;
import com.ledgerflow.organization.OrganizationRepository;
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
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final OrganizationRepository organizationRepository;

    @Override
    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        Organization organization = organizationRepository.findById(request.organizationId())
                .orElseThrow(() -> new EntityNotFoundException("Organization not found: " + request.organizationId()));

        Customer saved = customerRepository.saveAndFlush(toEntity(request, organization));
        return toResponse(saved);
    }

    @Override
    public CustomerResponse getById(UUID id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Customer not found: " + id));
        return toResponse(customer);
    }

    @Override
    public CustomerResponse getByIdAndOrganizationId(UUID id, UUID organizationId) {
        Customer customer = customerRepository.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Customer " + id + " not found in organization: " + organizationId));
        return toResponse(customer);
    }

    @Override
    public CustomerResponse getByOrganizationIdAndEmail(UUID organizationId, String email) {
        String normalizedEmail = email.trim();
        Customer customer = customerRepository.findByOrganizationIdAndEmailIgnoreCase(organizationId, normalizedEmail)
                .orElseThrow(() -> new EntityNotFoundException("Email not found: " + normalizedEmail));
        return toResponse(customer);
    }

    @Override
    public boolean existsByOrganizationIdAndEmail(UUID organizationId, String email) {
        return customerRepository.existsByOrganizationIdAndEmailIgnoreCase(organizationId, email.trim());
    }

    @Override
    public Page<CustomerResponse> findAllByOrganizationId(UUID organizationId, Pageable pageable) {
        return customerRepository.findAllByOrganizationId(organizationId, pageable)
                .map(this::toResponse);
    }

    @Override
    public List<CustomerResponse> findAllByOrganizationId(UUID organizationId) {
        return customerRepository.findAllByOrganizationId(organizationId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Customer toEntity(CreateCustomerRequest dto, Organization organization) {
        Customer customer = new Customer();
        customer.setOrganization(organization);
        customer.setName(dto.name().trim());
        customer.setEmail(dto.email().trim());

        if (dto.vatNumber() != null && !dto.vatNumber().isBlank()) {
            customer.setVatNumber(dto.vatNumber().trim());
        }

        return customer;
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getOrganization().getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getVatNumber(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}