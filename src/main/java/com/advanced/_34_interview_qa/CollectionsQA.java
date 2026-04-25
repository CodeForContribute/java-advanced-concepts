package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: Collections Framework
 * ============================================================
 *
 * Read the block comments above each section — main() just prints
 * a short index of questions covered.
 * ============================================================
 */
public class CollectionsQA {

    /* ============================================================
     * Q1: How does HashMap work internally?
     * ============================================================
     *
     * CORE MENTAL MODEL:
     *   HashMap is an ARRAY of BUCKETS. Each bucket holds entries whose
     *   hash maps to that index. Collisions become a LINKED LIST, and in
     *   Java 8+, long chains convert into a RED-BLACK TREE for O(log n)
     *   lookup instead of O(n).
     *
     * THE MACHINERY:
     *   1. hash(key) → int (with upper-bit spreading: h ^ (h >>> 16))
     *   2. index = (n - 1) & hash    (n is table length, always power of 2)
     *   3. Walk the bucket: empty → put. Key equals existing → replace.
     *      Key is new → append.
     *   4. When bucket chain length ≥ 8 AND table size ≥ 64 → TREEIFY.
     *   5. When map.size() > capacity * loadFactor (default 0.75) → RESIZE
     *      (double capacity, rehash every entry).
     *
     * KEY CONSTANTS (Java 21 defaults):
     *   DEFAULT_INITIAL_CAPACITY = 16
     *   DEFAULT_LOAD_FACTOR      = 0.75
     *   TREEIFY_THRESHOLD        = 8      (bucket → tree)
     *   UNTREEIFY_THRESHOLD      = 6      (tree → list on shrink)
     *   MIN_TREEIFY_CAPACITY     = 64     (resize first if smaller)
     *
     * COMPLEXITY:
     *   get/put:  O(1) average, O(log n) worst case (treeified bucket).
     *              Pre-Java-8: O(n) worst case (linked list).
     *
     * COMMON PITFALLS:
     *   - Mutating a key's hash-relevant fields AFTER putting it in the map
     *     → the entry is "lost" (old bucket still holds it, new hash points
     *     to a different bucket). ALWAYS use immutable keys.
     *   - Bad hashCode → all entries collide in one bucket → O(log n) or
     *     worse for every op.
     *   - Not thread-safe. Concurrent put during resize can create an
     *     infinite loop (pre-Java-8; Java 8 fixed the loop but data races
     *     still happen). Use ConcurrentHashMap.
     *
     * INTERVIEW FOLLOW-UPS:
     *   - Why power of 2 for capacity? Lets `(n-1) & hash` replace modulo.
     *   - Why 0.75 load factor? Sweet spot between space and collision rate.
     *   - Why 8 for treeify? Poisson distribution — for a good hash, reaching
     *     8 in one bucket has probability ~10^-6.
     *
     * ONE-LINER TAKEAWAY:
     *   HashMap = array of buckets + linked list + tree at length 8 + resize
     *   at 75% full. O(1) average; don't mutate keys.
     */

    /* ============================================================
     * Q2: HashMap vs Hashtable vs ConcurrentHashMap
     * ============================================================
     *
     * CORE DISTINCTION:
     *   HashMap          — not thread-safe, allows null key/values, fastest.
     *   Hashtable        — LEGACY (since JDK 1.0). synchronized on every method.
     *                      Don't use in new code.
     *   ConcurrentHashMap — thread-safe, segmented locking (pre-8) or CAS +
     *                      bin-level synchronization (8+). No null keys/values.
     *
     * COMPARISON TABLE:
     *                        | HashMap | Hashtable | ConcurrentHashMap
     *   Thread-safe           |   no    |    yes    |    yes
     *   Allows null key       |   yes   |    no     |    no
     *   Allows null value     |   yes   |    no     |    no
     *   Locking               |  none   | whole map |  per-bin (CAS)
     *   Iterator fail-fast    |  yes    |   yes     |   no (weakly consistent)
     *   Use for               | single  | never     | concurrent access
     *                         | thread  | (legacy)  |
     *
     * WHY NO NULL IN ConcurrentHashMap?
     *   Because `map.get(key) == null` would be ambiguous: "key absent"
     *   or "value is null"? In a single-threaded HashMap you can follow up
     *   with containsKey; in a concurrent map, that's a race condition.
     *
     * DECISION RULES:
     *   - Single-threaded → HashMap.
     *   - Multi-threaded with writes → ConcurrentHashMap.
     *   - Mostly-read, write-very-rarely → Collections.unmodifiableMap(HashMap)
     *     or rebuild on write (Copy-On-Write idiom).
     *   - Hashtable → never.
     *
     * COMMON PITFALLS:
     *   - Using Collections.synchronizedMap(new HashMap<>()) then iterating
     *     without external synchronization on the map → CME.
     *   - Calling `putIfAbsent` on a HashMap expecting atomicity — it's not.
     *     ConcurrentHashMap's putIfAbsent IS atomic.
     *
     * ONE-LINER TAKEAWAY:
     *   HashMap for single-threaded, ConcurrentHashMap for concurrent,
     *   Hashtable for never.
     */

