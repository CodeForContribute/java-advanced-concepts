package com.advanced._37_structured_concurrency;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ============================================================
 * TOPIC: Structured Concurrency — Java 21 (Preview → Stable in 21)
 * ============================================================
 *
 * THEORY:
 * -------
 * Structured concurrency treats multiple concurrent tasks running
 * in a subtask tree as a SINGLE UNIT of work. This mirrors the
 * "structured programming" principle applied to concurrency.
 *
 * THE PROBLEM WITH UNSTRUCTURED CONCURRENCY:
 *   ExecutorService forks tasks, but nothing guarantees they are
 *   all joined before the calling method returns. This leads to:
 *     - Thread leaks (tasks outlive their logical scope)
 *     - Hard-to-track cancellation (must plumb CancellationTokens manually)
 *     - Confusing stack traces (tasks appear with no calling context)
 *     - Error handling scattered across callbacks/futures
 *
 * STRUCTURED CONCURRENCY GUARANTEE:
 *   When a scope exits (normally or via exception), ALL subtasks
 *   are either finished or cancelled. No task outlives the scope.
 *
 * KEY CLASSES (java.util.concurrent):
 * ┌──────────────────────────────┬──────────────────────────────────────────┐
 * │ Class                        │ Behaviour                                │
 * ├──────────────────────────────┼──────────────────────────────────────────┤
 * │ StructuredTaskScope<T>       │ Base scope; fork subtasks, join all       │
 * │ ShutdownOnFailure            │ Cancel remaining tasks if any one fails   │
 * │ ShutdownOnSuccess<T>         │ Cancel remaining tasks once one succeeds  │
 * │ ScopedValue<T>               │ Immutable, thread-local-like value that   │
 * │                              │ flows automatically into subtasks         │
 * └──────────────────────────────┴──────────────────────────────────────────┘
 *
 * RELATIONSHIP TO VIRTUAL THREADS:
 *   Structured concurrency pairs naturally with virtual threads.
 *   StructuredTaskScope uses virtual threads by default for subtasks,
 *   so forking thousands of subtasks is cheap.
 *
 * Key concepts covered:
 *   1. StructuredTaskScope basics (fork + join)
 *   2. ShutdownOnFailure — fail-fast semantics
 *   3. ShutdownOnSuccess — race for first result
 *   4. Nested scopes
 *   5. ScopedValues (replacing InheritableThreadLocal)
 *   6. Timeout on scope
 *   7. Comparison: unstructured vs structured
 * ============================================================
 */
public class StructuredConcurrencyDemo {

    // =========================================================
    // SIMULATED SERVICES (with artificial latency)
    // =========================================================

    record UserProfile(String userId, String name, String email) {}
    record UserOrders(String userId, List<String> orders) {}
    record UserDashboard(UserProfile profile, UserOrders orders) {}

    static UserProfile fetchProfile(String userId) throws InterruptedException {
        Thread.sleep(100); // Simulate network call
        if (userId.equals("bad")) throw new RuntimeException("Profile service down!");
        return new UserProfile(userId, "Alice Smith", "alice@example.com");
    }

    static UserOrders fetchOrders(String userId) throws InterruptedException {
        Thread.sleep(150); // Simulate network call
        return new UserOrders(userId, List.of("ORD-001", "ORD-002", "ORD-003"));
    }

