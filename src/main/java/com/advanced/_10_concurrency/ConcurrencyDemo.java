package com.advanced._10_concurrency;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * ============================================================
 * TOPIC: Concurrency Utilities (java.util.concurrent)
 * ============================================================
 *
 * What: The java.util.concurrent package provides high-level
 *       concurrency utilities that are safer and more efficient
 *       than raw threads and synchronized blocks.
 *
 * Why:  - Thread pools manage thread lifecycle efficiently
 *       - Atomic classes provide lock-free thread safety
 *       - Synchronizers (CountDownLatch, etc.) coordinate threads
 *       - Concurrent collections are thread-safe without external sync
 *
 * Key concepts covered:
 *   1. ExecutorService and thread pools
 *   2. Callable and Future
 *   3. Atomic variables (AtomicInteger, AtomicLong)
 *   4. CountDownLatch
 *   5. CyclicBarrier
 *   6. Semaphore
 *   7. ConcurrentHashMap
 * ============================================================
 */
public class ConcurrencyDemo {

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  CONCURRENCY UTILITIES");
        System.out.println("====================================\n");

        // =========================================================
        // 1. EXECUTOR SERVICE & THREAD POOLS
        // =========================================================
        System.out.println("--- 1. ExecutorService & Thread Pools ---");

        // Fixed thread pool — reuses a fixed number of threads
        // Tasks wait in a queue when all threads are busy
        ExecutorService fixedPool = Executors.newFixedThreadPool(3);

        for (int i = 1; i <= 5; i++) {
            final int taskId = i;
            fixedPool.submit(() -> {
                System.out.println("  Task " + taskId + " on " + Thread.currentThread().getName());
                try { Thread.sleep(100); } catch (InterruptedException e) { }
            });
        }

        fixedPool.shutdown(); // No new tasks; finishes existing ones
        fixedPool.awaitTermination(5, TimeUnit.SECONDS); // Wait for completion
        System.out.println("  All tasks completed.");

        // Other pool types:
        // Executors.newCachedThreadPool()      — grows/shrinks dynamically
        // Executors.newSingleThreadExecutor()   — single thread, tasks queued
        // Executors.newScheduledThreadPool(n)   — for delayed/periodic tasks
        System.out.println();

        // =========================================================
        // 2. CALLABLE AND FUTURE
        // =========================================================
        System.out.println("--- 2. Callable & Future ---");

        // Callable is like Runnable but returns a value and can throw exceptions.
        // Future represents the result of an async computation.

        ExecutorService pool = Executors.newFixedThreadPool(3);