    /* ============================================================
     * Q3: Fail-fast vs Fail-safe iterators
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Fail-fast  — iterator throws ConcurrentModificationException (CME)
     *                immediately when the collection is structurally modified
     *                during iteration (except via iterator.remove()).
     *                Detected via a `modCount` field compared at every next().
     *
     *   Fail-safe  — iterator works on a SNAPSHOT or uses a copy-on-write /
     *                weakly-consistent view. Never throws CME.
     *                You may see stale data, but you don't crash.
     *
     * WHICH COLLECTIONS ARE WHICH:
     *   Fail-fast:   ArrayList, HashMap, HashSet, LinkedHashMap, TreeMap …
     *                (all standard java.util collections)
     *   Fail-safe:   CopyOnWriteArrayList, ConcurrentHashMap, ConcurrentSkipListMap …
     *                (all java.util.concurrent collections)
     *
     * CRITICAL NOTE ON "FAIL-FAST":
     *   CME detection is best-effort. It's NOT a synchronization guarantee.
     *   It's meant to catch bugs, not to provide thread-safety. Concurrent
     *   access to a fail-fast collection is always a race.
     *
     * THE RIGHT WAY TO REMOVE WHILE ITERATING:
     *   Iterator<String> it = list.iterator();
     *   while (it.hasNext()) {
     *       if (shouldRemove(it.next())) it.remove();  // OK
     *   }
     *   // Or, Java 8+:
     *   list.removeIf(this::shouldRemove);
     *
     * COMMON PITFALLS:
     *   - `for (String s : list) { if (...) list.remove(s); }` → CME.
     *   - Assuming fail-safe means "thread-safe view" — it's "non-crashing
     *     snapshot-like view". You may miss recent updates.
     *
     * ONE-LINER TAKEAWAY:
     *   Fail-fast throws CME on concurrent modification; fail-safe returns
     *   stale data silently. Use iterator.remove() or removeIf to modify safely.
     */

    /* ============================================================
     * Q4: ArrayList vs LinkedList — when does each actually win?
     * ============================================================
     *
     * CORE DISTINCTION:
     *   ArrayList  — dynamic array. Contiguous memory. O(1) random access.
     *   LinkedList — doubly-linked list. Scattered nodes. O(n) random access
     *                but O(1) add/remove at ends (and at an iterator position).
     *
     * COMPLEXITY TABLE:
     *                        | ArrayList | LinkedList
     *   get(i)                |   O(1)    |   O(n)
     *   add at end            |   O(1)*   |   O(1)
     *   add at beginning      |   O(n)    |   O(1)
     *   remove by index       |   O(n)    |   O(n)  (must walk to index)
     *   remove via iterator   |   O(n)    |   O(1)
     *   memory overhead       |   small   |   large (2 pointers/node)
     *   CPU cache friendly    |   yes     |   no
     *
     *   * amortized; O(n) on resize.
     *
     * THE REAL-WORLD ANSWER:
     *   In practice, ArrayList wins almost always — even for use cases
     *   LinkedList "should" be good at. Why?
     *     1. Cache locality crushes pointer chasing.
     *     2. JIT optimizes array access aggressively.
     *     3. Real code rarely inserts in the middle without first walking
     *        there — which is O(n) for BOTH.
     *
     * USE LinkedList ONLY WHEN:
     *   - You need a proper Deque for frequent add/remove at BOTH ends.
     *     (Even then: ArrayDeque is usually faster.)
     *   - You're implementing an LRU cache via insertion-order manipulation.
     *
     * COMMON PITFALLS:
     *   - Benchmarks showing LinkedList "faster for insertion" usually
     *     pre-create the iterator and ignore the walk cost.
     *   - LinkedList.get(i) inside a for-loop is O(n²) overall. Use iterator.
     *
     * ONE-LINER TAKEAWAY:
     *   Use ArrayList by default. Reach for ArrayDeque if you truly need
     *   a deque. LinkedList has almost no good use cases left.
     */

    /* ============================================================
     * Q5: HashSet vs LinkedHashSet vs TreeSet
     * ============================================================
     *
     * CORE DISTINCTION:
     *   HashSet       — backed by HashMap. No order. O(1) ops.
     *   LinkedHashSet — HashSet + doubly-linked list → preserves INSERTION order.
     *                   Slightly slower than HashSet, small memory overhead.
     *   TreeSet       — backed by TreeMap (red-black tree). SORTED order.
     *                   O(log n) ops. Elements must be Comparable or
     *                   you must supply a Comparator.
     *
     * COMPARISON TABLE:
     *                       | HashSet | LinkedHashSet | TreeSet
     *   Ordering             | none    | insertion     | sorted
     *   Performance (add)    | O(1)    | O(1)          | O(log n)
     *   Null allowed         | yes (1) | yes (1)       | no (NPE on compare)
     *   Requires Comparable  | no      | no            | yes (or Comparator)
     *
     * DECISION RULES:
     *   - Don't care about order, want speed → HashSet.
     *   - Want to remember insertion order → LinkedHashSet.
     *     (Common for "show the most recent X" or building an ordered dedupe.)
     *   - Need sorted traversal or range queries → TreeSet.
     *     (TreeSet offers first/last/higher/lower/headSet/tailSet/subSet.)
     *
     * COMMON PITFALLS:
     *   - TreeSet uses compareTo, NOT equals, to determine duplicates.
     *     If compareTo returns 0, TreeSet considers the elements "equal"
     *     even if equals() returns false → elements silently missing.
     *   - Adding a mutable object and then mutating a sort key → breaks TreeSet.
     *
     * ONE-LINER TAKEAWAY:
     *   HashSet for speed, LinkedHashSet for insertion order, TreeSet for
     *   sorted order. TreeSet uses compareTo, so it MUST be consistent with equals.
     */

