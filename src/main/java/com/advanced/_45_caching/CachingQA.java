package com.advanced._45_caching;

/**
 * ============================================================
 * INTERVIEW Q&A: Caching
 * ============================================================
 */
public class CachingQA {

    /* ============================================================
     * Q1: Cache-aside vs Read-through vs Write-through vs Write-behind
     * ============================================================
     *
     * THE FOUR PATTERNS:
     *
     *   CACHE-ASIDE (a.k.a. lazy-loading) — most common
     *     Read:  app asks cache; on miss, app loads from DB and populates cache.
     *     Write: app writes to DB, then invalidates/updates cache.
     *     + Cache failure doesn't stop reads (app still hits DB).
     *     − Stale reads possible between DB write and cache invalidation.
     *
     *   READ-THROUGH
     *     Read:  app asks cache; on miss, the CACHE loads from DB itself.
     *     Write: same as cache-aside (or paired with write-through).
     *     + Simpler app code. Cache layer hides DB.
     *     − Tight coupling — cache layer must know how to load.
     *
     *   WRITE-THROUGH
     *     Write: app writes to cache; cache writes to DB synchronously;
     *            only then returns.
     *     + Cache is always consistent with DB.
     *     − Slower writes (two hops). Cache write-amplification.
     *
     *   WRITE-BEHIND (a.k.a. write-back)
     *     Write: app writes to cache; cache ASYNCHRONOUSLY flushes to DB.
     *     + Fast writes, batching reduces DB load.
     *     − Data loss window on cache crash. Complex ordering guarantees.
     *
     * DECISION RULES:
     *   - Read-heavy, stale-is-OK (minutes)          → cache-aside + TTL
     *   - Read-heavy, MUST be consistent               → write-through
     *   - Write-heavy, absorbing burst                 → write-behind
     *   - Complex loading logic you want in app        → cache-aside
     *   - Simpler apps, single-source-of-truth cache   → read-through
     *
     * ONE-LINER TAKEAWAY:
     *   Cache-aside is the 80% answer. Reach for write-through when consistency
     *   matters more than latency, write-behind when latency matters more than
     *   durability.
     */

    /* ============================================================
     * Q2: Eviction policies — LRU, LFU, ARC, FIFO, TinyLFU
     * ============================================================
     *
     *   LRU (Least Recently Used)
     *     Evict the item untouched longest. Simple, O(1) with HashMap + DLL.
     *     + Matches temporal locality ("recent stuff is reused soon").
     *     − Scan-resistant? No — one big sequential read thrashes the cache.
     *
     *   LFU (Least Frequently Used)
     *     Evict the item with lowest access count.
     *     + Great for stable frequency skew.
     *     − Old frequent items never die ("cache pollution").
     *     Fix: AGING (decay counters over time).
     *
     *   ARC (Adaptive Replacement Cache)
     *     Tracks recent AND frequent lists. Dynamically balances between LRU
     *     and LFU based on hit patterns.
     *     + Self-tuning, scan-resistant.
     *     − Patented (IBM) — Postgres uses a clock-based workaround.
     *
     *   FIFO
     *     Evict in insertion order. Rarely optimal but simple.
     *
     *   TinyLFU / W-TinyLFU
     *     Uses a count-min sketch to track frequency cheaply. Admission policy:
     *     only admit to main cache if new item beats LRU victim's frequency.
     *     + Near-optimal hit rate, low memory.
     *     Example: Caffeine (Java), Go's otter.
     *
     * WHEN TO PICK WHAT:
     *   Default general-purpose        → LRU
     *   Skewed workload (zipfian)      → LFU (with aging) or W-TinyLFU
     *   Pages/files with scans         → ARC or W-TinyLFU
     *   Session cache                  → LRU with time-based eviction
     *
     * ONE-LINER TAKEAWAY:
     *   LRU for most things. W-TinyLFU (via Caffeine) for best hit-rate in Java.
     */

    /* ============================================================
     * Q3: Cache stampede — thundering herd
     * ============================================================
     *
     * THE PROBLEM:
     *   A hot key expires. 1000 concurrent requests miss simultaneously.
     *   All 1000 hit the DB at once → the DB buckles.
     *
     * MITIGATION STRATEGIES:
     *
     *   1. LOCKING / SINGLE-FLIGHT
     *      On miss, the FIRST thread loads from DB; others wait on a lock,
     *      then read the populated cache. "Don't pile on."
     *      Java: ConcurrentHashMap.computeIfAbsent does this per-key in-process.
     *      Distributed: Redis SETNX lock with a short TTL; if you can't grab
     *                   the lock, spin-read the cache with a timeout.
     *
     *   2. PROBABILISTIC EARLY EXPIRATION (XFetch)
     *      Cache stores (value, expiresAt). On each read, refresh the entry
     *      with probability increasing as expiry nears:
     *          if random() < e^(-beta * (expiresAt - now)) then refresh
     *      Result: only ONE caller usually refreshes, well before expiry.
     *
     *   3. STALE-WHILE-REVALIDATE
     *      Return the expired value to clients while a background task
     *      refreshes the cache. Users never see a miss latency.
     *      HTTP has this as a Cache-Control directive; Caffeine has
     *      refreshAfterWrite for the same effect.
     *
     *   4. JITTER ON TTL
     *      TTL = base + random(0, base * 0.2). Prevents SYNCHRONIZED expiry
     *      across many keys that were populated together.
     *
     *   5. MULTI-LAYER CACHE
     *      L1 (app, seconds TTL) in front of L2 (Redis, minutes TTL) in front
     *      of DB. Even on L2 expiry, most traffic stays in L1.
     *
     * REAL-WORLD ANCHOR:
     *   Reddit's 2013 outage is the canonical thundering-herd story. Facebook's
     *   "lease" token mechanism is a sophisticated single-flight approach.
     *
     * ONE-LINER TAKEAWAY:
     *   Combine jittered TTL + single-flight lock + stale-while-revalidate.
     *   Each defense tackles a different failure mode.
     */

