package com.advanced._44_system_design_hld;

/**
 * ============================================================
 * INTERVIEW Q&A: High-Level System Design
 * ============================================================
 *
 * Format: each question is a self-contained block comment. Read the comments;
 * main() just prints the index. Focus is on TRADE-OFFS, not code.
 * ============================================================
 */
public class SystemDesignQA {

    /* ============================================================
     * Q1: CAP theorem — what it actually says (and doesn't)
     * ============================================================
     *
     * CLAIM:
     *   In the presence of a NETWORK PARTITION (P), a distributed system can
     *   provide AT MOST ONE of Consistency (C) or Availability (A).
     *
     * COMMON MISREADINGS:
     *   - "You can only pick 2 of 3 always" — WRONG. Partitions are rare events.
     *     When there's no partition, you get C and A both. CAP describes the
     *     FAILURE MODE choice.
     *   - "Consistency = ACID" — WRONG. CAP's C is LINEARIZABILITY (every read
     *     sees the most recent write). Weaker than ACID (no isolation guarantees).
     *
     * THE REAL CHOICE DURING A PARTITION:
     *   CP  (reject reads/writes on the minority side to stay consistent)
     *        → ZooKeeper, etcd, Consul, HBase, traditional RDBMS replicas
     *   AP  (accept writes on both sides, reconcile later)
     *        → Cassandra, DynamoDB (tunable), Riak, CouchDB
     *
     * PACELC (the upgrade to CAP, Daniel Abadi):
     *   If partition (P), choose A or C. ELSE (no partition), choose latency (L)
     *   or consistency (C). Real systems are PA/EL, PC/EC, PA/EC, PC/EL.
     *
     * ONE-LINER TAKEAWAY:
     *   CAP is about what happens during a partition. The interesting question
     *   is the NON-partition tradeoff: latency vs strong consistency (PACELC).
     */

    /* ============================================================
     * Q2: Consistency models (strong → eventual)
     * ============================================================
     *
     * SPECTRUM (strongest to weakest):
     *
     *   LINEARIZABLE (strong / external)
     *     All operations appear to happen atomically at some point between
     *     invocation and response, in real-time order. Single-register ideal.
     *     Cost: coordination on every write (Raft/Paxos round trip).
     *
     *   SEQUENTIAL
     *     Same order seen by all clients, but not necessarily real-time.
     *
     *   CAUSAL
     *     Writes that are causally related are seen in order; concurrent writes
     *     can be seen in any order. Cheap, user-noticed preserved ordering.
     *     Example: you reply to a comment you can see — anyone who sees your
     *     reply must see the original comment.
     *
     *   READ-YOUR-WRITES
     *     A client never reads an older version after writing. Often implemented
     *     with session stickiness or by tagging requests with last-seen-version.
     *
     *   MONOTONIC READS
     *     A client never sees the clock go backwards. Once you've seen v3,
     *     every future read is ≥ v3.
     *
     *   EVENTUAL
     *     In the absence of new writes, all replicas converge. No time bound.
     *     Conflict resolution needed (LWW, vector clocks, CRDTs).
     *
     * WHICH ONE TO PICK IN AN INTERVIEW:
     *   "Banking / inventory / bookings" → linearizable
     *   "Social feed"                    → causal (or eventual)
     *   "Click counter / like count"     → eventual + CRDT (counter CRDT)
     *   "Shopping cart"                  → eventual + OR-Set CRDT or LWW
     *
     * ONE-LINER TAKEAWAY:
     *   Match the consistency model to the USER-VISIBLE expectation. Strong
     *   consistency costs latency; eventual costs conflict-resolution logic.
     */

