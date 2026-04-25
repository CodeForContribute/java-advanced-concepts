package com.advanced._46_messaging_kafka;

/**
 * ============================================================
 * INTERVIEW Q&A: Kafka
 * ============================================================
 *
 * The questions below are the ones that come up in every senior interview that
 * touches event-driven systems. No live Kafka required — read the comments.
 * ============================================================
 */
public class KafkaQA {

    /* ============================================================
     * Q1: Topics, partitions, offsets — the core model
     * ============================================================
     *
     * TOPIC: a named, ordered log of messages. Append-only.
     * PARTITION: a single, strictly-ordered log file for a topic. A topic has
     *   N partitions; each is an independent log. Order is guaranteed WITHIN a
     *   partition, NOT across partitions.
     * OFFSET: a monotonically increasing number per partition. Consumers track
     *   their position by (topic, partition, offset).
     * REPLICA: each partition is replicated to R brokers; one is LEADER, others
     *   are FOLLOWERS. Writes/reads go to the leader.
     * ISR (In-Sync Replicas): followers that are caught up. Leader acknowledges
     *   a write as committed when all ISR members have copied it (acks=all).
     *
     * THROUGHPUT KNOB:
     *   Partitions are the unit of parallelism. N partitions → up to N
     *   consumers in a consumer group can process in parallel.
     *
     * KEY → PARTITION:
     *   hash(key) % numPartitions. Same key always lands on the same partition,
     *   preserving ORDERING PER KEY (critical for per-user event streams).
     *   No key → round-robin (or sticky for batching).
     *
     * ONE-LINER TAKEAWAY:
     *   Partitions are the parallelism and the ordering unit. Key routing gives
     *   you per-key ordering across the system.
     */

    /* ============================================================
     * Q2: Consumer groups + rebalancing
     * ============================================================
     *
     * CONSUMER GROUP: a set of consumers sharing a group.id. Kafka distributes
     * partitions among members — each partition is read by exactly ONE consumer
     * in the group at a time.
     *
     *   Partitions: P0 P1 P2 P3 P4 P5
     *   Group=A: C1, C2, C3
     *     Assignment example: C1→(P0,P1)  C2→(P2,P3)  C3→(P4,P5)
     *
     *   Add a 4th consumer → REBALANCE. Add more consumers than partitions →
     *   extras sit idle.
     *
     * REBALANCE MODES:
     *   EAGER (old)         — stop-the-world, all consumers revoke then rejoin.
     *   COOPERATIVE (new)   — incremental, only moved partitions pause briefly.
     *                         CooperativeStickyAssignor is the modern default.
     *
     * REBALANCE TRIGGERS:
     *   - Consumer joins/leaves the group.
     *   - session.timeout.ms exceeded (consumer heartbeat gap).
     *   - Partition count of any subscribed topic changes.
     *
     * OFFSET COMMIT:
     *   Each consumer periodically commits "I've processed up to offset N on
     *   partition P". On rebalance, the new owner resumes from that committed
     *   offset.
     *     enable.auto.commit=true  — committed every auto.commit.interval.ms.
     *                                Easy but risks reprocessing or loss.
     *     MANUAL commit (commitSync/commitAsync) — you control WHEN, giving
     *                                              at-least-once vs at-most-once.
     *
     * STICKY ASSIGNMENT:
     *   Assignor tries to keep consumers on the same partitions across
     *   rebalances, avoiding state-rehydration for stateful consumers
     *   (e.g., an in-memory aggregate per user).
     *
     * ONE-LINER TAKEAWAY:
     *   Consumer group = the parallel consumers; partitions are distributed
     *   1:1 to group members. Rebalances cost — minimize them.
     */

    /* ============================================================
     * Q3: Delivery semantics — at-most-once / at-least-once / exactly-once
     * ============================================================
     *
     * AT-MOST-ONCE:
     *   Commit offset BEFORE processing. If processor crashes, message is
     *   lost. Fast, but data-lossy. Rare in practice.
     *
     * AT-LEAST-ONCE (the default for most consumers):
     *   Process, THEN commit. On crash between process+commit, the message is
     *   redelivered → duplicates. Consumer MUST be idempotent.
     *
     * EXACTLY-ONCE (end-to-end):
     *   Requires all three of:
     *   1. IDEMPOTENT PRODUCER (enable.idempotence=true) — dedupes broker-side
     *      by producer id + sequence number. Prevents duplicates on retry.
     *   2. TRANSACTIONAL PRODUCER (transactional.id) — atomic write to multiple
     *      partitions + offset commit as one transaction.
     *   3. READ_COMMITTED ISOLATION on the consumer — skips aborted tx records.
     *
     *   Use case: Kafka-to-Kafka stream processors (Kafka Streams has this by
     *   default with processing.guarantee=exactly_once_v2).
     *
     * THE HARD PART — external side effects:
     *   If your consumer writes to Postgres AND commits Kafka offset, you need
     *   a TRANSACTIONAL OUTBOX or 2PC (avoid 2PC). Otherwise one can succeed
     *   without the other.
     *
     * TRANSACTIONAL OUTBOX:
     *   DB write + outbox row in same transaction. A separate publisher reads
     *   the outbox and produces to Kafka (idempotent producer). Guarantees
     *   "write AND publish" atomically without 2PC.
     *
     * ONE-LINER TAKEAWAY:
     *   At-least-once + idempotent handler is the pragmatic default. Use
     *   exactly-once for pure Kafka→Kafka pipelines; for DB writes use the
     *   transactional outbox pattern.
     */