    /* ============================================================
     * Q4: Cache invalidation strategies
     * ============================================================
     *
     * "There are only two hard things in Computer Science: cache invalidation
     *  and naming things." — Phil Karlton
     *
     * STRATEGIES:
     *
     *   TTL-BASED  (passive)
     *     Cache entry expires after N seconds. Eventually consistent.
     *     + Simple, no cross-service wiring.
     *     − Window of staleness.
     *
     *   EXPLICIT INVALIDATION  (active)
     *     On DB write, app also deletes cache key. Good: (write-through +
     *     delete-on-update). Watch for "invalidate before commit" race
     *     (reader can repopulate the cache with stale data between).
     *     Fix: delete AFTER commit. Or use the "delete twice" trick
     *     (delete, wait 50ms, delete again).
     *
     *   EVENT-DRIVEN (CDC)
     *     Database emits change events (Debezium → Kafka). Cache updaters
     *     consume and invalidate. Good for multi-service caches.
     *
     *   VERSIONED KEYS
     *     Cache key = "user:123:v4". When user updates, bump version globally.
     *     No invalidation; just stop asking for v3.
     *
     * RACE CONDITION  (write-through):
     *     T1 updates DB record X.     // old cache still there
     *     T1 deletes cache key X.
     *     T2 reads cache X → miss → loads DB → gets NEW X → populates cache. OK.
     *
     *     BAD ORDER:
     *     T2 reads cache X → miss → starts load of OLD X.
     *     T1 updates DB X. Deletes cache.
     *     T2 finishes loading → populates cache with STALE X.
     *     Fix: write-lock around "load + populate" using a single-flight key.
     *
     * ONE-LINER TAKEAWAY:
     *   TTL for bounded staleness, explicit invalidation for tight consistency,
     *   CDC for multi-service correctness. Never invalidate before commit.
     */

    /* ============================================================
     * Q5: Redis — data types and when to use each
     * ============================================================
     *
     *   STRING
     *     Simple key-value. Supports INCR (atomic counter), SETEX (with TTL).
     *     Use for: counters, session tokens, feature flags, simple caches.
     *
     *   HASH
     *     Map of fields within one key. HGET/HSET/HINCRBY.
     *     Use for: user profile (one key per user, fields for columns) — saves
     *     memory vs many STRING keys.
     *
     *   LIST
     *     Doubly-linked list. LPUSH/RPUSH, LPOP/RPOP, BLPOP (blocking pop).
     *     Use for: job queue (LPUSH producer, BRPOP consumer), recent activity.
     *
     *   SET
     *     Unordered unique members. SADD, SMEMBERS, SUNION, SINTER.
     *     Use for: tags, unique-visitors today (one SET per day).
     *
     *   SORTED SET (ZSET)
     *     Members with a score; ordered by score. ZADD, ZRANGEBYSCORE.
     *     Use for: leaderboards, rate-limit sliding window, scheduled queue
     *     (score = deadline timestamp).
     *
     *   STREAM (5.0+)
     *     Append-only log with consumer groups. Like Kafka-lite.
     *     Use for: message passing between services when Kafka is overkill.
     *
     *   HYPERLOGLOG
     *     Probabilistic counter of unique elements. ~12 KB for billions of
     *     distinct values with 0.81% error.
     *     Use for: "how many unique users today" at massive scale.
     *
     *   BITMAP / BITFIELD
     *     Bit-level operations on strings.
     *     Use for: daily active users (one bit per user-id per day).
     *
     *   GEO
     *     Geospatial index on a ZSET. GEOADD, GEORADIUS.
     *     Use for: "find restaurants within 1km".
     *
     * ONE-LINER TAKEAWAY:
     *   Match the data type to the ACCESS PATTERN. Redis is not just KV —
     *   using the right type often converts an O(n) app-side loop into one
     *   O(log n) server-side command.
     */

    /* ============================================================
     * Q6: When NOT to cache
     * ============================================================
     *
     * Caching adds complexity. Skip it when:
     *
     *   - Data changes as often as it's read (cache hit rate near 0%).
     *   - Correctness requires the freshest value (auth tokens, balances).
     *     Unless you're OK with cache-aside + TTL ≤ tolerated staleness.
     *   - The backing store is already fast enough (P99 < 5ms, low QPS).
     *   - The cached payload is large and rarely reused — memory wasted.
     *   - Cardinality explosion: caching "search results" per unique query
     *     with no repetition fills the cache with one-hit wonders.
     *
     * SIGNS YOU NEED A CACHE:
     *   - DB CPU high, most queries are reads of the same rows.
     *   - Response latency dominated by a lookup that rarely changes.
     *   - Hot key pattern (Zipfian): top 1% of keys serve 80% of requests.
     *
     * MEASUREMENT:
     *   Before caching, measure. After caching, measure hit rate. If
     *   hit rate < 50%, you probably have the wrong key / TTL / granularity.
     *
     * ONE-LINER TAKEAWAY:
     *   Cache to trade memory for latency — only when reads >> writes AND
     *   you can tolerate some staleness.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  CACHING — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. Cache-aside / Read-through / Write-through / Write-behind
          Q2. Eviction policies — LRU, LFU, ARC, TinyLFU
          Q3. Cache stampede (thundering herd) mitigations
          Q4. Cache invalidation strategies + race conditions
          Q5. Redis data types by access pattern
          Q6. When NOT to cache
          """);
    }
}
