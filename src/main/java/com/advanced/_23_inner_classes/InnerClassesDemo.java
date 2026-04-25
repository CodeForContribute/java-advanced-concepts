package com.advanced._23_inner_classes;

/**
 * ============================================================
 * TOPIC: Inner Classes (Nested Classes)
 * ============================================================
 *
 * THEORY:
 * -------
 * Java supports 4 types of nested classes:
 *
 *   1. STATIC NESTED CLASS — declared with 'static' keyword
 *      - Does NOT have access to outer class instance members
 *      - Can access outer class STATIC members
 *      - Instantiated without outer instance: new Outer.Nested()
 *      - Use when: the nested class doesn't need the outer instance
 *
 *   2. INNER CLASS (non-static) — declared without 'static'
 *      - HAS implicit reference to enclosing outer class instance
 *      - Can access ALL outer class members (including private)
 *      - Instantiated via outer instance: outer.new Inner()
 *      - Use when: the inner class logically belongs to the outer and needs its state
 *      - CAUTION: holds reference to outer → can cause memory leaks
 *
 *   3. LOCAL CLASS — defined inside a method
 *      - Visible only within that method
 *      - Can access outer class members + effectively final local variables
 *      - Rarely used in modern Java (lambdas are usually better)
 *
 *   4. ANONYMOUS CLASS — unnamed class defined inline
 *      - Combines class definition and instantiation in one expression
 *      - Used for one-off implementations (pre-lambda era)
 *      - Still useful when you need a class (not just a method)
 *
 * Key concepts covered:
 *   1. Static nested class
 *   2. Inner class (non-static)
 *   3. Local class
 *   4. Anonymous class
 *   5. Memory leak pitfall with inner classes
 *   6. When to use which
 * ============================================================
 */
public class InnerClassesDemo {

    // Outer class state
    private String outerField = "I'm from the outer class";
    private static String staticOuterField = "I'm a static outer field";

    // =========================================================
    // 1. STATIC NESTED CLASS
    // =========================================================
    // Behaves like a top-level class that's just packaged inside the outer.
    // NO implicit reference to outer class instance.
    // This is the PREFERRED type of nested class — use this by default.

    static class StaticNested {
        private String nestedField = "static nested field";

        void display() {
            // Can access outer class STATIC members
            System.out.println("    Accessing static outer: " + staticOuterField);
            // CANNOT access outerField — no outer instance reference
            // System.out.println(outerField);  // COMPILE ERROR
            System.out.println("    Own field: " + nestedField);
        }
    }

    // =========================================================
    // 2. INNER CLASS (Non-Static)
    // =========================================================
    // Has an implicit reference to the enclosing outer class instance.
    // Can access ALL members of the outer class, even private.

    class Inner {
        private String innerField = "inner field";

        void display() {
            // Can access outer class instance members (even private!)
            System.out.println("    Accessing outer instance field: " + outerField);
            System.out.println("    Accessing outer static field: " + staticOuterField);
            System.out.println("    Own field: " + innerField);

            // Access outer class's 'this' explicitly
            System.out.println("    Outer this: " + InnerClassesDemo.this.outerField);
        }
    }

    // =========================================================
    // 3. PRACTICAL EXAMPLE — LinkedList Node
    // =========================================================
    // Static nested class is perfect for data structures.
    // Node doesn't need access to the LinkedList's methods.

    static class SimpleLinkedList<T> {
        // Static nested — no reference to SimpleLinkedList instance needed
        private static class Node<T> {
            T data;
            Node<T> next;

            Node(T data) {
                this.data = data;
            }
        }

        private Node<T> head;

        void add(T data) {
            Node<T> newNode = new Node<>(data);
            newNode.next = head;
            head = newNode;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder("[");
            Node<T> current = head;
            while (current != null) {
                sb.append(current.data);
                if (current.next != null) sb.append(" -> ");
                current = current.next;
            }
            return sb.append("]").toString();
        }
    }

    // =========================================================
    // 4. PRACTICAL EXAMPLE — Iterator via Inner Class
    // =========================================================
    // Inner class IS appropriate here: the iterator needs access
    // to the collection's private internal state.

    static class NumberRange {
        private final int start;
        private final int end;

        NumberRange(int start, int end) {
            this.start = start;
            this.end = end;
        }

        // Inner class — needs access to start/end from enclosing NumberRange
        class RangeIterator {
            private int current = start; // Accesses outer's 'start'

