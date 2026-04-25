import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;

/**
 * Comprehensive Java Locking Examples for Interview Preparation
 *
 * Topics covered:
 *  1. synchronized method
 *  2. synchronized block
 *  3. Static synchronized (class-level lock)
 *  4. ReentrantLock (basic, fair, tryLock, timed)
 *  5. ReentrantReadWriteLock
 *  6. StampedLock (optimistic read)
 *  7. Condition variables (await/signal)
 *  8. volatile (visibility guarantee)
 *  9. AtomicInteger (CAS-based lock-free)
 * 10. Semaphore (counting lock)
 * 11. CountDownLatch
 * 12. CyclicBarrier
 * 13. Phaser
 * 14. LockSupport (park/unpark)
 * 15. Deadlock demonstration
 * 16. Double-checked locking (singleton)
 */
public class JavaLockingExamples {

    // ─────────────────────────────────────────────────────────────
    // 1. SYNCHRONIZED METHOD
    //    The intrinsic lock (monitor) of `this` instance is acquired.
    // ─────────────────────────────────────────────────────────────
    static class SynchronizedMethodExample {
        private int count = 0;

        public synchronized void increment() {
            count++; // only one thread at a time
        }

        public synchronized int getCount() {
            return count;
        }

        public static void main(String[] args) throws InterruptedException {
            SynchronizedMethodExample obj = new SynchronizedMethodExample();
            Thread t1 = new Thread(() -> { for (int i = 0; i < 1000; i++) obj.increment(); });
            Thread t2 = new Thread(() -> { for (int i = 0; i < 1000; i++) obj.increment(); });
            t1.start(); t2.start();
            t1.join();  t2.join();
            System.out.println("[SynchronizedMethod] Count = " + obj.getCount()); // 2000
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 2. SYNCHRONIZED BLOCK
    //    Finer granularity — lock only the critical section.
    // ─────────────────────────────────────────────────────────────
    static class SynchronizedBlockExample {
        private int count = 0;
        private final Object lock = new Object(); // explicit monitor object

        public void increment() {
            // Non-critical work can run concurrently here
            synchronized (lock) {
                count++; // only critical section is guarded
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 3. STATIC SYNCHRONIZED (Class-level lock)
    //    Locks on Class object, not instance — shared across ALL instances.
    // ─────────────────────────────────────────────────────────────
    static class StaticSyncExample {
        private static int staticCount = 0;

        public static synchronized void increment() {
            staticCount++;
        }

        // Equivalent using synchronized block on class literal:
        public static void incrementAlt() {
            synchronized (StaticSyncExample.class) {
                staticCount++;
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 4. REENTRANT LOCK
    //    Same thread can acquire the lock multiple times (reentrant).
    //    Must always unlock in finally block.
    // ─────────────────────────────────────────────────────────────
    static class ReentrantLockExample {
        private final ReentrantLock lock = new ReentrantLock();
        private int count = 0;

        // 4a. Basic lock/unlock
        public void increment() {
            lock.lock();
            try {
                count++;
            } finally {
                lock.unlock(); // ALWAYS in finally
            }
        }

        // 4b. tryLock — non-blocking attempt
        public boolean tryIncrement() {
            if (lock.tryLock()) {
                try {
                    count++;
                    return true;
                } finally {
                    lock.unlock();
                }
            }
            return false; // another thread holds the lock
        }

        // 4c. tryLock with timeout
        public boolean tryIncrementWithTimeout() throws InterruptedException {
            if (lock.tryLock(100, TimeUnit.MILLISECONDS)) {
                try {
                    count++;
                    return true;
                } finally {
                    lock.unlock();
                }
            }
            return false;
        }

        // 4d. Fair lock — FIFO ordering (may reduce throughput)
        private final ReentrantLock fairLock = new ReentrantLock(true);

        // 4e. Reentrancy demo — same thread can acquire multiple times
        public void reentrantDemo() {
            lock.lock();
            try {
                System.out.println("Outer lock, holdCount=" + lock.getHoldCount());
                lock.lock(); // reentrant — doesn't deadlock
                try {
                    System.out.println("Inner lock, holdCount=" + lock.getHoldCount());
                } finally {
                    lock.unlock();
                }
            } finally {
                lock.unlock();
            }
        }

        // Introspection methods
        public void showLockInfo() {
            System.out.println("Is locked: "       + lock.isLocked());
            System.out.println("Is fair: "         + lock.isFair());
            System.out.println("Hold count: "      + lock.getHoldCount());
            System.out.println("Has queued threads: " + lock.hasQueuedThreads());
            System.out.println("Queue length: "    + lock.getQueueLength());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 5. READ-WRITE LOCK
    //    Multiple readers OR one writer at a time — boosts read-heavy workloads.
    // ─────────────────────────────────────────────────────────────
    static class ReadWriteLockExample {
        private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
        private final Lock readLock  = rwLock.readLock();
        private final Lock writeLock = rwLock.writeLock();
        private int data = 0;

        public int read() {
            readLock.lock();
            try {
                return data; // multiple threads can read concurrently
            } finally {
                readLock.unlock();
            }
        }

        public void write(int value) {
            writeLock.lock();
            try {
                data = value; // exclusive access
            } finally {
                writeLock.unlock();
            }
        }

        // Lock downgrade: write → read (allowed); read → write (NOT allowed)
        public int writeAndReadAtomically(int newValue) {
            writeLock.lock();
            try {
                data = newValue;
                readLock.lock(); // acquire read while holding write
            } finally {
                writeLock.unlock(); // release write — now holding only read
            }
            try {
                return data;
            } finally {
                readLock.unlock();
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 6. STAMPED LOCK (Java 8+)
    //    Optimistic reads avoid lock acquisition entirely.
    //    Not reentrant — cannot be used recursively.
    // ─────────────────────────────────────────────────────────────
    static class StampedLockExample {
        private final StampedLock stampedLock = new StampedLock();
        private double x, y;

        // Pessimistic write
        public void move(double dx, double dy) {
            long stamp = stampedLock.writeLock();
            try {
                x += dx;
                y += dy;
            } finally {
                stampedLock.unlockWrite(stamp);
            }
        }

        // Optimistic read — no lock taken; validate before using data
        public double distanceFromOrigin() {
            long stamp = stampedLock.tryOptimisticRead();
            double cx = x, cy = y;
            if (!stampedLock.validate(stamp)) {
                // A write happened — fall back to real read lock
                stamp = stampedLock.readLock();
                try {
                    cx = x; cy = y;
                } finally {
                    stampedLock.unlockRead(stamp);
                }
            }
            return Math.sqrt(cx * cx + cy * cy);
        }

        // Upgrade from optimistic → read → write
        public void moveIfOrigin() {
            long stamp = stampedLock.tryOptimisticRead();
            double cx = x, cy = y;
            if (!stampedLock.validate(stamp)) {
                stamp = stampedLock.readLock();
                try {
                    cx = x; cy = y;
                } finally {
                    stampedLock.unlockRead(stamp);
                }
            }
            if (cx == 0 && cy == 0) {
                long writeStamp = stampedLock.tryConvertToWriteLock(stamp);
                if (writeStamp != 0L) {
                    stamp = writeStamp;
                    x = 1; y = 1;
                } else {
                    stamp = stampedLock.writeLock();
                    try { x = 1; y = 1; } finally { stampedLock.unlockWrite(stamp); }
                    return;
                }
            }
            stampedLock.unlock(stamp);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 7. CONDITION VARIABLES (await / signal)
    //    Fine-grained thread coordination tied to a ReentrantLock.
    //    Replaces Object.wait()/notify() in a type-safe way.
    // ─────────────────────────────────────────────────────────────
    static class ConditionExample {
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition notFull  = lock.newCondition();
        private final Condition notEmpty = lock.newCondition();
        private final Object[] items = new Object[10];
        private int head, tail, count;

        // Producer
        public void put(Object item) throws InterruptedException {
            lock.lock();
            try {
                while (count == items.length) notFull.await(); // release lock and wait
                items[tail] = item;
                if (++tail == items.length) tail = 0;
                count++;
                notEmpty.signal(); // wake one waiting consumer
            } finally {
                lock.unlock();
            }
        }

        // Consumer
        public Object take() throws InterruptedException {
            lock.lock();
            try {
                while (count == 0) notEmpty.await();
                Object item = items[head];
                if (++head == items.length) head = 0;
                count--;
                notFull.signal();
                return item;
            } finally {
                lock.unlock();
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 8. VOLATILE
    //    Ensures visibility (not atomicity) — no caching in CPU registers.
    //    Sufficient for a single-writer, multi-reader flag.
    // ─────────────────────────────────────────────────────────────
    static class VolatileExample {
        private volatile boolean running = true;

        public void stop() {
            running = false; // write visible to all threads immediately
        }

        public void run() {
            while (running) { // always reads from main memory
                // do work
            }
        }

        // volatile guarantees happens-before for the write→read pair,
        // but does NOT make compound operations (i++) atomic.
    }

    // ─────────────────────────────────────────────────────────────
    // 9. ATOMIC CLASSES (CAS — lock-free)
    //    Uses CPU-level compare-and-swap — no OS-level lock.
    // ─────────────────────────────────────────────────────────────
    static class AtomicExample {
        private final AtomicInteger counter = new AtomicInteger(0);
        private final AtomicLong    longVal = new AtomicLong(0);
        private final AtomicBoolean flag    = new AtomicBoolean(false);
        private final AtomicReference<String> ref = new AtomicReference<>("initial");

        public void demo() {
            counter.incrementAndGet();           // ++counter
            counter.getAndIncrement();           // counter++
            counter.addAndGet(5);                // counter += 5
            counter.compareAndSet(6, 100);       // if(counter==6) counter=100
            // Returns true if swap happened

            // ABA problem mitigation:
            AtomicStampedReference<String> stamped =
                new AtomicStampedReference<>("A", 0);
            int[] stampHolder = new int[1];
            String val = stamped.get(stampHolder);
            stamped.compareAndSet(val, "B", stampHolder[0], stampHolder[0] + 1);
        }

        // LongAdder — better than AtomicLong under high contention
        private final LongAdder adder = new LongAdder();

        public void highContention() {
            adder.increment();          // internally stripes across cells
            long sum = adder.sum();     // aggregate all cells
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 10. SEMAPHORE
    //     Controls access to a pool of N permits (resources).
    // ─────────────────────────────────────────────────────────────
    static class SemaphoreExample {
        // Allow at most 3 threads into the critical section simultaneously
        private final Semaphore semaphore = new Semaphore(3);

        public void accessResource() throws InterruptedException {
            semaphore.acquire();        // decrements permit count; blocks if 0
            try {
                System.out.println(Thread.currentThread().getName() + " using resource");
                Thread.sleep(500);
            } finally {
                semaphore.release();    // increments permit count
            }
        }

        // Binary semaphore as a non-reentrant mutex
        private final Semaphore mutex = new Semaphore(1);

        // tryAcquire — non-blocking
        public boolean tryAccess() {
            if (semaphore.tryAcquire()) {
                try { return true; } finally { semaphore.release(); }
            }
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 11. COUNTDOWNLATCH
    //     One-time barrier — wait until N events complete.
    //     Cannot be reset after reaching zero.
    // ─────────────────────────────────────────────────────────────
    static class CountDownLatchExample {
        static void demo() throws InterruptedException {
            int N = 3;
            CountDownLatch startSignal = new CountDownLatch(1); // gun
            CountDownLatch doneSignal  = new CountDownLatch(N); // finish line

            for (int i = 0; i < N; i++) {
                int id = i;
                new Thread(() -> {
                    try {
                        startSignal.await(); // wait for starter
                        System.out.println("Worker " + id + " running");
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        doneSignal.countDown(); // signal done
                    }
                }).start();
            }

            System.out.println("Ready... GO!");
            startSignal.countDown();         // release all workers
            doneSignal.await();              // wait for all to finish
            System.out.println("All workers done");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 12. CYCLIC BARRIER
    //     Reusable barrier — all parties wait until everyone arrives.
    //     Useful for iterative algorithms (e.g., parallel matrix ops).
    // ─────────────────────────────────────────────────────────────
    static class CyclicBarrierExample {
        static void demo() throws InterruptedException {
            int parties = 3;
            CyclicBarrier barrier = new CyclicBarrier(parties, () ->
                System.out.println("--- All threads reached barrier, continuing ---")
            );

            for (int i = 0; i < parties; i++) {
                int id = i;
                new Thread(() -> {
                    try {
                        System.out.println("Thread " + id + " phase 1");
                        barrier.await(); // wait for everyone

                        System.out.println("Thread " + id + " phase 2");
                        barrier.await(); // reusable — same barrier, next round
                    } catch (InterruptedException | BrokenBarrierException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 13. PHASER (Java 7+)
    //     Flexible generalization of CountDownLatch + CyclicBarrier.
    //     Supports dynamic registration/deregistration of parties.
    // ─────────────────────────────────────────────────────────────
    static class PhaserExample {
        static void demo() {
            Phaser phaser = new Phaser(1); // register self (main thread)

            for (int i = 0; i < 3; i++) {
                phaser.register(); // register each worker
                int id = i;
                new Thread(() -> {
                    System.out.println("Worker " + id + " phase 0");
                    phaser.arriveAndAwaitAdvance(); // barrier for phase 0

                    System.out.println("Worker " + id + " phase 1");
                    phaser.arriveAndDeregister();   // done — deregister
                }).start();
            }

            phaser.arriveAndAwaitAdvance(); // main arrives at phase 0
            System.out.println("Main thread advancing to phase 1");
            phaser.arriveAndDeregister();   // main deregisters
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 14. LOCKSUPPORT
    //     Low-level primitive. park() suspends; unpark(thread) resumes.
    //     Foundation for building custom synchronizers.
    // ─────────────────────────────────────────────────────────────
    static class LockSupportExample {
        static void demo() {
            Thread worker = new Thread(() -> {
                System.out.println("Worker: about to park");
                LockSupport.park();             // suspend until unparked
                System.out.println("Worker: resumed");
            });

            worker.start();

            try { Thread.sleep(200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            System.out.println("Main: calling unpark");
            LockSupport.unpark(worker);         // wake the worker

            // Key: unpark permits are "pre-issued" — unpark before park is safe
            // (unlike Object.notify which is lost if called before wait)
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 15. DEADLOCK DEMONSTRATION
    //     Two threads acquire locks in opposite order — classic deadlock.
    //     Fix: always acquire locks in a consistent global order.
    // ─────────────────────────────────────────────────────────────
    static class DeadlockExample {
        private static final Object LOCK_A = new Object();
        private static final Object LOCK_B = new Object();

        // ⚠ This WILL deadlock if both threads run concurrently
        static void deadlockThread1() throws InterruptedException {
            synchronized (LOCK_A) {
                Thread.sleep(50);
                synchronized (LOCK_B) { // waits for thread2 to release B
                    System.out.println("Thread1 acquired A then B");
                }
            }
        }

        static void deadlockThread2() throws InterruptedException {
            synchronized (LOCK_B) {
                Thread.sleep(50);
                synchronized (LOCK_A) { // waits for thread1 to release A
                    System.out.println("Thread2 acquired B then A");
                }
            }
        }

        // ✅ FIX: consistent lock ordering
        static void fixedThread2() throws InterruptedException {
            synchronized (LOCK_A) { // acquire A first — same order as thread1
                synchronized (LOCK_B) {
                    System.out.println("Thread2 (fixed) acquired A then B");
                }
            }
        }

        // ✅ FIX: use tryLock with timeout to avoid indefinite blocking
        static void tryLockFix() throws InterruptedException {
            ReentrantLock lockA = new ReentrantLock();
            ReentrantLock lockB = new ReentrantLock();

            if (lockA.tryLock(100, TimeUnit.MILLISECONDS)) {
                try {
                    if (lockB.tryLock(100, TimeUnit.MILLISECONDS)) {
                        try {
                            System.out.println("Both locks acquired");
                        } finally { lockB.unlock(); }
                    }
                } finally { lockA.unlock(); }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 16. DOUBLE-CHECKED LOCKING (Thread-safe Singleton)
    //     volatile is REQUIRED to prevent instruction reordering.
    // ─────────────────────────────────────────────────────────────
    static class Singleton {
        // volatile prevents the JVM from reordering:
        //   1. allocate memory
        //   2. write reference to instance field  ← reorder risk without volatile
        //   3. initialize object
        private static volatile Singleton instance;

        private Singleton() {}

        public static Singleton getInstance() {
            if (instance == null) {                  // first check (no lock)
                synchronized (Singleton.class) {
                    if (instance == null) {          // second check (with lock)
                        instance = new Singleton();
                    }
                }
            }
            return instance;
        }

        // ✅ Preferred alternative: initialization-on-demand holder idiom
        // Class loader guarantees thread safety with zero synchronization overhead
    }

    static class SingletonHolder {
        private SingletonHolder() {}

        private static class Holder {
            static final SingletonHolder INSTANCE = new SingletonHolder();
        }

        public static SingletonHolder getInstance() {
            return Holder.INSTANCE; // loaded lazily and thread-safely by JVM
        }
    }

    // ─────────────────────────────────────────────────────────────
    // MAIN — run all examples
    // ─────────────────────────────────────────────────────────────
    public static void main(String[] args) throws Exception {
        System.out.println("=== 1. Synchronized Method ===");
        SynchronizedMethodExample.main(args);

        System.out.println("\n=== 4. ReentrantLock ===");
        ReentrantLockExample rle = new ReentrantLockExample();
        rle.reentrantDemo();
        rle.showLockInfo();

        System.out.println("\n=== 11. CountDownLatch ===");
        CountDownLatchExample.demo();

        System.out.println("\n=== 12. CyclicBarrier ===");
        CyclicBarrierExample.demo();
        Thread.sleep(500);

        System.out.println("\n=== 13. Phaser ===");
        PhaserExample.demo();
        Thread.sleep(500);

        System.out.println("\n=== 14. LockSupport ===");
        LockSupportExample.demo();
        Thread.sleep(500);

        System.out.println("\n=== 16. Double-Checked Singleton ===");
        System.out.println("Singleton instance: " + Singleton.getInstance());
        System.out.println("Holder Singleton  : " + SingletonHolder.getInstance());
    }
}
