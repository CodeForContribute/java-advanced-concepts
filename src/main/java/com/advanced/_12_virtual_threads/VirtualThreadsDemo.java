package com.advanced._12_virtual_threads;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.*;
import java.util.stream.IntStream;

/**
 * ============================================================
 * TOPIC: Virtual Threads (Java 21 — Project Loom)
 * ============================================================
 *
 * What: Virtual threads are lightweight threads managed by the JVM,
 *       not the OS. You can create millions of them without the
 *       overhead of platform (OS) threads.
 *
 * Why:  - Platform threads are expensive (~1MB stack each, OS-managed)
 *       - Virtual threads are cheap (~few KB, JVM-managed)
 *       - Perfect for I/O-bound workloads (web servers, DB calls)
 *       - Write blocking code that scales like async code
 *       - No need for reactive/async frameworks for simple I/O
 *
 * Key difference:
 *   - Platform thread: 1 Java thread = 1 OS thread (expensive)
 *   - Virtual thread: many virtual threads share few OS "carrier" threads
 *   - When a virtual thread blocks (I/O, sleep), it's "unmounted" from
 *     the carrier thread, freeing it for other virtual threads
 *
 * Key concepts covered:
 *   1. Creating virtual threads
 *   2. Thread.ofVirtual() builder
 *   3. Virtual thread executor
 *   4. Scalability comparison (virtual vs platform)
 *   5. Best practices and limitations
 * ============================================================
 */
public class VirtualThreadsDemo {

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  VIRTUAL THREADS (Java 21)");
        System.out.println("====================================\n");

        // =========================================================
        // 1. CREATING VIRTUAL THREADS
        // =========================================================
        System.out.println("--- 1. Creating Virtual Threads ---");

        // Way 1: Thread.startVirtualThread() — simplest
        Thread vt1 = Thread.startVirtualThread(() -> {
            System.out.println("  Virtual thread 1: " + Thread.currentThread());
            System.out.println("  Is virtual? " + Thread.currentThread().isVirtual());
        });
        vt1.join();

        // Way 2: Thread.ofVirtual() builder — more control
        Thread vt2 = Thread.ofVirtual()
                .name("my-virtual-thread")
                .start(() -> {
                    System.out.println("  Virtual thread 2: " + Thread.currentThread().getName());
                });
        vt2.join();

        // Compare with platform thread
        Thread pt = Thread.ofPlatform()
                .name("my-platform-thread")
                .start(() -> {
                    System.out.println("  Platform thread: " + Thread.currentThread().getName());
                    System.out.println("  Is virtual? " + Thread.currentThread().isVirtual());
                });
        pt.join();
        System.out.println();

        // =========================================================
        // 2. VIRTUAL THREAD EXECUTOR
        // =========================================================
        System.out.println("--- 2. Virtual Thread Executor ---");

