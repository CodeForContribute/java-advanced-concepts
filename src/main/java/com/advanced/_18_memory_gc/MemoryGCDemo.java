package com.advanced._18_memory_gc;

import java.lang.ref.*;
import java.util.*;

/**
 * ============================================================
 * TOPIC: Memory Management & Garbage Collection
 * ============================================================
 *
 * What: Java uses automatic memory management. The Garbage Collector
 *       (GC) reclaims memory from objects that are no longer reachable.
 *
 * JVM Memory Areas:
 *   - HEAP: Where objects live. Divided into Young Gen and Old Gen.
 *     - Young Gen: New objects. Minor GC collects here (fast).
 *       - Eden: Objects are first allocated here.
 *       - Survivor (S0, S1): Objects that survive Minor GC move here.
 *     - Old Gen: Long-lived objects. Major GC collects here (slower).
 *   - STACK: Method frames, local variables, references. Per-thread.
 *   - METASPACE: Class metadata (replaced PermGen in Java 8).
 *
 * Key concepts covered:
 *   1. Stack vs Heap
 *   2. Strong, Weak, Soft, and Phantom references
 *   3. Memory leak example
 *   4. GC types overview
 *   5. Finalization and Cleaner
 * ============================================================
 */
public class MemoryGCDemo {

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  MEMORY MANAGEMENT & GC");
        System.out.println("====================================\n");

        // =========================================================
        // 1. STACK vs HEAP
        // =========================================================
        System.out.println("--- 1. Stack vs Heap ---");
        System.out.println("""
          STACK (per thread):
            - Primitive values (int x = 5 → 5 is on the stack)
            - Object references (the pointer, not the object)
            - Method call frames (local variables, return address)
            - LIFO structure, very fast, automatically cleaned up
            - Size: typically 512KB–1MB per thread

          HEAP (shared):
            - Actual objects (new Person(), new ArrayList<>())
            - Instance variables
            - Managed by Garbage Collector
            - Size: configurable (-Xmx flag)

          Example: int x = 5; Person p = new Person("Alice");
            Stack: [x=5] [p=0xABC123]
            Heap:  [0xABC123 → Person{name="Alice"}]
        """);

        // =========================================================
        // 2. REFERENCE TYPES
        // =========================================================
        System.out.println("--- 2. Reference Types ---");

        // STRONG REFERENCE — normal reference. Object is NOT GC'd while reachable.
        Object strong = new Object();
        System.out.println("  Strong ref: " + strong);
        // strong = null; // Only way to make it eligible for GC

        // WEAK REFERENCE — GC can collect the object at any time
        // Use for: caches where entries can be recreated, canonicalization maps
        WeakReference<byte[]> weakRef = new WeakReference<>(new byte[1024]);
        System.out.println("  Weak ref before GC: " + (weakRef.get() != null ? "alive" : "collected"));
        System.gc(); // Suggest GC (not guaranteed, but usually works for demo)
        System.out.println("  Weak ref after GC:  " + (weakRef.get() != null ? "alive" : "collected"));

        // SOFT REFERENCE — GC collects only when memory is low
        // Use for: memory-sensitive caches
        SoftReference<byte[]> softRef = new SoftReference<>(new byte[1024]);
        System.out.println("  Soft ref after GC:  " + (softRef.get() != null ? "alive" : "collected"));
        // Soft references survive GC until JVM is low on memory

        // PHANTOM REFERENCE — you can never access the object (get() always returns null)
        // Used for cleanup actions when an object is about to be reclaimed
        ReferenceQueue<Object> queue = new ReferenceQueue<>();
        Object phantomObj = new Object();
        PhantomReference<Object> phantomRef = new PhantomReference<>(phantomObj, queue);
        System.out.println("  Phantom ref.get(): " + phantomRef.get()); // Always null!
        phantomObj = null;
        System.gc();
        Reference<?> polled = queue.poll();
        System.out.println("  Phantom enqueued after GC: " + (polled != null));
        System.out.println();

        // =========================================================
        // 3. WeakHashMap — Automatic cache cleanup
        // =========================================================
        System.out.println("--- 3. WeakHashMap ---");

        // WeakHashMap uses weak references for keys.
        // When a key is no longer strongly referenced, the entry is automatically removed.
        WeakHashMap<Object, String> cache = new WeakHashMap<>();

        Object key1 = new Object();
        Object key2 = new Object();
        cache.put(key1, "Value 1");
        cache.put(key2, "Value 2");
        System.out.println("  Before: size=" + cache.size());

        key1 = null; // Remove strong reference to key1
        System.gc();
        // Give GC a moment
        try { Thread.sleep(100); } catch (InterruptedException e) {}
        System.out.println("  After nulling key1 + GC: size=" + cache.size());
        System.out.println("  (key1 entry was automatically removed!)");
        System.out.println();

        // =========================================================
        // 4. MEMORY LEAK EXAMPLE
        // =========================================================
        System.out.println("--- 4. Common Memory Leak Patterns ---");
        System.out.println("""
          Common causes of memory leaks in Java:

          1. STATIC COLLECTIONS that grow unbounded:
             static List<Object> cache = new ArrayList<>();  // Never cleared!

          2. UNCLOSED RESOURCES (streams, connections):
             InputStream is = new FileInputStream(f);  // Never closed!
             Fix: Use try-with-resources

          3. LISTENERS not unregistered:
             button.addListener(this);  // 'this' can't be GC'd!
             Fix: Always remove listeners when done

          4. INNER CLASSES holding outer class reference:
             class Outer {
                 class Inner {}  // Inner holds implicit ref to Outer
             }
             Fix: Use static inner classes when possible

          5. CUSTOM CLASSLOADERS leaking:
             Loading classes in a custom classloader that's never released
        """);

