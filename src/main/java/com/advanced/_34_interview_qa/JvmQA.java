package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: JVM Internals & Memory
 * ============================================================
 */
public class JvmQA {

    /* ============================================================
     * Q1: Stack vs Heap vs Metaspace
     * ============================================================
     *
     * STACK (per thread):
     *   - Method call frames: local variables, parameters, return address.
     *   - Primitives and object REFERENCES (not the objects themselves).
     *   - LIFO, very fast (no GC), automatically freed when frame pops.
     *   - Size: ~512KB-1MB per thread. StackOverflowError if too deep.
     *
     * HEAP (shared across threads):
     *   - All objects live here (`new Foo()`).
     *   - Managed by the Garbage Collector.
     *   - Divided into Young Gen (Eden + 2 Survivor spaces) and Old Gen.
     *   - Size: configurable with -Xms (initial) and -Xmx (max).
     *   - OutOfMemoryError: Java heap space if exhausted.
     *
     * METASPACE (shared, off-heap, since Java 8):
     *   - Class metadata (Class objects, method bytecode, constant pool).
     *   - REPLACED PermGen (which was fixed-size and often filled up).
     *   - Grows dynamically by default — cap with -XX:MaxMetaspaceSize.
     *   - OutOfMemoryError: Metaspace if you load too many classes
     *     (common in servers with frequent redeploys).
     *
     * WHERE DOES A STRING LIVE?
     *   - String LITERAL → string pool, which lives in the HEAP (moved from
     *     PermGen to heap in Java 7). Interned and shared.
     *   - `new String("x")` → regular heap object, NOT interned.
     *
     * MENTAL MODEL:
     *   int x = 5;                        // 5 is on the stack (primitive local)
     *   Person p = new Person("Alice");   // 'p' is on the stack (reference),
     *                                     //  the Person object is on the heap.
     *
     * COMMON PITFALLS:
     *   - "Local objects live on the stack" — wrong, the REFERENCE is on the
     *     stack, the object is on the heap. (Escape analysis can sometimes
     *     stack-allocate, but don't count on it.)
     *   - StackOverflowError from infinite recursion vs OOM from deep heap use.
     *
     * ONE-LINER TAKEAWAY:
     *   Stack holds frames & primitives; heap holds objects (GC-managed);
     *   metaspace holds class metadata (off-heap, Java 8+).
     */

    /* ============================================================
     * Q2: Strong / Weak / Soft / Phantom references
     * ============================================================
     *
     * STRONG (default):
     *   Object obj = new Foo();
     *   As long as `obj` is reachable, the Foo CANNOT be GC'd.
     *
     * SOFT (java.lang.ref.SoftReference):
     *   GC collects ONLY when the JVM is low on memory.
     *   USE FOR: memory-sensitive caches that should survive until the
     *   JVM really needs the memory.
     *
     * WEAK (java.lang.ref.WeakReference):
     *   GC collects at the NEXT GC cycle if nothing else references it.
     *   USE FOR: canonicalizing maps, listener registries where you
     *   don't want to prevent GC.
     *
     * PHANTOM (java.lang.ref.PhantomReference):
     *   get() ALWAYS returns null. You register it with a ReferenceQueue
     *   and get notified AFTER the object has been finalized/reclaimed.
     *   USE FOR: pre-mortem cleanup of native resources.
     *   Cleaner (Java 9+) uses phantom references under the hood.
     *
     * WHICH CACHE USES WHICH?
     *   - Guava Cache: configurable — weakKeys, weakValues, softValues.
     *   - WeakHashMap: weak KEYS (values stay until key is collected).
     *   - Caffeine / modern caches: usually weak references + size/time bounds.
     *   - For a "live forever" cache → strong refs, but bound by size.
     *
     * DECISION TABLE:
     *   Need                                     | Reference type
     *   ---------------------------------------- | -----------------
     *   Normal variable                          | Strong
     *   Cache, OK to evict under memory pressure | Soft
     *   Listener/map that shouldn't prevent GC   | Weak
     *   Cleanup hook after object is unreachable | Phantom / Cleaner
     *
     * COMMON PITFALLS:
     *   - Soft references can prevent OOM but they delay it — if your cache
     *     is the root cause, you're just hiding the bug.
     *   - Using a weak reference for hot data → evicted between use and
     *     next access → your "cache" has 0% hit rate.
     *
     * ONE-LINER TAKEAWAY:
     *   Strong = normal. Soft = "evict under memory pressure". Weak =
     *   "evict at next GC". Phantom = "tell me after reclamation".
     */

