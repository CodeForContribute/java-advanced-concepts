package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: Spring Boot — Data & Transactions
 * ============================================================
 */
public class SpringDataQA {

    /* ============================================================
     * Q1: @Transactional propagation levels
     * ============================================================
     *
     * MENTAL MODEL:
     *   Propagation answers: "If a method annotated with @Transactional is
     *   called while an outer transaction is already active, what happens?"
     *
     * THE LEVELS (org.springframework.transaction.annotation.Propagation):
     *
     *   REQUIRED (DEFAULT):
     *     Join the existing transaction if one exists, else start a new one.
     *     Use for: 95% of methods. Atomic unit-of-work.
     *
     *   REQUIRES_NEW:
     *     Always start a NEW transaction. Outer is suspended until this one
     *     completes. Commit/rollback of this inner tx is INDEPENDENT.
     *     Use for: audit logging that must persist even if the outer fails;
     *     sending a notification that should commit on its own.
     *
     *   NESTED:
     *     Creates a SAVEPOINT within the outer transaction. Inner rollback
     *     only rolls back to the savepoint. Requires JDBC savepoint support.
     *     Use for: "try this sub-op; if it fails, continue the outer".
     *     Not supported by JPA/Hibernate in a meaningful way by default.
     *
     *   SUPPORTS:
     *     Join if one exists, otherwise run non-transactionally.
     *     Use for: read methods that work either way.
     *
     *   NOT_SUPPORTED:
     *     Suspend any existing tx. Run non-transactionally. Resume outer after.
     *     Use for: an expensive read-only report that shouldn't hold locks.
     *
     *   NEVER:
     *     Must NOT be called inside a transaction. Throws if one exists.
     *     Use for: explicit "this is a no-tx operation" assertion.
     *
     *   MANDATORY:
     *     Must be called inside a transaction. Throws if none exists.
     *     Use for: enforcing that a helper is only used from tx'd callers.
     *
     * REAL SCENARIOS:
     *
     *   @Transactional(propagation = REQUIRES_NEW)
     *   void audit(AuditEntry e) { auditRepo.save(e); }
     *   // Called from createOrder() — if the order fails, the audit still commits.
     *
     *   @Transactional                           // REQUIRED
     *   void createOrder(...) {
     *       orderRepo.save(order);
     *       paymentService.charge(order);        // joins same tx
     *       auditService.audit(entry);           // REQUIRES_NEW — separate tx
     *   }
     *
     * COMMON PITFALLS:
     *   - Assuming NESTED gives you a sub-transaction with JPA. It usually
     *     doesn't. Use REQUIRES_NEW or redesign.
     *   - Calling a REQUIRES_NEW method from the same bean → proxy bypass
     *     → stays on the same tx. See Q3.
     *
     * ONE-LINER TAKEAWAY:
     *   REQUIRED for normal joined tx work; REQUIRES_NEW when the inner op
     *   must commit independently of the outer; the others are rarely needed.
     */

    /* ============================================================
     * Q2: Isolation levels and the anomalies they prevent
     * ============================================================
     *
     * THE ANOMALIES (from weakest to strongest isolation):
     *
     *   DIRTY READ
     *     T1 writes, T2 reads T1's uncommitted data, T1 rolls back →
     *     T2 saw phantom data that never existed.
     *
     *   NON-REPEATABLE READ
     *     T1 reads row X, T2 updates X and commits, T1 reads X again →
     *     different value. T1's "read-then-act" logic becomes inconsistent.
     *
     *   PHANTOM READ
     *     T1 queries "WHERE age > 20" (gets 5 rows), T2 inserts a matching
     *     row, T1 re-runs the query → gets 6 rows. New rows "appeared".
     *
     *   LOST UPDATE
     *     T1 reads, T2 reads, both update and commit → one update is lost.
     *     (Not strictly in the SQL standard list; handled via optimistic
     *      locking or SERIALIZABLE.)
     *
     * THE LEVELS AND WHAT THEY PREVENT:
     *                    | dirty read | non-repeat | phantom
     *   READ_UNCOMMITTED |  allowed   |  allowed   | allowed
     *   READ_COMMITTED   |  prevented |  allowed   | allowed
     *   REPEATABLE_READ  |  prevented |  prevented | allowed
     *   SERIALIZABLE     |  prevented |  prevented | prevented
     *
     * DATABASE DEFAULTS:
     *   Oracle, PostgreSQL → READ_COMMITTED
     *   MySQL (InnoDB)    → REPEATABLE_READ
     *   SQL Server        → READ_COMMITTED
     *
     * @Transactional(isolation = ...):
     *   Overrides the DB default for this transaction.
     *
     * DECISION RULES:
     *   - Read-heavy reporting, stale data OK → READ_COMMITTED (default).
     *   - Multi-step read-modify-write on the same rows → REPEATABLE_READ
     *     or optimistic locking with @Version.
     *   - Financial postings, account balances → SERIALIZABLE + short tx.
     *
     * OPTIMISTIC LOCKING AS AN ALTERNATIVE:
     *   @Entity
     *   class Account { @Version long version; ... }
     *   On update, Hibernate adds `WHERE id=? AND version=?` — if 0 rows
     *   updated, throws OptimisticLockException. You re-read and retry.
     *
     * COMMON PITFALLS:
     *   - Cranking everything up to SERIALIZABLE to "play it safe" → deadlocks,
     *     throughput collapse.
     *   - Expecting MySQL's REPEATABLE_READ to prevent phantom reads — it
     *     does via gap locks, which surprises people coming from Postgres.
     *
     * ONE-LINER TAKEAWAY:
     *   Higher isolation = fewer anomalies, more locks, less throughput.
     *   Start with the DB default; use optimistic locking for conflict-prone
     *   rows; reach for SERIALIZABLE only when correctness demands it.
     */

