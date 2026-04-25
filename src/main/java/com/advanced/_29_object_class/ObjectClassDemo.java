package com.advanced._29_object_class;

import java.util.*;

/**
 * ============================================================
 * TOPIC: The Object Class — equals, hashCode, toString, clone
 * ============================================================
 *
 * THEORY:
 * -------
 * Every class in Java implicitly extends java.lang.Object.
 * Object provides several methods that you often need to override:
 *
 *   toString()  — String representation (used by println, debuggers)
 *   equals()    — Logical equality (is this object "equal" to another?)
 *   hashCode()  — Hash code for hash-based collections (HashMap, HashSet)
 *   clone()     — Create a copy of the object
 *   finalize()  — Deprecated! Use Cleaner or try-with-resources instead
 *   getClass()  — Returns the runtime class (cannot be overridden — is final)
 *   wait/notify — Thread communication (covered in concurrency module)
 *
 * THE equals/hashCode CONTRACT (critical!):
 *   1. If a.equals(b) is true, then a.hashCode() == b.hashCode() MUST be true
 *   2. If hashCodes differ, equals MUST return false
 *   3. Two objects with same hashCode are NOT necessarily equal (collisions exist)
 *   4. equals must be: reflexive, symmetric, transitive, consistent, and
 *      return false for null
 *
 * WHY THIS MATTERS:
 *   HashMap/HashSet use hashCode() to find the bucket, then equals() to
 *   find the exact match. If you override equals() without hashCode(),
 *   objects that are "equal" end up in different buckets — lookups fail.
 *
 * Key concepts covered:
 *   1. toString() — proper implementation
 *   2. equals() — the full contract
 *   3. hashCode() — consistent with equals
 *   4. equals/hashCode in HashMap/HashSet
 *   5. Implementing equals correctly (step by step)
 *   6. Records auto-generate equals/hashCode/toString
 * ============================================================
 */
public class ObjectClassDemo {

    // =========================================================
    // 1. CLASS WITHOUT OVERRIDES (default Object behavior)
    // =========================================================

    static class BadPoint {
        int x, y;

        BadPoint(int x, int y) {
            this.x = x;
            this.y = y;
        }
        // No toString, equals, hashCode overrides!
        // toString gives: "BadPoint@1a2b3c" (class@hexHashCode) — useless
        // equals uses == (reference equality) — two identical points are "not equal"
    }

    // =========================================================
    // 2. CLASS WITH PROPER OVERRIDES
    // =========================================================

    static class GoodPoint {
        final int x;
        final int y;

        GoodPoint(int x, int y) {
            this.x = x;
            this.y = y;
        }

        // --- toString: Human-readable representation ---
        @Override
        public String toString() {
            return "GoodPoint(%d, %d)".formatted(x, y);
        }

        // --- equals: Step-by-step correct implementation ---
        @Override
        public boolean equals(Object obj) {
            // Step 1: Reference check (same object?)
            if (this == obj) return true;

            // Step 2: Null check and type check
            // Use getClass() instead of instanceof to prevent issues with subclasses
            if (obj == null || getClass() != obj.getClass()) return false;

            // Step 3: Cast and compare fields
            GoodPoint other = (GoodPoint) obj;
            return this.x == other.x && this.y == other.y;
        }

        // --- hashCode: MUST be consistent with equals ---
        // Rule: if equals() returns true, hashCode() MUST return the same value
        @Override
        public int hashCode() {
            // Objects.hash() is a convenient way to compute hash from multiple fields
            return Objects.hash(x, y);
        }
    }

    // =========================================================
    // 3. MORE COMPLEX EXAMPLE — Person with proper overrides
    // =========================================================

    static class Person {
        private final String name;
        private final int age;
        private final String email;

        Person(String name, int age, String email) {
            this.name = name;
            this.age = age;
            this.email = email;
        }

        @Override
        public String toString() {
            return "Person{name='%s', age=%d, email='%s'}".formatted(name, age, email);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            Person other = (Person) obj;
            // Compare all significant fields
            // Use Objects.equals() for null-safe comparison of reference types
            return this.age == other.age
                    && Objects.equals(this.name, other.name)
                    && Objects.equals(this.email, other.email);
        }

        @Override
        public int hashCode() {
            // Include the SAME fields used in equals()
            return Objects.hash(name, age, email);
        }
    }

    // =========================================================
    // 4. RECORD — Gets equals/hashCode/toString for free
    // =========================================================

    record Product(String id, String name, double price) {
        // Records auto-generate:
        //   toString()  → "Product[id=X, name=Y, price=Z]"
        //   equals()    → compares ALL components
        //   hashCode()  → hash of ALL components
        // No boilerplate needed!
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  OBJECT CLASS: equals/hashCode");
        System.out.println("====================================\n");

        // =========================================================
        // 1. DEFAULT BEHAVIOR (without overrides)
        // =========================================================
        System.out.println("--- 1. Default Object Behavior ---");

        BadPoint bp1 = new BadPoint(1, 2);
        BadPoint bp2 = new BadPoint(1, 2);

        System.out.println("  bp1.toString(): " + bp1); // Useless: BadPoint@xxxxx
        System.out.println("  bp1.equals(bp2): " + bp1.equals(bp2)); // false — reference check!
        System.out.println("  bp1 == bp2: " + (bp1 == bp2)); // false — different objects