        // =========================================================
        // 5. GC TYPES OVERVIEW
        // =========================================================
        System.out.println("--- 5. GC Types Overview ---");
        System.out.println("""
          Available Garbage Collectors (choose with -XX:+Use<Name>GC):

          1. Serial GC (-XX:+UseSerialGC)
             - Single-threaded, stop-the-world
             - Best for: small apps, single-core machines

          2. Parallel GC (-XX:+UseParallelGC)
             - Multi-threaded, stop-the-world
             - Best for: throughput-focused batch processing

          3. G1 GC (-XX:+UseG1GC) — DEFAULT since Java 9
             - Divides heap into regions, collects garbage-first
             - Best for: balanced throughput and latency

          4. ZGC (-XX:+UseZGC)
             - Ultra-low pause times (<10ms even for TB heaps)
             - Best for: latency-sensitive apps

          5. Shenandoah (-XX:+UseShenandoahGC)
             - Low pause times, concurrent compaction
             - Best for: similar to ZGC use cases

          Current GC: Check with -XX:+PrintCommandLineFlags
        """);

        // =========================================================
        // 6. RUNTIME MEMORY INFO
        // =========================================================
        System.out.println("--- 6. Runtime Memory Info ---");
        Runtime runtime = Runtime.getRuntime();
        long mb = 1024 * 1024;
        System.out.println("  Max memory:   " + runtime.maxMemory() / mb + " MB");
        System.out.println("  Total memory: " + runtime.totalMemory() / mb + " MB");
        System.out.println("  Free memory:  " + runtime.freeMemory() / mb + " MB");
        System.out.println("  Used memory:  " + (runtime.totalMemory() - runtime.freeMemory()) / mb + " MB");
        System.out.println("  Processors:   " + runtime.availableProcessors());
        System.out.println();

        // =========================================================
        // 7. MEMORY LEAK DEMONSTRATION
        // =========================================================
        System.out.println("--- 7. Unbounded Cache Leak (Live Demo) ---");

        // This shows a real leak: a static-like cache that grows forever.
        // We can observe the memory footprint increase.
        List<byte[]> leakyCache = new ArrayList<>();
        long before = runtime.totalMemory() - runtime.freeMemory();

        // Add 100 x 100KB = 10MB of data that will never be freed
        for (int i = 0; i < 100; i++) {
            leakyCache.add(new byte[100 * 1024]);
        }

        long after = runtime.totalMemory() - runtime.freeMemory();
        System.out.println("  Cache size: " + leakyCache.size() + " entries");
        System.out.println("  Memory growth: ~" + ((after - before) / 1024) + " KB");
        System.out.println("  ^ In a real app, this cache would grow forever → OOM");

        // Fix: bound the cache
        leakyCache.clear();
        System.out.println("  After clear() + GC: memory can be reclaimed");
        System.gc();
        System.out.println();

        // =========================================================
        // 8. CLEANER (Java 9+) — Replacement for finalize()
        // =========================================================
        System.out.println("--- 8. Cleaner (Modern finalize() replacement) ---");
        System.out.println("""
          finalize() is DEPRECATED (Java 9). Problems:
            - Unpredictable: may never run
            - Slow: delays GC
            - Unsafe: can resurrect objects, throw exceptions silently
            - Security risk: finalizer attacks

          USE java.lang.ref.Cleaner INSTEAD:
            static final Cleaner cleaner = Cleaner.create();

            class Resource implements AutoCloseable {
                private final Cleaner.Cleanable cleanable;
                Resource() {
                    State state = new State(...); // State MUST NOT hold 'this'
                    cleanable = cleaner.register(this, state);
                }
                public void close() { cleanable.clean(); }

                // State is a static nested class with the cleanup logic
                static class State implements Runnable {
                    public void run() { /* release native resources */ }
                }
            }

          BEST: use try-with-resources + AutoCloseable instead of relying on GC.
        """);

        // =========================================================
        // 9. OOM TROUBLESHOOTING
        // =========================================================
        System.out.println("--- 9. OutOfMemoryError Troubleshooting ---");
        System.out.println("""
          COMMON OOM TYPES:
            - "Java heap space"      — heap too small, or memory leak
            - "GC overhead limit"    — GC running constantly, reclaiming <2%
            - "Metaspace"            — too many classes loaded
            - "Direct buffer memory" — too many DirectByteBuffers

          USEFUL JVM FLAGS:
            -Xmx4g                          — max heap size
            -Xms512m                        — initial heap size
            -XX:+HeapDumpOnOutOfMemoryError  — dump heap on OOM
            -XX:HeapDumpPath=/tmp/dump.hprof — where to write dump
            -verbose:gc                      — log every GC
            -Xlog:gc*                        — detailed GC logs (Java 9+)

          ANALYSIS TOOLS:
            - jmap    — generate heap dumps on demand
            - jstat   — live GC statistics
            - jcmd    — Swiss-army knife for JVM diagnostics
            - VisualVM / JProfiler / YourKit — GUI profilers
            - Eclipse MAT — heap dump analyzer (find leak suspects)
        """);
    }
}
