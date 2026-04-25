package com.advanced._22_collections_deep_dive;

import java.util.*;

/**
 * ============================================================
 * TOPIC: Collections Framework — Deep Dive
 * ============================================================
 *
 * THEORY:
 * -------
 * The Java Collections Framework provides a unified architecture for
 * storing and manipulating groups of objects. It consists of:
 *
 *   INTERFACES:
 *   Collection
 *   ├── List (ordered, allows duplicates)
 *   │   ├── ArrayList   — dynamic array, O(1) access, O(n) insert/delete
 *   │   ├── LinkedList  — doubly-linked list, O(n) access, O(1) insert/delete
 *   │   └── Vector      — legacy synchronized ArrayList (prefer Collections.synchronizedList)
 *   ├── Set (no duplicates)
 *   │   ├── HashSet        — unordered, O(1) add/remove/contains
 *   │   ├── LinkedHashSet  — insertion order preserved, O(1) operations
 *   │   └── TreeSet        — sorted order, O(log n) operations (Red-Black tree)
 *   └── Queue (FIFO)
 *       ├── PriorityQueue  — elements dequeued by priority (min-heap)
 *       ├── ArrayDeque     — double-ended queue (stack + queue)
 *       └── LinkedList     — also implements Queue
 *
 *   Map (key-value pairs, not part of Collection interface)
 *   ├── HashMap         — unordered, O(1) get/put, allows null key
 *   ├── LinkedHashMap   — insertion order (or access order), O(1)
 *   ├── TreeMap         — sorted by key, O(log n), Red-Black tree
 *   ├── Hashtable       — legacy synchronized HashMap (prefer ConcurrentHashMap)
 *   └── WeakHashMap     — keys are weak references (GC can remove entries)
 *
 * HashMap INTERNALS (important for interviews):
 *   - Backed by an array of "buckets" (default 16)
 *   - hashCode() determines the bucket index
 *   - Collisions handled by linked list → upgrades to Red-Black tree at 8 nodes (Java 8+)
 *   - Load factor: 0.75 — resizes (doubles) when 75% full
 *   - Resizing rehashes ALL entries (expensive, O(n))
 *
 * Key concepts covered:
 *   1. ArrayList vs LinkedList performance
 *   2. HashSet, LinkedHashSet, TreeSet
 *   3. HashMap internals and behavior
 *   4. LinkedHashMap (insertion & access order)
 *   5. TreeMap (sorted map)
 *   6. PriorityQueue and ArrayDeque
 *   7. Collections utility class
 * ============================================================
 */
public class CollectionsDeepDiveDemo {