    /* ============================================================
     * Q6: Why must you override hashCode() when you override equals()?
     * ============================================================
     *
     * CORE REASON:
     *   Hash-based collections (HashMap, HashSet, …) locate entries by
     *   first computing hashCode to find the bucket, THEN using equals to
     *   confirm the match. If equals says two objects are equal but their
     *   hash codes differ, they land in different buckets and the collection
     *   thinks they're different entries.
     *
     * THE CONTRACT (java.lang.Object javadoc):
     *   1. equals consistent → same hashCode.
     *   2. hash codes EQUAL does NOT mean equals — collisions are fine.
     *   3. hashCode should be stable for the object's lifetime in a collection.
     *
     * THE BUG THIS CAUSES:
     *   class Point {
     *       int x, y;
     *       public boolean equals(Object o) { ... x == p.x && y == p.y ... }
     *       // FORGOT hashCode — uses Object.hashCode() (based on identity).
     *   }
     *   Set<Point> s = new HashSet<>();
     *   s.add(new Point(1, 2));
     *   s.contains(new Point(1, 2));  // FALSE — different bucket!
     *
     * THE RIGHT APPROACH:
     *   - Use IDE/Lombok to generate both together.
     *   - Use Objects.hash(field1, field2, ...) for simple cases.
     *   - Use records — they generate equals/hashCode based on components.
     *
     * COMMON PITFALLS:
     *   - Using a mutable field in hashCode, then mutating it → object disappears
     *     from the set.
     *   - Inheritance + equals: if you extend a class with equals, you probably
     *     violate symmetry unless you use `getClass() == other.getClass()`.
     *
     * ONE-LINER TAKEAWAY:
     *   Break the equals/hashCode contract and your objects will vanish from
     *   every hash-based collection silently. Records handle this automatically.
     */

    /* ============================================================
     * Q7: Immutable vs Unmodifiable collections
     *     (List.of vs Collections.unmodifiableList)
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Immutable    — the collection AND its underlying state cannot change.
     *                  You cannot modify it through ANY reference.
     *                  Example: List.of(...), List.copyOf(...), Set.of(...)
     *
     *   Unmodifiable — a WRAPPER/view that blocks modification through the
     *                  wrapper, but the UNDERLYING collection can still change.
     *                  Example: Collections.unmodifiableList(myList)
     *
     * THE DANGEROUS ASYMMETRY:
     *   List<String> original = new ArrayList<>(List.of("a", "b"));
     *   List<String> view = Collections.unmodifiableList(original);
     *
     *   view.add("c");      // UnsupportedOperationException (good)
     *   original.add("c");  // allowed → view NOW SHOWS "c" too!
     *
     *   // vs:
     *   List<String> copied = List.copyOf(original);
     *   original.add("d");  // copied is unaffected.
     *
     * DECISION RULES:
     *   - Returning a collection from an API → return an IMMUTABLE copy
     *     (List.copyOf) so the caller can't mutate it AND you can't surprise
     *     the caller by mutating what you returned.
     *   - Defensive copy in a constructor → List.copyOf (Java 10+) or
     *     new ArrayList<>(input).
     *   - Collections.unmodifiableList is useful when you WANT a live view
     *     that updates as the source updates — but clearly document it.
     *
     * COMMON PITFALLS:
     *   - List.of("a", "b") returns an immutable list — calling add() throws.
     *     Don't wrap it in new ArrayList<>() unless you need mutability.
     *   - List.of() doesn't allow null elements — throws NPE on creation.
     *
     * ONE-LINER TAKEAWAY:
     *   List.of / copyOf = truly immutable. Collections.unmodifiableList =
     *   a read-only VIEW on a mutable source. Prefer immutable in public APIs.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: Collections");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1. HashMap internals (buckets, treeify, resize)
            Q2. HashMap vs Hashtable vs ConcurrentHashMap
            Q3. Fail-fast vs fail-safe iterators
            Q4. ArrayList vs LinkedList (spoiler: ArrayList wins)
            Q5. HashSet vs LinkedHashSet vs TreeSet
            Q6. Why hashCode() must match equals()
            Q7. Immutable vs unmodifiable collections
        """);
    }
}
