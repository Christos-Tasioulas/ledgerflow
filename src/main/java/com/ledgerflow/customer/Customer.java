package com.ledgerflow.customer;

import com.ledgerflow.common.Auditable;
import com.ledgerflow.invoice.Invoice;
import com.ledgerflow.organization.Organization;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UuidGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "customers",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_customer_org_email",
                        columnNames = {"organization_id", "email"}
                )
        }
)
@Getter
@Setter
public class Customer extends Auditable {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "vat_number", length = 50)
    private String vatNumber;

    @OneToMany(mappedBy = "customer", fetch = FetchType.LAZY)
    @BatchSize(size = 10)
    private List<Invoice> invoices = new ArrayList<>();
}