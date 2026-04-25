package com.advanced._43_lld_case_studies;

import java.util.HashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * ============================================================
 * LLD CASE STUDY: LRU Cache with TTL (production-grade)
 * ============================================================
 *
 * Pure "LRU cache" is the single most-asked LLD question. The senior variant
 * adds TTL (time-to-live) and asks for O(1) get/put under concurrency.
 *
 * PLAIN LRU (the classic LeetCode answer):
 *   HashMap<K, Node>  +  doubly-linked list.
 *   get/put moves the node to the head; eviction removes the tail.
 *
 * WHY NOT LinkedHashMap(accessOrder=true)?
 *   You CAN build LRU in ~5 lines with it (see CollectionsDeepDiveDemo).
 *   Interviewers often want to see the underlying data structure, so I show
 *   the hand-rolled version here. Also: LinkedHashMap is NOT thread-safe,
 *   and adding TTL + custom eviction gets awkward.
 *
 * ADDING TTL:
 *   Each entry stores an expiresAtNs. On get() we check expiry lazily.
 *   This avoids a background cleaner thread for most use cases.
 *   For aggressive cleanup, run a scheduled purge of expired entries.
 *
 * THREAD SAFETY:
 *   A single ReentrantLock on the whole cache (coarse-grained) keeps
 *   implementation simple and is fast enough for most systems.
 *   For higher concurrency: Caffeine-style sketched expiry + lock striping.
 * ============================================================
 */
public class LruCacheWithTtl<K, V> {

    // =========================================================
    // INTERNAL NODE — doubly-linked list
    // =========================================================
    private static final class Node<K, V> {
        final K key;
        V value;
        long expiresAtNs;          // absolute deadline
        Node<K, V> prev, next;

        Node(K key, V value, long expiresAtNs) {
            this.key = key;
            this.value = value;
            this.expiresAtNs = expiresAtNs;
        }
    }

    private final int capacity;
    private final long defaultTtlNs;
    private final HashMap<K, Node<K, V>> map;
    private final Node<K, V> head;  // sentinel; head.next = most-recently-used
    private final Node<K, V> tail;  // sentinel; tail.prev = least-recently-used
    private final ReentrantLock lock = new ReentrantLock();

    public LruCacheWithTtl(int capacity, long defaultTtlMs) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be > 0");
        this.capacity = capacity;
        this.defaultTtlNs = defaultTtlMs * 1_000_000L;
        this.map  = new HashMap<>(capacity * 2);
        this.head = new Node<>(null, null, 0);
        this.tail = new Node<>(null, null, 0);
        head.next = tail;
        tail.prev = head;
    }

    // =========================================================
    // PUBLIC API — all O(1) amortized
    // =========================================================

    public V get(K key) {
        lock.lock();
        try {
            Node<K, V> n = map.get(key);
            if (n == null) return null;
            if (expired(n)) { evict(n); return null; }
            moveToHead(n);
            return n.value;
        } finally { lock.unlock(); }
    }

    public void put(K key, V value) { put(key, value, defaultTtlNs); }

    public void put(K key, V value, long ttlMs) {
        long ttlNs = ttlMs * 1_000_000L;
        lock.lock();
        try {
            Node<K, V> existing = map.get(key);
            long deadline = System.nanoTime() + ttlNs;
            if (existing != null) {
                existing.value = value;
                existing.expiresAtNs = deadline;
                moveToHead(existing);
                return;
            }
            Node<K, V> node = new Node<>(key, value, deadline);
            map.put(key, node);
            addToHead(node);
            if (map.size() > capacity) evictLru();
        } finally { lock.unlock(); }
    }

    public int size() { lock.lock(); try { return map.size(); } finally { lock.unlock(); } }

    // =========================================================
    // INTERNAL helpers (all run under lock)
    // =========================================================

    private boolean expired(Node<K, V> n) { return System.nanoTime() > n.expiresAtNs; }

    private void addToHead(Node<K, V> n) {
        n.prev = head;
        n.next = head.next;
        head.next.prev = n;
        head.next = n;
    }

    private void remove(Node<K, V> n) {
        n.prev.next = n.next;
        n.next.prev = n.prev;
    }

    private void moveToHead(Node<K, V> n) { remove(n); addToHead(n); }

    private void evictLru() {
        Node<K, V> lru = tail.prev;
        if (lru == head) return;             // empty
        evict(lru);
    }

    private void evict(Node<K, V> n) {
        remove(n);
        map.remove(n.key);
    }

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) throws InterruptedException {
        System.out.println("====================================");
        System.out.println("  LLD: LRU CACHE WITH TTL");
        System.out.println("====================================\n");

        LruCacheWithTtl<String, String> cache = new LruCacheWithTtl<>(3, 500);

        cache.put("A", "apple");
        cache.put("B", "banana");
        cache.put("C", "cherry");
        System.out.println("After inserting A, B, C  (cap=3):");
        System.out.println("  get(A) = " + cache.get("A") + "  → A becomes MRU");
        cache.put("D", "date");              // B is now LRU → evicted
        System.out.println("  After put(D):");
        System.out.println("    get(B) = " + cache.get("B") + "  (evicted as LRU)");
        System.out.println("    get(A) = " + cache.get("A"));
        System.out.println("    get(C) = " + cache.get("C"));
        System.out.println("    get(D) = " + cache.get("D"));

        System.out.println("\nTTL demo (500ms):");
        Thread.sleep(600);
        System.out.println("  After 600ms, all entries should be expired:");
        System.out.println("    get(A) = " + cache.get("A"));
        System.out.println("    get(D) = " + cache.get("D"));

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Why HashMap + DLL instead of TreeMap? O(1) vs O(log n) for access.
            - Why lazy TTL check on get()? Avoids a dedicated cleaner thread;
              sufficient when cache is read frequently. For "cold" keys, add a
              periodic sweep (every few seconds) to bound memory.
            - Alternative to hand-rolling: Caffeine (production-grade). Uses
              W-TinyLFU, asynchronous eviction, and size/time/refreshable
              windows. For interview: mention it as the right production answer.
            - Going concurrent at scale: lock striping (segment by hash(key)
              → different locks) lets multiple cores make progress.
            - Going distributed: Redis with EXPIRE (TTL free) + LRU eviction
              policy on the server (maxmemory-policy allkeys-lru).
            - Persistence: write-behind log of evictions, or snapshot to disk
              periodically.
            """);
    }
}
