package com.advanced._10_concurrency;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.LongAdder;

/**
 * ============================================================
 * TOPIC: Advanced Concurrency — ForkJoin, ThreadPoolExecutor, CompletionService, LongAdder
 * ============================================================
 *
 * Extends ConcurrencyDemo with senior-interview material:
 *   1. ForkJoinPool + RecursiveTask — divide and conquer
 *   2. Custom ThreadPoolExecutor — the knobs that matter
 *   3. CompletionService — consume tasks in completion order
 *   4. LongAdder vs AtomicLong — contended counters
 *   5. AQS (AbstractQueuedSynchronizer) — the engine behind locks
 * ============================================================
 */
public class AdvancedConcurrencyDemo {

    // =========================================================
    // 1. FORK-JOIN POOL + RECURSIVE TASK
    // =========================================================
    /*
     * THE MODEL:
     *   Work-stealing pool of #cores workers. Each worker has its own deque.
     *   Idle workers STEAL tasks from the bottom of other workers' deques
     *   (the owner pushes/pops from the top). Maximizes cache locality AND
     *   load balance.
     *
     * RecursiveTask<V>  — returns a value (compute(), sum, etc.)
     * RecursiveAction   — no return value (apply in place)
     *
     * WHEN TO USE:
     *   Divide-and-conquer CPU-bound work where the subtask size is big
     *   enough to amortize fork/join overhead. Threshold ~1000-10000 items
     *   for numeric work.
     *
     * STREAMS SHORTCUT:
     *   Arrays.stream(arr).parallel().sum() runs on the COMMON ForkJoinPool.
     *   Don't submit blocking I/O there — you starve the shared pool.
     *
     * DON'T CALL .join() ON A THREAD THAT'S NOT AN FJPool WORKER:
     *   It blocks that thread. From FJPool workers, join participates in
     *   work-stealing so you don't deadlock yourself.
     */
    static final class SumTask extends RecursiveTask<Long> {
        private static final int THRESHOLD = 10_000;
        private final long[] arr;
        private final int lo, hi;
        SumTask(long[] arr, int lo, int hi) { this.arr = arr; this.lo = lo; this.hi = hi; }

        @Override protected Long compute() {
            if (hi - lo <= THRESHOLD) {
                long s = 0;
                for (int i = lo; i < hi; i++) s += arr[i];
                return s;
            }
            int mid = (lo + hi) >>> 1;
            SumTask left = new SumTask(arr, lo, mid);
            SumTask right = new SumTask(arr, mid, hi);
            left.fork();                                       // async: push to this worker's deque
            long rightResult = right.compute();                // compute this half directly
            return left.join() + rightResult;                  // join = participate in stealing
        }
    }

    // =========================================================
    // 2. CUSTOM ThreadPoolExecutor
    // =========================================================
    /*
     * CONSTRUCTOR KNOBS:
     *   corePoolSize              — threads kept alive even when idle
     *   maximumPoolSize           — total thread cap
     *   keepAliveTime             — idle time before non-core threads exit
     *   workQueue                 — BlockingQueue<Runnable>:
     *      SynchronousQueue       — hand-off; no buffering. Forces new threads on bursts.
     *      LinkedBlockingQueue    — unbounded → maxPoolSize IGNORED (danger: OOM).
     *      ArrayBlockingQueue(N)  — bounded → additional threads spawn up to max,
     *                               then rejection policy kicks in.
     *   threadFactory             — name threads, set daemon, uncaughtExceptionHandler
     *   rejectedExecutionHandler  — AbortPolicy (default), CallerRunsPolicy,
     *                               DiscardPolicy, DiscardOldestPolicy
     *
     * PITFALLS TO CALL OUT:
     *   Executors.newFixedThreadPool(N)  — uses UNBOUNDED LinkedBlockingQueue → OOM.
     *   Executors.newCachedThreadPool() — unbounded thread creation → OOM.
     *   Always construct your own ThreadPoolExecutor with BOUNDED queue and
     *   meaningful threadFactory for ops visibility.
     */
    static ThreadPoolExecutor productionPool(String name) {
        return new ThreadPoolExecutor(
                4, 16,
                60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(128),
                r -> {
                    Thread t = new Thread(r, name + "-" + System.nanoTime());
                    t.setUncaughtExceptionHandler((thread, ex) ->
                            System.out.println("  [uncaught] " + thread.getName() + ": " + ex));
                    return t;
                },
                new ThreadPoolExecutor.CallerRunsPolicy()      // backpressure via the submitter
        );
    }