    /* ============================================================
     * Q3: Sharding strategies
     * ============================================================
     *
     * WHY SHARD:
     *   Single node can't hold the dataset or handle the throughput. Split
     *   data across nodes by a SHARD KEY and route queries appropriately.
     *
     * STRATEGIES:
     *
     *   RANGE-BASED  (customer_id 0-1M on shard A, 1M-2M on shard B)
     *     + Simple, supports range queries natively.
     *     − HOT SPOTS: if users 0-10k are 80% of traffic, shard A burns.
     *     Example: HBase, Bigtable.
     *
     *   HASH-BASED  (hash(key) % N)
     *     + Even distribution.
     *     − Adding/removing a shard reshuffles EVERYTHING (resharding pain).
     *     − Range queries require scatter-gather.
     *
     *   CONSISTENT HASHING  (hash onto a ring; node owns the arc to its CCW neighbor)
     *     + Add/remove a node moves only ~1/N keys.
     *     + Virtual nodes (v-nodes) smooth imbalance.
     *     Example: DynamoDB, Cassandra, Memcached clients.
     *
     *   DIRECTORY-BASED  (lookup table: key → shard)
     *     + Most flexible (custom rules per key).
     *     − The directory itself is a bottleneck / SPOF.
     *
     * CHOOSING A SHARD KEY:
     *   - High cardinality (many distinct values).
     *   - Even distribution of traffic.
     *   - Matches most queries (avoid cross-shard joins).
     *   - Avoid monotonically increasing keys (last shard gets all writes).
     *
     * COMMON PITFALLS:
     *   - "user_id" looks fine until 1 mega-user = 50% of tenant's data.
     *   - Picking timestamp as shard key → every write goes to one shard.
     *   - Ignoring rebalancing: the day you add a shard matters. Design for it.
     *
     * ONE-LINER TAKEAWAY:
     *   Consistent hashing with virtual nodes is the default answer for most
     *   "how do you shard this?" questions — low rebalance cost, even distribution.
     */

    /* ============================================================
     * Q4: Replication — leader/follower, multi-leader, leaderless
     * ============================================================
     *
     * LEADER/FOLLOWER (a.k.a. primary-replica):
     *   Writes → leader. Leader streams a log to followers (sync or async).
     *   + Simple to reason about. Strong consistency possible (sync replication).
     *   − Leader is SPOF for writes; failover needed.
     *   Example: PostgreSQL streaming replication, MySQL, MongoDB, Redis.
     *
     *   Modes:
     *     Synchronous  — leader waits for at least one follower ACK. Safer,
     *                    higher write latency.
     *     Asynchronous — leader replies before followers ACK. Fast, can lose
     *                    recent writes on leader crash.
     *     Semi-sync    — leader waits for ONE follower ACK (best of both).
     *
     * MULTI-LEADER:
     *   Writes accepted by multiple leaders; they replicate to each other.
     *   + Supports geo-distributed writes (one leader per region).
     *   − Conflict resolution required on concurrent conflicting writes.
     *   Example: Cassandra (tunable), CouchDB, active-active RDBMS.
     *
     * LEADERLESS (Dynamo-style):
     *   Client writes to N replicas, waits for W acks. Reads from R replicas,
     *   takes the newest version. Strong consistency when R + W > N.
     *   + No leader → no failover. Tunable per operation.
     *   − Repair mechanisms (read repair, anti-entropy) must run.
     *   Example: DynamoDB, Cassandra, Riak.
     *
     * SPLIT-BRAIN:
     *   Two nodes think they're leader (network partition during failover).
     *   Prevention: quorum-based leader election (Raft/Paxos), fencing tokens.
     *
     * ONE-LINER TAKEAWAY:
     *   Leader/follower for simplicity + strong consistency. Leaderless for
     *   high availability + geo-distribution. Multi-leader only when you
     *   truly need local writes in multiple regions.
     */

