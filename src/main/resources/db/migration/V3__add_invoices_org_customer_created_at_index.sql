CREATE INDEX IF NOT EXISTS idx_invoices_org_customer_created_at
    ON invoices (organization_id, customer_id, created_at DESC);