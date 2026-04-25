package com.advanced._41_jvm_internals;

import java.lang.management.*;
import java.util.*;

/**
 * ============================================================
 * TOPIC: JVM Internals (Deep Dive)
 * ============================================================
 *
 * THEORY:
 * -------
 * The JVM is the runtime engine that executes Java bytecode. Understanding
 * its internals is critical for performance tuning, GC analysis, and
 * diagnosing production issues.
 *
 * JVM ARCHITECTURE:
 *
 *  ┌─────────────────────────────────────────────────────────────┐
 *  │                        JVM                                  │
 *  │  ┌─────────────────────────────────────────────────────┐   │
 *  │  │                  Class Loader Subsystem              │   │
 *  │  │   Bootstrap → Extension/Platform → Application       │   │
 *  │  └─────────────────────────────────────────────────────┘   │
 *  │  ┌──────────────────────┐  ┌──────────────────────────┐   │
 *  │  │   Runtime Data Areas │  │    Execution Engine       │   │
 *  │  │  ┌────────┐          │  │  ┌────────────────────┐  │   │
 *  │  │  │  Heap  │          │  │  │  Interpreter        │  │   │
 *  │  │  ├────────┤          │  │  ├────────────────────┤  │   │
 *  │  │  │Method  │          │  │  │  JIT Compiler (C1/C2)│ │   │
 *  │  │  │ Area   │          │  │  ├────────────────────┤  │   │
 *  │  │  ├────────┤          │  │  │  GC                 │  │   │
 *  │  │  │  PC    │(per      │  │  └────────────────────┘  │   │
 *  │  │  │Register│thread)   │  └──────────────────────────┘   │
 *  │  │  ├────────┤          │                                   │
 *  │  │  │  JVM   │(per      │                                   │
 *  │  │  │ Stack  │thread)   │                                   │
 *  │  │  ├────────┤          │                                   │
 *  │  │  │ Native │(per      │                                   │
 *  │  │  │Method  │thread)   │                                   │
 *  │  │  │ Stack  │          │                                   │
 *  │  │  └────────┘          │                                   │
 *  │  └──────────────────────┘                                   │
 *  └─────────────────────────────────────────────────────────────┘
 *
 * JVM MEMORY AREAS:
 * ┌─────────────────┬────────────────────────────────────────────────────┐
 * │ Area             │ Contents                                          │
 * ├─────────────────┼────────────────────────────────────────────────────┤
 * │ Heap             │ Object instances, arrays (GC managed)             │
 * │ Method Area      │ Class metadata, static fields, bytecode (Metaspace│
 * │                  │ in Java 8+; PermGen before)                       │
 * │ JVM Stack        │ Per-thread; frames (local vars, operand stack,    │
 * │                  │ return address) — one frame per method call       │
 * │ PC Register      │ Per-thread; current bytecode instruction pointer  │
 * │ Native Method Stk│ Per-thread; for native (JNI) method calls        │
 * └─────────────────┴────────────────────────────────────────────────────┘
 *
 * JIT COMPILATION TIERS (HotSpot):
 *   Tier 0: Interpreter (slow, immediate)
 *   Tier 1: C1 (simple JIT, fast compile, limited optimization)
 *   Tier 2: C1 with counters (profile data collection)
 *   Tier 3: C1 with full profiling
 *   Tier 4: C2 (aggressive optimization: inlining, escape analysis,
 *               loop unrolling, SIMD vectorization)
 *
 * SAFEPOINTS:
 *   Positions in bytecode where the JVM can pause all threads.
 *   Required for: GC (stop-the-world), deoptimization, biased lock revocation.
 *   "Time to safepoint" is a common latency source.
 *
 * Key concepts covered:
 *   1. JVM memory areas at runtime
 *   2. Stack frame anatomy
 *   3. JIT compilation & compilation thresholds
 *   4. Escape analysis
 *   5. Bytecode overview (reading javap output)
 *   6. Class loading phases
 *   7. Metaspace
 *   8. Runtime MXBeans (memory, threads, GC, compilation)
 *   9. GC fundamentals (generational heap)
 *   10. JVM flags reference
 * ============================================================
 */
public class JVMInternalsDemo {

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  JVM INTERNALS (DEEP DIVE)");
        System.out.println("====================================\n");

