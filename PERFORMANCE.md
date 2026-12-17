# LedgerFlow Database Performance Benchmarks

Benchmark results from running `EXPLAIN (ANALYZE, BUFFERS)` on `invoices` before and after Flyway migration `V3` (`idx_invoices_org_customer_created_at`).

## Test Setup

- **Database:** PostgreSQL (`ledgerflow`)
- **Dataset:** `120,000` seeded rows in `invoices` (`24,000` rows for `ORG_ID=11111111-1111-4111-8111-000000000004`)
- **Script:** `src/test/resources/scripts/explain-invoice-filters.sh` -> `target/explain/explain-invoices-*.txt`
- **Parameters:**
    - `ORG_ID=11111111-1111-4111-8111-000000000004`
    - `STATUS=PARTIALLY_PAID`
    - `CUSTOMER_ID=22222222-2222-4222-8222-000000000004`
    - `CUTOFF_DATE=2026-12-31`
- **Query Shape:** All four variants sort by `created_at DESC` with `LIMIT 20`.

## Flyway `V3` Index & Rationale

```sql
CREATE INDEX IF NOT EXISTS idx_invoices_org_customer_created_at
    ON invoices (organization_id, customer_id, created_at DESC);
```

Followed by `ANALYZE invoices;`.

- **Why this index:** Before `V3`, filtering by `organization_id + customer_id` used `idx_invoices_org_status_due` on `organization_id` (`24,000` rows), scanned `2,151` heap blocks, discarded `23,760` rows with `Filter: (customer_id = ...)`, and ran a `top-N heapsort` (`~12.6–13.0 ms`).
- **How `V3` helps:** Leading with `(organization_id, customer_id)` and ending with `created_at DESC` lets PostgreSQL do a direct B-tree `Index Scan` that stops at `20` rows—removing both the `23,760`-row filter discard and the `Sort` node.
- **Trade-off:** Adds index maintenance overhead on `INSERT`s and updates to `organization_id`, `customer_id`, or `created_at`. Existing `idx_invoices_org_status_due` stays in place for status/due-date filters.

## Before vs. After `V3` Results

Zero `Seq Scan` nodes appeared in any run.

| # | Filter (`ORDER BY created_at DESC LIMIT 20`) | Pre-`V3` Initial (`2026-12-16 15:00:27`) | Pre-`V3` Warm (`2026-12-16 15:08:06`) | Post-`V3` Initial (`2026-12-17 15:49:56`) | Post-`V3` Warm (`2026-12-17 15:54:11`) |
| :- | :--- | :--- | :--- | :--- | :--- |
| **1** | `organization_id` + `status` | `51.490 ms` (`hit=3, read=2157`) | `27.223 ms` (`hit=2160, read=0`) | `12.959 ms` (`hit=2153, read=7`) | `5.707 ms` (`hit=2160, read=0`) |
| **2** | `organization_id` + `customer_id` | `12.555 ms` (`hit=2160, read=19`) | `12.962 ms` (`hit=2179, read=0`) | `0.476 ms` (`hit=20, read=3`) | `0.210 ms` (`hit=23, read=0`) |
| **3** | `organization_id` + `due_date < cutoff` + `status` | `2.983 ms` (`hit=1708, read=0`) | `8.001 ms` (`hit=1708, read=0`) | `3.383 ms` (`hit=1708, read=0`) | `3.465 ms` (`hit=1708, read=0`) |
| **4** | `organization_id` only | `9.772 ms` (`hit=2179, read=0`) | `17.802 ms` (`hit=2179, read=0`) | `10.473 ms` (`hit=2157, read=22`) | `12.226 ms` (`hit=2179, read=0`) |

- **Query 2 takeaway:** Dropped from `12.962 ms` (`hit=2179`) pre-`V3` warm to `0.210 ms` (`hit=23`) post-`V3` warm (~61x faster, no sort, `23` buffer hits instead of `2,179`).
- **Queries 1, 3, and 4:** Stayed fast (`3.465–12.226 ms` warm) with `0` disk reads on the warm run; Query 4 now uses `idx_invoices_org_customer_created_at` on its `organization_id` prefix.

## Key Query Plans (Post-`V3` Warm — `15:54:11`)

