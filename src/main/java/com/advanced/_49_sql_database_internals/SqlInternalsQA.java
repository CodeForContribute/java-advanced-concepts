package com.advanced._49_sql_database_internals;

/**
 * ============================================================
 * INTERVIEW Q&A: SQL Databases — Indexes, Transactions, MVCC
 * ============================================================
 *
 * The canonical senior-level DB questions. Answers assume Postgres/MySQL
 * unless noted; concepts apply to most RDBMS.
 * ============================================================
 */
public class SqlInternalsQA {

    /* ============================================================
     * Q1: B-tree vs Hash vs LSM — and what Postgres/MySQL actually use
     * ============================================================
     *
     * B-TREE (really B+ tree):
     *   Sorted, balanced tree. O(log n) seeks, supports RANGE scans and
     *   ordered iteration. Leaves hold row pointers (or the row itself in
     *   clustered indexes).
     *
     *   Used for:
     *     - Default index type in Postgres, MySQL (InnoDB), SQL Server, Oracle
     *     - Equality, range, prefix matches, ORDER BY
     *
     * HASH INDEX:
     *   O(1) equality lookup, CAN'T do range, ORDER BY, or prefix match.
     *   Postgres has hash indexes (rarely worth it over btree in practice).
     *
     * LSM-TREE (Log-Structured Merge):
     *   Writes go to an in-memory memtable → flushed as sorted SSTables → merged
     *   (compaction) in the background.
     *   + Huge write throughput (sequential disk writes).
     *   − Reads may check multiple SSTables; bloom filters help.
     *   Used by: Cassandra, ScyllaDB, RocksDB, LevelDB, HBase.
     *
     * CLUSTERED vs SECONDARY:
     *   Clustered index ORDERS THE TABLE by key (MySQL InnoDB primary key).
     *   Secondary indexes store (key → primary-key), causing one extra lookup.
     *   Postgres has no clustered indexes — always heap + secondary indexes.
     *
     * COVERING INDEX:
     *   Index contains ALL columns the query needs → no heap fetch ("index-only scan").
     *   Postgres: CREATE INDEX ... INCLUDE (col1, col2).
     *
     * ONE-LINER TAKEAWAY:
     *   B-tree for OLTP lookups & ranges. LSM for write-heavy log / time-series.
     *   Hash almost never wins over btree in modern DBs.
     */

    /* ============================================================
     * Q2: When an index helps — and when it doesn't
     * ============================================================
     *
     * HELPS WHEN:
     *   - Highly selective predicate (WHERE email = 'x' → 1 row of 10M).
     *   - Range scan on leading index column (WHERE created_at > ...).
     *   - ORDER BY matches index order (avoids sort).
     *   - JOIN on indexed column.
     *
     * DOESN'T HELP (or HURTS):
     *   - LOW SELECTIVITY: WHERE gender = 'F' on 50% of rows → sequential scan
     *     is cheaper than random I/O per row.
     *   - FUNCTION ON COLUMN: WHERE LOWER(email) = 'x' defeats the index
     *     unless you created a FUNCTIONAL INDEX on LOWER(email).
     *   - LEADING WILDCARD: LIKE '%abc' — full scan. LIKE 'abc%' is ok.
     *   - TYPE MISMATCH: column is text but WHERE col = 123 triggers implicit
     *     cast → no index.
     *   - OR ACROSS COLUMNS: WHERE a=? OR b=? — may need two indexes + a
     *     bitmap combine, or rewrite as UNION.
     *
     * COMPOSITE INDEX RULES:
     *   INDEX (a, b, c) works for:
     *     WHERE a=? — yes
     *     WHERE a=? AND b=? — yes
     *     WHERE a=? AND b=? AND c=? — yes
     *     WHERE a=? AND c=? — partial (a only)
     *     WHERE b=? — NO (missing leading column)
     *   Order matters. Put equality columns before range columns.
     *
     * INDEX COSTS:
     *   - Slows every INSERT/UPDATE/DELETE (maintain index pages).
     *   - Disk + memory (every index is copied in the buffer pool).
     *   - More indexes → more choices for the optimizer to get wrong.
     *   Rule of thumb: audit unused indexes (pg_stat_user_indexes).
     *
     * ONE-LINER TAKEAWAY:
     *   Indexes speed reads at write cost. Selectivity + leading-column order
     *   determine whether they're actually used.
     */