    // =========================================================
    // 3. CompletionService — consume in COMPLETION order
    // =========================================================
    /*
     * With plain Future<T>[], you don't know which finished first. Looping
     * f.get() in submission order blocks on the slowest task.
     *
     * ExecutorCompletionService<T> wraps an Executor and gives you a blocking
     * queue of FINISHED futures — consume as they complete.
     */
    static void completionServiceDemo() throws Exception {
        System.out.println("\n--- CompletionService (finish order) ---");
        ExecutorService exec = Executors.newFixedThreadPool(4);
        try {
            var cs = new ExecutorCompletionService<Integer>(exec);
            int[] delays = {300, 50, 150, 20};                 // unsorted work
            for (int i = 0; i < delays.length; i++) {
                final int id = i, delay = delays[i];
                cs.submit(() -> { Thread.sleep(delay); return id; });
            }
            for (int i = 0; i < delays.length; i++) {
                Future<Integer> done = cs.take();              // next finished future
                System.out.println("  finished: " + done.get());
            }
        } finally { exec.shutdown(); }
    }

    // =========================================================
    // 4. LongAdder vs AtomicLong
    // =========================================================
    /*
     * AtomicLong uses a single CAS-updated cell. Under heavy contention, every
     * thread fights for the same cache line → ping-pong stalls.
     *
     * LongAdder maintains an ARRAY of per-thread cells (striped). Increment
     * writes to THIS thread's cell (no contention in the common case). sum()
     * walks the cells. Trade: reads are slightly more expensive.
     *
     * USE LongAdder FOR: high-frequency counters (requests, events).
     * USE AtomicLong FOR: sequences where every increment must be exact +
     *                     observable in order (IDs).
     */
    static void longAdderDemo() throws Exception {
        System.out.println("\n--- AtomicLong vs LongAdder under contention ---");
        var atomic = new java.util.concurrent.atomic.AtomicLong();
        var adder  = new LongAdder();
        int threads = 8, iters = 500_000;

        Runnable atomicJob = () -> { for (int i = 0; i < iters; i++) atomic.incrementAndGet(); };
        Runnable adderJob  = () -> { for (int i = 0; i < iters; i++) adder.increment(); };

        long ta = timeAll(threads, atomicJob);
        long tb = timeAll(threads, adderJob);
        System.out.printf("  AtomicLong: %d ms (sum=%d)%n", ta, atomic.get());
        System.out.printf("  LongAdder : %d ms (sum=%d)%n", tb, adder.sum());
    }

    private static long timeAll(int n, Runnable r) throws InterruptedException {
        Thread[] ts = new Thread[n];
        long t0 = System.currentTimeMillis();
        for (int i = 0; i < n; i++) { ts[i] = new Thread(r); ts[i].start(); }
        for (Thread t : ts) t.join();
        return System.currentTimeMillis() - t0;
    }

    // =========================================================
    // 5. AQS — AbstractQueuedSynchronizer (conceptual, no code needed)
    // =========================================================
    /*
     * AQS is the ENGINE behind almost every java.util.concurrent.lock class:
     *   ReentrantLock, ReentrantReadWriteLock, Semaphore, CountDownLatch.
     *
     * IT MAINTAINS:
     *   - A volatile int STATE (meaning is lock-type-specific; e.g., hold count).
     *   - A CLH-style FIFO queue of waiting threads (doubly linked, lock-free enqueue).
     *   - park()/unpark() primitives to suspend/resume threads at low cost.
     *
     * SUBCLASSES OVERRIDE:
     *   tryAcquire(int)   — attempt to take the lock in EXCLUSIVE mode.
     *   tryRelease(int)   — give it back.
     *   tryAcquireShared(int) / tryReleaseShared(int) — shared variants (read lock, latch).
     *
     * ONE-LINER TAKEAWAY:
     *   AQS = atomic state + FIFO wait queue + park/unpark. Implement those
     *   three conceptual methods, get a correct, high-performance lock.
     */

    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  ADVANCED CONCURRENCY");
        System.out.println("====================================");

        // -- ForkJoin --
        System.out.println("\n--- ForkJoin sum of 1..1_000_000 ---");
        long[] arr = new long[1_000_000];
        for (int i = 0; i < arr.length; i++) arr[i] = i + 1L;
        try (ForkJoinPool pool = new ForkJoinPool()) {
            long sum = pool.invoke(new SumTask(arr, 0, arr.length));
            System.out.println("  sum = " + sum);
        }

        // -- Custom pool with CallerRunsPolicy --
        System.out.println("\n--- Production pool (CallerRunsPolicy on overflow) ---");
        ThreadPoolExecutor tpe = productionPool("worker");
        for (int i = 0; i < 6; i++) {
            final int id = i;
            tpe.execute(() -> {
                System.out.println("  task " + id + " on " + Thread.currentThread().getName());
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
            });
        }
        tpe.shutdown();
        tpe.awaitTermination(5, TimeUnit.SECONDS);

        completionServiceDemo();
        longAdderDemo();

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Executors.newFixedThreadPool / newCachedThreadPool have UNBOUNDED
              queues / threads → production footguns. Roll your own TPE.
            - CallerRunsPolicy = natural backpressure: the submitter runs the
              task on overflow, slowing down the producer.
            - LongAdder for hot counters, AtomicLong when every update must be
              observable in strict order.
            - Virtual threads (JDK 21) replace many thread-pool use cases for
              blocking I/O; ForkJoin remains the go-to for CPU parallelism.
            """);
    }
}
