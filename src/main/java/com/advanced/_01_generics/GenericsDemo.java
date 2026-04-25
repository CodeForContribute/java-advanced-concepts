package com.advanced._01_generics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ============================================================
 * TOPIC: Generics in Java
 * ============================================================
 *
 * What: Generics allow you to write classes, interfaces, and methods
 *       that operate on parameterized types. Instead of working with
 *       raw Object types and casting, generics provide compile-time
 *       type safety.
 *
 * Why:  - Eliminates ClassCastException at runtime
 *       - Enables code reuse with type safety
 *       - Makes APIs self-documenting (you can see what type is expected)
 *
 * Key concepts covered:
 *   1. Generic classes
 *   2. Generic methods
 *   3. Bounded type parameters (extends)
 *   4. Wildcards (?, ? extends T, ? super T)
 *   5. Type erasure
 *   6. Multiple bounds
 * ============================================================
 */
public class GenericsDemo {

    // =========================================================
    // 1. GENERIC CLASSES
    // =========================================================
    // A generic class declares one or more type parameters in angle brackets.
    // 'T' is a convention: T = Type, E = Element, K = Key, V = Value, N = Number

    static class Box<T> {
        private T content;

        public Box(T content) {
            this.content = content;
        }

        public T getContent() {
            return content;
        }

        public void setContent(T content) {
            this.content = content;
        }

        @Override
        public String toString() {
            return "Box[" + content + "]";
        }
    }

    // Generic class with TWO type parameters
    static class Pair<K, V> {
        private final K key;
        private final V value;

        public Pair(K key, V value) {
            this.key = key;
            this.value = value;
        }

        public K getKey() { return key; }
        public V getValue() { return value; }

        @Override
        public String toString() {
            return "(" + key + ", " + value + ")";
        }
    }

    // =========================================================
    // 2. GENERIC METHODS
    // =========================================================
    // A method can declare its own type parameters, independent of the class.
    // The type parameter <T> appears BEFORE the return type.

    static <T> void printArray(T[] array) {
        for (T element : array) {
            System.out.print(element + " ");
        }
        System.out.println();
    }