    /* ============================================================
     * Q3: Query planner — EXPLAIN & join strategies
     * ============================================================
     *
     * READ PLANS. Every senior DB question eventually becomes "show me EXPLAIN".
     *
     * ACCESS METHODS:
     *   Seq Scan       — read the whole table. Fine for small tables.
     *   Index Scan     — traverse btree + fetch rows by pointer.
     *   Index Only Scan — entire query answered from index (covering).
     *   Bitmap Heap Scan — collect row IDs via index, then fetch in page order.
     *                      Good when many rows match (amortizes random I/O).
     *
     * JOIN STRATEGIES:
     *   NESTED LOOP      — for each row in A, probe B (best when A small, B indexed).
     *                      O(|A| * log|B|) with index.
     *   HASH JOIN        — build hash from smaller side; probe with larger.
     *                      Best for EQUIJOINS on unindexed columns.
     *   MERGE JOIN       — both inputs sorted on join key; linear sweep.
     *                      Best when both sides already sorted (indexes, earlier ORDER BY).
     *
     * STATISTICS:
     *   The planner uses ANALYZE-collected histograms to ESTIMATE row counts.
     *   Stale stats → bad plans. In Postgres: ANALYZE or autovacuum.
     *   Watch for "rows=X estimate" vs "rows=Y actual" — big gap = stats issue.
     *
     * HINTS / FORCING:
     *   Postgres: no real hints (by design) — rewrite the query.
     *   MySQL: USE INDEX, FORCE INDEX.
     *   Oracle: /*+ INDEX(...) *‍/ hints.
     *
     * ONE-LINER TAKEAWAY:
     *   Read EXPLAIN (ANALYZE). Fix the stats first; pick a plan the optimizer
     *   already considers rather than fighting it with hints.
     */

    /* ============================================================
     * Q4: ACID + isolation levels + MVCC
     * ============================================================
     *
     * ACID:
     *   ATOMICITY   — all-or-nothing. Achieved via write-ahead log (WAL) + undo.
     *   CONSISTENCY — constraints hold after commit (PK/FK/CHECK).
     *   ISOLATION   — concurrent tx appear serial. The one with knobs.
     *   DURABILITY  — committed data survives crashes. fsync on WAL, replication.
     *
     * ISOLATION LEVELS (SQL standard, from weakest to strongest):
     *
     *   READ UNCOMMITTED  — dirty reads allowed. Postgres treats this as READ COMMITTED.
     *   READ COMMITTED    — reads see only committed data at each statement.
     *                       NON-REPEATABLE READ possible (row re-read returns new value).
     *                       Postgres default. MySQL default is REPEATABLE READ.
     *   REPEATABLE READ   — same row re-read sees same value within tx.
     *                       PHANTOMS possible (new rows appear in range scan).
     *   SERIALIZABLE      — as if transactions ran one at a time.
     *
     * ANOMALIES:
     *   DIRTY READ           — reads uncommitted data.
     *   NON-REPEATABLE READ  — row changes between reads in same tx.
     *   PHANTOM READ         — SAME range query returns different rows.
     *   LOST UPDATE          — two tx read x, each write x+1; one update lost.
     *   WRITE SKEW           — each tx sees consistent state but their combined
     *                          writes violate an invariant.
     *
     * MVCC (Multi-Version Concurrency Control):
     *   Each row has a version (xmin/xmax in Postgres). Readers see a snapshot
     *   as of their start (or statement). Writers create a NEW version;
     *   old versions cleaned by VACUUM.
     *   + Readers don't block writers, writers don't block readers.
     *   − Long-running tx bloats the table (old versions pinned).
     *
     * POSTGRES "REPEATABLE READ" = SNAPSHOT ISOLATION:
     *   Prevents phantoms too (snapshot frozen at tx start), but still allows
     *   WRITE SKEW. SERIALIZABLE in Postgres = Serializable Snapshot Isolation
     *   (SSI): detects dangerous patterns and aborts one tx.
     *
     * ONE-LINER TAKEAWAY:
     *   Default is usually READ COMMITTED. Bump to SERIALIZABLE for money /
     *   inventory invariants — but be ready to handle serialization-failure retries.
     */

