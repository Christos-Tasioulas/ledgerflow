BEGIN;

-- 1. Seed organizations (e.g., 5 tenants)
WITH org_series AS (
    SELECT
        g,
        ('11111111-1111-4111-8111-' || LPAD(g::text, 12, '0'))::uuid AS org_id
    FROM generate_series(1, 5) AS g
)
INSERT INTO organizations (id, name, tax_id, currency)
SELECT
    org_id,
    'LedgerFlow Org ' || g,
    'TAX-' || LPAD(g::text, 8, '0'),
    'EUR'
FROM org_series
    ON CONFLICT (id) DO NOTHING;

-- 2. Seed customers across those organizations (e.g., 500 customers = 100 per org)
WITH cust_series AS (
    SELECT
        g,
        ((g - 1) % 5) + 1 AS org_bucket,
    ('22222222-2222-4222-8222-' || LPAD(g::text, 12, '0'))::uuid AS cust_id
FROM generate_series(1, 500) AS g
    )
INSERT INTO customers (id, organization_id, name, email, vat_number)
SELECT
    cust_id,
    ('11111111-1111-4111-8111-' || LPAD(org_bucket::text, 12, '0'))::uuid,
    'Customer ' || g,
    'customer-' || g || '@example.com',
    'VAT' || LPAD(g::text, 9, '0')
FROM cust_series
    ON CONFLICT (id) DO NOTHING;

-- 3. Seed 120,000 invoices across those organizations & customers
WITH inv_series AS (
    SELECT
        gs,
        ((gs - 1) % 5) + 1 AS org_bucket,
    (((gs - 1) % 500) + 1) AS cust_num,
    (gs % 20) AS bucket,
    ROUND(((25 + ((gs * 41) % 9975) + ((gs * 17) % 100) / 100.0))::numeric, 4) AS total_amt
FROM generate_series(1, 120000) AS gs
    )
INSERT INTO invoices (
    id,
    organization_id,
    customer_id,
    invoice_number,
    status,
    total_amount,
    paid_amount,
    currency,
    due_date
)
SELECT
    ('33333333-3333-4333-8333-' || LPAD(gs::text, 12, '0'))::uuid,
    ('11111111-1111-4111-8111-' || LPAD(org_bucket::text, 12, '0'))::uuid,
    ('22222222-2222-4222-8222-' || LPAD(cust_num::text, 12, '0'))::uuid,
    'INV-' || org_bucket || '-' || LPAD(gs::text, 7, '0'),
    CASE
        WHEN bucket IN (0, 1, 2, 3) THEN 'PAID'
        WHEN bucket IN (4, 5, 6, 7, 8) THEN 'PARTIALLY_PAID'
        WHEN bucket IN (9, 10, 11, 12, 13, 14, 15, 16) THEN 'ISSUED'
        WHEN bucket = 17 THEN 'DRAFT'
        ELSE 'VOID'
        END,
    total_amt,
    CASE
        WHEN bucket IN (0, 1, 2, 3) THEN total_amt
        WHEN bucket IN (4, 5, 6, 7, 8) THEN ROUND((total_amt * 0.35)::numeric, 4)
        ELSE 0.0000
        END,
    'EUR',
    (CURRENT_DATE + (((gs % 120) - 45) || ' days')::interval)::date
FROM inv_series
    ON CONFLICT (id) DO NOTHING;

COMMIT;