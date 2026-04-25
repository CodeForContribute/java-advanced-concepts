package com.advanced._54_hibernate_jpa_internals;

/**
 * ============================================================
 * INTERVIEW Q&A: Hibernate / JPA Internals
 * ============================================================
 *
 * JPA questions show up in every Spring/Java backend interview. The bar at
 * senior level is: "you've been bitten by N+1, LazyInitializationException,
 * and detached-entity merge, and you can explain why."
 * ============================================================
 */
public class HibernateJpaQA {

    /* ============================================================
     * Q1: Persistence context, entity lifecycle, first-level cache
     * ============================================================
     *
     * ENTITY STATES:
     *   TRANSIENT / NEW — just "new MyEntity()". Not tracked.
     *   MANAGED         — loaded via find() or persist()ed. Tracked by EntityManager.
     *   DETACHED        — was managed; EM closed or evict()ed. Changes NOT flushed.
     *   REMOVED         — remove() called; will be DELETE on flush.
     *
     * PERSISTENCE CONTEXT = L1 CACHE:
     *   Per EntityManager / session. Every managed entity lives in a Map keyed
     *   by (entity class, PK). find() with the same ID returns THE SAME instance.
     *   Repeated reads within a transaction don't hit the DB.
     *
     * DIRTY CHECKING:
     *   On flush, Hibernate compares each managed entity's state against the
     *   snapshot taken when loaded; emits UPDATEs for changed fields.
     *   You don't call .save(). Setting a field on a managed entity is enough.
     *
     * FLUSH MODES:
     *   AUTO (default) — flush before every query that could see the change,
     *                    and at commit.
     *   COMMIT         — flush only at commit.
     *
     * ONE-LINER TAKEAWAY:
     *   The persistence context is the L1 cache AND the changetracker. Grok
     *   its lifecycle and most JPA mysteries dissolve.
     */

    /* ============================================================
     * Q2: N+1 problem — what causes it, how to fix it
     * ============================================================
     *
     * SETUP:
     *   Post ── @OneToMany(fetch=LAZY) ──> Comment
     *   posts = em.createQuery("FROM Post", Post.class).getResultList();
     *   for (Post p : posts) p.getComments().size();     // triggers 1 SELECT per post
     *
     *   1 query for posts + N queries for comments = "N+1".
     *
     * DIAGNOSE:
     *   - Turn on SQL logging: spring.jpa.show-sql=true + format-sql=true.
     *   - Hibernate Statistics API.
     *   - p6spy / datasource-proxy for production-style query counting.
     *
     * FIXES:
     *   1. JOIN FETCH (JPQL):
     *        FROM Post p LEFT JOIN FETCH p.comments
     *      One query with a cartesian product; distinct may be needed.
     *
     *   2. ENTITY GRAPH:
     *        @EntityGraph(attributePaths = {"comments"})
     *        List<Post> findAll();
     *      Same effect as JOIN FETCH, declarative.
     *
     *   3. BATCH FETCHING:
     *        @BatchSize(size = 50) on the collection or target entity.
     *      Hibernate loads children in groups of 50 (1 + ceil(N/50) queries).
     *
     *   4. SUBSELECT FETCHING:
     *        @Fetch(FetchMode.SUBSELECT) — Hibernate reruns the parent query
     *        as a subselect to load all children at once.
     *
     *   5. DTO PROJECTION:
     *      SELECT new PostSummary(p.id, p.title, COUNT(c))
     *      FROM Post p LEFT JOIN p.comments c GROUP BY p.id
     *      Fastest. No entity graph headaches. The right answer for LIST endpoints.
     *
     * CARTESIAN EXPLOSION:
     *   Fetching multiple @OneToMany in ONE query blows up row counts
     *   (post × comments × tags). Hibernate warns with MultipleBagFetchException.
     *   Fix: fetch one collection per query, or use Set instead of List, or DTO.
     *
     * ONE-LINER TAKEAWAY:
     *   LAZY by default, then either JOIN FETCH / entity graph / @BatchSize
     *   OR return a DTO projection — don't paginate a JOIN FETCH result.
     */