    /* ============================================================
     * Q3: The @Transactional self-invocation trap (proxy bypass)
     * ============================================================
     *
     * THE BUG:
     *   @Service
     *   class OrderService {
     *       public void createOrder() {
     *           saveOrder();                    // @Transactional — works? NO.
     *       }
     *
     *       @Transactional
     *       public void saveOrder() { ... }
     *   }
     *
     *   Calling orderService.createOrder() → createOrder invokes saveOrder()
     *   directly on `this`, bypassing the Spring proxy. saveOrder runs WITHOUT
     *   a transaction. No rollback, no flush on exception.
     *
     * WHY:
     *   Spring implements @Transactional via an AOP proxy. When another bean
     *   calls orderService.saveOrder(), it goes through the proxy, which
     *   starts a transaction before delegating. But `this.saveOrder()` inside
     *   the same object skips the proxy — it's just a Java method call.
     *
     * THE SAME BUG APPLIES TO:
     *   - @Async
     *   - @Cacheable / @CacheEvict
     *   - Any @Aspect advice on a method
     *   - Method-level Spring Security (@PreAuthorize)
     *
     * FIXES:
     *
     *   1. MOVE the @Transactional method to ANOTHER bean (best design).
     *      class OrderService { orderPersister.saveOrder(); }
     *      class OrderPersister { @Transactional saveOrder() { ... } }
     *
     *   2. SELF-INJECT the bean (works but weird):
     *      @Autowired private OrderService self;
     *      ...
     *      self.saveOrder();   // goes through the proxy
     *
     *   3. ApplicationContext.getBean(OrderService.class).saveOrder() — works
     *      but violates DI principles.
     *
     *   4. AspectJ weaving (load-time or compile-time) — proxies disappear,
     *      advice applies to direct calls too. Complex setup, rarely worth it.
     *
     * HOW TO SPOT IT:
     *   - "My exception isn't rolling back."
     *   - "@Cacheable isn't caching on the second call."
     *   - "@Async is running synchronously."
     *   - All three point at "am I calling this method through the proxy?".
     *
     * COMMON PITFALLS:
     *   - private/final @Transactional methods ALSO don't work — CGLIB can't
     *     override them.
     *   - @Transactional on a method implementing an interface works fine
     *     even with JDK proxies.
     *
     * ONE-LINER TAKEAWAY:
     *   @Transactional (and @Async, @Cacheable, @PreAuthorize) only works
     *   when the call goes through Spring's proxy — which means NOT from the
     *   same class. Move the method to another bean.
     */