    /* ============================================================
     * Q5: Consensus — Raft in 60 seconds
     * ============================================================
     *
     * WHY:
     *   Replicated state machines need every node to agree on the order of
     *   operations, even with network failures. That's consensus.
     *
     * RAFT CORE:
     *   1. LEADER ELECTION
     *      - All nodes start as followers. They have a randomized election
     *        timeout (150-300ms typical).
     *      - If a follower doesn't hear from a leader in that window, it
     *        becomes a CANDIDATE, increments term, votes for itself,
     *        sends RequestVote to others.
     *      - Node grants vote if candidate's log is at least as up-to-date.
     *      - Winner (majority of votes) → LEADER for this term.
     *
     *   2. LOG REPLICATION
     *      - Client sends command to leader. Leader appends to local log, then
     *        sends AppendEntries to followers. After majority ACK, COMMITS
     *        and applies to state machine.
     *
     *   3. SAFETY
     *      - A committed entry is never lost (majority persisted it).
     *      - Only the latest-log candidate can be elected (prevents losing data).
     *
     * FAILURE MODES IT SURVIVES:
     *   - Any minority of nodes crash/disconnect.
     *   - Leader crash (followers time out, elect new leader).
     *   - Partition where majority is on one side (minority can't commit).
     *
     * WHAT IT DOES NOT SURVIVE:
     *   - Majority partition: cluster unavailable (CP choice).
     *   - Byzantine faults (malicious nodes): need BFT (PBFT, Tendermint).
     *
     * WHERE IT SHOWS UP:
     *   etcd, Consul, CockroachDB, TiDB, YugabyteDB. ZooKeeper uses ZAB (similar).
     *
     * ONE-LINER TAKEAWAY:
     *   Raft = leader election + log replication + quorum commit, tolerates
     *   any minority failure. Majority partition = unavailable (CP).
     */

    /* ============================================================
     * Q6: Idempotency — why every senior interview asks
     * ============================================================
     *
     * THE PROBLEM:
     *   Networks retry. Clients retry. Message queues redeliver.
     *   "Exactly once" over the network is impossible. So you need:
     *     at-least-once delivery + idempotent handler = effectively exactly-once.
     *
     * MAKE AN OPERATION IDEMPOTENT:
     *
     *   1. IDEMPOTENCY KEY (the client sends a UUID per logical request)
     *      Server stores seen keys with their response. Replay returns the
     *      cached response; no work is re-done.
     *      Example: Stripe's Idempotency-Key header. TTL: 24 hours typical.
     *
     *   2. NATURAL IDEMPOTENCY
     *      PUT /user/{id} with a full body is idempotent by definition.
     *      POST /orders is NOT unless you add an idempotency key.
     *
     *   3. DB CONSTRAINTS
     *      Unique index on (user_id, order_id) catches duplicate inserts.
     *      Requires catching "duplicate key" exception and treating as success.
     *
     *   4. UPSERT ON STATE TRANSITIONS
     *      "Mark order as paid" updates state only if current state is "unpaid".
     *      Second call is a no-op.
     *
     * PITFALLS:
     *   - Treating "log the request" as idempotent. It's not; logging twice
     *     doubles the log.
     *   - Only dedup'ing on HTTP method but forgetting message queue redelivery.
     *   - Idempotency store size — TTL or evict, else it grows unbounded.
     *
     * IN DISTRIBUTED PIPELINES:
     *   Kafka's transactional producer + exactly-once processing still relies
     *   on your consumer being idempotent for the final effect (DB write, API call).
     *
     * ONE-LINER TAKEAWAY:
     *   "Exactly once" is a lie. Achieve it as "at-least-once + idempotent handler".
     *   Design every mutating endpoint to accept an Idempotency-Key.
     */

