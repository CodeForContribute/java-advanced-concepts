package com.advanced._09_threads_sync;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * ============================================================
 * TOPIC: Threads & Synchronization
 * ============================================================
 *
 * What: Java threads are the fundamental unit of concurrent execution.
 *       Synchronization mechanisms prevent race conditions when
 *       multiple threads access shared data.
 *
 * Why:  - Utilize multi-core CPUs effectively
 *       - Keep applications responsive (background processing)
 *       - Handle concurrent I/O operations
 *
 * Key concepts covered:
 *   1. Creating threads (Thread, Runnable)
 *   2. Thread lifecycle and states
 *   3. synchronized keyword (blocks and methods)
 *   4. volatile keyword
 *   5. wait(), notify(), notifyAll()
 *   6. ReentrantLock and ReadWriteLock
 *   7. Deadlock demonstration
 * ============================================================
 */
public class ThreadSyncDemo {

    // =========================================================
    // 1. SHARED MUTABLE STATE — THE PROBLEM
    // =========================================================
    // Without synchronization, concurrent access to shared state
    // causes race conditions. This counter will NOT reach 20000.

    static int unsafeCounter = 0;
    static int safeCounter = 0;
    static final Object lock = new Object();

    // =========================================================
    // 2. VOLATILE KEYWORD
    // =========================================================
    // volatile ensures that reads/writes go directly to main memory,
    // not CPU cache. It guarantees VISIBILITY but NOT atomicity.
    // Use for flags that are read by one thread and written by another.

    static volatile boolean running = true;

    // =========================================================
    // 3. REENTRANT LOCK
    // =========================================================
    // More flexible than synchronized:
    //   - Can try to acquire (tryLock)
    //   - Can be interrupted while waiting
    //   - Supports fairness (longest-waiting thread gets lock first)

    static class SafeCounterWithLock {
        private int count = 0;
        private final Lock lock = new ReentrantLock();

        void increment() {
            lock.lock();
            try {
                count++;
            } finally {
                // ALWAYS unlock in finally to prevent deadlocks
                lock.unlock();
            }
        }

        int getCount() { return count; }
    }

    // =========================================================
    // 4. READ-WRITE LOCK
    // =========================================================
    // Multiple readers can hold the lock simultaneously,
    // but writers get exclusive access. Great for read-heavy workloads.

    static class CachedData {
        private String data = "initial";
        private final ReadWriteLock rwLock = new ReentrantReadWriteLock();

        String read() {
            rwLock.readLock().lock();
            try {
                return data;
            } finally {
                rwLock.readLock().unlock();
            }
        }

        void write(String newData) {
            rwLock.writeLock().lock();
            try {
                data = newData;
            } finally {
                rwLock.writeLock().unlock();
            }
        }
    }

    // =========================================================
    // 5. PRODUCER-CONSUMER WITH wait/notify
    // =========================================================
    static class BoundedBuffer {
        private final int[] buffer;
        private int count = 0;
        private int putIndex = 0;
        private int takeIndex = 0;

        BoundedBuffer(int capacity) {
            buffer = new int[capacity];
        }

        // Producer: add item to buffer
        synchronized void put(int value) throws InterruptedException {
            // MUST use while (not if) — spurious wakeups can happen
            while (count == buffer.length) {
                System.out.println("    Buffer full, producer waiting...");
                wait(); // Releases the lock and waits
            }
            buffer[putIndex] = value;
            putIndex = (putIndex + 1) % buffer.length;
            count++;
            System.out.println("    Produced: " + value + " (buffer size: " + count + ")");
            notifyAll(); // Wake up waiting consumers
        }

