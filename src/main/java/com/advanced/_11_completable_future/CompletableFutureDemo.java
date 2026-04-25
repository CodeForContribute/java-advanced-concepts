package com.advanced._11_completable_future;

import java.util.List;
import java.util.concurrent.*;

/**
 * ============================================================
 * TOPIC: CompletableFuture
 * ============================================================
 *
 * What: CompletableFuture is Java's implementation of a Promise/Future
 *       that supports non-blocking async pipelines. It allows you to
 *       chain, combine, and compose async operations declaratively.
 *
 * Why:  - Callbacks without callback hell
 *       - Compose multiple async operations elegantly
 *       - Built-in exception handling for async code
 *       - Can combine results from multiple futures
 *
 * Key concepts covered:
 *   1. Creating CompletableFutures (supplyAsync, runAsync)
 *   2. Transforming (thenApply, thenAccept, thenRun)
 *   3. Composing (thenCompose — flatMap for futures)
 *   4. Combining (thenCombine, allOf, anyOf)
 *   5. Exception handling (exceptionally, handle, whenComplete)
 *   6. Async variants (thenApplyAsync, etc.)
 * ============================================================
 */
public class CompletableFutureDemo {

    // Simulate async service calls
    static CompletableFuture<String> fetchUserName(int userId) {
        return CompletableFuture.supplyAsync(() -> {
            sleep(100);
            return "User_" + userId;
        });
    }

    static CompletableFuture<Double> fetchUserRating(String userName) {
        return CompletableFuture.supplyAsync(() -> {
            sleep(100);
            return 4.5 + userName.length() * 0.1;
        });
    }

    static CompletableFuture<String> fetchUserEmail(String userName) {
        return CompletableFuture.supplyAsync(() -> {
            sleep(80);
            return userName.toLowerCase() + "@example.com";
        });
    }

