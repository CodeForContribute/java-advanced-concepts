package com.advanced._47_microservices_patterns;

import java.time.Duration;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ============================================================
 * TOPIC: Microservices Resilience Patterns
 * ============================================================
 *
 * In production you don't write raw implementations of these — use
 * Resilience4j / Failsafe / Spring Cloud Circuit Breaker. The point of this
 * file is to show WHAT they do, so you can explain the patterns in interviews.
 *
 * THE FIVE PATTERNS COVERED:
 *   1. Circuit Breaker
 *   2. Retry with exponential backoff + jitter
 *   3. Timeout
 *   4. Bulkhead
 *   5. (Saga is explained in comments — orchestration is a design, not a library)
 * ============================================================
 */
public class MicroservicesPatternsDemo {

    // =========================================================
    // 1. CIRCUIT BREAKER
    // =========================================================
    /*
     * STATES:
     *   CLOSED       — calls pass through. Failures are counted.
     *   OPEN         — calls fail fast without touching downstream.
     *                  After waitDuration, move to HALF_OPEN.
     *   HALF_OPEN    — let a few trial calls through. If they succeed, CLOSE;
     *                  if they fail, re-OPEN.
     *
     * WHEN TO USE:
     *   Downstream service is flaky or slow. Rather than piling up threads
     *   waiting on a dead dependency, fail fast so the caller can degrade
     *   gracefully (fallback, cached response, partial result).
     *
     * KEY KNOBS (Resilience4j):
     *   failureRateThreshold=50%     — open when ≥50% of last N calls failed
     *   slidingWindowSize=100        — window of the last 100 calls
     *   waitDurationInOpenState=30s  — how long to stay open before HALF_OPEN
     *   permittedCallsInHalfOpen=5   — trial calls in HALF_OPEN
     */
    static final class CircuitBreaker {
        enum State { CLOSED, OPEN, HALF_OPEN }

        private final int failureThreshold;
        private final long openDurationMs;
        private final AtomicInteger consecutiveFailures = new AtomicInteger();
        private volatile State state = State.CLOSED;
        private volatile long openedAtMs = 0L;

        CircuitBreaker(int failureThreshold, long openDurationMs) {
            this.failureThreshold = failureThreshold;
            this.openDurationMs = openDurationMs;
        }

        <T> T call(Callable<T> task, Callable<T> fallback) throws Exception {
            if (state == State.OPEN) {
                if (System.currentTimeMillis() - openedAtMs < openDurationMs) {
                    return fallback.call();                       // fail fast
                }
                state = State.HALF_OPEN;                          // probe time
            }
            try {
                T result = task.call();
                onSuccess();
                return result;
            } catch (Exception e) {
                onFailure();
                return fallback.call();
            }
        }

        private void onSuccess() {
            consecutiveFailures.set(0);
            state = State.CLOSED;
        }

        private void onFailure() {
            if (consecutiveFailures.incrementAndGet() >= failureThreshold) {
                state = State.OPEN;
                openedAtMs = System.currentTimeMillis();
            }
        }

        public State getState() { return state; }
    }

