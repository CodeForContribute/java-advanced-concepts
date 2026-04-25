package com.advanced._28_iterator_iterable;

import java.util.*;

/**
 * ============================================================
 * TOPIC: Iterator & Iterable
 * ============================================================
 *
 * THEORY:
 * -------
 * Iterator and Iterable are the foundation of Java's for-each loop
 * and collection traversal.
 *
 *   ITERABLE<T> (java.lang):
 *     - Has ONE method: Iterator<T> iterator()
 *     - Any class implementing Iterable can be used in for-each loops
 *     - All Collection classes implement Iterable
 *
 *   ITERATOR<T> (java.util):
 *     - Has methods: hasNext(), next(), remove() (optional)
 *     - Provides sequential access to elements without exposing internals
 *     - One-directional, single-use — once exhausted, create a new one
 *
 *   LISTITERATOR<T> (java.util):
 *     - Extended Iterator for Lists — supports bidirectional traversal
 *     - Additional: hasPrevious(), previous(), set(), add(), nextIndex()
 *
 * FOR-EACH LOOP DESUGARING:
 *   for (String s : list) { ... }
 *   is compiled to:
 *   Iterator<String> it = list.iterator();
 *   while (it.hasNext()) { String s = it.next(); ... }
 *
 * FAIL-FAST vs FAIL-SAFE:
 *   - Fail-Fast: throws ConcurrentModificationException if collection is
 *     modified during iteration (ArrayList, HashMap, HashSet iterators)
 *   - Fail-Safe: works on a copy or allows concurrent modification
 *     (ConcurrentHashMap, CopyOnWriteArrayList iterators)
 *
 * Key concepts covered:
 *   1. Using Iterator explicitly
 *   2. ListIterator (bidirectional)
 *   3. Implementing custom Iterable
 *   4. Fail-fast behavior
 *   5. Safe removal during iteration
 *   6. Spliterator (for parallel traversal)
 * ============================================================
 */
public class IteratorIterableDemo {

    // =========================================================
    // 3. CUSTOM ITERABLE — Range of integers
    // =========================================================
    // By implementing Iterable, our class works with for-each loops.

    static class Range implements Iterable<Integer> {
        private final int start;
        private final int end;
        private final int step;

        Range(int start, int end) {
            this(start, end, 1);
        }

        Range(int start, int end, int step) {
            this.start = start;
            this.end = end;
            this.step = step;
        }

        // This is what Iterable requires — return an Iterator
        @Override
        public Iterator<Integer> iterator() {
            return new RangeIterator();
        }

        // Inner class implementing Iterator
        private class RangeIterator implements Iterator<Integer> {
            private int current = start;

            @Override
            public boolean hasNext() {
                return current <= end;
            }

            @Override
            public Integer next() {
                if (!hasNext()) {
                    throw new NoSuchElementException("No more elements in range");
                }
                int value = current;
                current += step;
                return value;
            }

            // We don't support removal — throw UnsupportedOperationException
            @Override
            public void remove() {
                throw new UnsupportedOperationException("Range is immutable");
            }
        }

        @Override
        public String toString() {
            return "Range[%d..%d step %d]".formatted(start, end, step);
        }
    }

    // =========================================================
    // CUSTOM ITERABLE — Fibonacci sequence (infinite, but limited by iterator)
    // =========================================================

    static class FibonacciSequence implements Iterable<Long> {
        private final int count; // How many Fibonacci numbers to generate

        FibonacciSequence(int count) {
            this.count = count;
        }

        @Override
        public Iterator<Long> iterator() {
            return new Iterator<>() {
                private long prev = 0, curr = 1;
                private int generated = 0;

                @Override
                public boolean hasNext() {
                    return generated < count;
                }

                @Override
                public Long next() {
                    if (!hasNext()) throw new NoSuchElementException();
                    long value = prev;
                    long next = prev + curr;
                    prev = curr;
                    curr = next;
                    generated++;
                    return value;
                }
            };
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  ITERATOR & ITERABLE");
        System.out.println("====================================\n");

        // =========================================================
        // 1. USING ITERATOR EXPLICITLY
        // =========================================================
        System.out.println("--- 1. Explicit Iterator Usage ---");

        List<String> fruits = new ArrayList<>(List.of("Apple", "Banana", "Cherry", "Date"));

        // Get an iterator from the collection
        Iterator<String> it = fruits.iterator();
        System.out.print("  Iterator traversal: ");
        while (it.hasNext()) {
            String fruit = it.next();
            System.out.print(fruit + " ");
        }
        System.out.println();

        // For-each is syntactic sugar for the above
        System.out.print("  For-each (same thing): ");
        for (String fruit : fruits) {
            System.out.print(fruit + " ");
        }
        System.out.println();

        // Iterator is single-use — once exhausted, hasNext() returns false
        System.out.println("  Iterator exhausted: hasNext() = " + it.hasNext());
        // Create a new iterator to traverse again
        System.out.println();

        // =========================================================
        // 2. SAFE REMOVAL DURING ITERATION
        // =========================================================
        System.out.println("--- 2. Safe Removal During Iteration ---");

        List<Integer> numbers = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8));

