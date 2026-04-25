package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: Threading & Concurrency
 * ============================================================
 */
public class ConcurrencyQA {

    /* ============================================================
     * Q1: synchronized vs ReentrantLock — when does Lock win?
     * ============================================================
     *
     * CORE DISTINCTION:
     *   synchronized  — intrinsic lock, built into every Object. Simple syntax,
     *                   JVM handles acquisition/release, fully reentrant.
     *   ReentrantLock — explicit Lock in java.util.concurrent.locks.
     *                   More features, more responsibility (must unlock manually).
     *
     * USE ReentrantLock WHEN YOU NEED:
     *   1. tryLock() — non-blocking or timed acquisition (avoids deadlock).
     *   2. lockInterruptibly() — thread can be interrupted while waiting.
     *   3. Fairness — new ReentrantLock(true) serves waiters FIFO.
     *      (Default is unfair for throughput.)
     *   4. Multiple Conditions — producer-consumer with separate notFull/notEmpty.
     *   5. Lock across methods or in an order that doesn't nest cleanly.
     *
     * USE synchronized WHEN:
     *   - You just need mutual exclusion inside one method/block.
     *   - You want less code and no risk of forgetting to unlock.
     *   - You're okay without tryLock/interruptibility.
     *
     * THE MUST-DO PATTERN FOR ReentrantLock:
     *   lock.lock();
     *   try {
     *       // critical section
     *   } finally {
     *       lock.unlock();    // ALWAYS in finally — or a throw leaks the lock.
     *   }
     *
     * SINCE JAVA 15+:
     *   JVM biased-locking is removed. Uncontended synchronized is still
     *   very fast (thin locks). The performance gap vs ReentrantLock has
     *   narrowed dramatically — pick based on feature needs, not speed.
     *
     * COMMON PITFALLS:
     *   - Forgetting finally → unlock skipped on exception → permanent deadlock.
     *   - Mixing synchronized and ReentrantLock on the same data → bugs.
     *
     * ONE-LINER TAKEAWAY:
     *   synchronized is simpler and safer; ReentrantLock gives you tryLock,
     *   interruptibility, fairness, and multiple conditions. Pick by features needed.
     */

    /* ============================================================
     * Q2: volatile vs AtomicInteger — visibility vs atomicity
     * ============================================================
     *
     * CORE DISTINCTION:
     *   volatile — guarantees VISIBILITY: reads always see the most recent
     *              write by any thread. Does NOT guarantee atomicity for
     *              read-modify-write (like i++).
     *   Atomic*  — wraps a volatile field with CAS-based atomic operations.
     *              Guarantees BOTH visibility AND atomic increment/update.
     *
     * WHY volatile ISN'T ENOUGH FOR i++:
     *   i++ is actually: read i → compute i+1 → write i. Three separate ops.
     *   Two threads can both read 5, both write 6, and you've lost an increment.
     *   AtomicInteger.incrementAndGet() uses CAS to make it atomic.
     *
     * DECISION TABLE:
     *   Scenario                               | Use
     *   -------------------------------------- | -------------------------
     *   flag toggle (running = false)          | volatile
     *   publish an immutable object reference  | volatile
     *   counter / statistics                   | AtomicInteger / LongAdder
     *   compare-and-swap pattern               | AtomicReference
     *   high-contention counter                | LongAdder (striped)
     *
     * MEMORY MODEL NOTE:
     *   volatile also acts as a happens-before barrier: a write to a
     *   volatile field happens-before every subsequent read. This is how
     *   the "safe publication" idiom works.
     *
     * COMMON PITFALLS:
     *   - volatile int counter; counter++; → BROKEN, not atomic.
     *   - Using AtomicReference.set() for "atomic" updates that actually
     *     need compareAndSet (otherwise you overwrite concurrent updates).
     *   - LongAdder is faster than AtomicLong under contention but doesn't
     *     give a perfectly-consistent snapshot — use sum() once at the end.
     *
     * ONE-LINER TAKEAWAY:
     *   volatile = visibility only (flags, references). Atomic = visibility
     *   + atomic read-modify-write (counters, CAS patterns).
     */

