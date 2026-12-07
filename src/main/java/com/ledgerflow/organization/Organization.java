package com.ledgerflow.organization;

import com.ledgerflow.common.Auditable;
import com.ledgerflow.customer.Customer;
import com.ledgerflow.invoice.Invoice;
import com.ledgerflow.payment.Payment;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "organizations")
@Getter
@Setter
public class Organization extends Auditable {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "tax_id", nullable = false, unique = true, length = 50)
    private String taxId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "EUR";

    @OneToMany(mappedBy = "organization", fetch = FetchType.LAZY)
    @BatchSize(size = 10)
    private List<Customer> customers = new ArrayList<>();

    @OneToMany(mappedBy = "organization", fetch = FetchType.LAZY)
    @BatchSize(size = 10)
    private List<Invoice> invoices = new ArrayList<>();

    @OneToMany(mappedBy = "organization", fetch = FetchType.LAZY)
    @BatchSize(size = 10)
    private List<Payment> payments = new ArrayList<>();
}