    /* ============================================================
     * Q3: Fetch strategies — LAZY vs EAGER, proxy, LazyInitializationException
     * ============================================================
     *
     * ASSOCIATION DEFAULTS:
     *   @ManyToOne  — EAGER (bad default in JPA spec)
     *   @OneToOne   — EAGER
     *   @OneToMany  — LAZY
     *   @ManyToMany — LAZY
     *
     *   Best practice: set EVERYTHING to LAZY explicitly, then fetch when needed.
     *     @ManyToOne(fetch = FetchType.LAZY)
     *
     * PROXIES:
     *   Hibernate creates CGLIB/ByteBuddy proxies for lazy associations. Calling
     *   a method on the proxy OUTSIDE a session → LazyInitializationException.
     *
     * LAZYINITIALIZATIONEXCEPTION:
     *   Classic cause: controller returns entity; Jackson tries to serialize
     *   a lazy field after the transaction closed.
     *   FIXES:
     *     - Initialize fields you need inside the transaction (join fetch / entity graph).
     *     - Return DTOs, not entities, from controllers (best practice).
     *     - OpenSessionInView filter — keeps the session open during rendering.
     *       Convenient but can cause N+1 to be INVISIBLE and shift load onto
     *       request threads. Senior consensus: disable OSIV (spring.jpa.open-in-view=false)
     *       and force explicit fetching.
     *
     * ONE-LINER TAKEAWAY:
     *   Make every association LAZY, fetch explicitly per use-case, turn OSIV
     *   off, and don't serialize entities over HTTP — use DTOs.
     */

    /* ============================================================
     * Q4: save / persist / merge / saveAndFlush — the five verbs
     * ============================================================
     *
     *   persist(e)           — TRANSIENT → MANAGED. No return. Fails if already detached.
     *   merge(e)             — DETACHED → MANAGED. Returns a NEW managed instance
     *                          with copied state. The original remains detached.
     *   remove(e)            — MANAGED → REMOVED.
     *   detach(e)            — MANAGED → DETACHED. No flush.
     *   refresh(e)           — reload from DB, discard in-memory changes.
     *
     * SPRING DATA JPA:
     *   save(e):
     *     - if id == null / unset                 → persist
     *     - if @Version and version is null       → persist
     *     - otherwise                             → merge (returns NEW instance)
     *   Pitfall: s = repo.save(e); then keep using `e` — `e` is still detached!
     *            Use the RETURN VALUE.
     *
     *   saveAll(list):
     *     For each one loops save(). Batching requires hibernate.jdbc.batch_size
     *     AND ordered inserts/updates AND no IDENTITY generation (because
     *     IDENTITY forces a per-row SELECT of generated key).
     *
     *   saveAndFlush(e): save + immediate flush (forces SQL now).
     *
     * THE MERGE TRAP:
     *   User u = repo.findById(1).get();       // managed
     *   em.close();                            // detached
     *   u.setName("Alice");                    // still in memory
     *   repo.save(u);                          // merge → SELECT then UPDATE
     *
     *   merge does a SELECT first to get the snapshot — a hidden extra query.
     *   For bulk updates, prefer an explicit JPQL UPDATE statement.
     *
     * ONE-LINER TAKEAWAY:
     *   Inside a tx, setting a field is enough (dirty checking). persist for
     *   new, merge for detached. In Spring, ALWAYS use save()'s return value.
     */

