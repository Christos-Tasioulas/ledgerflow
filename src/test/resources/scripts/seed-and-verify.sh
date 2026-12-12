#!/usr/bin/env bash
set -euo pipefail

: "${DATABASE_URL:?Set DATABASE_URL before running this script}"

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
SEED_SQL="$SCRIPT_DIR/../db/seeding/seed-invoices.sql"

psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -f "$SEED_SQL"

psql "$DATABASE_URL" -v ON_ERROR_STOP=1 <<'SQL'
VACUUM ANALYZE organizations;
VACUUM ANALYZE customers;
VACUUM ANALYZE invoices;

SELECT
  status,
  COUNT(*) AS invoice_count,
  SUM(total_amount - paid_amount) AS open_balance
FROM invoices
GROUP BY status
ORDER BY status;
SQL