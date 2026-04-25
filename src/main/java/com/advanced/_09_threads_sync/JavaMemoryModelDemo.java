package com.advanced._09_threads_sync;

/**
 * ============================================================
 * TOPIC: Java Memory Model (JMM) — happens-before, visibility, publication
 * ============================================================
 *
 * The JMM is the contract between the compiler, the JIT, the CPU, and your
 * code about WHEN one thread's writes become visible to another thread's
 * reads. This file is a tour of the rules senior candidates are expected
 * to know COLD.
 * ============================================================
 */
public class JavaMemoryModelDemo {

    /* ============================================================
     * Q1: Why does a naive shared boolean flag sometimes NEVER stop?
     * ============================================================
     *
     *   class Worker extends Thread {
     *       private boolean stop = false;
     *       public void run() { while (!stop) { ... } }
     *       public void cancel() { stop = true; }
     *   }
     *
     *   Another thread calls cancel(). Worker might loop forever.
     *
     * WHY:
     *   - JIT hoists the read: if (!stop) load once → while (!false).
     *   - CPUs cache values in registers / L1. No cache-coherency guarantee
     *     without a MEMORY BARRIER.
     *   - JMM permits this in the absence of synchronization.
     *
     * FIX:
     *   private volatile boolean stop;
     *   OR acquire/release via synchronized.
     *   OR use AtomicBoolean.
     *
     * ONE-LINER TAKEAWAY:
     *   Data races aren't just "sometimes wrong" — the JIT may optimize away
     *   the read entirely. You need VOLATILE or a lock, not luck.
     */

    /* ============================================================
     * Q2: What does `volatile` actually guarantee?
     * ============================================================
     *
     * THREE THINGS:
     *   1. VISIBILITY: writes to a volatile are published to main memory;
     *      reads go to main memory. No stale register/cache.
     *   2. ATOMICITY of single read/write (even for long/double, which are
     *      otherwise allowed to be non-atomic on 32-bit VMs).
     *   3. ORDERING: a write to volatile v HAPPENS-BEFORE every subsequent
     *      read of v. That extends to all writes BEFORE the volatile write
     *      becoming visible to code AFTER the volatile read.
     *
     * WHAT VOLATILE DOES NOT GIVE YOU:
     *   ATOMICITY OF COMPOUND ACTIONS:  volatile i; i++;  is NOT atomic.
     *   i++ is read-modify-write; two threads can interleave and lose updates.
     *   For counters, use AtomicInteger / LongAdder.
     *
     * USE VOLATILE FOR:
     *   - Stop flags (one writer, many readers).
     *   - Double-checked locking of a lazy field.
     *   - One-way publication of immutable objects.
     *
     * NOT FOR:
     *   - Counters, accumulators — use Atomic*.
     *   - Multi-field invariants — use locks.
     *
     * ONE-LINER TAKEAWAY:
     *   volatile = visibility + ordering for a SINGLE variable. Not atomic
     *   for compound actions. For those, use Atomic* or a lock.
     */

    /* ============================================================
     * Q3: The happens-before (HB) relation — the complete list
     * ============================================================
     *
     * If action A "happens-before" action B, then B sees all effects of A.
     * The JMM defines HB as the transitive closure of these rules:
     *
     *   1. PROGRAM ORDER: within one thread, earlier code HB later code.
     *   2. MONITOR LOCK: unlock of monitor M HB subsequent lock of M.
     *      (includes entering/exiting synchronized blocks)
     *   3. VOLATILE: write of volatile v HB every subsequent read of v.
     *   4. THREAD START: Thread.start() HB any action in the started thread.
     *   5. THREAD JOIN: actions in the thread HB the return of Thread.join().
     *   6. INTERRUPTION: thread.interrupt() HB the interrupted thread
     *      detecting interrupt.
     *   7. FINALIZER: end of constructor HB finalizer start. (Don't use finalizers.)
     *
     * COROLLARIES YOU'LL USE:
     *   - Everything a producer writes BEFORE a volatile=true write is visible
     *     to a consumer that reads volatile=true.
     *   - Anything main thread writes before calling .start() is visible
     *     inside the new thread.
     *   - CountDownLatch.countDown()/await(), Semaphore.release()/acquire(),
     *     BlockingQueue.put()/take() all carry HB.
     *
     * ONE-LINER TAKEAWAY:
     *   HB is a PARTIAL order over memory actions. If there's an HB edge from
     *   A to B, you're safe. If not, you have a race.
     */

