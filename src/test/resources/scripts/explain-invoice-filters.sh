#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../../.." && pwd)"

DB_URL="${DB_URL:-}"
PGHOST="${PGHOST:-localhost}"
PGPORT="${PGPORT:-5432}"
PGDATABASE="${PGDATABASE:-ledgerflow}"
PGUSER="${PGUSER:-ledgerflow}"

ORG_ID="${ORG_ID:-11111111-1111-4111-8111-000000000004}"
STATUS="${STATUS:-PARTIALLY_PAID}"
CUSTOMER_ID="${CUSTOMER_ID:-22222222-2222-4222-8222-000000000004}"
CUTOFF_DATE="${CUTOFF_DATE:-2026-12-31}"

OUT_DIR="${OUT_DIR:-${PROJECT_ROOT}/target/explain}"
mkdir -p "$OUT_DIR"
OUT_FILE="${OUT_DIR}/explain-invoices-$(date +%Y%m%d-%H%M%S).txt"

run_psql() {
  if [[ -n "$DB_URL" ]]; then
    psql "$DB_URL" -v ON_ERROR_STOP=1 -X -q "$@"
  else
    psql -h "$PGHOST" -p "$PGPORT" -d "$PGDATABASE" -U "$PGUSER" -v ON_ERROR_STOP=1 -X -q "$@"
  fi
}

{
  echo "=== LedgerFlow Invoice Filter EXPLAIN (ANALYZE, BUFFERS) ==="
  echo "Timestamp: $(date -Iseconds)"
  echo "ORG_ID=${ORG_ID} STATUS=${STATUS} CUSTOMER_ID=${CUSTOMER_ID} CUTOFF_DATE=${CUTOFF_DATE}"
  echo ""

  echo "--- 1. organization_id + status + ORDER BY created_at DESC LIMIT 20 ---"
  run_psql -c "
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM invoices
WHERE organization_id = '${ORG_ID}'::uuid
  AND status = '${STATUS}'
ORDER BY created_at DESC
LIMIT 20;
"

  echo "--- 2. organization_id + customer_id + ORDER BY created_at DESC LIMIT 20 ---"
  run_psql -c "
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM invoices
WHERE organization_id = '${ORG_ID}'::uuid
  AND customer_id = '${CUSTOMER_ID}'::uuid
ORDER BY created_at DESC
LIMIT 20;
"

  echo "--- 3. organization_id + due_date < cutoff_date + status + ORDER BY created_at DESC LIMIT 20 ---"
  run_psql -c "
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM invoices
WHERE organization_id = '${ORG_ID}'::uuid
  AND due_date < '${CUTOFF_DATE}'::date
  AND status = '${STATUS}'
ORDER BY created_at DESC
LIMIT 20;
"

  echo "--- 4. organization_id only + ORDER BY created_at DESC LIMIT 20 ---"
  run_psql -c "
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM invoices
WHERE organization_id = '${ORG_ID}'::uuid
ORDER BY created_at DESC
LIMIT 20;
"
} | tee "$OUT_FILE"

echo ""
echo "Saved EXPLAIN output to: ${OUT_FILE}"