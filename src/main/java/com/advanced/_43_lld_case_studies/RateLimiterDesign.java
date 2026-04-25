package com.advanced._43_lld_case_studies;

import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * ============================================================
 * LLD CASE STUDY: Rate Limiter
 * ============================================================
 *
 * PROBLEM:
 *   Build a rate limiter that allows N requests per key (e.g. user id, IP) per
 *   time window. Must be thread-safe and cheap per check.
 *
 * THE FOUR CLASSIC ALGORITHMS (every interviewer asks you to compare these):
 *
 *   1. FIXED WINDOW COUNTER
 *      Divide time into fixed buckets (e.g., per minute). Count requests in the
 *      current bucket; reject if count > limit.
 *      + Simplest, O(1), tiny state.
 *      − Boundary burst: 100 req at 00:59 + 100 req at 01:00 = 200 in 2 seconds.
 *
 *   2. SLIDING WINDOW LOG
 *      Keep a deque of request timestamps. On each call, drop entries older
 *      than `now - windowSize`, then check size.
 *      + Exact. No boundary burst.
 *      − O(n) memory per key in worst case — expensive at scale.
 *
 *   3. SLIDING WINDOW COUNTER  (hybrid — the common production choice)
 *      Keep counts for current AND previous fixed buckets. Interpolate:
 *          effective = prevCount * (1 - elapsedInCurrent/window) + currentCount
 *      + O(1), constant memory, smooths the boundary burst.
 *      − Approximation; can be off by a small margin.
 *
 *   4. TOKEN BUCKET
 *      Bucket of capacity C tokens. Refill at rate R/sec. Each request consumes
 *      1 token; rejected if empty.
 *      + Allows BURSTS up to capacity (good for API quotas).
 *      + O(1), tiny state.
 *      − More knobs (capacity vs refill rate).
 *
 *   5. LEAKY BUCKET  (≈ token bucket with a queue)
 *      Requests enter a FIFO queue that "leaks" at rate R. Drop if queue full.
 *      + Smoothes traffic to a constant output rate.
 *      − Adds latency; harder to reason about burst behavior.
 *
 * WHICH TO PICK?
 *   - API gateway with "allow bursts, smooth average"     → token bucket
 *   - Background job throttling with "exact rate"          → leaky bucket
 *   - Simple "max N per minute" with low memory            → sliding window counter
 *   - Audit / fraud detection needing precise enforcement  → sliding window log
 *
 * THIS FILE IMPLEMENTS: Token Bucket + Sliding Window Log + Sliding Window Counter.
 * ============================================================
 */
public class RateLimiterDesign {

    // =========================================================
    // 1. TOKEN BUCKET  (per-key, thread-safe with synchronized on bucket)
    // =========================================================
    static final class TokenBucket {
        private final long capacity;
        private final double refillPerNano;   // tokens added per nanosecond
        private double tokens;
        private long lastRefillNs;

        TokenBucket(long capacity, double refillPerSecond) {
            this.capacity       = capacity;
            this.refillPerNano  = refillPerSecond / 1_000_000_000.0;
            this.tokens         = capacity;
            this.lastRefillNs   = System.nanoTime();
        }

        synchronized boolean tryAcquire() {
            long now = System.nanoTime();
            tokens = Math.min(capacity, tokens + (now - lastRefillNs) * refillPerNano);
            lastRefillNs = now;
            if (tokens >= 1.0) { tokens -= 1.0; return true; }
            return false;
        }
    }

    /** Per-key token bucket rate limiter. */
    static final class TokenBucketLimiter {
        private final long   capacity;
        private final double refillPerSec;
        private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

        TokenBucketLimiter(long capacity, double refillPerSec) {
            this.capacity = capacity;
            this.refillPerSec = refillPerSec;
        }

        boolean allow(String key) {
            return buckets.computeIfAbsent(key, k -> new TokenBucket(capacity, refillPerSec))
                          .tryAcquire();
        }
    }

    // =========================================================
    // 2. SLIDING WINDOW LOG  (exact; stores timestamps)
    // =========================================================
    static final class SlidingWindowLogLimiter {
        private final int limit;
        private final long windowNs;
        private final ConcurrentHashMap<String, Deque<Long>> logs = new ConcurrentHashMap<>();

        SlidingWindowLogLimiter(int limit, long windowMs) {
            this.limit = limit;
            this.windowNs = TimeUnit.MILLISECONDS.toNanos(windowMs);
        }