### Query 2 (`organization_id` + `customer_id`) — `0.210 ms`
```text
 Limit  (cost=0.42..80.79 rows=20 width=111) (actual time=0.062..0.126 rows=20 loops=1)
   Buffers: shared hit=23
   ->  Index Scan using idx_invoices_org_customer_created_at on invoices  (cost=0.42..197.32 rows=49 width=111) (actual time=0.061..0.123 rows=20 loops=1)
         Index Cond: ((organization_id = '11111111-1111-4111-8111-000000000004'::uuid) AND (customer_id = '22222222-2222-4222-8222-000000000004'::uuid))
         Buffers: shared hit=23
 Planning Time: 1.029 ms
 Execution Time: 0.210 ms
```

### Query 1 (`organization_id` + `status`) — `5.707 ms`
```text
 Limit  (cost=2491.12..2491.17 rows=20 width=111) (actual time=5.616..5.619 rows=20 loops=1)
   Buffers: shared hit=2160
   ->  Sort  (cost=2491.12..2506.16 rows=6013 width=111) (actual time=5.592..5.594 rows=20 loops=1)
         Sort Key: created_at DESC
         Sort Method: top-N heapsort  Memory: 30kB
         Buffers: shared hit=2160
         ->  Bitmap Heap Scan on invoices  (cost=89.93..2331.12 rows=6013 width=111) (actual time=0.879..4.750 rows=6000 loops=1)
               Recheck Cond: ((organization_id = '11111111-1111-4111-8111-000000000004'::uuid) AND ((status)::text = 'PARTIALLY_PAID'::text))
               Heap Blocks: exact=2150
               Buffers: shared hit=2157
               ->  Bitmap Index Scan on idx_invoices_org_status_due  (cost=0.00..88.42 rows=6013 width=0) (actual time=0.654..0.655 rows=6000 loops=1)
                     Index Cond: ((organization_id = '11111111-1111-4111-8111-000000000004'::uuid) AND ((status)::text = 'PARTIALLY_PAID'::text))
                     Buffers: shared hit=7
 Planning Time: 1.310 ms
 Execution Time: 5.707 ms
```

### Query 3 (`organization_id` + `due_date < cutoff` + `status`) — `3.465 ms`
```text
 Limit  (cost=2453.46..2453.51 rows=20 width=111) (actual time=3.359..3.363 rows=20 loops=1)
   Buffers: shared hit=1708
   ->  Sort  (cost=2453.46..2461.44 rows=3191 width=111) (actual time=3.338..3.340 rows=20 loops=1)
         Sort Key: created_at DESC
         Sort Method: top-N heapsort  Memory: 30kB
         Buffers: shared hit=1708
         ->  Bitmap Heap Scan on invoices  (cost=56.98..2368.55 rows=3191 width=111) (actual time=0.481..2.932 rows=3000 loops=1)
               Recheck Cond: ((organization_id = '11111111-1111-4111-8111-000000000004'::uuid) AND ((status)::text = 'PARTIALLY_PAID'::text) AND (due_date < '2026-12-31'::date))
               Heap Blocks: exact=1701
               Buffers: shared hit=1705
               ->  Bitmap Index Scan on idx_invoices_org_status_due  (cost=0.00..56.18 rows=3191 width=0) (actual time=0.295..0.295 rows=3000 loops=1)
                     Index Cond: ((organization_id = '11111111-1111-4111-8111-000000000004'::uuid) AND ((status)::text = 'PARTIALLY_PAID'::text) AND (due_date < '2026-12-31'::date))
                     Buffers: shared hit=4
 Planning Time: 1.124 ms
 Execution Time: 3.465 ms
```

### Query 4 (`organization_id` only) — `12.226 ms`
```text
 Limit  (cost=3399.41..3399.46 rows=20 width=111) (actual time=11.988..11.992 rows=20 loops=1)
   Buffers: shared hit=2179
   ->  Sort  (cost=3399.41..3460.87 rows=24584 width=111) (actual time=11.986..11.988 rows=20 loops=1)
         Sort Key: created_at DESC
         Sort Method: top-N heapsort  Memory: 28kB
         Buffers: shared hit=2179
         ->  Bitmap Heap Scan on invoices  (cost=286.94..2745.24 rows=24584 width=111) (actual time=1.713..8.938 rows=24000 loops=1)
               Recheck Cond: (organization_id = '11111111-1111-4111-8111-000000000004'::uuid)
               Heap Blocks: exact=2151
               Buffers: shared hit=2176
               ->  Bitmap Index Scan on idx_invoices_org_customer_created_at  (cost=0.00..280.80 rows=24584 width=0) (actual time=1.432..1.433 rows=24000 loops=1)
                     Index Cond: (organization_id = '11111111-1111-4111-8111-000000000004'::uuid)
                     Buffers: shared hit=25
 Planning Time: 1.446 ms
 Execution Time: 12.226 ms
```