    // =========================================================
    // 2. RETRY WITH EXPONENTIAL BACKOFF + JITTER
    // =========================================================
    /*
     * WHY EXPONENTIAL BACKOFF:
     *   Don't hammer a struggling service. Wait 100ms, 200ms, 400ms, 800ms...
     *   Service gets breathing room. Quickly capped by maxDelay.
     *
     * WHY JITTER:
     *   If 1000 clients all fail at the same millisecond, their backoffs line
     *   up → synchronized retry storms. Random jitter desynchronizes them.
     *
     * WHAT TO RETRY:
     *   IDEMPOTENT operations only. Retrying a POST /charge without an
     *   idempotency key can double-charge a customer.
     *
     * RESILIENCE4J:
     *   RetryConfig.custom()
     *     .maxAttempts(3)
     *     .waitDuration(Duration.ofMillis(100))
     *     .intervalFunction(IntervalFunction.ofExponentialRandomBackoff(
     *         Duration.ofMillis(100), 2.0 /*multiplier*‍/, 0.5 /*jitter*‍/))
     *     .retryExceptions(IOException.class)
     *     .ignoreExceptions(BusinessException.class)
     *     .build();
     */
    static <T> T retryWithBackoff(Callable<T> task, int maxAttempts,
                                  long baseMs, double multiplier) throws Exception {
        Random rnd = new Random();
        Exception last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try { return task.call(); }
            catch (Exception e) {
                last = e;
                if (attempt == maxAttempts) break;
                long delay = (long) (baseMs * Math.pow(multiplier, attempt - 1));
                long jitter = rnd.nextLong(delay / 2 + 1);        // 0..50% jitter
                Thread.sleep(delay + jitter);
            }
        }
        throw last;
    }

    // =========================================================
    // 3. TIMEOUT  (fail fast on slow dependencies)
    // =========================================================
    /*
     * WHY:
     *   A dependency taking 60 seconds to respond is worse than failing fast.
     *   Without timeouts, upstream threads pile up waiting → cascading failure.
     *
     * PLACEMENT:
     *   Client HTTP timeout < request timeout < deadline from user.
     *   All timeouts should derive from a DEADLINE propagated through the call
     *   chain (gRPC Deadline, HTTP x-request-deadline header).
     *
     * DEMO: CompletableFuture.orTimeout (Java 9+).
     */
    static <T> T callWithTimeout(Callable<T> task, Duration timeout) throws Exception {
        CompletableFuture<T> f = CompletableFuture.supplyAsync(() -> {
            try { return task.call(); } catch (Exception e) { throw new CompletionException(e); }
        });
        try { return f.orTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS).join(); }
        catch (CompletionException ce) { throw (Exception) ce.getCause(); }
    }

    // =========================================================
    // 4. BULKHEAD  (isolate resources so one slow dependency doesn't drown the service)
    // =========================================================
    /*
     * NAME ORIGIN:
     *   A ship's hull is divided by bulkheads so one flooded compartment
     *   doesn't sink the ship.
     *
     * IN SOFTWARE:
     *   Limit concurrent calls to each dependency so one stuck dependency
     *   can't consume all your threads.
     *
     *   Implementation:
     *     - SEMAPHORE bulkhead: cap concurrent callers at N (simple).
     *     - THREAD-POOL bulkhead: give each dependency its own bounded pool.
     *       Caller waits in a bounded queue; rejected if full.
     *
     * RESILIENCE4J:
     *   BulkheadConfig.custom().maxConcurrentCalls(25).maxWaitDuration(...)
     */
    static final class Bulkhead {
        private final Semaphore permits;
        Bulkhead(int maxConcurrent) { this.permits = new Semaphore(maxConcurrent, true); }

        <T> T call(Callable<T> task, long waitMs, Callable<T> fallback) throws Exception {
            if (!permits.tryAcquire(waitMs, TimeUnit.MILLISECONDS)) return fallback.call();
            try { return task.call(); }
            finally { permits.release(); }
        }
    }

    // =========================================================
    // 5. SAGA  (distributed transactions without 2PC)
    // =========================================================
    /*
     * PROBLEM:
     *   Book trip = charge card + reserve hotel + reserve flight + rent car.
     *   4 services, no shared DB. Atomic all-or-nothing required.
     *
     * SAGA = sequence of LOCAL transactions + COMPENSATING transactions.
     *   Each service does its local commit; if a later step fails, previous
     *   services run compensating operations (refund, cancel, etc.).
     *
     * TWO FLAVORS:
     *
     *   CHOREOGRAPHY (event-driven)
     *     Service A commits, emits event. Service B listens, commits, emits.
     *     On failure, emit a compensation event → subscribers undo.
     *     + Loosely coupled.
     *     − No single place shows the whole flow. Hard to debug.
     *
     *   ORCHESTRATION (central controller)
     *     A saga orchestrator calls each service in order (via commands) and
     *     handles failures. Explicit state machine.
     *     + Flow is visible, testable.
     *     − Orchestrator is a coupling point.
     *     Tools: Camunda, Temporal, AWS Step Functions, Netflix Conductor.
     *
     * GOTCHA — IDEMPOTENCY:
     *   Any saga step can be retried. Compensations too. Both must be idempotent.
     *
     * COMPENSATION LIMITS:
     *   Some actions can't be undone perfectly (send email, send SMS). Plan
     *   semantically (send "order cancelled" email) rather than literally.
     *
     * ONE-LINER TAKEAWAY:
     *   Saga replaces distributed ACID with "locally atomic + eventually
     *   consistent via compensations". Prefer orchestration when flow is complex.
     */

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  MICROSERVICES RESILIENCE PATTERNS");
        System.out.println("====================================\n");

        // Flaky service: fails 70% of the time
        Random rnd = new Random(42);
        Callable<String> flaky = () -> {
            if (rnd.nextInt(10) < 7) throw new RuntimeException("downstream 500");
            return "OK";
        };
        Callable<String> fallback = () -> "FALLBACK";

        System.out.println("--- Circuit Breaker: open after 3 consecutive failures ---");
        CircuitBreaker cb = new CircuitBreaker(3, 500);
        for (int i = 0; i < 8; i++) {
            System.out.printf("  call %d → %s   (state=%s)%n",
                    i + 1, cb.call(flaky, fallback), cb.getState());
        }
        Thread.sleep(600);
        System.out.println("  (slept 600ms — breaker should probe HALF_OPEN)");
        System.out.printf("  call → %s   (state=%s)%n",
                cb.call(() -> "OK", fallback), cb.getState());

        System.out.println("\n--- Retry with exponential backoff ---");
        AtomicInteger tries = new AtomicInteger();
        try {
            String r = retryWithBackoff(() -> {
                int t = tries.incrementAndGet();
                if (t < 3) throw new RuntimeException("flaky");
                return "ok after " + t + " tries";
            }, 5, 50, 2.0);
            System.out.println("  " + r);
        } catch (Exception e) {
            System.out.println("  gave up: " + e);
        }

        System.out.println("\n--- Timeout ---");
        try {
            String r = callWithTimeout(() -> { Thread.sleep(500); return "slow"; },
                    Duration.ofMillis(100));
            System.out.println("  " + r);
        } catch (Exception e) {
            System.out.println("  timed out: " + e.getClass().getSimpleName());
        }

        System.out.println("\n--- Bulkhead: max 2 concurrent ---");
        Bulkhead bh = new Bulkhead(2);
        try (ExecutorService es = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 1; i <= 5; i++) {
                final int id = i;
                es.submit(() -> {
                    try {
                        String r = bh.call(() -> {
                            Thread.sleep(100);
                            return "done-" + id;
                        }, 50, () -> "REJECTED-" + id);
                        System.out.println("  " + r);
                    } catch (Exception ignored) {}
                });
            }
        }

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS (WHAT INTERVIEWERS LISTEN FOR):
            - ALWAYS combine: timeout → retry → circuit breaker → bulkhead.
              Order matters: timeout defines a failure, retry tries to recover,
              breaker opens if retries keep failing, bulkhead caps concurrency.
            - Retries multiply load. A naïve retry of a retry of a retry causes
              exponential load on downstream. Use retry BUDGETS + deadline propagation.
            - Circuit breaker should trip on TIMEOUTS and 5xx, not 4xx (client bugs).
            - Fallback should be cheap and meaningful: cached last-known value,
              default config, or a clear degradation ("service unavailable" banner).
            - Real libraries: Resilience4j (Java), Polly (.NET), Hystrix (legacy).
            - For saga: prefer Temporal / Step Functions over hand-rolled
              state machines unless the flow is very simple.
            """);
    }
}