        // Consumer: remove item from buffer
        synchronized int take() throws InterruptedException {
            while (count == 0) {
                System.out.println("    Buffer empty, consumer waiting...");
                wait();
            }
            int value = buffer[takeIndex];
            takeIndex = (takeIndex + 1) % buffer.length;
            count--;
            System.out.println("    Consumed: " + value + " (buffer size: " + count + ")");
            notifyAll(); // Wake up waiting producers
            return value;
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws InterruptedException {
        System.out.println("====================================");
        System.out.println("  THREADS & SYNCHRONIZATION");
        System.out.println("====================================\n");

        // =========================================================
        // 1. CREATING THREADS
        // =========================================================
        System.out.println("--- 1. Creating Threads ---");

        // Way 1: Extending Thread class
        Thread thread1 = new Thread() {
            @Override
            public void run() {
                System.out.println("  Thread (extend): " + Thread.currentThread().getName());
            }
        };

        // Way 2: Implementing Runnable (preferred — allows extending other classes)
        Thread thread2 = new Thread(() ->
                System.out.println("  Thread (Runnable): " + Thread.currentThread().getName()));

        thread1.start(); // start() creates a new thread; run() would execute on current thread!
        thread2.start();
        thread1.join();  // Wait for thread1 to finish
        thread2.join();

        // Thread states: NEW -> RUNNABLE -> (BLOCKED/WAITING/TIMED_WAITING) -> TERMINATED
        System.out.println("  thread1 state after join: " + thread1.getState());
        System.out.println();

        // =========================================================
        // 2. RACE CONDITION DEMO
        // =========================================================
        System.out.println("--- 2. Race Condition ---");

        // Two threads incrementing an UNSAFE counter 10000 times each
        Thread t1 = new Thread(() -> { for (int i = 0; i < 10000; i++) unsafeCounter++; });
        Thread t2 = new Thread(() -> { for (int i = 0; i < 10000; i++) unsafeCounter++; });
        t1.start(); t2.start();
        t1.join(); t2.join();
        System.out.println("  Unsafe counter (expected 20000): " + unsafeCounter);
        // Result will often be < 20000 due to race condition!

        // Two threads incrementing a SAFE counter with synchronized
        Thread t3 = new Thread(() -> {
            for (int i = 0; i < 10000; i++) {
                synchronized (lock) { safeCounter++; }
            }
        });
        Thread t4 = new Thread(() -> {
            for (int i = 0; i < 10000; i++) {
                synchronized (lock) { safeCounter++; }
            }
        });
        t3.start(); t4.start();
        t3.join(); t4.join();
        System.out.println("  Safe counter (expected 20000):   " + safeCounter);
        System.out.println();

        // =========================================================
        // 3. VOLATILE — Visibility Guarantee
        // =========================================================
        System.out.println("--- 3. Volatile Flag ---");

        Thread worker = new Thread(() -> {
            int count = 0;
            while (running) { // Without volatile, this loop might never see the change!
                count++;
            }
            System.out.println("  Worker stopped after ~" + count + " iterations");
        });
        worker.start();
        Thread.sleep(10); // Let worker run for a bit
        running = false;  // This change is immediately visible because 'running' is volatile
        worker.join();
        System.out.println();

        // =========================================================
        // 4. REENTRANT LOCK
        // =========================================================
        System.out.println("--- 4. ReentrantLock ---");
        SafeCounterWithLock lockCounter = new SafeCounterWithLock();
        Thread t5 = new Thread(() -> { for (int i = 0; i < 10000; i++) lockCounter.increment(); });
        Thread t6 = new Thread(() -> { for (int i = 0; i < 10000; i++) lockCounter.increment(); });
        t5.start(); t6.start();
        t5.join(); t6.join();
        System.out.println("  Lock counter (expected 20000): " + lockCounter.getCount());
        System.out.println();

        // =========================================================
        // 5. PRODUCER-CONSUMER
        // =========================================================
        System.out.println("--- 5. Producer-Consumer (wait/notify) ---");
        BoundedBuffer buffer = new BoundedBuffer(3);

        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    buffer.put(i);
                    Thread.sleep(50);
                }
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });

        Thread consumer = new Thread(() -> {
            try {
                for (int i = 0; i < 5; i++) {
                    buffer.take();
                    Thread.sleep(100); // Consumer is slower
                }
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });

        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
        System.out.println();

        // =========================================================
        // 6. DEADLOCK DEMONSTRATION
        // =========================================================
        System.out.println("--- 6. Deadlock (Avoided) ---");
        System.out.println("  Deadlock occurs when two threads each hold a lock");
        System.out.println("  and wait for the other's lock.");
        System.out.println("  Prevention: always acquire locks in the SAME order!");

        Object lockA = new Object();
        Object lockB = new Object();

        // CORRECT: Both threads acquire lockA first, then lockB
        Thread safe1 = new Thread(() -> {
            synchronized (lockA) {
                synchronized (lockB) {
                    System.out.println("  safe1: got both locks");
                }
            }
        });
        Thread safe2 = new Thread(() -> {
            synchronized (lockA) { // Same order as safe1!
                synchronized (lockB) {
                    System.out.println("  safe2: got both locks");
                }
            }
        });
        safe1.start(); safe2.start();
        safe1.join(); safe2.join();
        System.out.println("  No deadlock — locks acquired in consistent order!");
        System.out.println();

        // =========================================================
        // 7. ALL THREAD STATES
        // =========================================================
        System.out.println("--- 7. Thread States Demo ---");
        // Thread lifecycle: NEW → RUNNABLE → {BLOCKED, WAITING, TIMED_WAITING} → TERMINATED
        //
        // NEW:           Thread created but not started
        // RUNNABLE:      Executing or ready to execute (OS scheduler decides)
        // BLOCKED:       Waiting to enter a synchronized block (another thread holds the lock)
        // WAITING:       Waiting indefinitely (Object.wait(), Thread.join(), LockSupport.park())
        // TIMED_WAITING: Waiting with timeout (Thread.sleep(), wait(timeout), join(timeout))
        // TERMINATED:    Run method completed or exception thrown

        Object stateLock = new Object();

        Thread stateThread = new Thread(() -> {
            synchronized (stateLock) {
                try {
                    stateLock.wait(); // -> WAITING state
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        System.out.println("  After new Thread():  " + stateThread.getState());   // NEW

        stateThread.start();
        Thread.sleep(50); // Give it time to enter wait()
        System.out.println("  After wait():        " + stateThread.getState());   // WAITING

        synchronized (stateLock) {
            stateLock.notify(); // Wake it up
        }
        stateThread.join();
        System.out.println("  After completion:    " + stateThread.getState());   // TERMINATED
        System.out.println();

        // =========================================================
        // 8. THREAD INTERRUPTION
        // =========================================================
        System.out.println("--- 8. Thread Interruption ---");
        // interrupt() is the cooperative mechanism for stopping threads.
        // It does NOT forcefully stop a thread — the thread must CHECK for it.
        //
        // Two mechanisms:
        //   1. Thread.interrupted() / isInterrupted() — check the flag
        //   2. InterruptedException — thrown by blocking methods (sleep, wait, join)
        //
        // IMPORTANT: When you catch InterruptedException, the interrupt flag
        // is CLEARED. You should either re-interrupt or propagate.

        Thread interruptDemo = new Thread(() -> {
            int count = 0;
            while (!Thread.currentThread().isInterrupted()) {
                count++;
                if (count % 100000 == 0) {
                    // Periodically check — non-blocking work must check explicitly
                }
            }
            System.out.println("  Interrupted after " + count + " iterations");
        });
        interruptDemo.start();
        Thread.sleep(5);
        interruptDemo.interrupt(); // Set the interrupt flag
        interruptDemo.join();

        // Interrupt during sleep
        Thread sleepingThread = new Thread(() -> {
            try {
                Thread.sleep(10000); // Will be interrupted before 10s
            } catch (InterruptedException e) {
                // InterruptedException CLEARS the interrupt flag!
                System.out.println("  Interrupted during sleep! Flag cleared: "
                        + !Thread.currentThread().isInterrupted());
                Thread.currentThread().interrupt(); // Re-set the flag (best practice)
            }
        });
        sleepingThread.start();
        Thread.sleep(50);
        sleepingThread.interrupt();
        sleepingThread.join();
        System.out.println();

        // =========================================================
        // 9. SYNCHRONIZED METHOD vs BLOCK
        // =========================================================
        System.out.println("--- 9. Synchronized Method vs Block ---");
        System.out.println("""
          synchronized METHOD:
            synchronized void foo() { ... }
            - Locks on 'this' (instance method) or ClassName.class (static method)
            - Entire method body is critical section
            - Simpler but coarser-grained

          synchronized BLOCK:
            synchronized (lockObject) { ... }
            - Locks on any object you choose
            - Only protects the code inside the block
            - Finer-grained — better performance (hold lock for less time)
            - Preferred for most cases

          RULE OF THUMB: Hold locks for the shortest time possible.
          Don't hold a lock during I/O, network calls, or expensive computations.
        """);
    }
}