    /* ============================================================
     * Q7: Estimation (back-of-envelope) toolkit
     * ============================================================
     *
     * CHEAT-SHEET NUMBERS (memorize):
     *   - 1 KB / key in Redis           → 10M keys ≈ 10 GB memory
     *   - 1 TCP round trip same AZ      → ~1 ms
     *   - 1 TCP round trip cross-region → ~50-150 ms
     *   - 1 SSD random read              → ~100 μs
     *   - 1 rotational disk seek         → ~10 ms (mostly legacy now)
     *   - 1 L1 cache ref                 → ~0.5 ns
     *   - 1 memory ref                   → ~100 ns
     *   - 1 datacenter RPC               → ~0.5 ms
     *   - Kafka throughput (single broker) → ~100 MB/s
     *   - Postgres single node          → ~10-30k tps (simple writes)
     *   - Cassandra single node         → ~10k writes/s
     *
     * CHEAT-SHEET DATA SIZES:
     *   - ASCII char       1 byte
     *   - short JSON obj   ~200-500 bytes
     *   - UUID v4          16 bytes binary, 36 bytes as string
     *   - Timestamp        8 bytes (long epoch ms)
     *   - Image thumbnail  ~20-50 KB
     *   - Full HD video/min ~30 MB
     *
     * DAILY TIME MATH:
     *   86,400 seconds/day ≈ 10^5.
     *   1M DAU × 10 requests/day = 10M req/day = ~115 req/s avg, peak ~500-1000.
     *
     * THE METHOD:
     *   1. Users × actions/user/day = daily QPS.
     *   2. Daily ÷ 86,400 = avg QPS. Multiply by 3-10× for peak.
     *   3. Read:write ratio (typical 100:1 for social, 10:1 for e-commerce).
     *   4. Storage = rows × size × retention + replication factor (3x for SSD).
     *
     * ONE-LINER TAKEAWAY:
     *   Drive numbers from users → actions → QPS → storage. Always state your
     *   assumptions out loud — interviewers reward calibration, not magic.
     */

    /* ============================================================
     * Q8: URL shortener (TinyURL) design outline
     * ============================================================
     *
     * REQUIREMENTS:
     *   - Shorten a URL, get a short code; redirect is permanent.
     *   - Scale: 100M new URLs / month, 10B reads / month.
     *   - Low-latency redirects (<20ms).
     *
     * CORE DATA MODEL:
     *   ShortCode (6-8 chars, base62) → long URL, createdAt, userId, expiresAt.
     *
     * CODE GENERATION OPTIONS:
     *   1. Hash(url) + base62 — collisions need resolution.
     *   2. Counter + base62 — predictable, enables enumeration attacks.
     *   3. Pre-allocated counter RANGES per node (Snowflake-style) — recommended.
     *      Each service instance reserves e.g. 1M IDs from a central counter,
     *      converts to base62. No lookup contention.
     *
     * STORAGE:
     *   - Metadata in Postgres (indexed on short_code).
     *   - Hot cache in Redis (short_code → long URL), write-through.
     *   - Estimated: 100M × 12 months × 500 bytes ≈ 600 GB / year. One
     *     Postgres cluster suffices; shard when > ~1 TB.
     *
     * READ PATH:
     *   GET /{code} → Redis hit (99%) → 302 redirect.
     *                 Redis miss → Postgres → fill Redis → redirect.
     *
     * WRITE PATH:
     *   POST /shorten → generate code → INSERT → write Redis.
     *   Idempotency: hash(user, url) dedup so the same user gets the same code.
     *
     * GOTCHAS:
     *   - 302 vs 301: 301 is "permanent" (browsers cache), 302 is "temporary".
     *     301 is cheaper on servers but you can't change mapping.
     *   - Analytics: log every redirect async → Kafka → OLAP store.
     *   - Expiry: set TTL in Postgres; a daily sweeper removes expired cache entries.
     *   - Custom aliases: reserved keyword blocklist; enforce uniqueness.
     *
     * ONE-LINER TAKEAWAY:
     *   Pre-allocated counter ranges + base62 + Redis in front of Postgres.
     *   Reads are 99% cache; writes go through DB first for durability.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  SYSTEM DESIGN — HLD Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. CAP theorem — what it really says
          Q2. Consistency models (strong → eventual)
          Q3. Sharding strategies (range / hash / consistent hashing)
          Q4. Replication (leader/follower, multi-leader, leaderless)
          Q5. Consensus / Raft in 60 seconds
          Q6. Idempotency
          Q7. Back-of-envelope estimation toolkit
          Q8. URL shortener design outline
          Read the block comments above for the full answers.
          """);
    }
}