        // newVirtualThreadPerTaskExecutor creates a new virtual thread for EACH task.
        // This is the recommended way to use virtual threads with existing code.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 1; i <= 5; i++) {
                final int taskId = i;
                executor.submit(() -> {
                    System.out.println("  Task " + taskId + " on " + Thread.currentThread());
                    try { Thread.sleep(100); } catch (InterruptedException e) { }
                    return taskId;
                });
            }
        } // Auto-shutdown with try-with-resources (Java 19+)
        System.out.println("  All tasks completed.");
        System.out.println();

        // =========================================================
        // 3. SCALABILITY — Virtual vs Platform Threads
        // =========================================================
        System.out.println("--- 3. Scalability Comparison ---");

        // Virtual threads: easily create 100,000 threads
        int threadCount = 100_000;

        Instant start = Instant.now();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, threadCount).forEach(i ->
                    executor.submit(() -> {
                        Thread.sleep(Duration.ofMillis(100));
                        return i;
                    })
            );
        }
        Duration virtualTime = Duration.between(start, Instant.now());
        System.out.println("  " + threadCount + " virtual threads: " + virtualTime.toMillis() + "ms");

        // Platform threads: same task with limited pool (can't create 100K OS threads)
        start = Instant.now();
        try (ExecutorService executor = Executors.newFixedThreadPool(200)) {
            IntStream.range(0, 1000).forEach(i -> // Only 1000 to avoid overwhelming the OS
                    executor.submit(() -> {
                        Thread.sleep(Duration.ofMillis(100));
                        return i;
                    })
            );
        }
        Duration platformTime = Duration.between(start, Instant.now());
        System.out.println("  1,000 platform threads (pool=200): " + platformTime.toMillis() + "ms");
        System.out.println("  (Virtual threads handle 100x more concurrent tasks!)");
        System.out.println();

        // =========================================================
        // 4. VIRTUAL THREADS WITH NAMED FACTORY
        // =========================================================
        System.out.println("--- 4. Named Virtual Thread Factory ---");

        // ThreadFactory for creating named virtual threads
        ThreadFactory factory = Thread.ofVirtual()
                .name("worker-", 0) // "worker-0", "worker-1", etc.
                .factory();

        try (ExecutorService executor = Executors.newThreadPerTaskExecutor(factory)) {
            for (int i = 0; i < 3; i++) {
                executor.submit(() -> {
                    System.out.println("  " + Thread.currentThread().getName()
                            + " (virtual=" + Thread.currentThread().isVirtual() + ")");
                });
            }
        }
        System.out.println();

        // =========================================================
        // 5. I/O-BOUND DEMO — Where Virtual Threads Shine
        // =========================================================
        System.out.println("--- 5. I/O-Bound Task Demo ---");

        // Virtual threads excel at I/O-bound tasks because when they block
        // (sleep, network call, file I/O), the carrier thread is freed
        // to run other virtual threads. This is "mounting/unmounting".

        // Simulating 1000 "HTTP requests" that each take 200ms
        int ioTasks = 1000;

        Instant ioStart = Instant.now();
        try (ExecutorService ioExecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < ioTasks; i++) {
                ioExecutor.submit(() -> {
                    Thread.sleep(Duration.ofMillis(200)); // Simulates network I/O
                    return "response";
                });
            }
        }
        Duration ioTime = Duration.between(ioStart, Instant.now());
        System.out.println("  " + ioTasks + " I/O tasks (200ms each): " + ioTime.toMillis() + "ms");
        System.out.println("  (Sequential would take " + (ioTasks * 200) + "ms!)");
        System.out.println();

        // =========================================================
        // 6. THREADLOCAL WARNING
        // =========================================================
        System.out.println("--- 6. ThreadLocal Considerations ---");

        // ThreadLocal works with virtual threads, BUT with caveats:
        // - Millions of virtual threads = millions of ThreadLocal copies = memory explosion
        // - Thread pools reuse threads (ThreadLocal stays), virtual threads don't
        // - Prefer passing context explicitly or using Scoped Values (preview in Java 21)

        ThreadLocal<String> context = new ThreadLocal<>();
        Thread.startVirtualThread(() -> {
            context.set("virtual-context");
            System.out.println("  ThreadLocal in virtual thread: " + context.get());
        }).join();

        System.out.println("  WARNING: With 1M virtual threads, ThreadLocal uses 1M copies!");
        System.out.println("  Prefer: ScopedValue (preview) or explicit parameter passing");
        System.out.println();

        // =========================================================
        // 7. PINNING — When Virtual Threads Can't Unmount
        // =========================================================
        System.out.println("--- 7. Pinning (synchronized pitfall) ---");

        // A virtual thread is "pinned" to its carrier thread when:
        //   1. Inside a synchronized block/method that blocks
        //   2. In a native method (JNI)
        //
        // When pinned, the carrier thread is blocked — no other virtual
        // thread can use it. This defeats the purpose of virtual threads.
        //
        // FIX: Replace synchronized with ReentrantLock for code that
        //      performs blocking operations while holding a lock.

        System.out.println("  PINNING — Bad (uses synchronized with blocking):");
        System.out.println("    synchronized (lock) { Thread.sleep(100); }");
        System.out.println("    ^ Pins the carrier thread during sleep!");
        System.out.println();
        System.out.println("  NO PINNING — Good (uses ReentrantLock):");
        System.out.println("    lock.lock(); try { Thread.sleep(100); } finally { lock.unlock(); }");
        System.out.println("    ^ Virtual thread unmounts during sleep, carrier is free!");
        System.out.println();
        System.out.println("  Detect pinning with: -Djdk.tracePinnedThreads=full");
        System.out.println();

        // =========================================================
        // 8. BEST PRACTICES AND LIMITATIONS
        // =========================================================
        System.out.println("--- 8. Best Practices ---");
        System.out.println("""
          DO:
            - Use virtual threads for I/O-bound tasks (HTTP calls, DB queries, file I/O)
            - Use Executors.newVirtualThreadPerTaskExecutor()
            - Use try-with-resources for the executor
            - Treat virtual threads as disposable (one per task)

          DON'T:
            - Pool virtual threads (defeats the purpose — they're cheap to create)
            - Use for CPU-bound tasks (they share carrier threads, won't parallelize CPU work)
            - Hold locks during blocking calls (pins the carrier thread)
            - Use ThreadLocal extensively (millions of threads = millions of ThreadLocal copies)

          LIMITATIONS:
            - synchronized blocks can "pin" virtual threads to carrier threads
              (prefer ReentrantLock for long-held locks)
            - Not faster for CPU-bound work (use parallel streams or ForkJoinPool instead)
            - Debugger/profiler support is still maturing
        """);
    }
}