    /* ============================================================
     * Q3: GC types — Serial / Parallel / G1 / ZGC / Shenandoah
     * ============================================================
     *
     * Serial GC (-XX:+UseSerialGC):
     *   - Single-threaded, stop-the-world for both young and old.
     *   - Simplest, smallest footprint.
     *   - Use for: small heaps (<100MB), single-core, CLI tools.
     *
     * Parallel GC (-XX:+UseParallelGC):
     *   - Multi-threaded, stop-the-world.
     *   - Maximizes THROUGHPUT at the cost of pause time.
     *   - Use for: batch jobs where total time matters, not latency.
     *
     * G1 GC (-XX:+UseG1GC) — DEFAULT since Java 9:
     *   - Heap divided into regions (~2048 of them). GC picks "garbage-first"
     *     regions to clean.
     *   - Mostly concurrent, small stop-the-world phases.
     *   - Target pause time with -XX:MaxGCPauseMillis=200 (soft goal).
     *   - Use for: most server apps. Balanced throughput + latency.
     *
     * ZGC (-XX:+UseZGC):
     *   - Concurrent, sub-millisecond pauses even for TB heaps.
     *   - Uses colored pointers (64-bit).
     *   - Slightly lower throughput than G1.
     *   - Use for: latency-critical apps (trading, low-latency APIs).
     *
     * Shenandoah (-XX:+UseShenandoahGC, Red Hat):
     *   - Similar goals to ZGC. Concurrent compaction.
     *   - Use for: same niche as ZGC; check which is better on your JDK.
     *
     * DECISION TABLE:
     *   Workload                                | GC
     *   --------------------------------------- | ------
     *   Small CLI tool                          | Serial
     *   Batch job, throughput-max               | Parallel
     *   Typical microservice / web API          | G1 (default)
     *   Latency-critical, large heap            | ZGC or Shenandoah
     *   Memory-constrained container            | Serial or G1
     *
     * OBSERVATIONAL FLAGS:
     *   -Xlog:gc*                  → detailed GC logs (Java 9+)
     *   -XX:+PrintCommandLineFlags → see which GC is active
     *   -XX:+HeapDumpOnOutOfMemoryError → auto heap dump on OOM
     *
     * ONE-LINER TAKEAWAY:
     *   Default is G1 and it's right for most apps. Move to ZGC only if
     *   you have measured latency pain from G1 pauses.
     */

    /* ============================================================
     * Q4: Common memory leak patterns in Java
     * ============================================================
     *
     * THE FIVE CLASSIC LEAKS:
     *
     * 1. UNBOUNDED STATIC COLLECTIONS
     *    static Map<String, Session> sessions = new HashMap<>();
     *    Never cleared → grows forever → OOM.
     *    Fix: bounded cache (LRU, TTL). Use Caffeine or Guava.
     *
     * 2. UNCLOSED RESOURCES
     *    Streams, connections, file handles not closed in finally or
     *    try-with-resources. Often no direct OOM but exhausts OS handles.
     *    Fix: try-with-resources everywhere.
     *
     * 3. LISTENERS / CALLBACKS NEVER UNREGISTERED
     *    button.addListener(this);   // 'this' pinned by button forever
     *    Classic in GUI and event-driven code.
     *    Fix: unregister in close/dispose, or use weak listeners.
     *
     * 4. INNER CLASSES HOLDING OUTER INSTANCE
     *    class Outer { class Inner {} }  // Inner holds implicit Outer ref
     *    Commonly leaks via anonymous Runnables/Listeners in Android.
     *    Fix: use STATIC nested classes when the nested doesn't need outer.
     *
     * 5. ThreadLocal IN POOL THREADS
     *    set() without remove() → value lives as long as the thread does
     *    (forever, in a pool) → memory and classloader leaks.
     *    Fix: threadLocal.remove() in finally.
     *
     * HOW TO FIND LEAKS:
     *   1. Reproduce the symptom (-Xmx low to OOM faster).
     *   2. -XX:+HeapDumpOnOutOfMemoryError → get the .hprof file.
     *   3. Open in Eclipse MAT → "Leak Suspects" report.
     *   4. Look for a large dominator: one object retaining most of the heap.
     *   5. Follow "incoming references" to find what's holding it.
     *
     * COMMON PITFALLS:
     *   - Confusing "high memory usage" with "leak". A growing old-gen that
     *     collapses on full GC is normal. A leak is memory that survives
     *     full GC indefinitely.
     *   - Assuming GC will "eventually clean up" references from a static map.
     *     It won't — the static map IS the GC root.
     *
     * ONE-LINER TAKEAWAY:
     *   99% of Java memory leaks are unbounded collections, unclosed
     *   resources, forgotten listeners, or ThreadLocal pollution.
     */

