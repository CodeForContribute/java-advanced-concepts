package com.advanced._11_completable_future;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/**
 * ============================================================
 * TOPIC: CompletableFuture — Advanced Patterns
 * ============================================================
 *
 * Extends CompletableFutureDemo with production-grade patterns that come up
 * in senior interviews:
 *   1. orTimeout / completeOnTimeout (JDK 9+) — non-blocking deadlines
 *   2. Retry with exponential backoff (non-blocking)
 *   3. anyOf + cancel-the-rest (hedged requests)
 *   4. Combining many futures with failure tolerance
 *   5. Custom executor for async stages (don't use ForkJoin.common for I/O)
 * ============================================================
 */
public class CompletableFutureAdvancedDemo {

    // =========================================================
    // 1. orTimeout / completeOnTimeout — deadlines without blocking
    // =========================================================
    /*
     * BEFORE JDK 9: you had to compose a delayed-executor timeout manually.
     * AFTER JDK 9:
     *   future.orTimeout(ms, TimeUnit.MILLISECONDS)            — fails with TimeoutException
     *   future.completeOnTimeout(fallback, ms, TimeUnit.X)     — completes with fallback
     *
     * NON-BLOCKING — a scheduled task flips the future's state; no thread
     * is parked waiting for it.
     */
    static CompletableFuture<String> callWithTimeout(long slowMs, long timeoutMs) {
        return CompletableFuture.supplyAsync(() -> {
            try { Thread.sleep(slowMs); } catch (InterruptedException ignored) {}
            return "real-response";
        }).completeOnTimeout("FALLBACK", timeoutMs, TimeUnit.MILLISECONDS);
    }

    // =========================================================
    // 2. Retry with exponential backoff — fully non-blocking
    // =========================================================
    /*
     * DELAYED EXECUTOR (JDK 9+):
     *   CompletableFuture.delayedExecutor(100, TimeUnit.MILLISECONDS)
     * Schedules the CF's stage to run after N units; no thread sleep.
     */
    static <T> CompletableFuture<T> retry(java.util.function.Supplier<CompletableFuture<T>> attempt,
                                          int remaining, long delayMs) {
        return attempt.get().handle((v, ex) -> {
            if (ex == null) return CompletableFuture.completedFuture(v);
            if (remaining <= 0) return CompletableFuture.<T>failedFuture(ex);
            System.out.printf("  retry in %d ms (remaining=%d) due to %s%n",
                    delayMs, remaining, ex.getClass().getSimpleName());
            // Schedule the next retry on a DELAYED EXECUTOR — no thread blocks
            return CompletableFuture.supplyAsync(
                    () -> null,
                    CompletableFuture.delayedExecutor(delayMs, TimeUnit.MILLISECONDS)
            ).thenCompose(ignored -> retry(attempt, remaining - 1, delayMs * 2));
        }).thenCompose(cf -> cf);                               // unwrap nested CF
    }

    // =========================================================
    // 3. Hedged requests — first winner cancels the rest
    // =========================================================
    /*
     * TAIL-LATENCY TRICK:
     *   Fire the same request at K replicas. Keep the FIRST response, cancel
     *   the losers. Burns extra load but flattens p99 when one replica is slow
     *   (Google's "The Tail at Scale").
     */
    @SuppressWarnings("unchecked")
    static <T> CompletableFuture<T> hedged(List<java.util.function.Supplier<CompletableFuture<T>>> suppliers) {
        List<CompletableFuture<T>> inflight = suppliers.stream().map(java.util.function.Supplier::get).toList();
        CompletableFuture<Object> first = CompletableFuture.anyOf(inflight.toArray(new CompletableFuture[0]));
        return (CompletableFuture<T>) first.thenApply(winner -> {
            for (CompletableFuture<T> cf : inflight) cf.cancel(true);    // abort losers
            return (T) winner;
        });
    }

    // =========================================================
    // 4. Combine many futures tolerating partial failures
    // =========================================================
    /*
     * allOf() fails the combined future if ANY input fails. Often you want
     * "give me whatever succeeded, log the rest". Convert each inner future
     * to "Either success value OR exception string".
     */
    record Outcome<T>(T value, Throwable error) {
        boolean ok() { return error == null; }
    }