    /* ============================================================
     * Q4: Producer tuning — acks, batch, compression
     * ============================================================
     *
     *   acks=0     — fire and forget. Never fails from producer's POV. LOSSY.
     *   acks=1     — leader acknowledges. Lost if leader crashes before replication.
     *   acks=all   — all ISR acknowledged. Durable. Pair with min.insync.replicas=2.
     *
     *   ENABLE.IDEMPOTENCE=true (default in new clients):
     *     Auto-sets acks=all, max.in.flight=5, retries=Integer.MAX_VALUE.
     *     Dedupes on broker by (producer-id, sequence).
     *
     * BATCHING:
     *   linger.ms=5     — wait up to 5ms to batch messages for better throughput.
     *   batch.size=16KB — max per-partition batch.
     *   Higher linger.ms → higher throughput, higher latency. 5-50ms is a sane
     *   default for most systems.
     *
     * COMPRESSION:
     *   compression.type=lz4 (balanced) or zstd (best ratio, modern brokers).
     *   Compressed batches are stored + transmitted compressed end-to-end.
     *
     * THROUGHPUT CHEAT-SHEET:
     *   acks=all + linger.ms=20 + lz4 + batch.size=64KB → ~200-500 MB/s per
     *   producer on a decent 3-broker cluster.
     *
     * ONE-LINER TAKEAWAY:
     *   acks=all + enable.idempotence=true for durability. Tune linger.ms and
     *   batch.size together to trade latency for throughput.
     */

    /* ============================================================
     * Q5: Consumer pitfalls
     * ============================================================
     *
     * 1. LONG PROCESSING + SESSION TIMEOUT
     *    If processing a record takes longer than max.poll.interval.ms, the
     *    consumer is kicked out of the group (rebalance). Solutions:
     *    - Reduce work per poll (max.poll.records).
     *    - Process in a separate thread pool, have the poll-loop keep heart-
     *      beating. Commit only after worker finishes.
     *
     * 2. COMMIT BEFORE SUCCESS
     *    With enable.auto.commit=true, offsets can be committed BEFORE you
     *    finished processing → message loss on crash.
     *    Fix: disable auto-commit, commit AFTER success (at-least-once).
     *
     * 3. POISON MESSAGE
     *    A record your code can't parse blocks the whole partition. Pattern:
     *    try { process } catch (...) { send to DLQ topic; commit offset; continue; }
     *
     * 4. LAG
     *    Consumer can't keep up → end-to-end latency grows. Monitor
     *    consumer_lag; scale consumers up to #partitions; partition more if
     *    you need more parallelism than that.
     *
     * 5. REBALANCE STORM
     *    Too-small session.timeout.ms + GC pauses → constant rebalances.
     *    Tune session.timeout.ms and GC, prefer cooperative-sticky.
     *
     * 6. OFFSET RESET
     *    auto.offset.reset = earliest | latest | none.
     *    "earliest" on a brand-new consumer group will replay weeks of data —
     *    be deliberate.
     *
     * ONE-LINER TAKEAWAY:
     *   Disable auto-commit, process then commit, send poison messages to DLQ,
     *   watch lag, keep polls tight.
     */

    /* ============================================================
     * Q6: When to choose Kafka vs alternatives
     * ============================================================
     *
     *   KAFKA             — high throughput, replayable log, ordered per key,
     *                       long retention. Use for: event sourcing, stream
     *                       processing, analytics pipeline.
     *   RABBITMQ          — rich routing (topic/fanout/direct exchanges),
     *                       per-message ACK, priority queues, DLX built-in.
     *                       Use for: task queues, RPC-like, lower throughput.
     *   AWS SQS           — managed, at-least-once FIFO available, no replay.
     *                       Use for: simple decoupling in AWS.
     *   REDIS STREAMS     — consumer-groups + lightweight, no broker cluster.
     *                       Use for: "Kafka-lite" at small scale.
     *   ACTIVEMQ / ARTEMIS — JMS standard, supports transactional MQ. Legacy
     *                       enterprise integrations.
     *
     * HOW TO PICK:
     *   - Need REPLAY (reprocess events)                 → Kafka
     *   - Need COMPLEX ROUTING (fanout, headers)         → RabbitMQ
     *   - Fully managed & simple queue on AWS            → SQS
     *   - Small team, low volume, already have Redis     → Redis Streams
     *   - Ordering + throughput > 100k msg/s             → Kafka
     *   - Per-message TTL, delayed delivery, priority    → RabbitMQ
     *
     * ONE-LINER TAKEAWAY:
     *   Kafka = durable log. RabbitMQ = smart broker. Pick based on "do you
     *   need replay?" and "how rich is your routing?"
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  KAFKA — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. Topics, partitions, offsets — the core model
          Q2. Consumer groups + rebalancing
          Q3. Delivery semantics (at-most / at-least / exactly once + outbox)
          Q4. Producer tuning (acks, batch, compression, idempotence)
          Q5. Consumer pitfalls (long processing, poison, lag, rebalance storm)
          Q6. Kafka vs RabbitMQ / SQS / Redis Streams
          """);
    }
}