    /* ============================================================
     * Q5: Locking — row, gap, deadlocks
     * ============================================================
     *
     * LOCK MODES (InnoDB-flavored):
     *   SHARED (S)       — readers, many allowed
     *   EXCLUSIVE (X)    — writer, single holder
     *   INTENTION (IS/IX) — on table, signals row-level intent
     *   GAP LOCK         — on the "gap" between index keys; prevents phantoms
     *   NEXT-KEY LOCK    — row + gap (InnoDB REPEATABLE READ default)
     *
     * EXPLICIT LOCKS:
     *   SELECT ... FOR UPDATE    — X locks rows read.
     *   SELECT ... FOR SHARE     — S locks rows read.
     *   SELECT ... FOR UPDATE SKIP LOCKED — jobs-queue pattern; pick next unlocked row.
     *   SELECT ... FOR UPDATE NOWAIT      — fail fast if blocked.
     *
     * DEADLOCKS:
     *   T1 locks row A, T2 locks row B. T1 tries B, T2 tries A → cycle.
     *   DB detects and KILLS ONE. App must handle error and retry.
     *
     *   PREVENTION:
     *   - Acquire locks in a CONSISTENT ORDER (e.g., by ID ascending).
     *   - Keep transactions SHORT. Commit/rollback fast.
     *   - Use optimistic concurrency (version column) where contention is rare.
     *
     * OPTIMISTIC vs PESSIMISTIC:
     *   Pessimistic: SELECT ... FOR UPDATE. Right for high contention / short tx.
     *   Optimistic:  UPDATE ... WHERE id=? AND version=? RETURNING *. Retry on
     *                zero rows affected. Right for low contention, web request flows.
     *
     * ONE-LINER TAKEAWAY:
     *   Row locks scale; table locks don't. Order lock acquisition, keep tx
     *   short, and prefer optimistic concurrency unless contention is real.
     */

    /* ============================================================
     * Q6: N+1, slow queries, and common performance pitfalls
     * ============================================================
     *
     * N+1 QUERIES:
     *   ORM loads N parents, then lazily loads children per parent → N+1 queries.
     *   Fix: eager fetch (JOIN FETCH in JPQL, .Include in EF), batch loading,
     *   or explicit WHERE id IN (...).
     *
     * SELECT *:
     *   Fetches all columns (extra I/O, breaks index-only scans).
     *   Also fragile — adding a column changes app behavior.
     *
     * IMPLICIT CAST:
     *   WHERE user_id = '123'   -- column is bigint
     *   Planner casts every row → no index. Always match types.
     *
     * UNBOUNDED ORDER BY + LIMIT:
     *   ORDER BY created_at LIMIT 10 without index on created_at → sorts the
     *   whole table, then takes 10. Add the index.
     *
     * OFFSET PAGINATION DEEP:
     *   OFFSET 1000000 scans and discards 1M rows. Use keyset pagination.
     *
     * NULLS AND INDEXES:
     *   Postgres btree DOES index NULLs (NULLS LAST by default). But WHERE col IS NULL
     *   may or may not be selective. Check the plan.
     *
     * BULK OPERATIONS:
     *   Inserting 10k rows one-by-one is ~100x slower than one INSERT ... VALUES
     *   (many rows) or COPY (Postgres) / LOAD DATA (MySQL).
     *
     * TRANSACTION SCOPE:
     *   Long-open tx blocks VACUUM (Postgres) → bloat. Commit within seconds.
     *
     * ONE-LINER TAKEAWAY:
     *   The top-3 real-world perf issues are N+1, missing indexes on frequent
     *   filters, and long-open transactions. Look for them first.
     */