    /* ============================================================
     * Q4: The N+1 problem — detection and fixes
     * ============================================================
     *
     * THE PROBLEM:
     *   @Entity
     *   class Author {
     *       @OneToMany(mappedBy = "author")
     *       List<Book> books;             // LAZY by default for @OneToMany
     *   }
     *
     *   authors = authorRepo.findAll();                   // SELECT 1
     *   for (Author a : authors) {
     *       log.info(a.getBooks().size());                // SELECT per author
     *   }
     *   // Total: 1 query to fetch authors + N queries to fetch books = N+1.
     *
     *   For 1000 authors you fire 1001 SQL queries instead of 2.
     *
     * DETECTION:
     *   - Enable SQL logging:
     *       spring.jpa.show-sql=true
     *       spring.jpa.properties.hibernate.format_sql=true
     *       logging.level.org.hibernate.SQL=DEBUG
     *   - Better: Hibernate statistics + a test that asserts query count
     *     (datasource-proxy, p6spy, or Hibernate's SessionFactory stats).
     *   - In prod: APM tools (New Relic, Datadog) show the fan-out.
     *
     * THE FIXES (pick one per query site):
     *
     *   1. FETCH JOIN in JPQL (eager, ad-hoc):
     *      @Query("SELECT a FROM Author a JOIN FETCH a.books")
     *      List<Author> findAllWithBooks();
     *      // ONE query with LEFT JOIN. Caveat: can't use pagination easily.
     *
     *   2. @EntityGraph (declarative fetch plan):
     *      @EntityGraph(attributePaths = "books")
     *      List<Author> findAll();
     *      // Hibernate builds the join for you.
     *
     *   3. DTO PROJECTION (often the best choice):
     *      @Query("SELECT new com.ex.AuthorWithCount(a.name, size(a.books)) FROM Author a")
     *      List<AuthorWithCount> findAllSummaries();
     *      // Don't even hydrate Book entities.
     *
     *   4. BATCH FETCH SIZE:
     *      spring.jpa.properties.hibernate.default_batch_fetch_size=50
     *      // Turns N+1 into 1 + ceil(N/50) queries. Cheap global fix.
     *
     *   5. @Fetch(FetchMode.SUBSELECT):
     *      On the collection — Hibernate fires ONE IN-query for all parents.
     *      Good when most parents access their collection.
     *
     * WHY NOT JUST MAKE IT EAGER?
     *   FetchType.EAGER hides the problem — you always pay the join cost,
     *   even when you don't need the children. And eager has its own issues
     *   (Cartesian products with multiple collections). See Q5.
     *
     * COMMON PITFALLS:
     *   - JOIN FETCH + pagination → Hibernate warns "firstResult/maxResults
     *     specified with collection fetch; applying in memory". Usually means
     *     you're loading ALL rows and paginating in-JVM. Use a DTO query instead.
     *   - Multiple JOIN FETCH on different collections → Cartesian explosion.
     *     Fetch one collection per query.
     *
     * ONE-LINER TAKEAWAY:
     *   N+1 is the #1 JPA performance bug. Detect with SQL logging, fix with
     *   JOIN FETCH / @EntityGraph / DTO projection — not by making relations EAGER.
     */

    /* ============================================================
     * Q5: FetchType.LAZY vs EAGER — why EAGER is almost always wrong
     * ============================================================
     *
     * DEFAULTS:
     *   @OneToOne   — EAGER
     *   @ManyToOne  — EAGER
     *   @OneToMany  — LAZY
     *   @ManyToMany — LAZY
     *
     * WHY EAGER FEELS SAFE:
     *   "I don't want LazyInitializationException, so I'll make everything
     *    EAGER." Now every entity fetch pulls its whole object graph.
     *
     * WHY EAGER IS USUALLY WRONG:
     *   1. You fetch data you don't need → wasted I/O.
     *   2. Cartesian products: if A has EAGER b and EAGER c (both collections),
     *      a single JOIN returns |B| × |C| rows per A.
     *   3. You can't turn it OFF for one query — EAGER is per annotation.
     *   4. "findById(1)" becomes a 5-table join without you knowing.
     *
     * WHY LAZY + PROXY CAN BITE:
     *   - LazyInitializationException if you access a lazy relation AFTER
     *     the session/tx closed (classic: serializing an entity from a
     *     controller method after the @Transactional service returned).
     *   - Open-Session-In-View (OSIV) is Spring Boot's default: it keeps
     *     the session open for the whole request. Convenient, but hides N+1
     *     bugs and should be disabled:
     *       spring.jpa.open-in-view=false
     *
     * THE PROPER WORKFLOW:
     *   1. Keep all relations LAZY.
     *   2. Return DTOs from controllers, not entities.
     *   3. Fetch exactly the data you need with JOIN FETCH / @EntityGraph.
     *   4. Turn OSIV off so bugs surface in dev, not prod.
     *
     * EXAMPLE — the DTO approach:
     *   @Transactional(readOnly = true)
     *   public List<OrderSummary> listOrders() {
     *       return orderRepo.findOrderSummaries();   // JPQL SELECT new DTO(...)
     *   }
     *
     *   @RestController returns List<OrderSummary>. No lazy proxies in
     *   sight, no serialization surprises, minimal columns fetched.
     *
     * COMMON PITFALLS:
     *   - toString() that prints lazy collections → triggers the load → N+1 in logs.
     *   - Jackson serializing an entity triggers lazy loads (controlled by
     *     @JsonIgnore or Hibernate5Module).
     *   - MultipleBagFetchException when JOIN FETCH-ing two collections —
     *     split into two queries.
     *
     * ONE-LINER TAKEAWAY:
     *   Keep everything LAZY, return DTOs from the web layer, and fetch
     *   exactly what you need with explicit JOIN FETCH or @EntityGraph.
     */