    static <T> CompletableFuture<List<Outcome<T>>> allSettled(List<CompletableFuture<T>> futures) {
        List<CompletableFuture<Outcome<T>>> wrapped = futures.stream()
                .map(f -> f.handle((v, e) -> new Outcome<>(v, e)))
                .toList();
        return CompletableFuture.allOf(wrapped.toArray(new CompletableFuture[0]))
                .thenApply(v -> wrapped.stream().map(CompletableFuture::join).toList());
    }

    // =========================================================
    // 5. Use YOUR executor for I/O stages
    // =========================================================
    /*
     * supplyAsync(supplier) with NO executor runs on ForkJoinPool.commonPool().
     * That pool is SHARED with parallel streams and sized to #cores.
     * Blocking I/O there starves streams and other CFs.
     *
     * Always pass your own executor for I/O work:
     *   supplyAsync(io, ioPool)
     *
     * Or since JDK 21, supplyAsync with Executors.newVirtualThreadPerTaskExecutor()
     * for blocking I/O — virtual threads scale to millions.
     */
    static Executor ioPool() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  COMPLETABLE FUTURE — ADVANCED");
        System.out.println("====================================");

        // -- 1. completeOnTimeout --
        System.out.println("\n--- completeOnTimeout ---");
        System.out.println("  fast call: " + callWithTimeout(50, 200).get());     // real-response
        System.out.println("  slow call: " + callWithTimeout(500, 100).get());    // FALLBACK

        // -- 2. Non-blocking retry --
        System.out.println("\n--- Retry with exponential backoff ---");
        final int[] attempts = {0};
        CompletableFuture<String> retried = retry(() ->
                CompletableFuture.supplyAsync(() -> {
                    if (++attempts[0] < 3) throw new RuntimeException("flaky");
                    return "ok on attempt " + attempts[0];
                }), 4, 50);
        System.out.println("  result: " + retried.get());

        // -- 3. Hedged --
        System.out.println("\n--- Hedged requests (first wins, others cancelled) ---");
        List<java.util.function.Supplier<CompletableFuture<String>>> requests = List.of(
                () -> CompletableFuture.supplyAsync(() -> { sleep(200); return "A-slow"; }),
                () -> CompletableFuture.supplyAsync(() -> { sleep(50);  return "B-fast"; }),
                () -> CompletableFuture.supplyAsync(() -> { sleep(300); return "C-slow"; })
        );
        String winner = hedged(requests).get();
        System.out.println("  winner: " + winner);

        // -- 4. allSettled --
        System.out.println("\n--- allSettled (partial failure OK) ---");
        List<CompletableFuture<Integer>> items = List.of(
                CompletableFuture.supplyAsync(() -> 1),
                CompletableFuture.supplyAsync(() -> { throw new RuntimeException("boom"); }),
                CompletableFuture.supplyAsync(() -> 3)
        );
        List<Outcome<Integer>> outcomes = allSettled(items).get();
        for (int i = 0; i < outcomes.size(); i++) {
            Outcome<Integer> o = outcomes.get(i);
            System.out.println("  [" + i + "] " + (o.ok() ? ("value=" + o.value())
                                                          : ("error=" + o.error().getCause().getMessage())));
        }

        // -- 5. Custom executor for I/O --
        System.out.println("\n--- Virtual-thread executor for blocking I/O ---");
        try (ExecutorService io = (ExecutorService) ioPool()) {
            CompletableFuture<String> blocked = CompletableFuture.supplyAsync(() -> {
                sleep(100);
                return "done on " + Thread.currentThread();
            }, io);
            System.out.println("  " + blocked.get());
        }

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - orTimeout / completeOnTimeout are non-blocking — no thread waits.
            - Retry loops that Thread.sleep park a thread per retry. delayedExecutor
              uses the shared scheduler; scales to thousands of concurrent retries.
            - anyOf + cancel the losers = classic hedged request (tail-latency fix).
            - handle() flattens exceptions into a value; use it for "allSettled".
            - NEVER use supplyAsync(io) without an executor — ForkJoin.commonPool
              is sized to #cores and your streams share it.
            """);
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
