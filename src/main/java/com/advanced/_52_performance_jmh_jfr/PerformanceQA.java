package com.advanced._52_performance_jmh_jfr;

/**
 * ============================================================
 * INTERVIEW Q&A: Performance — Benchmarking, Profiling, JVM Tuning
 * ============================================================
 */
public class PerformanceQA {

    /* ============================================================
     * Q1: JMH — why you can't micro-benchmark with System.nanoTime() alone
     * ============================================================
     *
     * WHY NAIVE BENCHMARKS LIE:
     *   long t = System.nanoTime();
     *   for (int i=0; i<1_000_000; i++) { doSomething(i); }
     *   long elapsed = System.nanoTime() - t;
     *
     *   Problems:
     *   - JIT WARMUP: first thousands of iterations run interpreted.
     *   - DEAD CODE ELIMINATION: if result is unused, JIT removes the loop.
     *   - CONSTANT FOLDING: computation on constants happens at compile time.
     *   - LOOP UNROLLING / ON-STACK REPLACEMENT changes measurements mid-run.
     *   - GC pauses, safepoints, biased locking revocations — all skew results.
     *
     * JMH (Java Microbenchmark Harness):
     *   - Forks a fresh JVM per trial.
     *   - Runs WARMUP iterations (discarded).
     *   - Consumes results via Blackhole to prevent DCE.
     *   - Reports mean / p50 / p99 / stdev.
     *
     *   @Benchmark
     *   @BenchmarkMode(Mode.AverageTime)
     *   @OutputTimeUnit(TimeUnit.NANOSECONDS)
     *   @State(Scope.Benchmark)
     *   public long hashCodeBench() { return key.hashCode(); }
     *
     *   Run: mvn clean verify; java -jar target/benchmarks.jar
     *
     * BLACKHOLE + STATE:
     *   - @State(Scope.Benchmark / Thread) holds shared or per-thread data.
     *   - Blackhole.consume(x) tells JIT "x is used" so it can't elide compute.
     *
     * GOTCHAS:
     *   - Branch predictor: same input sequence every iteration → unrealistically fast.
     *     Use varied inputs or @Param.
     *   - Inlining: small methods get inlined into bench method; measurements
     *     may differ from production where the method isn't hot-enough to inline.
     *
     * ONE-LINER TAKEAWAY:
     *   If you're measuring nanoseconds in Java, use JMH or don't bother.
     *   Everything else lies.
     */

    /* ============================================================
     * Q2: JFR + async-profiler — finding real bottlenecks in prod
     * ============================================================
     *
     * JAVA FLIGHT RECORDER (JFR):
     *   Continuous, low-overhead (<2%) profiler + event recorder BUILT INTO
     *   the JVM (free since JDK 11). Captures: CPU samples, allocations,
     *   GC events, thread states, JIT events, lock contention, I/O.
     *
     *   Enable at startup:   -XX:StartFlightRecording=duration=60s,filename=app.jfr
     *   Enable live:         jcmd <pid> JFR.start duration=60s filename=x.jfr
     *   Dump running:        jcmd <pid> JFR.dump filename=x.jfr
     *   View:                JDK Mission Control (JMC), or jfr print, or IntelliJ plugin.
     *
     * ASYNC-PROFILER:
     *   Sampling profiler using AsyncGetCallTrace → avoids safepoint bias
     *   (stock JVM profilers only sample at safepoints, which miss hot loops).
     *   CPU + ALLOC + LOCK + CACHE MISSES.
     *     ./profiler.sh -d 30 -f flame.html <pid>
     *   Output: flamegraph. Width = time spent in that stack.
     *
     * FLAMEGRAPH READING:
     *   Wide plateaus at the top = the actual CPU-burning frames.
     *   Wide tall walls = single chain of many frames (just call depth, not cost).
     *   "Inverted" icicle = aggregate from leaves → show hot LEAF functions.
     *
     * WHEN TO USE WHAT:
     *   Production long-term           → JFR (built-in, safe, always-on capable)
     *   Specific performance debugging → async-profiler flamegraph
     *   Detailed latency breakdown     → distributed tracing (OTel spans)
     *   Micro-method tuning            → JMH
     *
     * ONE-LINER TAKEAWAY:
     *   JFR for always-on prod insight; async-profiler for unbiased CPU
     *   flamegraphs; JMH for designing fast code; don't mix their jobs.
     */