    /* ============================================================
     * Q5: Transactions, propagation, and isolation in Spring
     * ============================================================
     *
     * @Transactional (Spring):
     *   Opens a tx around the method via AOP proxy (JDK or CGLIB).
     *   Rolls back on unchecked exceptions by default. Checked → NO rollback
     *   unless rollbackFor specified. (Gotcha: IOException won't roll back.)
     *
     * SELF-INVOCATION PITFALL:
     *   class Svc { @Transactional void outer() { inner(); }
     *               @Transactional(REQUIRES_NEW) void inner() { ... } }
     *   outer() calls `this.inner()` — bypasses the proxy, so REQUIRES_NEW
     *   is IGNORED. Fix: inject self, or split into two beans, or use AspectJ.
     *
     * PROPAGATION:
     *   REQUIRED (default)     — join existing or create.
     *   REQUIRES_NEW           — always new tx; suspend current (different connection).
     *   NESTED                 — savepoint inside existing tx (rollback inner only).
     *   SUPPORTS / NOT_SUPPORTED / MANDATORY / NEVER — rarer.
     *
     * ISOLATION:
     *   READ_COMMITTED (common default). Bump to SERIALIZABLE for money /
     *   inventory, and be ready to retry on serialization failure.
     *
     * READONLY:
     *   @Transactional(readOnly=true) — hints the driver (routing to replicas)
     *   and skips dirty checking / flushing. Use on query methods.
     *
     * BATCHING SETTINGS (hibernate.jdbc.*):
     *   batch_size = 50
     *   order_inserts = true
     *   order_updates = true
     *   jdbc.batch_versioned_data = true
     *   Combined with GenerationType.SEQUENCE (not IDENTITY) gives real bulk inserts.
     *
     * ONE-LINER TAKEAWAY:
     *   @Transactional on a PUBLIC method, mind self-invocation, set readOnly
     *   on queries, bump isolation only where invariants demand it.
     */

    /* ============================================================
     * Q6: Second-level cache (L2), query cache, and why you usually shouldn't
     * ============================================================
     *
     * L2 CACHE:
     *   SessionFactory-wide cache shared across sessions. Providers: Ehcache,
     *   Infinispan, Hazelcast, Caffeine.
     *   Entity cache + collection cache + query cache.
     *
     * HOW IT WORKS:
     *   @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
     *   @Entity class Product { ... }
     *
     *   find() / association nav checks L2 before hitting DB.
     *
     * PITFALLS:
     *   - Doesn't cache QUERY RESULTS unless you enable query cache AND use
     *     .setHint("org.hibernate.cacheable", true).
     *   - Query cache alone caches IDs; then per-entity load from L2 or DB.
     *     If L2 isn't populated, query cache hurts more than helps.
     *   - Invalidation across NODES needs a distributed cache (Infinispan).
     *     Stale data across pods is a common outage.
     *   - Native SQL queries BYPASS L2 entirely unless annotated.
     *
     * THE MODERN TAKE:
     *   Most teams skip L2 and use application-level caching (Caffeine for
     *   in-process, Redis for distributed). Simpler, fewer surprises, easier
     *   to reason about invalidation.
     *
     * ONE-LINER TAKEAWAY:
     *   L2 is tempting but leaky; reach for app-level caching (Caffeine / Redis)
     *   with explicit keys and invalidation.
     */

    /* ============================================================
     * Q7: Generating IDs — IDENTITY vs SEQUENCE vs UUID
     * ============================================================
     *
     *   IDENTITY (auto_increment)
     *     DB generates at INSERT. Hibernate must INSERT then read back → can't batch.
     *     Simple, universal.
     *
     *   SEQUENCE
     *     Hibernate fetches IDs from a DB sequence; supports ALLOCATION_SIZE
     *     to grab N at once, enabling real batch inserts.
     *     Postgres/Oracle native. MySQL doesn't have sequences (emulate with table).
     *
     *   TABLE
     *     Emulated sequence via a table. Last resort; slow.
     *
     *   UUID (assigned)
     *     App-generated. Random v4 hurts btree inserts (page fragmentation).
     *     UUIDv7 (time-ordered) is the modern recommendation.
     *     @UuidGenerator in Hibernate 6+.
     *
     * IF YOU NEED HIGH-THROUGHPUT INSERTS → SEQUENCE with allocation_size 50-100.
     * IF YOU NEED DISTRIBUTED ID GEN       → UUIDv7 (or snowflake IDs).
     *
     * ONE-LINER TAKEAWAY:
     *   IDENTITY = easy but can't batch. SEQUENCE = batchable. UUIDv7 =
     *   distributed-friendly. Avoid random UUIDv4 as a clustered PK.
     */