    static CompletableFuture<Integer> failingService() {
        return CompletableFuture.supplyAsync(() -> {
            sleep(50);
            throw new RuntimeException("Service unavailable!");
        });
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  COMPLETABLE FUTURE");
        System.out.println("====================================\n");

        // =========================================================
        // 1. CREATING COMPLETABLE FUTURES
        // =========================================================
        System.out.println("--- 1. Creating CompletableFutures ---");

        // supplyAsync — runs a Supplier asynchronously, returns a result
        CompletableFuture<String> future1 = CompletableFuture.supplyAsync(() -> {
            sleep(100);
            return "Hello from supplyAsync!";
        });

        // runAsync — runs a Runnable asynchronously, returns no result
        CompletableFuture<Void> future2 = CompletableFuture.runAsync(() -> {
            sleep(100);
            System.out.println("  runAsync completed on " + Thread.currentThread().getName());
        });

        // completedFuture — already completed with a value (useful for testing)
        CompletableFuture<String> immediate = CompletableFuture.completedFuture("Immediate!");

        System.out.println("  supplyAsync: " + future1.get());
        future2.get(); // Wait for runAsync
        System.out.println("  completedFuture: " + immediate.get());
        System.out.println();

        // =========================================================
        // 2. TRANSFORMING — thenApply, thenAccept, thenRun
        // =========================================================
        System.out.println("--- 2. Transforming ---");

        // thenApply — transform the result (like map for Optional)
        String result1 = CompletableFuture.supplyAsync(() -> "hello")
                .thenApply(String::toUpperCase)        // "hello" -> "HELLO"
                .thenApply(s -> s + " WORLD!")         // "HELLO" -> "HELLO WORLD!"
                .get();
        System.out.println("  thenApply chain: " + result1);

        // thenAccept — consume the result (returns CompletableFuture<Void>)
        CompletableFuture.supplyAsync(() -> "Consumed value")
                .thenAccept(s -> System.out.println("  thenAccept: " + s))
                .get();

        // thenRun — run action after completion (no access to result)
        CompletableFuture.supplyAsync(() -> "ignored")
                .thenRun(() -> System.out.println("  thenRun: Previous stage done!"))
                .get();
        System.out.println();

        // =========================================================
        // 3. COMPOSING — thenCompose (flatMap for futures)
        // =========================================================
        System.out.println("--- 3. Composing (thenCompose) ---");

        // thenCompose chains futures that depend on previous results.
        // Like flatMap — avoids CompletableFuture<CompletableFuture<T>>

        // Pipeline: fetch user name -> fetch their rating
        double rating = fetchUserName(42)
                .thenCompose(name -> {
                    System.out.println("  Got user: " + name);
                    return fetchUserRating(name); // Returns CompletableFuture<Double>
                })
                .get();
        System.out.println("  User rating: " + rating);

        // Contrast with thenApply (would give CompletableFuture<CompletableFuture<Double>>)
        // thenCompose "flattens" the nested future automatically
        System.out.println();

        // =========================================================
        // 4. COMBINING — thenCombine, allOf, anyOf
        // =========================================================
        System.out.println("--- 4. Combining ---");

        // thenCombine — combine results of TWO independent futures
        CompletableFuture<String> nameFuture = fetchUserName(1);
        CompletableFuture<String> emailFuture = fetchUserEmail("alice");

        String combined = nameFuture.thenCombine(emailFuture,
                (name, email) -> name + " (" + email + ")")
                .get();
        System.out.println("  thenCombine: " + combined);

        // allOf — wait for ALL futures to complete (returns Void)
        System.out.println("  allOf — waiting for 3 parallel tasks:");
        long start = System.currentTimeMillis();

        CompletableFuture<String> f1 = CompletableFuture.supplyAsync(() -> { sleep(200); return "A"; });
        CompletableFuture<String> f2 = CompletableFuture.supplyAsync(() -> { sleep(300); return "B"; });
        CompletableFuture<String> f3 = CompletableFuture.supplyAsync(() -> { sleep(100); return "C"; });

        // allOf returns CompletableFuture<Void>, so we need to collect results manually
        CompletableFuture<Void> allDone = CompletableFuture.allOf(f1, f2, f3);
        allDone.get();

        // Now all are complete — collect results
        List<String> results = List.of(f1.get(), f2.get(), f3.get());
        long elapsed = System.currentTimeMillis() - start;
        System.out.println("  Results: " + results + " in ~" + elapsed + "ms (parallel!)");

        // anyOf — returns as soon as ANY future completes
        CompletableFuture<Object> anyDone = CompletableFuture.anyOf(
                CompletableFuture.supplyAsync(() -> { sleep(300); return "Slow"; }),
                CompletableFuture.supplyAsync(() -> { sleep(100); return "Fast"; }),
                CompletableFuture.supplyAsync(() -> { sleep(200); return "Medium"; })
        );
        System.out.println("  anyOf (first to finish): " + anyDone.get());
        System.out.println();

        // =========================================================
        // 5. EXCEPTION HANDLING
        // =========================================================
        System.out.println("--- 5. Exception Handling ---");

        // exceptionally — recover from exceptions (like catch)
        String recovered = failingService()
                .exceptionally(ex -> {
                    System.out.println("  exceptionally caught: " + ex.getMessage());
                    return -1; // Fallback value
                })
                .thenApply(v -> "Final: " + v)
                .get();
        System.out.println("  " + recovered);

        // handle — access both result AND exception (like try-finally)
        String handled = CompletableFuture.supplyAsync(() -> {
                    if (true) throw new RuntimeException("Oops!");
                    return "never";
                })
                .handle((result, ex) -> {
                    if (ex != null) return "Handled error: " + ex.getMessage();
                    return "Got: " + result;
                })
                .get();
        System.out.println("  handle: " + handled);

        // whenComplete — observe result/exception without transforming
        CompletableFuture.supplyAsync(() -> "Observable")
                .whenComplete((result, ex) -> {
                    if (ex != null) System.out.println("  whenComplete error: " + ex);
                    else System.out.println("  whenComplete: " + result);
                })
                .get();
        System.out.println();

        // =========================================================
        // 6. PRACTICAL PATTERN — Parallel Fan-Out/Fan-In
        // =========================================================
        System.out.println("--- 6. Fan-Out/Fan-In Pattern ---");

        // Fetch multiple resources in parallel, combine results
        List<Integer> userIds = List.of(1, 2, 3, 4, 5);

        List<CompletableFuture<String>> userFutures = userIds.stream()
                .map(id -> fetchUserName(id)
                        .thenCombine(fetchUserEmail("user" + id),
                                (name, email) -> name + " <" + email + ">"))
                .toList();

        // Wait for all and collect
        List<String> users = userFutures.stream()
                .map(CompletableFuture::join) // join() is like get() but unchecked exception
                .toList();
        System.out.println("  Parallel fetch results:");
        users.forEach(u -> System.out.println("    " + u));
        System.out.println();

        // =========================================================
        // 7. TIMEOUTS (Java 9+)
        // =========================================================
        System.out.println("--- 7. Timeouts (Java 9+) ---");

        // orTimeout — fails with TimeoutException if not completed in time
        try {
            CompletableFuture.supplyAsync(() -> { sleep(5000); return "slow"; })
                    .orTimeout(100, TimeUnit.MILLISECONDS)
                    .get();
        } catch (ExecutionException e) {
            System.out.println("  orTimeout: " + e.getCause().getClass().getSimpleName());
        }

        // completeOnTimeout — uses fallback value instead of throwing
        String timeoutResult = CompletableFuture.supplyAsync(() -> { sleep(5000); return "slow"; })
                .completeOnTimeout("fallback", 100, TimeUnit.MILLISECONDS)
                .get();
        System.out.println("  completeOnTimeout: " + timeoutResult);
        System.out.println();

        // =========================================================
        // 8. EXPLICIT COMPLETION & CANCELLATION
        // =========================================================
        System.out.println("--- 8. Explicit Completion & Cancellation ---");

        // complete() — manually set a result
        CompletableFuture<String> manual = new CompletableFuture<>();
        new Thread(() -> {
            sleep(50);
            manual.complete("Manually completed!"); // First call wins
        }).start();
        System.out.println("  manual.get(): " + manual.get());

        // completeExceptionally — manually set an error
        CompletableFuture<String> failManual = new CompletableFuture<>();
        failManual.completeExceptionally(new RuntimeException("Manual failure"));
        failManual.exceptionally(ex -> "Recovered: " + ex.getMessage())
                .thenAccept(v -> System.out.println("  completeExceptionally: " + v));

        // cancel — cancel with interruption
        CompletableFuture<String> cancellable = CompletableFuture.supplyAsync(() -> {
            sleep(5000);
            return "done";
        });
        cancellable.cancel(true);
        System.out.println("  Cancelled? " + cancellable.isCancelled());
        System.out.println();

        // =========================================================
        // 9. get() vs join()
        // =========================================================
        System.out.println("--- 9. get() vs join() ---");
        System.out.println("""
          get():
            - Throws checked exceptions (ExecutionException, InterruptedException)
            - Must be caught or declared
            - Use in code that already handles checked exceptions

          join():
            - Throws unchecked CompletionException
            - Cleaner in stream pipelines and lambdas
            - Preferred in most cases

          Both block the calling thread until the result is available.
        """);
    }

    static void sleep(long millis) {
        try { Thread.sleep(millis); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