    /* ============================================================
     * Q3: GC tuning — which collector, which knobs
     * ============================================================
     *
     * MODERN HOTSPOT COLLECTORS (JDK 21):
     *
     *   G1 (default since JDK 9)
     *     Region-based, mostly-concurrent, pause targets (MaxGCPauseMillis=200 default).
     *     Good general-purpose. Heaps 4-64 GB. Pauses ~50-200 ms.
     *
     *   ZGC (production since JDK 15)
     *     Concurrent, sub-millisecond pauses, scales to TB heaps.
     *     Flags: -XX:+UseZGC -XX:+ZGenerational (JDK 21 generational mode).
     *     Slight throughput overhead vs G1 (~5-15%). Choose for latency SLOs.
     *
     *   SHENANDOAH (Red Hat)
     *     Similar goals to ZGC; concurrent compaction via forwarding pointers.
     *     -XX:+UseShenandoahGC.
     *
     *   PARALLEL
     *     Stop-the-world throughput-oriented. Best raw throughput, worst pauses.
     *     Use for batch jobs that don't need latency.
     *
     *   EPSILON
     *     No-op GC; crashes when heap full. Use for short-lived tasks / benchmarks.
     *
     * TUNING APPROACH:
     *   1. MEASURE FIRST. Turn on GC logs: -Xlog:gc*:file=gc.log:time,uptime,level,tags
     *   2. Use a tool (GCEasy, gceasy.io) to visualize pause distribution.
     *   3. Right-size HEAP: -Xms == -Xmx to prevent resize pauses.
     *      Headroom for peak allocation; don't set heap = container limit
     *      (leave room for off-heap + metaspace + native).
     *   4. Target pause SLO: switch G1 → ZGC if G1 can't meet it.
     *   5. Allocation rate matters more than heap size. Reduce allocations
     *      (object pools, primitives, streams vs loops) before tuning the collector.
     *
     * DON'T:
     *   - Copy-paste GC flags from stack overflow. Most are outdated.
     *   - Set MaxGCPauseMillis too aggressively on G1 — it causes frequent
     *     short GCs that tank throughput.
     *
     * ONE-LINER TAKEAWAY:
     *   Default G1 is fine for most services. Pick ZGC when you have a hard
     *   p99 latency target. Always MEASURE allocation rate + pauses before tuning.
     */

    /* ============================================================
     * Q4: Allocation, escape analysis, and memory pressure
     * ============================================================
     *
     * ALLOCATION IS CHEAP — BUT NOT FREE:
     *   JVM bump-allocates in TLAB (Thread-Local Allocation Buffer). ~2 ns/obj.
     *   Hot allocation paths still hurt: cache misses, GC pressure, copy cost
     *   on minor GC.
     *
     * ESCAPE ANALYSIS (EA):
     *   JIT determines if an object "escapes" the method. If not, it may:
     *     - SCALAR REPLACE: decompose object into stack locals (zero alloc).
     *     - Eliminate synchronization (biased/stack-local).
     *   Stream().filter().map().sum() can allocate zero in the hot path
     *   thanks to EA + inlining.
     *
     *   WHEN EA FAILS:
     *     - Object published to a field / thread / returned.
     *     - Polymorphism that JIT can't devirtualize.
     *     - Reflection / serialization / some interface megamorphism.
     *
     * REDUCING ALLOCATION HOT PATHS:
     *   - Reuse StringBuilder, ByteBuffer, Object[] array buffers.
     *   - Use primitive collections (Eclipse Collections, Koloboke) when boxing hurts.
     *   - Prefer for-loop + int over Stream.of(...) in the tightest loops.
     *   - Pool large buffers; don't pool small objects (EA handles them).
     *
     * MEMORY SIZING:
     *   An HashMap<Long, Long> entry ~ 60 bytes despite 16 bytes of data. Layout matters.
     *   Use tools: Java Object Layout (JOL) to inspect actual memory:
     *     ClassLayout.parseClass(MyType.class).toPrintable()
     *
     * OFF-HEAP:
     *   ByteBuffer.allocateDirect, Unsafe, Foreign Memory API (JDK 21+).
     *   Avoids GC pressure for huge caches. Don't leak (no GC for you!).
     *
     * ONE-LINER TAKEAWAY:
     *   Escape analysis makes most short-lived allocation free. Hot path
     *   perf issues are usually boxing, bad layout, or excess object churn.
     */