        // Using in HashSet — BROKEN without equals/hashCode
        Set<BadPoint> badSet = new HashSet<>();
        badSet.add(bp1);
        badSet.add(bp2); // Treated as DIFFERENT even though same values
        System.out.println("  HashSet size (should be 1): " + badSet.size()); // 2!
        System.out.println("  ^ WRONG — without equals/hashCode, duplicates are not detected");
        System.out.println();

        // =========================================================
        // 2. WITH PROPER OVERRIDES
        // =========================================================
        System.out.println("--- 2. With Proper equals/hashCode ---");

        GoodPoint gp1 = new GoodPoint(1, 2);
        GoodPoint gp2 = new GoodPoint(1, 2);
        GoodPoint gp3 = new GoodPoint(3, 4);

        System.out.println("  gp1.toString(): " + gp1); // Readable: GoodPoint(1, 2)
        System.out.println("  gp1.equals(gp2): " + gp1.equals(gp2)); // true — same values
        System.out.println("  gp1.equals(gp3): " + gp1.equals(gp3)); // false
        System.out.println("  gp1.hashCode() == gp2.hashCode(): " + (gp1.hashCode() == gp2.hashCode()));

        // HashSet works correctly now
        Set<GoodPoint> goodSet = new HashSet<>();
        goodSet.add(gp1);
        goodSet.add(gp2); // Recognized as duplicate
        System.out.println("  HashSet size (should be 1): " + goodSet.size()); // 1 — correct!
        System.out.println();

        // =========================================================
        // 3. HashMap DEPENDS on equals/hashCode
        // =========================================================
        System.out.println("--- 3. HashMap Depends on equals/hashCode ---");

        // Using GoodPoint as HashMap key
        Map<GoodPoint, String> pointMap = new HashMap<>();
        pointMap.put(new GoodPoint(0, 0), "Origin");
        pointMap.put(new GoodPoint(1, 0), "Right");

        // Lookup works because equals/hashCode are correct
        String found = pointMap.get(new GoodPoint(0, 0)); // Creates a NEW key object
        System.out.println("  get(new GoodPoint(0,0)): " + found); // "Origin"

        // Without proper hashCode, this lookup would return null!
        // HashMap flow: hashCode → find bucket → equals → find entry
        System.out.println();

        // =========================================================
        // 4. THE equals CONTRACT
        // =========================================================
        System.out.println("--- 4. The equals Contract ---");

        Person p1 = new Person("Alice", 30, "alice@example.com");
        Person p2 = new Person("Alice", 30, "alice@example.com");
        Person p3 = new Person("Bob", 25, "bob@example.com");

        // Reflexive: x.equals(x) must be true
        System.out.println("  Reflexive: p1.equals(p1) = " + p1.equals(p1));

        // Symmetric: if x.equals(y) then y.equals(x)
        System.out.println("  Symmetric: p1.equals(p2) = " + p1.equals(p2)
                + ", p2.equals(p1) = " + p2.equals(p1));

        // Transitive: if x.equals(y) and y.equals(z) then x.equals(z)
        Person p4 = new Person("Alice", 30, "alice@example.com");
        System.out.println("  Transitive: p1=p2=" + p1.equals(p2) + ", p2=p4=" + p2.equals(p4)
                + ", p1=p4=" + p1.equals(p4));

        // Consistent: multiple calls return the same result
        System.out.println("  Consistent: " + p1.equals(p2) + ", " + p1.equals(p2));

        // Null comparison: x.equals(null) must be false
        System.out.println("  Null: p1.equals(null) = " + p1.equals(null));
        System.out.println();

        // =========================================================
        // 5. WHAT HAPPENS IF hashCode IS WRONG
        // =========================================================
        System.out.println("--- 5. Broken hashCode Demonstration ---");
        System.out.println("""
          If equals() returns true but hashCode() differs:
            - HashMap/HashSet will put them in DIFFERENT buckets
            - Lookups will FAIL (can't find the entry)
            - Duplicates will sneak into HashSet

          If hashCode() is always the same (e.g., return 1):
            - HashMap degrades to a linked list — O(n) lookups
            - Everything works correctly, just VERY slowly

          Rule: ALWAYS override hashCode when you override equals!
          Include the SAME fields in both methods.
        """);

        // =========================================================
        // 6. RECORDS — Automatic equals/hashCode/toString
        // =========================================================
        System.out.println("--- 6. Records Get It For Free ---");

        Product prod1 = new Product("P1", "Laptop", 999.99);
        Product prod2 = new Product("P1", "Laptop", 999.99);
        Product prod3 = new Product("P2", "Phone", 699.99);

        System.out.println("  toString:  " + prod1); // Product[id=P1, name=Laptop, price=999.99]
        System.out.println("  equals:    " + prod1.equals(prod2)); // true
        System.out.println("  hashCode match: " + (prod1.hashCode() == prod2.hashCode())); // true
        System.out.println("  not equal: " + prod1.equals(prod3)); // false

        Set<Product> products = new HashSet<>();
        products.add(prod1);
        products.add(prod2); // Duplicate detected
        System.out.println("  Set size: " + products.size()); // 1
        System.out.println("  Records: zero boilerplate, correct behavior!");
    }
}