    /* ============================================================
     * Q8: Optimistic vs pessimistic locking
     * ============================================================
     *
     * OPTIMISTIC — @Version:
     *   @Version private Long version;
     *   UPDATE ... SET version=version+1 WHERE id=? AND version=?
     *   0 rows updated → OptimisticLockException → app retries or shows conflict.
     *
     *   + No DB locks → scales to many concurrent readers.
     *   + Plays well with stateless HTTP (client sends version with edit).
     *   − Wasted work on conflict; user-visible retries for web UIs.
     *
     * PESSIMISTIC:
     *   em.find(User.class, 1, LockModeType.PESSIMISTIC_WRITE);
     *     → SELECT ... FOR UPDATE.
     *   + Guarantees no one else changes it while you hold the tx.
     *   − Blocks other readers/writers; risks deadlock.
     *
     * WHEN TO USE EACH:
     *   Web CRUD with user edits → optimistic (users rarely collide on same row).
     *   Order reservation, inventory decrement → pessimistic (contention is
     *                                        the whole point; avoid retry loops).
     *
     * SKIP LOCKED:
     *   For job queues: SELECT ... FOR UPDATE SKIP LOCKED LIMIT 1 — each worker
     *   grabs a DIFFERENT unlocked row. In JPA 3.1: LockModeType.PESSIMISTIC_WRITE
     *   + @QueryHint("jakarta.persistence.lock.timeout", "-2") or native query.
     *
     * ONE-LINER TAKEAWAY:
     *   Optimistic (@Version) by default. Pessimistic where contention is
     *   expected; SKIP LOCKED for work-queue consumers.
     */

    /* ============================================================
     * Q9: When to NOT use JPA
     * ============================================================
     *
     *   - Heavy reporting / aggregation queries — prefer plain JDBC, jOOQ,
     *     MyBatis, or a native query. JPA obscures the SQL you need to tune.
     *   - Bulk DML — JPQL UPDATE or native SQL beats loading-and-modifying
     *     10k entities.
     *   - Simple microservices with 2-3 tables — jOOQ or Spring JdbcClient
     *     is often faster to write and debug.
     *   - Event-sourced / CQRS write-side — append events, don't map aggregates.
     *   - Truly reactive stacks (R2DBC) — JPA is synchronous by design.
     *
     * MIXING:
     *   It's fine to use JPA for CRUD and jOOQ for reports in the same app.
     *   Same DataSource, same transaction.
     *
     * ONE-LINER TAKEAWAY:
     *   JPA shines for entity-graph OLTP. For reports, bulk, or reactive,
     *   drop to JDBC/jOOQ/R2DBC without apology.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  HIBERNATE / JPA — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. Persistence context, entity lifecycle, L1 cache, dirty checking
          Q2. N+1 problem — JOIN FETCH / entity graph / @BatchSize / DTO
          Q3. LAZY vs EAGER, proxies, LazyInitializationException, OSIV
          Q4. persist / merge / save — Spring save() trap
          Q5. @Transactional — propagation, self-invocation, batching
          Q6. L2 cache + query cache — why modern teams skip it
          Q7. ID generation — IDENTITY vs SEQUENCE vs UUIDv7
          Q8. Optimistic (@Version) vs pessimistic locking, SKIP LOCKED
          Q9. When NOT to use JPA
          """);
    }
}