    /* ============================================================
     * Q5: Concurrency performance pitfalls
     * ============================================================
     *
     * AMDAHL'S LAW:
     *   Serial fraction caps speedup. If 10% of work is serial, max speedup
     *   with ∞ cores = 10x. Find the serial section.
     *
     * FALSE SHARING:
     *   Two threads write adjacent fields that happen to sit on the same
     *   CACHE LINE (64 bytes). Each write invalidates the other's line.
     *   Symptom: contention with no shared logical state.
     *   Fix: @Contended (JDK 9+, -XX:-RestrictContended or internal use) adds
     *        padding. Or space fields manually.
     *
     * CONTENDED LOCKS:
     *   Heavy lock = serialization bottleneck. Mitigations:
     *   - Reduce critical section size.
     *   - LOCK STRIPING (ConcurrentHashMap-style: N buckets, N locks).
     *   - LongAdder / LongAccumulator for counters (per-thread cells merged).
     *   - StampedLock optimistic reads.
     *   - LOCK-FREE structures (CAS: AtomicReference, ConcurrentLinkedQueue).
     *
     * THREAD-POOL SIZING:
     *   CPU-bound  — N = #cores (or cores+1).
     *   IO-bound   — Little's Law: N = targetThroughput × avgLatency.
     *                e.g., 1000 req/s × 50 ms = 50 threads. With virtual
     *                threads (JDK 21), this is moot — just use newVirtualThread.
     *   Unbounded queue + fixed pool → OOM / hidden lag. Use bounded queue
     *   with sensible reject policy.
     *
     * CONTEXT SWITCHES:
     *   10-100k context switches per sec per core = healthy. Millions = bug
     *   (synchronization thrash, tiny tasks). Measure with vmstat, pidstat, or perf.
     *
     * VIRTUAL THREADS:
     *   Block as much as you want — carrier is released. Don't use synchronized
     *   inside virtual threads around blocking I/O (it PINS the carrier).
     *   Prefer ReentrantLock. (May be fixed in later JDKs — check release notes.)
     *
     * ONE-LINER TAKEAWAY:
     *   Find the serial fraction (Amdahl), reduce contention (striping /
     *   Adders / CAS), size pools by workload type, and avoid false sharing.
     */

    /* ============================================================
     * Q6: Latency vs throughput — tradeoffs you'll be asked to reason about
     * ============================================================
     *
     * DEFINITIONS:
     *   LATENCY    — time PER request. User-visible.
     *   THROUGHPUT — requests PER second. Capacity-visible.
     *
     * CLASSIC TRADEOFFS:
     *   - BATCHING increases throughput (amortize overhead) and latency (wait
     *     for batch to fill). Kafka linger.ms, DB bulk insert.
     *   - CACHING cuts latency AND load (throughput indirect win).
     *   - CONCURRENCY increases throughput until contention flips it.
     *   - PARALLELISM cuts latency for ONE big task; may hurt throughput of
     *     many small tasks (coordination overhead).
     *
     * LITTLE'S LAW:
     *   L = λ × W.    in-flight requests = arrival rate × avg latency.
     *   Tell the interviewer: "If p99 latency doubles and traffic stays, my
     *   in-flight count doubles → I need 2× threads / connections / memory."
     *
     * TAIL LATENCY:
     *   Average hides outliers. p99 is what users feel.
     *   Sources: GC pauses, rebalances, network retries, noisy neighbors,
     *   slow disks, stale DNS.
     *   Mitigations: hedged requests (send to 2 replicas, cancel slower),
     *   deadline propagation, timeouts + retries with budget.
     *
     * CAPACITY PLANNING:
     *   Load-test to KNEE of the curve where latency increases faster than
     *   throughput. Run services at ~60-70% of knee for burst headroom.
     *
     * ONE-LINER TAKEAWAY:
     *   Latency ≠ throughput — optimizing one often hurts the other. p99 is
     *   the number users feel; design, test, and alert around it.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  PERFORMANCE — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. JMH — why ad-hoc micro-benchmarks lie
          Q2. JFR + async-profiler — finding real bottlenecks
          Q3. GC tuning — G1 / ZGC / Shenandoah / Parallel
          Q4. Allocation, escape analysis, memory layout
          Q5. Concurrency pitfalls — false sharing, contention, sizing
          Q6. Latency vs throughput, Little's Law, tail latency
          """);
    }
}