    /* ============================================================
     * Q6: CrudRepository vs JpaRepository vs PagingAndSortingRepository
     * ============================================================
     *
     * THE HIERARCHY (Spring Data Commons + JPA):
     *
     *   Repository<T, ID>                   (empty marker)
     *       │
     *       ▼
     *   CrudRepository<T, ID>               save, findById, findAll, delete …
     *       │
     *       ▼
     *   PagingAndSortingRepository<T, ID>   + findAll(Pageable), findAll(Sort)
     *       │
     *       ▼
     *   JpaRepository<T, ID>                + flush(), saveAndFlush(),
     *                                         findAll() returns List (not Iterable),
     *                                         getReferenceById() for proxies
     *
     * WHEN TO USE WHICH:
     *   - CrudRepository — minimal. Good for a purist "I only use standard API".
     *   - PagingAndSortingRepository — when you need pagination/sorting but
     *     no JPA-specific methods.
     *   - JpaRepository — default for JPA-backed repos. Gives you the full
     *     toolkit including flush control.
     *
     * CUSTOM QUERIES — three ways:
     *   1. DERIVED query methods (parsed from the method name):
     *      List<User> findByLastNameAndAgeGreaterThan(String name, int age);
     *
     *   2. @Query with JPQL or native SQL:
     *      @Query("SELECT u FROM User u WHERE u.email LIKE %:d")
     *      List<User> findByEmailDomain(@Param("d") String domain);
     *
     *      @Query(value = "SELECT * FROM users WHERE ...", nativeQuery = true)
     *      List<User> nativeSearch(...);
     *
     *   3. SPECIFICATION / CRITERIA API — dynamic, composable predicates.
     *      Extend JpaSpecificationExecutor<T>.
     *
     * @Modifying for updates/deletes:
     *   @Modifying
     *   @Query("UPDATE User u SET u.active = false WHERE u.lastLogin < :cutoff")
     *   int deactivate(@Param("cutoff") LocalDate cutoff);
     *   // Without @Modifying, Spring Data tries to interpret it as a SELECT.
     *
     * REACTIVE / KOTLIN-COROUTINES VARIANTS:
     *   ReactiveCrudRepository, CoroutineCrudRepository — same hierarchy,
     *   returns Mono/Flux or suspend functions.
     *
     * COMMON PITFALLS:
     *   - Derived method names get out of hand for > 3 conditions — use
     *     @Query or Specifications instead.
     *   - @Modifying without clearAutomatically=true leaves the EntityManager
     *     with stale cached entities.
     *   - findAll() on a huge table with a JpaRepository — always paginate.
     *
     * ONE-LINER TAKEAWAY:
     *   JpaRepository is the default choice — you get CRUD, paging, sorting,
     *   and JPA-specific extras. Start with derived method names, graduate
     *   to @Query or Specifications as complexity grows.
     */

    /* ============================================================
     * Q7: JPQL vs Native SQL vs Criteria API
     * ============================================================
     *
     * JPQL (Java Persistence Query Language):
     *   - Object-oriented query language. Queries against ENTITIES, not tables.
     *   - "SELECT u FROM User u WHERE u.email = ?1"
     *   - Portable across JPA providers (Hibernate, EclipseLink).
     *   - Compile-time-ish validation via @Query + entity metamodel.
     *
     * Native SQL:
     *   - Real SQL against real tables.
     *   - "SELECT * FROM users u WHERE u.email = ?"
     *   - Use when: DB-specific features (window functions, CTEs, hints),
     *     multi-table reports, mass updates, things JPQL can't express.
     *   - Non-portable; you lose vendor independence.
     *
     * Criteria API:
     *   - Type-safe, programmatic query building via a builder.
     *   - Use when: the query shape is DYNAMIC (optional filters, varying joins).
     *   - Verbose. Often wrapped by Spring Data Specifications or QueryDSL.
     *
     * EXAMPLE OF EACH:
     *   // JPQL
     *   @Query("SELECT u FROM User u WHERE u.active = true")
     *   List<User> findActive();
     *
     *   // Native
     *   @Query(value = "SELECT * FROM users WHERE to_tsvector('english', bio) @@ to_tsquery(?1)",
     *          nativeQuery = true)
     *   List<User> fullTextSearch(String q);
     *
     *   // Criteria via Specification
     *   public static Specification<User> isActive() {
     *       return (root, q, cb) -> cb.equal(root.get("active"), true);
     *   }
     *   userRepo.findAll(isActive().and(byLastName("Smith")));
     *
     * DECISION RULES:
     *   - Static query, works within JPA semantics → JPQL.
     *   - Need DB features JPQL can't express → native.
     *   - Query shape varies at runtime (dynamic search forms) → Criteria
     *     / Specifications / QueryDSL.
     *
     * COMMON PITFALLS:
     *   - Native queries returning entities: you must add `@SqlResultSetMapping`
     *     or use Object[] / DTO projection with constructor.
     *   - JPQL doesn't support UNION in older JPA versions.
     *   - Criteria API verbosity is real — consider QueryDSL for dynamic queries.
     *
     * ONE-LINER TAKEAWAY:
     *   JPQL for most queries, native SQL when the DB gives you a feature
     *   JPQL can't, and Criteria/Specifications for dynamic filter logic.
     */

