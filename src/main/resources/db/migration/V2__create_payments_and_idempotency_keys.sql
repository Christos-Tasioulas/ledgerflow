CREATE TABLE payments (
                          id                  UUID           PRIMARY KEY,
                          organization_id     UUID           NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
                          invoice_id          UUID           NOT NULL REFERENCES invoices(id)      ON DELETE RESTRICT,
                          payment_reference   VARCHAR(100)   NOT NULL,
                          amount              NUMERIC(19, 4) NOT NULL,
                          currency            CHAR(3)        NOT NULL DEFAULT 'EUR',
                          status              VARCHAR(20)    NOT NULL,
                          payment_method      VARCHAR(30)    NOT NULL,
                          paid_at             TIMESTAMPTZ,
                          failure_reason      VARCHAR(500),
                          version             BIGINT         NOT NULL DEFAULT 0,
                          created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
                          updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

                          CONSTRAINT uq_payment_org_reference UNIQUE (organization_id, payment_reference),
                          CONSTRAINT chk_payment_amount       CHECK (amount > 0),
                          CONSTRAINT chk_payment_status       CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED', 'REFUNDED')),
                          CONSTRAINT chk_payment_method       CHECK (payment_method IN ('CARD', 'BANK_TRANSFER', 'SEPA', 'ACH', 'CASH', 'OTHER'))
);

CREATE TABLE idempotency_keys (
                                  id                  UUID         PRIMARY KEY,
                                  organization_id     UUID         NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
                                  idempotency_key     VARCHAR(128) NOT NULL,
                                  request_method      VARCHAR(10)  NOT NULL,
                                  request_path        VARCHAR(255) NOT NULL,
                                  request_hash        VARCHAR(64)  NOT NULL,
                                  response_status     INTEGER,
                                  response_body       JSONB,
                                  status              VARCHAR(20)  NOT NULL,
                                  expires_at          TIMESTAMPTZ  NOT NULL,
                                  created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                                  updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

                                  CONSTRAINT uq_idempotency_org_key UNIQUE (organization_id, idempotency_key),
                                  CONSTRAINT chk_idempotency_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'FAILED'))
);

CREATE INDEX idx_payments_org_invoice ON payments(organization_id, invoice_id);
CREATE INDEX idx_payments_org_status  ON payments(organization_id, status);
CREATE INDEX idx_idempotency_expires  ON idempotency_keys(expires_at);