    // Generic method that returns a value
    static <T> T getFirst(List<T> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    // Generic method with multiple type parameters
    static <T, U> Pair<T, U> makePair(T first, U second) {
        return new Pair<>(first, second);
    }

    // =========================================================
    // 3. BOUNDED TYPE PARAMETERS
    // =========================================================
    // "extends" restricts the type parameter to a specific type or its subtypes.
    // This allows you to call methods of the bound type on the parameter.

    // T must be a Number or subclass of Number (Integer, Double, etc.)
    static <T extends Number> double sum(List<T> numbers) {
        double total = 0;
        for (T number : numbers) {
            // We can call doubleValue() because T is guaranteed to be a Number
            total += number.doubleValue();
        }
        return total;
    }

    // =========================================================
    // 4. MULTIPLE BOUNDS
    // =========================================================
    // A type parameter can have multiple bounds using &
    // At most ONE can be a class (must come first), rest must be interfaces

    interface Printable {
        void print();
    }

    interface Loggable {
        void log();
    }

    static class Document implements Printable, Loggable {
        private final String text;

        Document(String text) { this.text = text; }

        @Override
        public void print() { System.out.println("  Printing: " + text); }

        @Override
        public void log() { System.out.println("  Logging: " + text); }
    }

    // T must implement BOTH Printable AND Loggable
    static <T extends Printable & Loggable> void printAndLog(T item) {
        item.print();
        item.log();
    }

    // =========================================================
    // 5. WILDCARDS
    // =========================================================

    // Unbounded wildcard: List<?> — accepts List of ANY type
    // Use when you only need methods from Object (like size(), toString())
    static void printList(List<?> list) {
        System.out.print("  List contents: ");
        for (Object item : list) {
            System.out.print(item + " ");
        }
        System.out.println();
    }

    // Upper bounded wildcard: ? extends Number
    // "Producer Extends" — you can READ from this list, but NOT write to it
    // (because the compiler doesn't know the exact type)
    static double sumWildcard(List<? extends Number> numbers) {
        double total = 0;
        for (Number num : numbers) {
            total += num.doubleValue();
        }
        return total;
    }

    // Lower bounded wildcard: ? super Integer
    // "Consumer Super" — you can WRITE to this list, but reads give Object
    // PECS principle: Producer Extends, Consumer Super
    static void addIntegers(List<? super Integer> list) {
        list.add(1);
        list.add(2);
        list.add(3);
        // Reading gives Object, not Integer:
        // Object obj = list.get(0);  // This is fine
        // Integer i = list.get(0);   // This would NOT compile
    }

    // =========================================================
    // 6. TYPE ERASURE
    // =========================================================
    // At compile time, the compiler:
    //   1. Replaces all type parameters with their bounds (or Object if unbounded)
    //   2. Inserts casts where necessary
    //   3. Generates bridge methods for polymorphism
    //
    // So Box<String> and Box<Integer> are the SAME class at runtime!
    // This is why you CANNOT:
    //   - Use instanceof with generics: (obj instanceof List<String>) — ILLEGAL
    //   - Create generic arrays: new T[10] — ILLEGAL
    //   - Use primitives as type parameters: Box<int> — ILLEGAL (use Box<Integer>)

    static void demonstrateTypeErasure() {
        Box<String> stringBox = new Box<>("Hello");
        Box<Integer> intBox = new Box<>(42);

        // Both have the same class at runtime due to type erasure!
        System.out.println("  stringBox class: " + stringBox.getClass().getName());
        System.out.println("  intBox class:    " + intBox.getClass().getName());
        System.out.println("  Same class? " + (stringBox.getClass() == intBox.getClass()));
    }

    // =========================================================
    // 7. GENERIC INTERFACE WITH IMPLEMENTATION
    // =========================================================
    // Interfaces can also be generic. Common in repository/DAO patterns.

    interface Repository<T, ID> {
        T findById(ID id);
        void save(T entity);
    }

    // Concrete implementation fixes the type parameters
    static class StringRepository implements Repository<String, Integer> {
        private final java.util.Map<Integer, String> store = new java.util.HashMap<>();

        @Override
        public String findById(Integer id) { return store.get(id); }

        @Override
        public void save(String entity) { store.put(store.size(), entity); }

        @Override
        public String toString() { return store.toString(); }
    }

    // =========================================================
    // 8. RECURSIVE TYPE BOUND (self-referential generic)
    // =========================================================
    // Pattern: class X implements Comparable<X>
    // Ensures compareTo receives the SAME type, not just any Comparable.

    static class SortableItem<T extends Comparable<T>> {
        private final T value;

        SortableItem(T value) { this.value = value; }

        boolean isGreaterThan(SortableItem<T> other) {
            return this.value.compareTo(other.value) > 0;
        }

        @Override
        public String toString() { return "Item[" + value + "]"; }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  GENERICS IN JAVA");
        System.out.println("====================================\n");

        // 1. Generic Classes
        System.out.println("--- 1. Generic Classes ---");
        Box<String> stringBox = new Box<>("Hello Generics");
        Box<Integer> intBox = new Box<>(42);
        System.out.println("  String box: " + stringBox);
        System.out.println("  Integer box: " + intBox);

        Pair<String, Integer> pair = new Pair<>("Age", 30);
        System.out.println("  Pair: " + pair);
        System.out.println();

        // 2. Generic Methods
        System.out.println("--- 2. Generic Methods ---");
        Integer[] intArray = {1, 2, 3, 4, 5};
        String[] strArray = {"A", "B", "C"};
        System.out.print("  Integer array: ");
        printArray(intArray);
        System.out.print("  String array: ");
        printArray(strArray);

        String first = getFirst(List.of("Alpha", "Beta", "Gamma"));
        System.out.println("  First element: " + first);

        Pair<String, Double> made = makePair("Pi", 3.14);
        System.out.println("  Made pair: " + made);
        System.out.println();

        // 3. Bounded Type Parameters
        System.out.println("--- 3. Bounded Type Parameters ---");
        List<Integer> integers = List.of(1, 2, 3, 4, 5);
        List<Double> doubles = List.of(1.5, 2.5, 3.5);
        System.out.println("  Sum of integers: " + sum(integers));
        System.out.println("  Sum of doubles: " + sum(doubles));
        System.out.println();

        // 4. Multiple Bounds
        System.out.println("--- 4. Multiple Bounds ---");
        Document doc = new Document("Important Report");
        printAndLog(doc);
        System.out.println();

        // 5. Wildcards
        System.out.println("--- 5. Wildcards ---");
        List<Integer> intList = List.of(10, 20, 30);
        List<String> strList = List.of("X", "Y", "Z");

        System.out.println("  Unbounded wildcard (?):");
        printList(intList);
        printList(strList);

        System.out.println("  Upper bounded (? extends Number):");
        System.out.println("  Sum: " + sumWildcard(intList));
        System.out.println("  Sum: " + sumWildcard(doubles));

        System.out.println("  Lower bounded (? super Integer) — PECS:");
        List<Number> numberList = new ArrayList<>();
        addIntegers(numberList); // List<Number> is a supertype of Integer
        System.out.println("  After addIntegers: " + numberList);
        System.out.println();

        // 6. Type Erasure
        System.out.println("--- 6. Type Erasure ---");
        demonstrateTypeErasure();
        System.out.println();

        // 7. Generic Interface
        System.out.println("--- 7. Generic Interface (Repository Pattern) ---");
        StringRepository repo = new StringRepository();
        repo.save("Alice");
        repo.save("Bob");
        System.out.println("  Repository: " + repo);
        System.out.println("  findById(0): " + repo.findById(0));
        System.out.println();

        // 8. Recursive Type Bound
        System.out.println("--- 8. Recursive Type Bound ---");
        SortableItem<String> item1 = new SortableItem<>("Banana");
        SortableItem<String> item2 = new SortableItem<>("Apple");
        System.out.println("  " + item1 + " > " + item2 + "? " + item1.isGreaterThan(item2));
        System.out.println();

        // 9. Common Pitfalls (Interview Questions)
        System.out.println("--- 9. Common Pitfalls ---");

        // Cannot create generic arrays directly
        // T[] arr = new T[10]; // COMPILE ERROR — type erasure
        // Workaround: use Array.newInstance or List<T>
        System.out.println("  Cannot: new T[10] — use List<T> or Array.newInstance()");

        // Cannot use primitives as type parameters
        // Box<int> b = new Box<>(5); // COMPILE ERROR
        System.out.println("  Cannot: Box<int> — use Box<Integer> (autoboxing)");

        // Cannot create instanceof check with generics
        // if (obj instanceof List<String>) // COMPILE ERROR
        // But CAN use unbounded wildcard:
        Object someObj = List.of("a", "b");
        if (someObj instanceof List<?> l) { // This IS allowed
            System.out.println("  Can: instanceof List<?> → size=" + l.size());
        }

        // Raw types — avoid! Lose type safety
        @SuppressWarnings("rawtypes")
        Box rawBox = new Box("I lost type safety!");
        System.out.println("  Raw type (avoid): " + rawBox);
    }
}