    /* ============================================================
     * Q3: wait/notify vs Condition vs CountDownLatch
     * ============================================================
     *
     * wait/notify (legacy, Object methods):
     *   - Must be called while holding the object's intrinsic lock.
     *   - wait() releases lock and suspends. notify()/notifyAll() wakes waiter(s).
     *   - ALWAYS wait in a while-loop (spurious wakeups).
     *   - One condition per lock → coarse. One notifyAll wakes everyone.
     *
     * Condition (java.util.concurrent.locks.Condition):
     *   - Obtained from a Lock via lock.newCondition().
     *   - Multiple Conditions per Lock → fine-grained signaling.
     *     (Classic use: BlockingQueue with separate notFull/notEmpty.)
     *
     * CountDownLatch:
     *   - One-shot barrier. Latch starts at N, threads await() until
     *     countDown() has been called N times.
     *   - Cannot be reset. Use CyclicBarrier for reusable barriers.
     *
     * DECISION TABLE:
     *   Scenario                                  | Use
     *   ----------------------------------------- | --------------------
     *   "wait until this condition becomes true"  | Condition.await()
     *   "wait for N tasks to finish"              | CountDownLatch
     *   "N threads all meet at a point, repeat"   | CyclicBarrier
     *   "producer-consumer queue"                 | BlockingQueue (don't
     *                                             |  roll your own)
     *   "semaphore / resource pool"               | Semaphore
     *
     * THE ALWAYS-IN-A-LOOP RULE:
     *   synchronized (lock) {
     *       while (!conditionMet) {     // NOT `if`
     *           lock.wait();
     *       }
     *       // act
     *   }
     *   Why: spurious wakeups, and notifyAll can wake multiple waiters
     *   when only one can proceed.
     *
     * ONE-LINER TAKEAWAY:
     *   Prefer j.u.c. synchronizers (CountDownLatch, CyclicBarrier, Semaphore)
     *   over raw wait/notify. Reach for Condition when you need fine-grained
     *   signaling under an explicit Lock.
     */

    /* ============================================================
     * Q4: Runnable vs Callable vs CompletableFuture
     * ============================================================
     *
     * Runnable:
     *   - `void run()`. Can't return a value. Can't throw checked exceptions.
     *   - Submit to ExecutorService → returns Future<?> (no value).
     *
     * Callable<V>:
     *   - `V call() throws Exception`. Returns a value. Can throw.
     *   - Submit to ExecutorService → returns Future<V>.
     *   - Future.get() blocks until done; can throw ExecutionException.
     *
     * CompletableFuture<V>:
     *   - Explicitly asynchronous. Composable with thenApply / thenCompose /
     *     thenCombine / allOf / anyOf. Non-blocking pipelines.
     *   - Can be completed manually (complete, completeExceptionally).
     *   - Ships with error recovery (exceptionally, handle).
     *
     * DECISION RULES:
     *   - Fire-and-forget task → Runnable.
     *   - Single result I want to wait for → Callable + Future.
     *   - Chain of async steps, or multiple parallel results → CompletableFuture.
     *   - Really elaborate dataflow → Reactive Streams (Reactor/RxJava).
     *
     * WHY Future IS OFTEN INADEQUATE:
     *   Future only gives you `get()` (blocking) and `isDone()` (polling).
     *   No composition, no callbacks, no timeout until Java 9's `orTimeout`.
     *   CompletableFuture fixes this.
     *
     * COMMON PITFALLS:
     *   - Future.get() without a timeout → deadlock risk.
     *   - Not handling ExecutionException → swallowing the real cause.
     *     e.getCause() is the original exception.
     *   - CompletableFuture default executor is ForkJoinPool.commonPool() —
     *     shared across the JVM. For blocking tasks, pass your own executor.
     *
     * ONE-LINER TAKEAWAY:
     *   Runnable = no result. Callable = result + check. CompletableFuture =
     *   composable async pipelines. Always use your own executor for blocking work.
     */

