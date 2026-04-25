package com.advanced._43_lld_case_studies;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * ============================================================
 * LLD CASE STUDY: In-Memory Key-Value Store with Transactions
 * ============================================================
 *
 * CLASSIC INTERVIEW VARIANT:
 *   "Build an in-memory KV store. Add BEGIN/COMMIT/ROLLBACK that nests."
 *
 * WHAT MAKES IT INTERESTING:
 *   - Nested transactions → stack of overlay maps (a.k.a. "write set" per scope).
 *   - COMMIT merges inner scope into outer scope.
 *   - ROLLBACK discards inner scope.
 *   - Reads see: innermost overlay with the key, fall back to outer, finally
 *     fall back to the committed store.
 *
 * COMPLEXITY:
 *   get:   O(depth) worst case (walk overlays).
 *   put:   O(1).
 *   commit: O(size of innermost overlay).
 *   rollback: O(1).
 *
 * Extensions a senior interviewer may ask for:
 *   1. Concurrency — multiple threads each with their own transaction stack.
 *      Solution: per-thread (ThreadLocal) stack, or explicit session object.
 *   2. Isolation levels — snapshot isolation via MVCC (versioned values).
 *   3. Secondary indexes — maintain a reverse map from value → keys.
 *   4. TTL — see LruCacheWithTtl.java.
 *   5. Durability — append to a write-ahead log on commit.
 *
 * THIS FILE models a single-session KV store with nested transactions.
 * ============================================================
 */
public class InMemoryKeyValueStore {

    // =========================================================
    // SENTINEL for "deleted in this scope" — distinct from null.
    // =========================================================
    private static final Object TOMBSTONE = new Object();

    // =========================================================
    // KV STORE with transactional stack
    // =========================================================
    static class TxKVStore {
        private final ConcurrentMap<String, Object> committed = new ConcurrentHashMap<>();

        /** Per-transaction overlay. Top of stack = innermost active scope. */
        private final java.util.Deque<ConcurrentMap<String, Object>> scopes = new java.util.ArrayDeque<>();

        public void set(String key, String value) {
            if (scopes.isEmpty()) committed.put(key, value);
            else scopes.peek().put(key, value);
        }

        public void delete(String key) {
            if (scopes.isEmpty()) committed.remove(key);
            else scopes.peek().put(key, TOMBSTONE);
        }

        public String get(String key) {
            // Walk overlays newest → oldest
            for (Map<String, Object> scope : scopes) {
                if (scope.containsKey(key)) {
                    Object v = scope.get(key);
                    return v == TOMBSTONE ? null : (String) v;
                }
            }
            return (String) committed.get(key);
        }

        public void begin() {
            scopes.push(new ConcurrentHashMap<>());
        }

        /** Discards the innermost scope. */
        public void rollback() {
            if (scopes.isEmpty()) throw new IllegalStateException("No active transaction");
            scopes.pop();
        }

        /** Merges innermost scope INTO next outer — or into committed if top-level. */
        public void commit() {
            if (scopes.isEmpty()) throw new IllegalStateException("No active transaction");
            Map<String, Object> top = scopes.pop();
            Map<String, Object> target = scopes.isEmpty() ? committed : scopes.peek();
            for (var e : top.entrySet()) {
                if (e.getValue() == TOMBSTONE) target.remove(e.getKey());
                else target.put(e.getKey(), e.getValue());
            }
        }

        public int depth() { return scopes.size(); }
    }

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  LLD: IN-MEMORY KV WITH TRANSACTIONS");
        System.out.println("====================================\n");

        TxKVStore db = new TxKVStore();

        db.set("balance", "100");
        System.out.println("balance = " + db.get("balance"));

        db.begin();
        db.set("balance", "90");
        System.out.println("[tx1] balance = " + db.get("balance"));

        db.begin();
        db.set("balance", "80");
        db.set("item", "laptop");
        System.out.println("[tx2] balance = " + db.get("balance") + ", item = " + db.get("item"));
        db.rollback();                              // inner tx discarded

        System.out.println("[after rollback tx2] balance = " + db.get("balance")
                + ", item = " + db.get("item"));    // item should be null

        db.commit();                                 // outer tx merges into committed
        System.out.println("[committed] balance = " + db.get("balance"));

        System.out.println("\nDelete-in-tx semantics:");
        db.begin();
        db.delete("balance");
        System.out.println("  [tx] get(balance) after delete = " + db.get("balance"));
        db.rollback();
        System.out.println("  [after rollback] get(balance) = " + db.get("balance"));

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Why TOMBSTONE? null alone can't distinguish "deleted in this scope"
              from "absent in this scope". Without it, a delete in an inner tx
              would seemingly fall through to the outer scope's value.
            - Could we use COW (copy-on-write) snapshot of committed instead of
              overlays? Yes — but each commit is now O(N) to swap snapshot.
              Overlays let commit cost scale with WRITES, not total size.
            - How would you handle MULTIPLE concurrent sessions?
                a) Give each session its own Deque<Map> (pass around as session id).
                b) MVCC: each committed value has a version; readers see the
                   snapshot at their start time.
            - For durability add WAL: append (key, value, txId) to a log before
              committed.put(...). On restart, replay the log.
            - ConcurrentHashMap for 'committed' matters only if other sessions
              can read concurrently while one session is mid-commit.
            """);

        // Silence unused import in this file's demo path
        new AtomicLong();
    }
}
