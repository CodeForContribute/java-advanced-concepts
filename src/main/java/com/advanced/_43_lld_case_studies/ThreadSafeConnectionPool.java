package com.advanced._43_lld_case_studies;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ============================================================
 * LLD CASE STUDY: Thread-Safe Connection Pool
 * ============================================================
 *
 * WHY THIS IS A GREAT INTERVIEW QUESTION:
 *   It combines object lifecycle, concurrency primitives, timeouts, and
 *   failure handling. Poor answers build a List<Connection> and call
 *   synchronized on it; good answers reach for BlockingQueue or Semaphore.
 *
 * REQUIREMENTS:
 *   - Fixed-size pool (min=max for simplicity; can parametrize).
 *   - borrow() blocks up to timeout if none available.
 *   - release() returns a connection to the pool.
 *   - Never leak connections if the caller throws.
 *   - Validate connections on borrow (lightweight), discard + recreate if bad.
 *
 * DESIGN CHOICES:
 *   - Use BlockingQueue<Connection> as the free list. Its put/poll-with-timeout
 *     handle blocking, timeout, and fairness for us.
 *   - Total-count tracker uses an AtomicInteger; the invariant is:
 *         free + inUse == totalCreated
 *     and totalCreated <= maxSize.
 *   - Provide `withConnection(...)` helper so callers don't forget release().
 *
 * Note: we model a fake "Connection" for demo purposes.
 * ============================================================
 */
public class ThreadSafeConnectionPool {

    // =========================================================
    // FAKE Connection  (real version would wrap java.sql.Connection)
    // =========================================================
    interface Connection extends AutoCloseable {
        boolean isValid();
        String query(String sql);
        @Override void close();
    }

    static class FakeConnection implements Connection {
        private final int id;
        private boolean open = true;
        FakeConnection(int id) { this.id = id; }

        @Override public boolean isValid() { return open; }
        @Override public String query(String sql) {
            if (!open) throw new IllegalStateException("Connection closed");
            return "[conn#" + id + "] " + sql;
        }
        @Override public void close() { open = false; }
        @Override public String toString() { return "FakeConnection#" + id; }
    }

    // =========================================================
    // POOL
    // =========================================================
    static class ConnectionPool implements AutoCloseable {
        private final int maxSize;
        private final BlockingQueue<Connection> idle;
        private final AtomicInteger totalCreated = new AtomicInteger();
        private final AtomicInteger connIdGen    = new AtomicInteger();
        private volatile boolean closed = false;

        ConnectionPool(int maxSize, int minSize) {
            this.maxSize = maxSize;
            this.idle = new LinkedBlockingQueue<>(maxSize);
            // warm up with minSize connections
            for (int i = 0; i < minSize; i++) idle.offer(createNew());
        }

        private Connection createNew() {
            totalCreated.incrementAndGet();
            return new FakeConnection(connIdGen.incrementAndGet());
        }

        public Connection borrow(long timeoutMs) throws InterruptedException {
            if (closed) throw new IllegalStateException("Pool closed");

            Connection c = idle.poll();                      // 1. fast path
            if (c == null && totalCreated.get() < maxSize) {
                // 2. create new if under capacity — CAS-style to avoid overshoot
                int cur = totalCreated.get();
                if (cur < maxSize && totalCreated.compareAndSet(cur, cur + 1)) {
                    return new FakeConnection(connIdGen.incrementAndGet());
                }
            }
            if (c == null) {                                  // 3. block
                c = idle.poll(timeoutMs, TimeUnit.MILLISECONDS);
                if (c == null) throw new java.util.concurrent.TimeoutException(
                        "No connection available in " + timeoutMs + "ms") {};
            }
            if (!c.isValid()) {                               // 4. validate
                totalCreated.decrementAndGet();
                return borrow(timeoutMs);                     // try again
            }
            return c;
        }

        public void release(Connection c) {
            if (closed || !c.isValid()) {
                totalCreated.decrementAndGet();
                try { c.close(); } catch (Exception ignored) {}
                return;
            }
            idle.offer(c);
        }

        /** Run work with a borrowed connection; guarantees release even on throw. */
        public <T> T withConnection(long timeoutMs, java.util.function.Function<Connection, T> work)
                throws InterruptedException {
            Connection c = borrow(timeoutMs);
            try { return work.apply(c); }
            finally { release(c); }
        }

        @Override
        public void close() {
            closed = true;
            Connection c;
            while ((c = idle.poll()) != null) c.close();
        }

        public int idleCount()    { return idle.size(); }
        public int totalCreated() { return totalCreated.get(); }
    }

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  LLD: THREAD-SAFE CONNECTION POOL");
        System.out.println("====================================\n");

        try (ConnectionPool pool = new ConnectionPool(/*max*/ 3, /*min*/ 1)) {

            System.out.println("Initial state: idle=" + pool.idleCount()
                    + "  created=" + pool.totalCreated());

            // 5 concurrent borrowers against a max of 3 — two should wait
            ExecutorService es = Executors.newVirtualThreadPerTaskExecutor();
            for (int i = 1; i <= 5; i++) {
                final int id = i;
                es.submit(() -> {
                    try {
                        Connection c = pool.borrow(1000);
                        System.out.println("  [req " + id + "] got " + c);
                        Thread.sleep(200);                    // simulate work
                        System.out.println("  [req " + id + "] " + c.query("SELECT " + id));
                        pool.release(c);
                    } catch (Exception e) {
                        System.out.println("  [req " + id + "] FAILED: " + e);
                    }
                });
            }
            es.shutdown();
            es.awaitTermination(5, TimeUnit.SECONDS);

            System.out.println("\nFinal state: idle=" + pool.idleCount()
                    + "  created=" + pool.totalCreated());
        }

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Why LinkedBlockingQueue? Gives us blocking poll-with-timeout for
              free. We don't need to touch wait/notify or Semaphore.
            - Why CAS on totalCreated? To avoid a race where 2 threads both see
              "under capacity" and each create a new connection → overshoot.
            - Validation on borrow is lightweight (isValid()). For SQL,
              use a cheap 'SELECT 1' with a sub-second timeout.
            - withConnection() is the "always finally release" escape hatch —
              the Spring JdbcTemplate / HikariCP equivalent.
            - Production pools you'd name-drop: HikariCP (fastest, default in
              Spring Boot), Apache DBCP2, c3p0. HikariCP's edge is ConcurrentBag
              (a specialized thread-affinity-aware pool, not a vanilla queue).
            - What about STALE connections (DB killed them)? Add idleTimeout
              and a validationQuery + testOnBorrow flag. HikariCP uses JDBC4
              isValid() and keepaliveTime.
            - Extension: "leak detection" — track borrow stack trace; if a
              connection isn't released within N seconds, log the trace.
            """);
    }
}
