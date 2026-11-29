CREATE TABLE organizations (
                               id          UUID PRIMARY KEY,
                               name        VARCHAR(150) NOT NULL,
                               tax_id      VARCHAR(50)  NOT NULL UNIQUE,
                               currency    CHAR(3)      NOT NULL DEFAULT 'EUR',
                               created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                               updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE customers (
                           id              UUID PRIMARY KEY,
                           organization_id UUID         NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
                           name            VARCHAR(150) NOT NULL,
                           email           VARCHAR(255) NOT NULL,
                           vat_number      VARCHAR(50),
                           created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                           updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                           CONSTRAINT uq_customer_org_email UNIQUE (organization_id, email)
);

CREATE TABLE invoices (
                          id              UUID PRIMARY KEY,
                          organization_id UUID           NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
                          customer_id     UUID           NOT NULL REFERENCES customers(id)     ON DELETE RESTRICT,
                          invoice_number  VARCHAR(50)    NOT NULL,
                          status          VARCHAR(20)    NOT NULL,
                          total_amount    NUMERIC(19, 4) NOT NULL,
                          paid_amount     NUMERIC(19, 4) NOT NULL DEFAULT 0.0000,
                          currency        CHAR(3)        NOT NULL DEFAULT 'EUR',
                          due_date        DATE           NOT NULL,
                          version         BIGINT         NOT NULL DEFAULT 0,
                          created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
                          updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

                          CONSTRAINT uq_invoice_org_number UNIQUE (organization_id, invoice_number),
                          CONSTRAINT chk_invoice_amounts   CHECK (total_amount > 0 AND paid_amount >= 0 AND paid_amount <= total_amount),
                          CONSTRAINT chk_invoice_status    CHECK (status IN ('DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'VOID'))
);

CREATE INDEX idx_customers_org_id ON customers(organization_id);
CREATE INDEX idx_invoices_org_status_due ON invoices(organization_id, status, due_date);