    /* ============================================================
     * Q4: Safe publication — the hidden source of bugs
     * ============================================================
     *
     * "Safe publication" = making an object visible to other threads in a
     * fully-constructed state.
     *
     * A new object has fields whose writes happen DURING the constructor.
     * Without proper synchronization, another thread may see the REFERENCE
     * but NOT YET SEE THE FIELDS as written in the constructor — they still
     * look like defaults (0 / null / false).
     *
     * SAFE WAYS TO PUBLISH:
     *   1. Initialize in a STATIC INITIALIZER (JVM guarantees HB).
     *   2. Store in a VOLATILE field / AtomicReference.
     *   3. Store in a field guarded by a LOCK (write + read both locked).
     *   4. Store in a thread-safe collection (ConcurrentHashMap, etc.).
     *
     * FINAL FIELDS — A SPECIAL GIFT:
     *   All FINAL fields written in the constructor are GUARANTEED VISIBLE
     *   to any thread that sees the reference — even via a DATA RACE.
     *   This is why immutable objects (all fields final) are "thread-safe
     *   for free" to publish.
     *
     * UNSAFE PUBLICATION (the classic bug):
     *   // thread A
     *   shared = new Config(host, port);    // field writes may not be visible
     *   // thread B
     *   if (shared != null) use(shared);    // may see reference but port=0 !
     *
     * BROKEN DOUBLE-CHECKED LOCKING (pre-JDK 5):
     *   if (inst == null) { synchronized(this) { if (inst == null) inst = new X(); } }
     *   Without volatile on inst, reader can see inst != null but X still partially constructed.
     *   FIX: `private volatile X inst;`
     *
     * ONE-LINER TAKEAWAY:
     *   Publishing a reference isn't enough — its fields need a memory barrier.
     *   Use volatile / lock / immutable-with-finals.
     */

    /* ============================================================
     * Q5: Reordering — what the compiler & CPU are allowed to do
     * ============================================================
     *
     * Compiler, JIT, and CPU can reorder instructions AS LONG AS THE RESULT
     * OF SINGLE-THREADED execution is unchanged. Across threads, you may
     * observe reorderings.
     *
     * DEKKER-STYLE EXAMPLE:
     *   int x = 0, y = 0; boolean a = false, b = false;
     *
     *   // thread 1                  // thread 2
     *   x = 1;                       y = 1;
     *   a = true;                    b = true;
     *
     *   // observer
     *   if (a && b) println(x + y);  // can print 0 without synchronization!
     *
     * WHY: CPU may buffer stores; a read on another core can observe them
     * out of order.
     *
     * REMEDIES:
     *   - volatile on a and b: adds store-load barriers.
     *   - synchronized block around writes AND reads.
     *   - VarHandle.fullFence() / acquireFence() / releaseFence() (JDK 9+) for
     *     low-level ordering without volatile.
     *
     * ONE-LINER TAKEAWAY:
     *   Without synchronization, reads/writes to different variables across
     *   threads can appear reordered. Volatile / locks / fences create the
     *   ordering you think you're getting.
     */

    // =========================================================
    // DEMO: a safe stop-flag vs an (unsafe) one
    // =========================================================
    private static volatile boolean VOLATILE_STOP = false;
    private static boolean NAIVE_STOP = false;                 // DON'T DO THIS

    /** Illustrative — do not rely on the naive version to stop promptly. */
    public static void main(String[] args) throws InterruptedException {
        System.out.println("====================================");
        System.out.println("  JAVA MEMORY MODEL");
        System.out.println("====================================\n");

        System.out.println("--- Safe stop via volatile ---");
        Thread worker = new Thread(() -> {
            long count = 0;
            while (!VOLATILE_STOP) count++;
            System.out.println("  worker exited after " + count + " iterations");
        });
        worker.start();
        Thread.sleep(50);
        VOLATILE_STOP = true;                                  // HB → worker sees it
        worker.join();

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - "volatile gives visibility + ordering, not atomicity for ++".
            - "final-field safe publication" is why immutable classes are
              the default thread-safe tool.
            - "happens-before" via locks, volatile, start/join, latches, queues.
            - Double-checked locking requires volatile on the cached field —
              this was broken pre-JDK 5.
            - For brand-new code prefer immutable + Atomic*/ConcurrentMap over
              hand-rolled synchronized blocks.
            """);
    }
}