        // BAD: Modifying collection during for-each → ConcurrentModificationException
        System.out.println("  BAD way (for-each + remove):");
        try {
            List<Integer> copy = new ArrayList<>(numbers);
            for (Integer n : copy) {
                if (n % 2 == 0) {
                    copy.remove(n); // Throws ConcurrentModificationException!
                }
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("    ConcurrentModificationException thrown!");
        }

        // GOOD: Use Iterator.remove() — the ONLY safe way to remove during iteration
        System.out.println("  GOOD way (Iterator.remove()):");
        List<Integer> nums = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8));
        Iterator<Integer> numIt = nums.iterator();
        while (numIt.hasNext()) {
            if (numIt.next() % 2 == 0) {
                numIt.remove(); // Safe — removes the last element returned by next()
            }
        }
        System.out.println("    After removing evens: " + nums);

        // ALSO GOOD: removeIf() (Java 8+) — cleaner syntax
        List<Integer> nums2 = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8));
        nums2.removeIf(n -> n % 2 == 0);
        System.out.println("    removeIf (same result): " + nums2);
        System.out.println();

        // =========================================================
        // 3. LISTITERATOR — Bidirectional
        // =========================================================
        System.out.println("--- 3. ListIterator (Bidirectional) ---");

        List<String> colors = new ArrayList<>(List.of("Red", "Green", "Blue"));
        ListIterator<String> listIt = colors.listIterator();

        // Forward traversal
        System.out.print("  Forward: ");
        while (listIt.hasNext()) {
            int index = listIt.nextIndex(); // Index BEFORE calling next()
            String color = listIt.next();
            System.out.print("[" + index + "]" + color + " ");
        }
        System.out.println();

        // Backward traversal (from current position)
        System.out.print("  Backward: ");
        while (listIt.hasPrevious()) {
            String color = listIt.previous();
            System.out.print(color + " ");
        }
        System.out.println();

        // ListIterator can also SET and ADD during iteration
        listIt = colors.listIterator();
        while (listIt.hasNext()) {
            String color = listIt.next();
            if (color.equals("Green")) {
                listIt.set("Yellow");   // Replace current element
                listIt.add("Purple");   // Insert after current position
            }
        }
        System.out.println("  After set/add: " + colors);
        System.out.println();

        // =========================================================
        // 4. CUSTOM ITERABLE — Range
        // =========================================================
        System.out.println("--- 4. Custom Iterable (Range) ---");

        Range range = new Range(1, 10);
        System.out.print("  Range(1, 10): ");
        for (int val : range) { // Works because Range implements Iterable!
            System.out.print(val + " ");
        }
        System.out.println();

        // With step
        Range stepped = new Range(0, 20, 5);
        System.out.print("  Range(0, 20, step=5): ");
        for (int val : stepped) {
            System.out.print(val + " ");
        }
        System.out.println();

        // Each call to for-each gets a NEW iterator — reusable
        System.out.print("  Second traversal: ");
        for (int val : range) {
            System.out.print(val + " ");
        }
        System.out.println();
        System.out.println();

        // =========================================================
        // 5. CUSTOM ITERABLE — Fibonacci
        // =========================================================
        System.out.println("--- 5. Custom Iterable (Fibonacci) ---");

        System.out.print("  First 10 Fibonacci: ");
        for (long fib : new FibonacciSequence(10)) {
            System.out.print(fib + " ");
        }
        System.out.println("\n");

        // =========================================================
        // 6. FAIL-FAST vs FAIL-SAFE
        // =========================================================
        System.out.println("--- 6. Fail-Fast vs Fail-Safe ---");

        // Fail-Fast: ArrayList, HashMap — detect concurrent modification
        System.out.println("  Fail-Fast (ArrayList):");
        try {
            List<String> list = new ArrayList<>(List.of("A", "B", "C"));
            for (String s : list) {
                if (s.equals("B")) {
                    list.add("D"); // Structural modification during iteration!
                }
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("    ConcurrentModificationException! (expected)");
        }

        // Fail-Safe: CopyOnWriteArrayList — works on a snapshot
        System.out.println("  Fail-Safe (CopyOnWriteArrayList):");
        var cowList = new java.util.concurrent.CopyOnWriteArrayList<>(List.of("A", "B", "C"));
        for (String s : cowList) {
            if (s.equals("B")) {
                cowList.add("D"); // OK — iterates over a snapshot
            }
        }
        System.out.println("    After modification: " + cowList + " (no exception)");
        System.out.println();

        // =========================================================
        // 7. forEachRemaining (Java 8+)
        // =========================================================
        System.out.println("--- 7. forEachRemaining ---");
        List<String> items = List.of("A", "B", "C", "D", "E");
        Iterator<String> itemIt = items.iterator();
        itemIt.next(); // Skip first
        itemIt.next(); // Skip second
        System.out.print("  Remaining after skipping 2: ");
        itemIt.forEachRemaining(s -> System.out.print(s + " "));
        System.out.println();
    }
}