    // Helper record for Map/Set examples
    record Student(String name, double gpa) implements Comparable<Student> {
        @Override
        public int compareTo(Student other) {
            return Double.compare(this.gpa, other.gpa);
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  COLLECTIONS DEEP DIVE");
        System.out.println("====================================\n");

        // =========================================================
        // 1. ARRAYLIST vs LINKEDLIST
        // =========================================================
        System.out.println("--- 1. ArrayList vs LinkedList ---");

        // ArrayList: backed by a resizable array
        // - Fast random access: get(i) is O(1)
        // - Slow insert/delete in middle: O(n) due to shifting
        // - Good for: read-heavy workloads, iteration
        ArrayList<String> arrayList = new ArrayList<>();
        arrayList.add("A"); // Appends at end — O(1) amortized
        arrayList.add("B");
        arrayList.add("C");
        arrayList.add(1, "X"); // Insert at index 1 — O(n) shift!
        System.out.println("  ArrayList: " + arrayList);
        System.out.println("  get(2): " + arrayList.get(2)); // O(1) random access

        // LinkedList: doubly-linked list
        // - Slow random access: get(i) is O(n) — must traverse from head/tail
        // - Fast insert/delete at known position: O(1)
        // - Also implements Deque — can be used as stack/queue
        // - Higher memory per element (prev/next pointers)
        LinkedList<String> linkedList = new LinkedList<>();
        linkedList.add("A");
        linkedList.addFirst("Z"); // O(1) — no shifting
        linkedList.addLast("Y");  // O(1)
        System.out.println("  LinkedList: " + linkedList);
        System.out.println("  getFirst(): " + linkedList.getFirst());
        System.out.println("  getLast(): " + linkedList.getLast());

        // Performance comparison
        System.out.println("\n  When to use which?");
        System.out.println("  ArrayList:  random access, iteration, append-at-end");
        System.out.println("  LinkedList: frequent insert/delete at head, use as deque");
        System.out.println("  (In practice, ArrayList wins almost always due to CPU cache locality)");
        System.out.println();

        // =========================================================
        // 2. SET VARIANTS
        // =========================================================
        System.out.println("--- 2. Set Variants ---");

        // HashSet: UNORDERED, no duplicates, O(1) operations
        // Uses hashCode() + equals() to check uniqueness
        HashSet<String> hashSet = new HashSet<>();
        hashSet.add("Banana");
        hashSet.add("Apple");
        hashSet.add("Cherry");
        hashSet.add("Apple"); // Duplicate — silently ignored
        System.out.println("  HashSet (unordered): " + hashSet);

        // LinkedHashSet: INSERTION ORDER preserved
        LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();
        linkedHashSet.add("Banana");
        linkedHashSet.add("Apple");
        linkedHashSet.add("Cherry");
        System.out.println("  LinkedHashSet (insertion order): " + linkedHashSet);

        // TreeSet: SORTED order (natural ordering or Comparator)
        // Uses Red-Black tree internally — O(log n) operations
        TreeSet<String> treeSet = new TreeSet<>();
        treeSet.add("Banana");
        treeSet.add("Apple");
        treeSet.add("Cherry");
        System.out.println("  TreeSet (sorted): " + treeSet);

        // TreeSet navigation methods
        System.out.println("  first(): " + treeSet.first());
        System.out.println("  last(): " + treeSet.last());
        System.out.println("  headSet('C'): " + treeSet.headSet("C")); // Elements < "C"
        System.out.println("  tailSet('B'): " + treeSet.tailSet("B")); // Elements >= "B"
        System.out.println();

        // =========================================================
        // 3. HASHMAP INTERNALS
        // =========================================================
        System.out.println("--- 3. HashMap Internals ---");

        // HashMap uses an array of buckets (default size 16)
        // index = hash(key) & (capacity - 1)
        HashMap<String, Integer> map = new HashMap<>(16, 0.75f);
        // Parameters: initialCapacity=16, loadFactor=0.75
        // Resizes when size > capacity * loadFactor (12 entries triggers resize)

        map.put("Alice", 95);
        map.put("Bob", 87);
        map.put("Charlie", 92);
        System.out.println("  HashMap: " + map);

        // Useful methods
        System.out.println("  getOrDefault('Dave', 0): " + map.getOrDefault("Dave", 0));

        // putIfAbsent — only adds if key is not present
        map.putIfAbsent("Alice", 100); // Alice already exists — no change
        System.out.println("  After putIfAbsent('Alice', 100): Alice=" + map.get("Alice"));

        // compute — transform the value
        map.compute("Bob", (key, val) -> val + 10);
        System.out.println("  After compute Bob+10: Bob=" + map.get("Bob"));

        // merge — combine with existing value
        map.merge("Charlie", 5, Integer::sum); // Charlie = 92 + 5
        System.out.println("  After merge Charlie+5: Charlie=" + map.get("Charlie"));

        // replaceAll — transform all values
        map.replaceAll((key, val) -> val + 1);
        System.out.println("  After replaceAll +1: " + map);

        System.out.println("\n  HashMap behavior:");
        System.out.println("  - Allows ONE null key and multiple null values");
        System.out.println("  - NOT ordered (iteration order is unpredictable)");
        System.out.println("  - NOT thread-safe (use ConcurrentHashMap)");
        System.out.println("  - Collisions: linked list → Red-Black tree at 8 nodes");
        System.out.println();

        // =========================================================
        // 4. LINKEDHASHMAP
        // =========================================================
        System.out.println("--- 4. LinkedHashMap ---");

        // INSERTION order (default)
        LinkedHashMap<String, Integer> insertionOrder = new LinkedHashMap<>();
        insertionOrder.put("Charlie", 3);
        insertionOrder.put("Alice", 1);
        insertionOrder.put("Bob", 2);
        System.out.println("  Insertion order: " + insertionOrder);

        // ACCESS order — most recently accessed entry moves to the end
        // Useful for building LRU caches!
        LinkedHashMap<String, Integer> accessOrder = new LinkedHashMap<>(16, 0.75f, true);
        accessOrder.put("A", 1);
        accessOrder.put("B", 2);
        accessOrder.put("C", 3);
        System.out.println("  Before access: " + accessOrder);

        accessOrder.get("A"); // Access A — moves it to the end
        System.out.println("  After get('A'): " + accessOrder);

        // LRU Cache using LinkedHashMap
        // Override removeEldestEntry to auto-evict when size exceeds limit
        LinkedHashMap<String, String> lruCache = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                return size() > 3; // Max 3 entries
            }
        };
        lruCache.put("1", "one");
        lruCache.put("2", "two");
        lruCache.put("3", "three");
        System.out.println("  LRU Cache: " + lruCache);
        lruCache.put("4", "four"); // Evicts "1" (least recently used)
        System.out.println("  After add '4': " + lruCache + " ('1' evicted!)");
        System.out.println();