    /* ============================================================
     * Q7: Schema design — normalization, constraints, migrations
     * ============================================================
     *
     * NORMAL FORMS (shorthand):
     *   1NF — atomic values, no repeating groups.
     *   2NF — 1NF + no partial dependencies on composite keys.
     *   3NF — 2NF + no transitive dependencies (non-key → non-key).
     *   BCNF — 3NF + every determinant is a candidate key.
     *   Senior framing: normalize by default, DENORMALIZE intentionally for
     *   read-heavy hot paths.
     *
     * KEYS & CONSTRAINTS:
     *   - PK + FK enforce referential integrity at DB level. Do NOT skip them
     *     "for performance" — they're cheap and the safety net is invaluable.
     *   - UNIQUE constraints enforce invariants the app is supposed to.
     *   - CHECK constraints catch bad data that slips past app validation.
     *
     * SURROGATE vs NATURAL PK:
     *   Prefer bigint / uuid surrogate keys. Natural keys (email) are still
     *   great as UNIQUE constraints but shouldn't be foreign-keyed directly
     *   (people change emails).
     *
     * UUID CHOICES:
     *   UUIDv4 random — hurts btree locality on inserts (fragmentation).
     *   UUIDv7 time-sortable — recent standard; much better index insert pattern.
     *
     * ZERO-DOWNTIME MIGRATIONS:
     *   Don't write a migration that TAKES A LOCK on a big table while app is live.
     *     - ADD COLUMN ... NOT NULL DEFAULT value → rewrites the table (bad).
     *     - Do: ADD COLUMN nullable; backfill in batches; SET NOT NULL once clean.
     *   - Renaming columns: rename is cheap, but code may still reference old name.
     *     Use VIEWs or app-level compat for multi-deploy rollouts.
     *   - DROP COLUMN: stop reading first, then drop.
     *
     * ONE-LINER TAKEAWAY:
     *   Normalize for correctness, denormalize for reads, keep constraints
     *   in the DB, and treat migrations as multi-step rollouts.
     */

    /* ============================================================
     * Q8: Scaling RDBMS — read replicas, sharding, connection pooling
     * ============================================================
     *
     * READ REPLICAS:
     *   Async replication to N followers. Read-only queries hit them.
     *   + Horizontal read scaling.
     *   − Replication lag → "read your own write" anomalies.
     *   Fix: route writes + dependent reads to primary for a TTL, or use
     *        "pgbouncer + session affinity", or synchronous replication for
     *        critical paths (at latency cost).
     *
     * VERTICAL vs HORIZONTAL:
     *   Vertical = bigger box. Always cheapest until you hit the ceiling.
     *   Horizontal = multiple boxes (partitioning, sharding).
     *
     * PARTITIONING (single DB):
     *   Range / list / hash partitions. Query planner prunes non-matching
     *   partitions. Good for time-series (drop old partition = free delete).
     *
     * SHARDING (multiple DBs):
     *   App or router sends each query to the right shard.
     *   Pain points: cross-shard joins, unique constraints across shards,
     *   reshard when a shard fills.
     *   Consistent hashing minimizes movement when shards change.
     *
     * CONNECTION POOLING:
     *   Postgres max_connections ~100-200 typical. 1000 app instances × 10
     *   conns each = disaster. Use PgBouncer (transaction-mode) between app
     *   and DB. Similar: ProxySQL for MySQL.
     *
     * WRITE SCALING:
     *   Real hard limit. Options: vertical → read replicas for reads → shard
     *   writes → move to distributed (CockroachDB, Spanner, Vitess, Yugabyte).
     *
     * ONE-LINER TAKEAWAY:
     *   Tune first, replicate reads next, pool connections always, shard only
     *   when you must (it's a one-way door on data modeling).
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  SQL INTERNALS — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. Index structures — B-tree / Hash / LSM; clustered vs secondary
          Q2. When indexes help vs hurt; composite index rules
          Q3. Query planner — EXPLAIN, join strategies, statistics
          Q4. ACID + isolation levels + MVCC
          Q5. Locking — row / gap / deadlocks; optimistic vs pessimistic
          Q6. N+1 and other slow-query patterns
          Q7. Schema design, constraints, zero-downtime migrations
          Q8. Scaling — replicas, sharding, connection pooling
          """);
    }
}