    /* ============================================================
     * Q5: Future.get() vs join() vs getNow()
     * ============================================================
     *
     * future.get():
     *   - Blocks until complete. Throws CHECKED exceptions:
     *     InterruptedException and ExecutionException.
     *   - Available on every Future.
     *
     * future.join():  (CompletableFuture only)
     *   - Blocks until complete. Throws UNCHECKED CompletionException
     *     (wraps the real cause). No InterruptedException.
     *   - Great for stream pipelines where checked exceptions are painful:
     *       futures.stream().map(CompletableFuture::join).toList();
     *
     * future.getNow(default):  (CompletableFuture only)
     *   - Non-blocking. Returns the result if already done, else `default`.
     *   - Great for "best effort" reads.
     *
     * DECISION RULES:
     *   - In a lambda/stream → join (avoids try/catch boilerplate).
     *   - With a timeout → get(timeout, unit).
     *   - Checking without blocking → getNow or isDone.
     *
     * COMMON PITFALLS:
     *   - InterruptedException thrown by get() must be rethrown or the
     *     thread interrupt flag must be restored:
     *       Thread.currentThread().interrupt();
     *   - join() wrapping the exception in CompletionException — unwrap with
     *     ex.getCause() when logging.
     *
     * ONE-LINER TAKEAWAY:
     *   get() throws checked exceptions; join() throws unchecked (nicer in
     *   lambdas); getNow() doesn't block at all.
     */

    /* ============================================================
     * Q6: Virtual threads — when do they NOT help?
     * ============================================================
     *
     * CORE MODEL:
     *   Virtual threads are LIGHTWEIGHT threads (kilobytes each) scheduled
     *   onto a small pool of OS carrier threads by the JVM. When a virtual
     *   thread blocks on I/O, the JVM UNMOUNTS it from its carrier so another
     *   virtual thread can run — you can have millions of them.
     *
     * VIRTUAL THREADS SHINE FOR:
     *   - I/O-bound workloads (HTTP calls, DB queries, file I/O).
     *   - Thread-per-request servers that used to need reactive frameworks.
     *   - Replacing bounded thread pools where queue buildup was the bottleneck.
     *
     * VIRTUAL THREADS DO NOT HELP (or actively hurt) FOR:
     *   1. CPU-BOUND WORK
     *      You still have only N CPU cores. Creating 10,000 virtual threads
     *      for matrix multiplication just adds scheduling overhead. Use a
     *      fixed thread pool sized to cores.
     *
     *   2. PINNING ON `synchronized`
     *      If a virtual thread enters a synchronized block and then blocks
     *      inside it (e.g., I/O), it gets PINNED to its carrier — defeating
     *      the whole point. Fix: use ReentrantLock instead of synchronized
     *      around I/O. (Java 21 detects this with -Djdk.tracePinnedThreads.)
     *      Java 24+ removes most pinning from synchronized, but not all.
     *
     *   3. NATIVE CALLS (JNI) also pin.
     *
     *   4. ThreadLocal HEAVY CODE
     *      ThreadLocal was designed for ~hundreds of threads. Millions of
     *      virtual threads × several ThreadLocals = memory blow-up.
     *      Use ScopedValue (Java 21 preview) instead for carrier-free context.
     *
     * DECISION RULES:
     *   - Thread-per-request web server with blocking I/O → virtual threads.
     *   - Heavy compute, fixed parallelism → platform thread pool.
     *   - Mixed I/O + synchronized locks → audit for pinning.
     *
     * COMMON PITFALLS:
     *   - `new Thread(...)` is still a platform thread.
     *     Use `Thread.ofVirtual().start(...)` or Executors.newVirtualThreadPerTaskExecutor().
     *   - Sizing a virtual-thread executor — don't. It's unbounded on purpose.
     *
     * ONE-LINER TAKEAWAY:
     *   Virtual threads are for I/O, not CPU. Watch out for pinning on
     *   synchronized, and replace heavy ThreadLocals with ScopedValue.
     */