    static String fetchFromNode(String node) throws InterruptedException {
        int ms = node.equals("fast") ? 50 : 300;
        Thread.sleep(ms);
        if (node.equals("broken")) throw new RuntimeException("Node " + node + " failed");
        return "Data from " + node + " (latency=" + ms + "ms)";
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  STRUCTURED CONCURRENCY (Java 21)");
        System.out.println("====================================\n");

        try {
            demo1_basicScope();
            demo2_shutdownOnFailure();
            demo3_shutdownOnFailureError();
            demo4_shutdownOnSuccess();
            demo5_nestedScopes();
            demo6_timeout();
            demo7_scopedValues();
            demo8_vsUnstructured();
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage());
        }
    }

    // =========================================================
    // 1. BASIC StructuredTaskScope
    // =========================================================
    static void demo1_basicScope() throws Exception {
        System.out.println("--- 1. Basic StructuredTaskScope ---");

        Instant start = Instant.now();

        // Base scope: fork tasks, wait for ALL to finish
        try (var scope = new StructuredTaskScope<Object>()) {

            // fork() submits a subtask (runs on a virtual thread)
            StructuredTaskScope.Subtask<UserProfile> profileTask =
                scope.fork(() -> fetchProfile("u42"));

            StructuredTaskScope.Subtask<UserOrders> ordersTask =
                scope.fork(() -> fetchOrders("u42"));

            // join() blocks until ALL forked tasks complete (or scope shuts down)
            scope.join();

            // After join(), subtasks are guaranteed done — safe to read results
            UserProfile profile = profileTask.get();
            UserOrders orders   = ordersTask.get();

            Duration elapsed = Duration.between(start, Instant.now());
            System.out.println("  Profile: " + profile.name() + " <" + profile.email() + ">");
            System.out.println("  Orders : " + orders.orders());
            System.out.printf("  Elapsed: %dms (ran concurrently, not %dms sequentially)%n",
                elapsed.toMillis(), 100 + 150);
        }
        System.out.println();
    }

    // =========================================================
    // 2. ShutdownOnFailure — fail-fast: any failure cancels the rest
    // =========================================================
    static void demo2_shutdownOnFailure() throws Exception {
        System.out.println("--- 2. ShutdownOnFailure (success case) ---");

        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

            var profileTask = scope.fork(() -> fetchProfile("u99"));
            var ordersTask  = scope.fork(() -> fetchOrders("u99"));

            scope.join()
                 .throwIfFailed(); // Throws if ANY task failed

            // throwIfFailed() passed — both succeeded
            UserDashboard dashboard = new UserDashboard(profileTask.get(), ordersTask.get());
            System.out.println("  Dashboard built for: " + dashboard.profile().name());
            System.out.println("  Orders: " + dashboard.orders().orders());
        }
        System.out.println();
    }

    // =========================================================
    // 3. ShutdownOnFailure — error case
    // =========================================================
    static void demo3_shutdownOnFailureError() {
        System.out.println("--- 3. ShutdownOnFailure (failure case) ---");

        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

            var profileTask = scope.fork(() -> fetchProfile("bad")); // WILL FAIL
            var ordersTask  = scope.fork(() -> fetchOrders("bad"));  // Will be cancelled

            scope.join().throwIfFailed(); // Should throw

            // Never reached
            System.out.println("  (should not print)");

        } catch (ExecutionException e) {
            // ExecutionException wraps the subtask's exception
            System.out.println("  Caught: " + e.getCause().getMessage());
            System.out.println("  [ShutdownOnFailure cancelled remaining tasks automatically]");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println();
    }

    // =========================================================
    // 4. ShutdownOnSuccess — race: first result wins, rest cancelled
    // =========================================================
    static void demo4_shutdownOnSuccess() throws Exception {
        System.out.println("--- 4. ShutdownOnSuccess (first-wins race) ---");

        Instant start = Instant.now();

        try (var scope = new StructuredTaskScope.ShutdownOnSuccess<String>()) {

            // Fork several competing tasks — the FASTEST one wins
            scope.fork(() -> fetchFromNode("slow"));
            scope.fork(() -> fetchFromNode("fast"));   // fastest — wins
            scope.fork(() -> fetchFromNode("broken")); // would fail, but gets cancelled

            scope.join(); // Returns when first success (or all fail)

            String result = scope.result(); // Winner's result
            long ms = Duration.between(start, Instant.now()).toMillis();

            System.out.println("  Winner: " + result);
            System.out.printf("  Elapsed: %dms (returned as soon as first completed)%n", ms);
        }
        System.out.println();
    }

    // =========================================================
    // 5. NESTED SCOPES
    // =========================================================
    static void demo5_nestedScopes() throws Exception {
        System.out.println("--- 5. Nested Scopes ---");

        // Outer scope fetches two users concurrently.
        // Each user's profile + orders are fetched in their own inner scope.

        try (var outerScope = new StructuredTaskScope.ShutdownOnFailure()) {

            var user1Task = outerScope.fork(() -> {
                // Inner scope for user1's data
                try (var innerScope = new StructuredTaskScope.ShutdownOnFailure()) {
                    var p = innerScope.fork(() -> fetchProfile("u1"));
                    var o = innerScope.fork(() -> fetchOrders("u1"));
                    innerScope.join().throwIfFailed();
                    return new UserDashboard(p.get(), o.get());
                }
            });

            var user2Task = outerScope.fork(() -> {
                // Inner scope for user2's data
                try (var innerScope = new StructuredTaskScope.ShutdownOnFailure()) {
                    var p = innerScope.fork(() -> fetchProfile("u2"));
                    var o = innerScope.fork(() -> fetchOrders("u2"));
                    innerScope.join().throwIfFailed();
                    return new UserDashboard(p.get(), o.get());
                }
            });

            outerScope.join().throwIfFailed();

            System.out.println("  User1: " + user1Task.get().profile().name()
                + " | Orders: " + user1Task.get().orders().orders().size());
            System.out.println("  User2: " + user2Task.get().profile().name()
                + " | Orders: " + user2Task.get().orders().orders().size());
            System.out.println("  [4 concurrent calls total across nested scopes]");
        }
        System.out.println();
    }

    // =========================================================
    // 6. TIMEOUT ON SCOPE
    // =========================================================
    static void demo6_timeout() {
        System.out.println("--- 6. Timeout on Scope ---");

        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

            scope.fork(() -> fetchFromNode("slow")); // 300ms — will time out

            // joinUntil() sets a deadline; if reached, scope shuts down
            scope.joinUntil(Instant.now().plusMillis(120));
            scope.throwIfFailed();

            System.out.println("  (should not reach here)");

        } catch (TimeoutException e) {
            System.out.println("  Timed out as expected — all subtasks cancelled");
        } catch (ExecutionException | InterruptedException e) {
            System.out.println("  Error: " + e.getMessage());
        }
        System.out.println();
    }

    // =========================================================
    // 7. SCOPED VALUES (replacing InheritableThreadLocal)
    // =========================================================
    static void demo7_scopedValues() throws Exception {
        System.out.println("--- 7. ScopedValues ---");

        // ScopedValue is a modern replacement for InheritableThreadLocal.
        // It's:
        //   - Immutable within a scope (can't be set again)
        //   - Automatically inherited by virtual threads forked within scope
        //   - Garbage collected when scope exits (no leaks)

        ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();
        ScopedValue<String> USER_ROLE  = ScopedValue.newInstance();

        // ScopedValue.where(...).run(...) binds the value for the duration of the lambda
        ScopedValue.where(REQUEST_ID, "req-abc-123")
                   .where(USER_ROLE, "admin")
                   .run(() -> {
                       System.out.println("  In scope:");
                       System.out.println("    REQUEST_ID = " + REQUEST_ID.get());
                       System.out.println("    USER_ROLE  = " + USER_ROLE.get());

                       // Virtual threads forked inside the scope inherit these values
                       try (var scope = new StructuredTaskScope<String>()) {
                           var t1 = scope.fork(() -> {
                               // Can read the scoped values — no explicit passing needed!
                               return "Task1 sees request: " + REQUEST_ID.get();
                           });
                           var t2 = scope.fork(() -> {
                               return "Task2 sees role: " + USER_ROLE.get();
                           });
                           scope.join();
                           System.out.println("  Subtask1: " + t1.get());
                           System.out.println("  Subtask2: " + t2.get());
                       } catch (Exception e) {
                           throw new RuntimeException(e);
                       }
                   });

        // Outside the scope — REQUEST_ID is no longer bound
        System.out.println("  Outside scope, REQUEST_ID.isBound(): " + REQUEST_ID.isBound());

        // ScopedValue.where().call() returns a value (like Callable)
        String result = ScopedValue.where(REQUEST_ID, "req-xyz-999").call(() -> {
            return "Computed with " + REQUEST_ID.get();
        });
        System.out.println("  Result from call(): " + result);
        System.out.println();
    }

    // =========================================================
    // 8. COMPARISON: UNSTRUCTURED vs STRUCTURED
    // =========================================================
    static void demo8_vsUnstructured() {
        System.out.println("--- 8. Unstructured vs Structured Concurrency ---");
        System.out.println();

        System.out.println("""
            UNSTRUCTURED (ExecutorService):
            ┌──────────────────────────────────────────────────────────┐
            │  ExecutorService exec = Executors.newFixedThreadPool(2); │
            │  Future<Profile> pf = exec.submit(() -> fetchProfile()); │
            │  Future<Orders>  of = exec.submit(() -> fetchOrders());  │
            │  // Problem 1: fetchProfile() throws?                    │
            │  //   → fetchOrders() keeps running (leak)               │
            │  // Problem 2: calling method returns?                   │
            │  //   → both futures are orphaned unless manually managed │
            │  // Problem 3: timeout/cancel must be coded manually      │
            │  // Problem 4: stack traces lose caller context           │
            │  Profile p = pf.get();  // might hang indefinitely       │
            │  Orders  o = of.get();                                   │
            └──────────────────────────────────────────────────────────┘

            STRUCTURED (StructuredTaskScope):
            ┌──────────────────────────────────────────────────────────┐
            │  try (var scope = new ShutdownOnFailure()) {             │
            │      var pf = scope.fork(() -> fetchProfile());          │
            │      var of = scope.fork(() -> fetchOrders());           │
            │      scope.join().throwIfFailed();                       │
            │      // Guaranteed: both done OR both cancelled          │
            │      // Either way, scope.close() ensures cleanup        │
            │      return new Dashboard(pf.get(), of.get());           │
            │  }                                                       │
            └──────────────────────────────────────────────────────────┘

            BENEFITS OF STRUCTURED:
              ✓ No thread leaks — scope exit guarantees all tasks done/cancelled
              ✓ Automatic cancellation propagation (ShutdownOnFailure)
              ✓ Clear ownership — subtasks belong to their scope
              ✓ Meaningful stack traces — subtasks show their fork site
              ✓ Works naturally with virtual threads (cheap fork)
              ✓ ScopedValues propagate cleanly without InheritableThreadLocal hacks
            """);
    }
}