    /* ============================================================
     * Q5: ClassNotFoundException vs NoClassDefFoundError
     * ============================================================
     *
     * CORE DISTINCTION:
     *   ClassNotFoundException — CHECKED exception thrown by explicit
     *     lookups: Class.forName(name), ClassLoader.loadClass(name),
     *     ClassLoader.findSystemClass(name).
     *     Meaning: "I tried to dynamically load this class by name and
     *     couldn't find it."
     *
     *   NoClassDefFoundError — UNCHECKED Error thrown by the JVM when the
     *     linker tries to resolve a class reference that WAS present at
     *     compile time but isn't at runtime — OR when a previously-successful
     *     load has since failed (e.g., static initializer threw).
     *     Meaning: "Code that was compiled against this class can't find
     *     its definition now."
     *
     * COMPARISON TABLE:
     *                          | ClassNotFoundException | NoClassDefFoundError
     *   Type                    | checked Exception      | unchecked Error
     *   Trigger                 | dynamic lookup         | linker / init failure
     *   Typical cause           | missing on classpath   | wrong runtime classpath
     *                          | (dynamic load)         | or static init threw
     *   Recoverable?            | sometimes              | almost never
     *
     * THE NASTY ONE — static initializer failure:
     *   class Foo { static { throw new RuntimeException(); } }
     *   // First use of Foo → ExceptionInInitializerError
     *   // Every subsequent use of Foo → NoClassDefFoundError "Could not
     *   // initialize class Foo" — confusing because the class IS present!
     *
     * COMMON CAUSES:
     *   - Dependency present at compile time but stripped from runtime JAR.
     *   - Wrong classpath ordering — an older version shadows a newer one.
     *   - ServiceLoader trying to load a plugin class not on the app classpath.
     *   - Static init threw a runtime exception somewhere in the class's init.
     *
     * HOW TO DEBUG:
     *   - Check the exact class name in the message (case-sensitive, with $
     *     for inner classes).
     *   - Run with -verbose:class to see which JARs are loading which classes.
     *   - For NoClassDefFoundError, look a few lines EARLIER in the log for
     *     ExceptionInInitializerError — that's the real cause.
     *
     * ONE-LINER TAKEAWAY:
     *   ClassNotFoundException = "I tried to look it up by name". NoClassDefFoundError =
     *   "compile said it exists, runtime disagrees" — usually a classpath mismatch
     *   or a static init that threw.
     */

    /* ============================================================
     * Q6: JIT, tiered compilation, and why first calls are slow
     * ============================================================
     *
     * THE JVM EXECUTION PIPELINE:
     *   1. Class loaded → bytecode lives in metaspace.
     *   2. Methods start executing in the INTERPRETER (slow but immediate).
     *   3. The JVM profiles hot methods (call count, back-branch count).
     *   4. Tier 3 (C1, client compiler) — fast compile, moderate speed.
     *   5. Tier 4 (C2, server compiler) — slow compile, aggressive optimization.
     *   6. If assumptions break (class hierarchy change, type check fails),
     *      the JVM DEOPTIMIZES and falls back to interpreted/C1.
     *
     * WHY FIRST CALLS ARE SLOW ("JVM warm-up"):
     *   - Interpreter is 10-100x slower than JIT-compiled code.
     *   - Profiles must accumulate before JIT kicks in.
     *   - Class loading and verification add overhead.
     *   - First-call latency spike is why benchmarks must WARM UP first
     *     (JMH does this automatically).
     *
     * OPTIMIZATIONS C2 DOES:
     *   - Inlining (short methods get copied into callers).
     *   - Escape analysis (objects that don't escape can be stack-allocated
     *     or even scalar-replaced away entirely).
     *   - Loop unrolling, vectorization.
     *   - Dead code elimination, constant folding.
     *   - Devirtualization (single-implementation virtual call → direct call).
     *
     * WHY DEOPTIMIZATION HAPPENS:
     *   - A new class is loaded that has a different implementation of an
     *     interface C2 thought had only one.
     *   - A runtime check (bounds, null, class cast) fires too often.
     *   - Method now takes a branch that was profiled as "cold".
     *
     * RUNTIME OBSERVATION:
     *   -XX:+PrintCompilation         → logs every JIT compile
     *   -XX:+UnlockDiagnosticVMOptions -XX:+PrintInlining
     *   -XX:+PrintAssembly            → requires hsdis plugin, shows machine code
     *
     * COMMON PITFALLS:
     *   - Micro-benchmarks WITHOUT warm-up → you measure the interpreter.
     *   - Code that runs ONCE (CLI tool, short job) gets little JIT benefit
     *     → consider AOT compilation (GraalVM native-image) for fast startup.
     *   - Overly polymorphic call sites (many impls) block inlining — keep
     *     hot paths monomorphic or bimorphic.
     *
     * ONE-LINER TAKEAWAY:
     *   Java starts interpreted, then JIT-compiles hot methods in tiers.
     *   That's why benchmarks must warm up — and why cold-start latency is
     *   a real concern for short-lived processes.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: JVM Internals");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1. Stack vs heap vs metaspace
            Q2. Strong / weak / soft / phantom references
            Q3. GC types (Serial / Parallel / G1 / ZGC / Shenandoah)
            Q4. Common memory leak patterns
            Q5. ClassNotFoundException vs NoClassDefFoundError
            Q6. JIT, tiered compilation, and JVM warm-up
        """);
    }
}