    /* ============================================================
     * Q7: Deadlock — detection, prevention, lock ordering
     * ============================================================
     *
     * THE FOUR CONDITIONS (all must hold for deadlock):
     *   1. Mutual exclusion (locks are exclusive).
     *   2. Hold-and-wait (thread holds one lock while waiting for another).
     *   3. No preemption (can't force release).
     *   4. Circular wait (A→B, B→A).
     *
     * CLASSIC DEADLOCK:
     *   Thread 1: synchronized(a) { synchronized(b) { ... } }
     *   Thread 2: synchronized(b) { synchronized(a) { ... } }
     *   Different order → cycle → deadlock.
     *
     * PREVENTION STRATEGIES:
     *   1. LOCK ORDERING
     *      Always acquire locks in a consistent global order. If you need
     *      both a and b, always lock the one with the smaller System.identityHashCode
     *      first. Breaks circular wait.
     *
     *   2. TRY-LOCK WITH BACKOFF
     *      lock.tryLock(timeout) — if you can't get the second lock, release
     *      the first and retry. Breaks hold-and-wait.
     *
     *   3. FEWER LOCKS
     *      Replace two locks with one coarser lock, or with a lock-free
     *      structure (ConcurrentHashMap, AtomicReference).
     *
     *   4. NO NESTED LOCKS
     *      Do the locked work in stages — never call out to user code while
     *      holding a lock.
     *
     * DETECTION IN A RUNNING JVM:
     *   - jstack <pid> — prints stack traces and marks deadlocks explicitly
     *     ("Found one Java-level deadlock").
     *   - jconsole / VisualVM — Threads tab has a "Detect Deadlock" button.
     *   - ThreadMXBean.findDeadlockedThreads() — programmatic detection.
     *
     * COMMON PITFALLS:
     *   - Calling an overridable method (or a listener callback) inside a
     *     synchronized block — subclass/listener may lock something else
     *     and cause deadlock. This is "lock alien" anti-pattern.
     *   - Holding a lock across a blocking I/O call.
     *
     * ONE-LINER TAKEAWAY:
     *   Break any one of the four conditions — usually via consistent lock
     *   ordering or tryLock with backoff — and deadlocks go away.
     */

    /* ============================================================
     * Q8: ThreadLocal — leaks, virtual thread caveats
     * ============================================================
     *
     * WHAT IT DOES:
     *   Each thread gets its own copy of the variable. Commonly used for
     *   per-request state (user, locale, DB transaction) without passing it
     *   through every method.
     *
     * THE LEAK PROBLEM:
     *   ThreadLocal entries live in the Thread object itself. In a thread
     *   pool, threads live forever → ThreadLocal values live forever →
     *   memory leak.
     *   Fix: always call threadLocal.remove() in a finally block at the
     *   end of the request/task.
     *
     *   try {
     *       threadLocal.set(userContext);
     *       // ...
     *   } finally {
     *       threadLocal.remove();
     *   }
     *
     * THE CLASSLOADER LEAK PROBLEM:
     *   In app servers (Tomcat), a ThreadLocal holding a reference to a
     *   class loaded by your webapp's classloader prevents the classloader
     *   from being unloaded when your webapp is redeployed. Leads to
     *   "PermGen / Metaspace full" after a few redeploys.
     *
     * VIRTUAL THREAD CAVEAT:
     *   Virtual threads support ThreadLocal, but creating millions of them
     *   × several ThreadLocal values each = memory blowup. Java 21 previews
     *   ScopedValue which uses structured inheritance and is cheaper:
     *
     *     static final ScopedValue<User> CURRENT_USER = ScopedValue.newInstance();
     *     ScopedValue.where(CURRENT_USER, user).run(() -> doWork());
     *     // Inside doWork: CURRENT_USER.get() returns the user.
     *
     * COMMON PITFALLS:
     *   - InheritableThreadLocal copies value to child threads — surprising
     *     lifetime if child outlives parent.
     *   - Forgetting remove() in pool threads → pollution between requests.
     *
     * ONE-LINER TAKEAWAY:
     *   ThreadLocal leaks in thread pools if you forget remove(). For
     *   virtual-thread-heavy code, prefer ScopedValue (Java 21+).
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: Concurrency");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1. synchronized vs ReentrantLock
            Q2. volatile vs AtomicInteger
            Q3. wait/notify vs Condition vs CountDownLatch
            Q4. Runnable vs Callable vs CompletableFuture
            Q5. Future.get() vs join() vs getNow()
            Q6. Virtual threads — when they DON'T help (pinning, ThreadLocal)
            Q7. Deadlock — detection and prevention
            Q8. ThreadLocal — leaks and virtual thread caveats
        """);
    }
}