        boolean allow(String key) {
            Deque<Long> log = logs.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());
            long now = System.nanoTime();
            long cutoff = now - windowNs;

            // We synchronize on the per-key deque so drop+check is atomic.
            synchronized (log) {
                while (!log.isEmpty() && log.peekFirst() <= cutoff) log.pollFirst();
                if (log.size() >= limit) return false;
                log.addLast(now);
                return true;
            }
        }
    }

    // =========================================================
    // 3. SLIDING WINDOW COUNTER  (O(1) memory; approximation)
    // =========================================================
    static final class SlidingWindowCounterLimiter {
        private final int limit;
        private final long windowMs;
        private final ConcurrentHashMap<String, WindowState> states = new ConcurrentHashMap<>();

        static final class WindowState {
            long bucketStartMs;
            int  currentCount;
            int  previousCount;
        }

        SlidingWindowCounterLimiter(int limit, long windowMs) {
            this.limit = limit;
            this.windowMs = windowMs;
        }

        boolean allow(String key) {
            WindowState s = states.computeIfAbsent(key, k -> new WindowState());
            synchronized (s) {
                long now = System.currentTimeMillis();
                long currBucket = now - (now % windowMs);

                if (currBucket > s.bucketStartMs) {
                    // Bucket rolled — shift current → previous (possibly with gaps).
                    s.previousCount = (currBucket - s.bucketStartMs == windowMs) ? s.currentCount : 0;
                    s.currentCount  = 0;
                    s.bucketStartMs = currBucket;
                }

                double elapsedFraction = (now - s.bucketStartMs) / (double) windowMs;
                double effective = s.previousCount * (1 - elapsedFraction) + s.currentCount;

                if (effective + 1 > limit) return false;
                s.currentCount++;
                return true;
            }
        }
    }

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  LLD: RATE LIMITER");
        System.out.println("====================================\n");

        System.out.println("--- Token Bucket: capacity=5, refill=2/sec ---");
        TokenBucketLimiter tb = new TokenBucketLimiter(5, 2.0);
        for (int i = 1; i <= 8; i++) {
            System.out.printf("  req %d → %s%n", i, tb.allow("user1") ? "ALLOW" : "reject");
        }
        Thread.sleep(1500);
        System.out.println("  (after 1.5s — bucket refilled by ~3 tokens)");
        for (int i = 1; i <= 4; i++) {
            System.out.printf("  req %d → %s%n", i, tb.allow("user1") ? "ALLOW" : "reject");
        }

        System.out.println("\n--- Sliding Window Log: 3 per 1000ms ---");
        SlidingWindowLogLimiter sl = new SlidingWindowLogLimiter(3, 1000);
        for (int i = 1; i <= 5; i++) {
            System.out.printf("  req %d → %s%n", i, sl.allow("user1") ? "ALLOW" : "reject");
        }

        System.out.println("\n--- Sliding Window Counter: 3 per 1000ms ---");
        SlidingWindowCounterLimiter sc = new SlidingWindowCounterLimiter(3, 1000);
        for (int i = 1; i <= 5; i++) {
            System.out.printf("  req %d → %s%n", i, sc.allow("user1") ? "ALLOW" : "reject");
        }

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS FOR THE INTERVIEW:
            - Why ConcurrentHashMap.computeIfAbsent? Atomic get-or-create.
            - Why synchronize inside TokenBucket? tryAcquire is read-modify-write.
              AtomicDouble-style CAS is possible but harder to get right.
            - How do you go DISTRIBUTED? Move counter to Redis:
                INCR + EXPIRE (fixed window)
                Lua script for atomic "check & decrement" (token bucket)
                Sorted-Set ZADD/ZREMRANGEBYSCORE (sliding window log).
            - Memory management: purge unused keys (LRU) or use a cache with
              expireAfterAccess to avoid leaking state per user id.
            - Clock skew in distributed setup: rely on Redis's server time (TIME),
              not each application node's clock.
            - How to handle the "thundering herd" when a limit resets? Stagger
              with a small random offset on the refill.
            """);

        // Silence the scheduler warning — no scheduler actually used above, but
        // many candidates use one for token bucket refill. Shown here for completeness.
        ScheduledExecutorService s = Executors.newScheduledThreadPool(1);
        s.shutdownNow();
    }
}