        // =========================================================
        // 5. TREEMAP
        // =========================================================
        System.out.println("--- 5. TreeMap (Sorted Map) ---");

        // TreeMap stores entries sorted by KEY (natural order or Comparator)
        // Backed by Red-Black tree — O(log n) for get/put/remove
        TreeMap<String, Integer> treeMap = new TreeMap<>();
        treeMap.put("Charlie", 85);
        treeMap.put("Alice", 95);
        treeMap.put("Bob", 90);
        treeMap.put("Diana", 88);
        System.out.println("  TreeMap (sorted by key): " + treeMap);

        // Navigation methods
        System.out.println("  firstKey(): " + treeMap.firstKey());
        System.out.println("  lastKey(): " + treeMap.lastKey());
        System.out.println("  floorKey('C'): " + treeMap.floorKey("C")); // <= "C"
        System.out.println("  ceilingKey('C'): " + treeMap.ceilingKey("C")); // >= "C"
        System.out.println("  subMap('B','D'): " + treeMap.subMap("B", "D")); // [B, D)
        System.out.println("  descendingMap(): " + treeMap.descendingMap());

        // TreeMap with custom Comparator (reverse order)
        TreeMap<String, Integer> reverseMap = new TreeMap<>(Comparator.reverseOrder());
        reverseMap.putAll(treeMap);
        System.out.println("  Reverse order: " + reverseMap);
        System.out.println();

        // =========================================================
        // 6. PRIORITY QUEUE & ARRAY DEQUE
        // =========================================================
        System.out.println("--- 6. PriorityQueue & ArrayDeque ---");

        // PriorityQueue: elements are dequeued by PRIORITY (min-heap by default)
        // NOT a FIFO queue — smallest element comes out first
        PriorityQueue<Integer> minHeap = new PriorityQueue<>();
        minHeap.addAll(List.of(5, 1, 3, 2, 4));
        System.out.print("  PriorityQueue (min-heap): ");
        while (!minHeap.isEmpty()) {
            System.out.print(minHeap.poll() + " "); // Dequeues in ascending order
        }
        System.out.println();