        demo1_memoryAreas();
        demo2_stackFrames();
        demo3_jitCompilation();
        demo4_escapeAnalysis();
        demo5_bytecodeOverview();
        demo6_classLoading();
        demo7_metaspace();
        demo8_mxBeans();
        demo9_gcFundamentals();
        demo10_jvmFlags();
    }

    // =========================================================
    // 1. JVM MEMORY AREAS (inspect via Runtime + MemoryMXBean)
    // =========================================================
    static void demo1_memoryAreas() {
        System.out.println("--- 1. JVM Memory Areas ---");

        Runtime rt = Runtime.getRuntime();
        long MB = 1024 * 1024;

        System.out.println("  Heap (via Runtime):");
        System.out.printf("    Max:   %6d MB  (-Xmx)%n", rt.maxMemory() / MB);
        System.out.printf("    Total: %6d MB  (committed from OS)%n", rt.totalMemory() / MB);
        System.out.printf("    Free:  %6d MB  (unused in committed heap)%n", rt.freeMemory() / MB);
        System.out.printf("    Used:  %6d MB%n", (rt.totalMemory() - rt.freeMemory()) / MB);

        MemoryMXBean memBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heap    = memBean.getHeapMemoryUsage();
        MemoryUsage nonHeap = memBean.getNonHeapMemoryUsage();

        System.out.println("\n  Heap (via MemoryMXBean):");
        System.out.printf("    Init=%dMB  Used=%dMB  Committed=%dMB  Max=%dMB%n",
            heap.getInit()/MB, heap.getUsed()/MB, heap.getCommitted()/MB,
            heap.getMax() == -1 ? -1 : heap.getMax()/MB);

        System.out.println("  Non-Heap (Metaspace + Code Cache + ...):");
        System.out.printf("    Used=%dMB  Committed=%dMB%n",
            nonHeap.getUsed()/MB, nonHeap.getCommitted()/MB);

        System.out.println("\n  Memory Pool breakdown:");
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            MemoryUsage usage = pool.getUsage();
            System.out.printf("    %-30s [%s]  used=%dMB%n",
                pool.getName(), pool.getType(), usage.getUsed()/MB);
        }
        System.out.println();
    }

    // =========================================================
    // 2. STACK FRAMES
    // =========================================================
    static void demo2_stackFrames() {
        System.out.println("--- 2. Stack Frames ---");

        System.out.println("""
            EACH METHOD CALL CREATES A STACK FRAME:
            ┌─────────────────────────────────────────────────────────┐
            │                 JVM Stack (per thread)                  │
            │  ┌───────────────────────────────────────────────────┐  │
            │  │ Frame: compute(5, 3)                              │  │
            │  │   Local variable array: [this, a=5, b=3, result=0]│  │
            │  │   Operand stack: [ ]  (working registers)         │  │
            │  │   Return address: → back to caller                │  │
            │  ├───────────────────────────────────────────────────┤  │
            │  │ Frame: process()                                  │  │
            │  │   Local variable array: [this, items, i]          │  │
            │  │   Operand stack: [42]                             │  │
            │  ├───────────────────────────────────────────────────┤  │
            │  │ Frame: main(String[] args)                        │  │
            │  │   Local variable array: [args]                    │  │
            │  │   Operand stack: [ ]                              │  │
            │  └───────────────────────────────────────────────────┘  │
            └─────────────────────────────────────────────────────────┘

            STACK vs HEAP:
              Stack: method calls, primitives, object REFERENCES
                     → LIFO, fast alloc/dealloc (just move pointer)
                     → per-thread (no sharing, no GC needed)
                     → limited size (-Xss flag, default 512KB-1MB)
                     → StackOverflowError on deep recursion

              Heap:  all object instances, arrays
                     → shared across threads (needs synchronization)
                     → GC managed
                     → OutOfMemoryError when exhausted
            """);

        // Demonstrate stack depth via recursive call
        System.out.println("  Current stack depth demo:");
        printStackDepth(0, 5);
        System.out.println();
    }

    static void printStackDepth(int depth, int max) {
        StackTraceElement[] trace = Thread.currentThread().getStackTrace();
        if (depth == max) {
            System.out.println("    At depth " + depth + ": stack has " + trace.length + " frames");
            return;
        }
        printStackDepth(depth + 1, max); // Recurse — each call adds a frame
    }

    // =========================================================
    // 3. JIT COMPILATION
    // =========================================================
    static void demo3_jitCompilation() {
        System.out.println("--- 3. JIT Compilation ---");

        System.out.println("""
            HOW JIT WORKS:
            ─────────────
            1. Methods start interpreted (Tier 0)
            2. HotSpot profiler counts invocations + loop iterations
            3. When a method becomes "hot" (≈10,000 invocations for C2):
               a. C1 compiles it first (fast compile, basic optimizations)
               b. C2 compiles it with full profiling data (aggressive optim.)
            4. JIT-compiled code runs at near-native speed

            KEY JIT OPTIMIZATIONS:
            ┌──────────────────────┬────────────────────────────────────────┐
            │ Optimization         │ Effect                                  │
            ├──────────────────────┼────────────────────────────────────────┤
            │ Method inlining      │ Replace call with method body (removes  │
            │                      │ frame creation overhead)                │
            │ Escape analysis      │ Detect if object doesn't escape method  │
            │                      │ → allocate on stack, remove locks       │
            │ Loop unrolling       │ Expand loop body N times, reduce branch │
            │ Dead code elim.      │ Remove unreachable branches             │
            │ Null check elim.     │ Remove redundant null checks            │
            │ Devirtualization     │ Replace virtual dispatch with direct     │
            │                      │ call (if only 1 impl in profile)        │
            │ SIMD vectorization   │ Use CPU vector instructions             │
            │ Lock elision         │ Remove synchronized on non-escaped obj  │
            │ Lock coarsening      │ Merge adjacent synchronized blocks      │
            └──────────────────────┴────────────────────────────────────────┘
            """);

        // Observe JIT in action: method gets faster as JIT compiles it
        System.out.println("  JIT warmup demo (counting loop 5 times):");
        for (int run = 0; run < 5; run++) {
            long start = System.nanoTime();
            long sum = 0;
            for (int i = 0; i < 1_000_000; i++) sum += i;
            long elapsedUs = (System.nanoTime() - start) / 1000;
            System.out.printf("    Run %d: %6d μs  (sum=%d)%n", run + 1, elapsedUs, sum);
        }
        System.out.println("  (notice how runs get faster as JIT kicks in)");
        System.out.println();
    }

    // =========================================================
    // 4. ESCAPE ANALYSIS
    // =========================================================
    static void demo4_escapeAnalysis() {
        System.out.println("--- 4. Escape Analysis ---");

        System.out.println("""
            ESCAPE ANALYSIS (C2 optimization):
            ───────────────────────────────────
            JIT analyzes whether an object "escapes" its creating method:

            CASE 1 — Object does NOT escape (local only):
              void process() {
                  Point p = new Point(1, 2);   // p never leaves this method
                  int dist = p.x * p.x + p.y * p.y;
                  System.out.println(dist);
                  // JIT may: allocate p on the STACK (scalar replacement)
                  //          → completely avoids heap allocation!
                  //          → avoids GC pressure
              }

            CASE 2 — Object ESCAPES (returned, stored in field, passed to another thread):
              Point getPoint() {
                  return new Point(1, 2);  // escapes — must be on heap
              }

            CASE 3 — Lock elision (non-escaped synchronized object):
              void foo() {
                  StringBuffer sb = new StringBuffer();   // sb is local
                  sb.append("a"); sb.append("b");
                  // StringBuffer.append is synchronized, but sb can't be
                  // contended (no other thread sees it) → locks are REMOVED
                  System.out.println(sb);
              }

            FLAGS TO OBSERVE ESCAPE ANALYSIS:
              -XX:+DoEscapeAnalysis          (default: on)
              -XX:-DoEscapeAnalysis          (disable to compare)
              -XX:+PrintEliminateAllocations (log when allocs are optimized away)
            """);

        // Demonstrate: StringBuilder is faster than StringBuffer for local use
        // partly because escape analysis can remove StringBuffer's locks
        System.out.println("  StringBuilder vs StringBuffer (local use):");
        int N = 100_000;
        long t1 = time(() -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < N; i++) sb.append("x");
            return sb.toString();
        });
        long t2 = time(() -> {
            StringBuffer sb = new StringBuffer();
            for (int i = 0; i < N; i++) sb.append("x");
            return sb.toString();
        });
        System.out.printf("    StringBuilder: %,d μs%n", t1);
        System.out.printf("    StringBuffer : %,d μs  (lock elision may close the gap)%n", t2);
        System.out.println();
    }

    static long time(java.util.function.Supplier<?> task) {
        // Warmup
        for (int i = 0; i < 3; i++) task.get();
        long start = System.nanoTime();
        task.get();
        return (System.nanoTime() - start) / 1000;
    }

    // =========================================================
    // 5. BYTECODE OVERVIEW (what javap -c shows)
    // =========================================================
    static void demo5_bytecodeOverview() {
        System.out.println("--- 5. Bytecode Overview ---");

        System.out.println("""
            BYTECODE is the instruction set of the JVM (.class files).
            javap -c ClassName  →  disassembles bytecode

            EXAMPLE: int add(int a, int b) { return a + b; }
            ──────────────────────────────────────────────────
            0: iload_1     // push 'a' (local var #1) onto operand stack
            1: iload_2     // push 'b' (local var #2) onto operand stack
            2: iadd        // pop a and b, push (a+b)
            3: ireturn     // return int on top of stack

            INSTRUCTION PREFIXES:
            ┌──────┬──────────────────────────────────────────────────┐
            │Prefix│ Type                                              │
            ├──────┼──────────────────────────────────────────────────┤
            │  i   │ int                                               │
            │  l   │ long                                              │
            │  f   │ float                                             │
            │  d   │ double                                            │
            │  a   │ reference (object/array)                         │
            │  b   │ byte                                              │
            │  c   │ char                                              │
            │  s   │ short                                             │
            └──────┴──────────────────────────────────────────────────┘

            COMMON OPCODES:
              iload/istore        — push/pop int local variable
              iadd/isub/imul/idiv — int arithmetic
              aload/astore        — push/pop object reference
              invokevirtual       — call an overridable method (virtual dispatch)
              invokestatic        — call a static method (no dispatch)
              invokespecial       — call constructor, private, or super method
              invokeinterface     — call via interface reference
              invokedynamic       — lambda/method reference (call site bootstrap)
              new                 — allocate object on heap
              getfield/putfield   — read/write instance field
              getstatic/putstatic — read/write static field
              checkcast           — verify cast (throws ClassCastException)
              instanceof          — test reference type
              goto                — unconditional jump (for loops, if/else)
              if_icmpeq etc.      — conditional jumps

            TIP: Run this to see bytecode for this class:
              javap -c -verbose com/advanced/_41_jvm_internals/JVMInternalsDemo.class
            """);
    }

    // =========================================================
    // 6. CLASS LOADING PHASES
    // =========================================================
    static void demo6_classLoading() {
        System.out.println("--- 6. Class Loading Phases ---");

        System.out.println("""
            CLASS LOADING LIFECYCLE (5 phases):
            ─────────────────────────────────────
            1. LOADING
               - ClassLoader reads .class bytes from disk/network/JAR
               - Creates a Class<?> object in Metaspace
               - Parent delegation: child asks parent first (Bootstrap → Platform → App)

            2. LINKING
               a. VERIFICATION — bytecode is valid, no security violations
               b. PREPARATION   — allocate static fields, set to defaults (0, null, false)
               c. RESOLUTION    — resolve symbolic references to actual classes/methods

            3. INITIALIZATION
               - Execute <clinit> (static initializer blocks and static field assignments)
               - Happens ONCE, thread-safe (guaranteed by JVM)
               - Triggered lazily on first active use

            CLASSLOADER HIERARCHY:
              Bootstrap ClassLoader
                ├── java.*, javax.*  (core JDK, loaded from rt.jar / modules)
              Platform ClassLoader (Java 9+)  [ext ClassLoader pre-9]
                ├── java.se, platform modules
              Application (System) ClassLoader
                ├── your code, third-party JARs on classpath

            PARENT DELEGATION MODEL:
              App loader asks Platform → Platform asks Bootstrap
              Bootstrap tries first → if not found, Platform tries → then App
              Prevents user code from overriding java.lang.String etc.

            CUSTOM CLASSLOADER USE CASES:
              - Hot reload (load new version without restarting JVM)
              - Isolation (OSGi, Tomcat's per-webapp loaders)
              - Loading classes from DB or network
              - Bytecode instrumentation (agents, Mockito, Hibernate)
            """);

        // Observe classloaders at runtime
        System.out.println("  ClassLoader hierarchy for this class:");
        ClassLoader cl = JVMInternalsDemo.class.getClassLoader();
        while (cl != null) {
            System.out.println("    " + cl.getClass().getName() + " → " + cl.getName());
            cl = cl.getParent();
        }
        System.out.println("    null (Bootstrap ClassLoader)");
        System.out.println();
    }

    // =========================================================
    // 7. METASPACE
    // =========================================================
    static void demo7_metaspace() {
        System.out.println("--- 7. Metaspace ---");

        System.out.println("""
            METASPACE (Java 8+) replaced PermGen:
            ───────────────────────────────────────
            What it stores:
              - Class metadata (name, fields, methods, bytecode)
              - Static variable VALUES (object references on heap, primitives here)
              - Method tables (vtables for virtual dispatch)
              - JIT compiled code metadata

            PermGen (pre-Java 8) problems:
              - Fixed max size → "java.lang.OutOfMemoryError: PermGen space"
              - Hard to tune — had to guess -XX:MaxPermSize

            Metaspace improvements:
              - Uses NATIVE memory (outside heap) by default — grows automatically
              - -XX:MetaspaceSize      initial size (triggers GC when hit)
              - -XX:MaxMetaspaceSize   hard cap (default: unlimited)
              - -XX:MinMetaspaceFreeRatio / -XX:MaxMetaspaceFreeRatio

            WHEN DOES METASPACE GROW?
              Each new class loaded adds metadata. Dynamic class generation
              (proxies, Groovy, JSPs, heavy reflection) can bloat Metaspace.
              Classes are unloaded only when their ClassLoader is GC'd.
            """);

        // Show Metaspace usage
        ManagementFactory.getMemoryPoolMXBeans().stream()
            .filter(p -> p.getName().toLowerCase().contains("metaspace"))
            .forEach(p -> {
                MemoryUsage u = p.getUsage();
                System.out.printf("  %s: used=%dMB  committed=%dMB  max=%s%n",
                    p.getName(),
                    u.getUsed() / (1024*1024),
                    u.getCommitted() / (1024*1024),
                    u.getMax() == -1 ? "unlimited" : (u.getMax() / (1024*1024)) + "MB");
            });
        System.out.println();
    }

    // =========================================================
    // 8. RUNTIME MXBEANs (JMX)
    // =========================================================
    static void demo8_mxBeans() {
        System.out.println("--- 8. Runtime MXBeans ---");

        // RuntimeMXBean
        RuntimeMXBean runtime = ManagementFactory.getRuntimeMXBean();
        System.out.println("  JVM name    : " + runtime.getVmName());
        System.out.println("  JVM version : " + runtime.getVmVersion());
        System.out.println("  JVM vendor  : " + runtime.getVmVendor());
        System.out.printf("  Uptime      : %.1f s%n", runtime.getUptime() / 1000.0);
        System.out.println("  Input args  : " + runtime.getInputArguments());

        // ThreadMXBean
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        System.out.println("\n  Threads:");
        System.out.println("    Current count  : " + threads.getThreadCount());
        System.out.println("    Peak count     : " + threads.getPeakThreadCount());
        System.out.println("    Daemon count   : " + threads.getDaemonThreadCount());
        System.out.println("    Total started  : " + threads.getTotalStartedThreadCount());
        System.out.println("    CPU time supp? : " + threads.isThreadCpuTimeSupported());

        // CompilationMXBean
        CompilationMXBean comp = ManagementFactory.getCompilationMXBean();
        System.out.println("\n  JIT Compiler: " + comp.getName());
        System.out.println("    Total compile time: " + comp.getTotalCompilationTime() + " ms");

        // GC MXBeans
        System.out.println("\n  GC collectors:");
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            System.out.printf("    %-30s  count=%d  time=%dms  pools=%s%n",
                gc.getName(), gc.getCollectionCount(), gc.getCollectionTime(),
                Arrays.toString(gc.getMemoryPoolNames()));
        }
        System.out.println();
    }

    // =========================================================
    // 9. GC FUNDAMENTALS
    // =========================================================
    static void demo9_gcFundamentals() {
        System.out.println("--- 9. GC Fundamentals ---");

        System.out.println("""
            GENERATIONAL HYPOTHESIS:
              Most objects die young → organize heap by age.
              Young Gen: most allocations, most GCs (minor GC — fast, frequent)
              Old Gen:   long-lived objects, less frequent GC (major/full GC — slow)

            HEAP LAYOUT (G1 and older collectors):
            ┌───────────────────────────────────────────────────────┐
            │                    HEAP                               │
            │  ┌─────────────────────────┐  ┌────────────────────┐ │
            │  │      Young Generation   │  │   Old Generation   │ │
            │  │  ┌───────┬─────────────┤  │  (Tenured Space)   │ │
            │  │  │ Eden  │  Survivor   │  │  long-lived objects │ │
            │  │  │       │  S0  │  S1  │  │                    │ │
            │  └──┴───────┴──────┴──────┘  └────────────────────┘ │
            └───────────────────────────────────────────────────────┘
              Eden:      new objects allocated here
              Survivor:  objects that survived at least one GC
              Old:       objects that survived N GCs (tenuring threshold)

            GC COLLECTORS IN JAVA 21:
            ┌────────────────────┬──────────────────────────────────────────┐
            │ Collector          │ Characteristics                          │
            ├────────────────────┼──────────────────────────────────────────┤
            │ Serial GC          │ Single thread, stop-the-world (tiny heaps)│
            │ Parallel GC        │ Multi-thread, throughput-focused          │
            │ G1 GC (default)    │ Region-based, low-pause, balanced        │
            │ ZGC                │ Sub-millisecond pauses, scalable to TBs  │
            │ Shenandoah         │ Concurrent, low-pause (Red Hat)          │
            └────────────────────┴──────────────────────────────────────────┘

            GC TUNING FLAGS (common):
              -XX:+UseG1GC               Use G1 (default Java 9+)
              -XX:+UseZGC                Use ZGC
              -Xms512m -Xmx2g            Initial and max heap
              -XX:MaxGCPauseMillis=200   G1 pause target
              -XX:+PrintGCDetails        Verbose GC logging
              -Xlog:gc*:file=gc.log      GC logging to file (Java 9+)
              -XX:NewRatio=2             Old:Young ratio (2 = Old is 2x Young)
              -XX:SurvivorRatio=8        Eden:Survivor ratio

            OBJECT LIFECYCLE:
              1. Allocated in Eden
              2. Survives minor GC → copied to Survivor S0
              3. Survives another minor GC → S0 to S1 (age++)
              4. After -XX:MaxTenuringThreshold (default 15) → promoted to Old
              5. Large objects → directly to Old (bypasses Young)
            """);
        System.out.println();
    }

    // =========================================================
    // 10. JVM FLAGS REFERENCE
    // =========================================================
    static void demo10_jvmFlags() {
        System.out.println("--- 10. JVM Flags Reference ---");

        System.out.println("""
            ESSENTIAL JVM FLAGS:
            ─────────────────────────────────────────────────────────────
            Memory:
              -Xms<size>           Initial heap size         (-Xms256m)
              -Xmx<size>           Max heap size             (-Xmx2g)
              -Xss<size>           Thread stack size         (-Xss512k)
              -XX:MetaspaceSize    Initial Metaspace trigger
              -XX:MaxMetaspaceSize Max Metaspace

            GC:
              -XX:+UseG1GC         G1 collector (default Java 9+)
              -XX:+UseZGC          ZGC (Java 15+ stable)
              -XX:+UseShenandoahGC Shenandoah
              -Xlog:gc             Basic GC logging
              -Xlog:gc*::          Verbose GC logging

            JIT:
              -XX:+TieredCompilation          Tiered compilation (default)
              -XX:CompileThreshold=10000       Method invocations before C2
              -XX:+PrintCompilation            Log JIT compilation
              -XX:+UnlockDiagnosticVMOptions
              -XX:+PrintInlining               Log method inlining

            Diagnostics:
              -verbose:gc          Basic GC output
              -verbose:class       Log class loading
              -verbose:jni         Log JNI calls
              -XX:+HeapDumpOnOutOfMemoryError  Auto heap dump on OOM
              -XX:HeapDumpPath=/tmp/dump.hprof
              -XX:+PrintGCDateStamps
              -XX:ErrorFile=/tmp/hs_err.log    JVM crash report location

            Thread/Locking:
              -XX:+UseBiasedLocking    (disabled in Java 15+)
              -XX:+PrintSafepointStatistics
              -XX:GuaranteedSafepointInterval=1000

            Useful diagnostic commands at runtime:
              jcmd <pid> VM.flags             → print effective flags
              jcmd <pid> VM.info              → JVM version + flags
              jcmd <pid> GC.heap_info         → heap summary
              jcmd <pid> Thread.print         → thread dump
              jcmd <pid> VM.classloader_stats → classloader breakdown
              jmap -heap <pid>               → heap histogram
              jstat -gc <pid> 1s             → GC stats live every 1s
            """);
    }
}