            boolean hasNext() {
                return current <= end; // Accesses outer's 'end'
            }

            int next() {
                return current++;
            }
        }

        RangeIterator iterator() {
            return new RangeIterator();
        }
    }

    // =========================================================
    // METHOD CONTAINING LOCAL AND ANONYMOUS CLASSES
    // =========================================================
    void demonstrateLocalAndAnonymous() {

        // =====================================================
        // 5. LOCAL CLASS — defined inside a method
        // =====================================================
        // Only visible within this method. Can access effectively final locals.

        final String greeting = "Hello"; // effectively final

        class LocalGreeter {
            void greet(String name) {
                // Can access: outer members + effectively final local variables
                System.out.println("    " + greeting + ", " + name + "!");
                System.out.println("    (Outer field: " + outerField + ")");
            }
        }

        System.out.println("  Local class:");
        new LocalGreeter().greet("World");

        // =====================================================
        // 6. ANONYMOUS CLASS
        // =====================================================
        // Combines declaration and instantiation.
        // Used for one-off implementations of interfaces or abstract classes.

        // Anonymous class implementing an interface
        Runnable anonymousRunnable = new Runnable() {
            @Override
            public void run() {
                System.out.println("    Anonymous Runnable running!");
                System.out.println("    (Outer field: " + outerField + ")");
            }
        };

        System.out.println("\n  Anonymous class (Runnable):");
        anonymousRunnable.run();

        // Anonymous class extending an abstract class
        abstract class Formatter {
            abstract String format(String text);
        }

        Formatter upperFormatter = new Formatter() {
            @Override
            String format(String text) {
                return text.toUpperCase();
            }
        };

        System.out.println("  Anonymous class (Formatter): " + upperFormatter.format("hello"));

        // Compare: anonymous class vs lambda (lambda is simpler for SAM interfaces)
        Runnable lambdaRunnable = () -> System.out.println("    Lambda is more concise!");
        System.out.println("\n  Lambda equivalent:");
        lambdaRunnable.run();
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INNER CLASSES (NESTED CLASSES)");
        System.out.println("====================================\n");

        // 1. Static Nested Class
        System.out.println("--- 1. Static Nested Class ---");
        // Instantiated WITHOUT an outer class instance
        StaticNested nested = new StaticNested();
        nested.display();
        System.out.println();

        // 2. Inner Class (Non-Static)
        System.out.println("--- 2. Inner Class (Non-Static) ---");
        // REQUIRES an outer class instance to instantiate
        InnerClassesDemo outer = new InnerClassesDemo();
        Inner inner = outer.new Inner(); // Note the syntax: outer.new
        inner.display();
        System.out.println();

        // 3. Static Nested — LinkedList Node
        System.out.println("--- 3. Practical: Static Nested (LinkedList) ---");
        SimpleLinkedList<String> list = new SimpleLinkedList<>();
        list.add("C");
        list.add("B");
        list.add("A");
        System.out.println("  LinkedList: " + list);
        System.out.println();

        // 4. Inner Class — Iterator
        System.out.println("--- 4. Practical: Inner Class (Iterator) ---");
        NumberRange range = new NumberRange(1, 5);
        NumberRange.RangeIterator it = range.iterator();
        System.out.print("  Range: ");
        while (it.hasNext()) {
            System.out.print(it.next() + " ");
        }
        System.out.println("\n");

        // 5 & 6. Local and Anonymous Classes
        System.out.println("--- 5 & 6. Local & Anonymous Classes ---");
        outer.demonstrateLocalAndAnonymous();
        System.out.println();

        // 7. Memory Leak Warning
        System.out.println("--- 7. When to Use Which ---");
        System.out.println("""
          STATIC NESTED CLASS (default choice):
            - Use when nested class doesn't need outer instance
            - Examples: Builder pattern, Map.Entry, Node in data structures
            - No memory leak risk

          INNER CLASS (non-static):
            - Use when nested class NEEDS access to outer instance
            - Examples: Iterator over collection, event handler needing state
            - WARNING: holds implicit reference to outer instance
              → can prevent outer from being garbage collected (memory leak!)
            - Tip: if you can make it static, make it static

          LOCAL CLASS:
            - Rarely used — lambdas are usually cleaner
            - Use when you need a named class inside a method

          ANONYMOUS CLASS:
            - Replaced by lambdas for functional interfaces
            - Still needed for: abstract classes, interfaces with >1 method
            - Use when you need a one-off implementation
        """);
    }
}