        // Max-heap using reversed Comparator
        PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Comparator.reverseOrder());
        maxHeap.addAll(List.of(5, 1, 3, 2, 4));
        System.out.print("  PriorityQueue (max-heap): ");
        while (!maxHeap.isEmpty()) {
            System.out.print(maxHeap.poll() + " "); // Dequeues in descending order
        }
        System.out.println();

        // PriorityQueue with custom objects
        PriorityQueue<Student> studentQueue = new PriorityQueue<>(
                Comparator.comparingDouble(Student::gpa).reversed() // Highest GPA first
        );
        studentQueue.add(new Student("Alice", 3.8));
        studentQueue.add(new Student("Bob", 3.9));
        studentQueue.add(new Student("Charlie", 3.5));
        System.out.print("  Student queue (highest GPA first): ");
        while (!studentQueue.isEmpty()) {
            Student s = studentQueue.poll();
            System.out.print(s.name() + "(" + s.gpa() + ") ");
        }
        System.out.println();

        // ArrayDeque: double-ended queue — can be used as BOTH stack and queue
        // Faster than Stack (which is legacy) and LinkedList for queue/stack usage
        System.out.println("\n  ArrayDeque as STACK (LIFO):");
        ArrayDeque<String> stack = new ArrayDeque<>();
        stack.push("First");  // push = addFirst
        stack.push("Second");
        stack.push("Third");
        System.out.print("    Pop order: ");
        while (!stack.isEmpty()) {
            System.out.print(stack.pop() + " "); // pop = removeFirst (LIFO)
        }
        System.out.println();

        System.out.println("  ArrayDeque as QUEUE (FIFO):");
        ArrayDeque<String> queue = new ArrayDeque<>();
        queue.offer("First");  // offer = addLast
        queue.offer("Second");
        queue.offer("Third");
        System.out.print("    Poll order: ");
        while (!queue.isEmpty()) {
            System.out.print(queue.poll() + " "); // poll = removeFirst (FIFO)
        }
        System.out.println("\n");

        // =========================================================
        // 7. COLLECTIONS UTILITY CLASS
        // =========================================================
        System.out.println("--- 7. Collections Utility Class ---");

        List<Integer> numbers = new ArrayList<>(List.of(3, 1, 4, 1, 5, 9, 2, 6));

        // sort
        Collections.sort(numbers);
        System.out.println("  sort: " + numbers);

        // reverse
        Collections.reverse(numbers);
        System.out.println("  reverse: " + numbers);

        // shuffle
        List<Integer> toShuffle = new ArrayList<>(numbers);
        Collections.shuffle(toShuffle);
        System.out.println("  shuffle: " + toShuffle);

        // binarySearch (list MUST be sorted first)
        Collections.sort(numbers);
        int index = Collections.binarySearch(numbers, 5);
        System.out.println("  binarySearch(5): index=" + index);

        // min, max
        System.out.println("  min: " + Collections.min(numbers));
        System.out.println("  max: " + Collections.max(numbers));

        // frequency
        System.out.println("  frequency(1): " + Collections.frequency(numbers, 1));

        // unmodifiableList — read-only wrapper
        List<Integer> readOnly = Collections.unmodifiableList(numbers);
        try {
            readOnly.add(99);
        } catch (UnsupportedOperationException e) {
            System.out.println("  unmodifiableList: can't modify! " + e.getClass().getSimpleName());
        }

        // synchronizedList — thread-safe wrapper
        List<Integer> syncList = Collections.synchronizedList(new ArrayList<>(numbers));
        System.out.println("  synchronizedList created (thread-safe wrapper)");

        // singletonList, emptyList
        System.out.println("  singletonList: " + Collections.singletonList("only"));
        System.out.println("  emptyList: " + Collections.emptyList());

        // nCopies — immutable list of n copies
        System.out.println("  nCopies(3, 'X'): " + Collections.nCopies(3, "X"));
    }
}