    /* ============================================================
     * Q8: Detached vs managed entities; merge() vs persist(); dirty checking
     * ============================================================
     *
     * ENTITY LIFECYCLE STATES:
     *
     *   NEW / TRANSIENT:
     *     Just created with `new User(...)`. No ID, not in persistence context.
     *     GC-eligible like any plain object.
     *
     *   MANAGED / PERSISTENT:
     *     Attached to a persistence context (EntityManager). Hibernate tracks
     *     changes (DIRTY CHECKING): at commit/flush time, any modified fields
     *     are auto-translated to UPDATE SQL.
     *
     *   DETACHED:
     *     Was managed; session closed or evict() called. Hibernate no longer
     *     tracks it. Changes are NOT auto-persisted. Re-attach with merge().
     *
     *   REMOVED:
     *     entityManager.remove() called. Will be deleted on flush.
     *
     * persist() vs merge():
     *   persist(entity):
     *     - Transitions NEW → MANAGED. Assigns generated ID.
     *     - Fails if entity already has an ID (detached).
     *     - After the call, the SAME object becomes managed.
     *
     *   merge(entity):
     *     - Copies state of the passed entity into a managed instance. Returns
     *       the MANAGED copy. The passed object remains DETACHED.
     *     - Use this for "update an object we received from an HTTP request".
     *     - Gotcha: `entity.setFoo(x); em.merge(entity);` — if you keep using
     *       `entity`, you're still touching the detached one. Use the return value.
     *
     * DIRTY CHECKING:
     *   Inside a transaction:
     *     User u = userRepo.findById(1L).orElseThrow();
     *     u.setName("Alice");
     *     // NO explicit save() needed. On commit, Hibernate issues UPDATE.
     *
     *   This is both convenient and a foot-gun — accidental mutations commit.
     *   Defensive: mark read-only transactions @Transactional(readOnly = true).
     *
     * save() IN SPRING DATA:
     *   Repository.save() calls persist() or merge() depending on whether
     *   the entity has an ID (null → persist, non-null → merge). It's
     *   convenient but hides the distinction.
     *
     * COMMON PITFALLS:
     *   - Using the passed-in detached entity after merge() instead of the
     *     return value → changes go to the detached copy, not the managed one.
     *   - Modifying a managed entity and calling save() — redundant (dirty
     *     checking already handles it), but harmless.
     *   - Loading an entity, not modifying it, but seeing an UPDATE in logs —
     *     likely a spurious setter (e.g., JPA-converter round-trip).
     *
     * PERFORMANCE TIP:
     *   @Transactional(readOnly = true) for queries — Hibernate skips
     *   dirty checking and flush, saving CPU.
     *
     * ONE-LINER TAKEAWAY:
     *   Managed entities auto-update on commit via dirty checking; detached
     *   entities don't. Use persist() for new entities, merge() for detached ones,
     *   and always use merge()'s return value.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: Spring Data & Transactions");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1. @Transactional propagation (REQUIRED, REQUIRES_NEW, NESTED, ...)
            Q2. Isolation levels and the anomalies they prevent
            Q3. The @Transactional self-invocation trap (proxy bypass)
            Q4. The N+1 problem — detection and fixes
            Q5. FetchType.LAZY vs EAGER — why EAGER is almost always wrong
            Q6. CrudRepository vs JpaRepository vs PagingAndSortingRepository
            Q7. JPQL vs native SQL vs Criteria API
            Q8. Detached vs managed entities; merge() vs persist(); dirty checking
        """);
    }
}