        // Submit multiple Callable tasks
        List<Future<String>> futures = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            final int id = i;
            Future<String> future = pool.submit(() -> {
                Thread.sleep(100 * id); // Simulate work
                return "Result from task " + id;
            });
            futures.add(future);
        }

        // Collect results — future.get() blocks until result is ready
        for (Future<String> future : futures) {
            System.out.println("  " + future.get()); // get() blocks until done
        }

        // invokeAll — submit all, wait for all to complete
        List<Callable<Integer>> tasks = List.of(
                () -> { Thread.sleep(100); return 1; },
                () -> { Thread.sleep(200); return 2; },
                () -> { Thread.sleep(50);  return 3; }
        );
        List<Future<Integer>> allResults = pool.invokeAll(tasks);
        System.out.print("  invokeAll results: ");
        for (Future<Integer> f : allResults) {
            System.out.print(f.get() + " ");
        }
        System.out.println();

        // invokeAny — returns the result of the FIRST completed task
        Integer fastest = pool.invokeAny(tasks);
        System.out.println("  invokeAny (fastest): " + fastest);

        pool.shutdown();
        System.out.println();

        // =========================================================
        // 3. ATOMIC VARIABLES
        // =========================================================
        System.out.println("--- 3. Atomic Variables ---");

        // AtomicInteger provides lock-free thread-safe operations
        // Uses CAS (Compare-And-Swap) instructions at the hardware level
        AtomicInteger atomicCounter = new AtomicInteger(0);

        ExecutorService atomicPool = Executors.newFixedThreadPool(4);
        for (int i = 0; i < 4; i++) {
            atomicPool.submit(() -> {
                for (int j = 0; j < 10000; j++) {
                    atomicCounter.incrementAndGet(); // Atomic increment
                }
            });
        }
        atomicPool.shutdown();
        atomicPool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("  AtomicInteger (expected 40000): " + atomicCounter.get());

        // Other useful atomic operations:
        AtomicLong atomicLong = new AtomicLong(10);
        System.out.println("  getAndAdd(5): " + atomicLong.getAndAdd(5) + " -> " + atomicLong.get());
        System.out.println("  compareAndSet(15, 20): " + atomicLong.compareAndSet(15, 20) + " -> " + atomicLong.get());
        System.out.println("  updateAndGet(x -> x * 2): " + atomicLong.updateAndGet(x -> x * 2));
        System.out.println();

        // =========================================================
        // 4. COUNTDOWN LATCH
        // =========================================================
        System.out.println("--- 4. CountDownLatch ---");

        // CountDownLatch lets one or more threads wait until a set of
        // operations being performed by other threads completes.
        // The count can only go DOWN — it's one-shot, not reusable.

        int workerCount = 3;
        CountDownLatch latch = new CountDownLatch(workerCount);

        for (int i = 1; i <= workerCount; i++) {
            final int id = i;
            new Thread(() -> {
                try {
                    Thread.sleep(100 * id);
                    System.out.println("  Worker " + id + " done");
                    latch.countDown(); // Decrement the count
                } catch (InterruptedException e) { }
            }).start();
        }

        System.out.println("  Main thread waiting for workers...");
        latch.await(); // Block until count reaches 0
        System.out.println("  All workers finished!");
        System.out.println();

        // =========================================================
        // 5. CYCLIC BARRIER
        // =========================================================
        System.out.println("--- 5. CyclicBarrier ---");

        // CyclicBarrier lets threads wait for each other at a common point.
        // Unlike CountDownLatch, it's REUSABLE (hence "cyclic").

        int parties = 3;
        CyclicBarrier barrier = new CyclicBarrier(parties, () -> {
            // This runs when all parties arrive at the barrier
            System.out.println("  >> All threads reached the barrier!");
        });

        for (int i = 1; i <= parties; i++) {
            final int id = i;
            new Thread(() -> {
                try {
                    System.out.println("  Thread " + id + " doing phase 1...");
                    Thread.sleep(100 * id);
                    barrier.await(); // Wait for all threads

                    System.out.println("  Thread " + id + " doing phase 2...");
                    Thread.sleep(100 * id);
                    barrier.await(); // Reusable — barrier resets!
                } catch (Exception e) { }
            }).start();
        }
        Thread.sleep(1000); // Wait for demo to complete
        System.out.println();

        // =========================================================
        // 6. SEMAPHORE
        // =========================================================
        System.out.println("--- 6. Semaphore ---");

        // Semaphore controls access to a shared resource by maintaining
        // a set of permits. Think of it as a bouncer at a club.

        Semaphore semaphore = new Semaphore(2); // Only 2 threads at a time

        ExecutorService semPool = Executors.newFixedThreadPool(5);
        for (int i = 1; i <= 5; i++) {
            final int id = i;
            semPool.submit(() -> {
                try {
                    System.out.println("  Thread " + id + " waiting for permit...");
                    semaphore.acquire(); // Block until permit available
                    System.out.println("  Thread " + id + " ACQUIRED permit");
                    Thread.sleep(200);
                    System.out.println("  Thread " + id + " releasing permit");
                    semaphore.release();
                } catch (InterruptedException e) { }
            });
        }
        semPool.shutdown();
        semPool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println();

        // =========================================================
        // 7. CONCURRENT HASH MAP
        // =========================================================
        System.out.println("--- 7. ConcurrentHashMap ---");

        // ConcurrentHashMap is thread-safe without locking the entire map.
        // It uses fine-grained locking (lock striping) for high concurrency.

        ConcurrentHashMap<String, AtomicInteger> wordCount = new ConcurrentHashMap<>();
        String[] words = {"hello", "world", "hello", "java", "world", "hello"};

        ExecutorService mapPool = Executors.newFixedThreadPool(3);
        for (String word : words) {
            mapPool.submit(() -> {
                // computeIfAbsent + increment is atomic
                wordCount.computeIfAbsent(word, k -> new AtomicInteger(0)).incrementAndGet();
            });
        }
        mapPool.shutdown();
        mapPool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("  Word counts: " + wordCount);

        System.out.println();

        // =========================================================
        // 8. BLOCKING QUEUE
        // =========================================================
        System.out.println("--- 8. BlockingQueue ---");

        // BlockingQueue provides thread-safe put/take with blocking.
        // This is the PREFERRED way to implement producer-consumer
        // (instead of wait/notify). The JDK handles all synchronization.
        //
        // Implementations:
        //   ArrayBlockingQueue  — bounded, backed by array
        //   LinkedBlockingQueue — optionally bounded, backed by linked nodes
        //   PriorityBlockingQueue — unbounded, priority ordering
        //   SynchronousQueue    — zero capacity, direct hand-off

        BlockingQueue<String> queue = new ArrayBlockingQueue<>(3);

        // Producer
        Thread bqProducer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    String item = "Item-" + i;
                    queue.put(item); // Blocks if queue is full
                    System.out.println("  [Producer] put: " + item);
                    Thread.sleep(50);
                }
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });

        // Consumer
        Thread bqConsumer = new Thread(() -> {
            try {
                for (int i = 0; i < 5; i++) {
                    String item = queue.take(); // Blocks if queue is empty
                    System.out.println("  [Consumer] took: " + item);
                    Thread.sleep(150); // Slower consumer
                }
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });

        bqProducer.start();
        bqConsumer.start();
        bqProducer.join();
        bqConsumer.join();
        System.out.println();

        // =========================================================
        // 9. COPYONWRITEARRAYLIST
        // =========================================================
        System.out.println("--- 9. CopyOnWriteArrayList ---");

        // CopyOnWriteArrayList creates a new copy of the array on EVERY write.
        // Reads never block — they always see a consistent snapshot.
        // Perfect for: event listener lists, configuration lists
        // Bad for: frequent writes (copying is expensive)

        var cowList = new java.util.concurrent.CopyOnWriteArrayList<>(List.of("A", "B", "C"));

        // Safe to iterate and modify concurrently — no ConcurrentModificationException
        ExecutorService cowPool = Executors.newFixedThreadPool(2);
        cowPool.submit(() -> {
            for (String s : cowList) { // Iterator sees snapshot at creation time
                System.out.println("  [Reader] " + s);
                try { Thread.sleep(50); } catch (InterruptedException e) { }
            }
        });
        cowPool.submit(() -> {
            try { Thread.sleep(25); } catch (InterruptedException e) { }
            cowList.add("D"); // Write creates new internal array
            System.out.println("  [Writer] Added D");
        });
        cowPool.shutdown();
        cowPool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("  Final list: " + cowList);
        System.out.println();

        // =========================================================
        // 10. COMPARISON GUIDE
        // =========================================================
        System.out.println("--- 10. When to Use What ---");
        System.out.println("""
          THREAD POOLS:
            FixedThreadPool     — known number of CPU tasks
            CachedThreadPool    — many short-lived tasks
            SingleThreadExecutor — sequential task processing
            ScheduledThreadPool — delayed/periodic tasks
            VirtualThreadPerTask — I/O-bound tasks (Java 21)

          SYNCHRONIZERS:
            CountDownLatch  — wait for N events (one-shot)
            CyclicBarrier   — threads wait for each other (reusable)
            Semaphore       — limit concurrent access (permits)
            Phaser          — flexible barrier (phases, dynamic parties)

          CONCURRENT COLLECTIONS:
            ConcurrentHashMap       — thread-safe map, high concurrency
            CopyOnWriteArrayList    — read-heavy, rare writes
            BlockingQueue           — producer-consumer pattern
            ConcurrentLinkedQueue   — lock-free queue
        """);
    }
}
