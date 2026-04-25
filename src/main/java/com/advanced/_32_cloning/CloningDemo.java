package com.advanced._32_cloning;

import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * TOPIC: Cloning — Shallow Copy vs Deep Copy
 * ============================================================
 *
 * THEORY:
 * -------
 * Cloning creates a copy of an object. Java provides Object.clone()
 * but its design is widely considered problematic. Understanding
 * shallow vs deep copy is essential regardless of method used.
 *
 * SHALLOW COPY:
 *   - Copies the object's fields as-is
 *   - Primitive fields are DUPLICATED (independent copies)
 *   - Reference fields are SHARED (both original and clone point to same objects)
 *   - Modifying a referenced object through the clone affects the original!
 *
 * DEEP COPY:
 *   - Copies the object AND all objects it references (recursively)
 *   - Completely independent — no shared references
 *   - Modifying the clone has ZERO effect on the original
 *
 *   ORIGINAL              SHALLOW COPY           DEEP COPY
 *   ┌─────────┐          ┌─────────┐           ┌─────────┐
 *   │ name: ──┼─┐    ┌───┼─ :name  │       ┌───┼─ :name  │
 *   │ list: ──┼─┼─┐  │   │ ──:list │       │   │ ──:list │
 *   └─────────┘ │ │  │   └────┼────┘       │   └────┼────┘
 *       ┌───────┘ │  │        │             │        │
 *       ▼         │  │        ▼             ▼        ▼
 *   "Alice"       │  │   "Alice" (SHARED!)  "Alice"  [B, C]
 *       ┌─────────┘  │                      (COPY)   (COPY)
 *       ▼            │
 *   [A, B, C]        │  SHARED! ←───────────┘
 *
 * WAYS TO COPY:
 *   1. Object.clone() — shallow by default (fragile, not recommended)
 *   2. Copy constructor — explicit, clear, recommended
 *   3. Factory method — like copy constructor but static
 *   4. Serialization — deep copy but slow
 *   5. Manual deep copy — full control
 *
 * Key concepts covered:
 *   1. Shallow copy problem
 *   2. Object.clone() and Cloneable
 *   3. Copy constructor (recommended approach)
 *   4. Deep copy implementation
 *   5. Immutable objects don't need copying
 * ============================================================
 */
public class CloningDemo {

    // =========================================================
    // 1. MUTABLE REFERENCED OBJECT
    // =========================================================

    static class Address {
        String city;
        String country;

        Address(String city, String country) {
            this.city = city;
            this.country = country;
        }

        // Copy constructor — creates independent copy
        Address(Address other) {
            this.city = other.city;
            this.country = other.country;
        }

        @Override
        public String toString() {
            return city + ", " + country;
        }
    }

    // =========================================================
    // 2. CLASS WITH SHALLOW COPY PROBLEM
    // =========================================================

    static class PersonShallow implements Cloneable {
        String name;
        int age;
        Address address;           // Mutable reference type
        List<String> hobbies;      // Mutable collection

        PersonShallow(String name, int age, Address address, List<String> hobbies) {
            this.name = name;
            this.age = age;
            this.address = address;
            this.hobbies = hobbies;
        }

        // Object.clone() — creates a SHALLOW copy by default
        @Override
        protected PersonShallow clone() {
            try {
                return (PersonShallow) super.clone();
                // This copies: name (String ref), age (primitive),
                // address (SHARED ref!), hobbies (SHARED ref!)
            } catch (CloneNotSupportedException e) {
                throw new RuntimeException(e); // Shouldn't happen — we implement Cloneable
            }
        }

        @Override
        public String toString() {
            return "Person{name='%s', age=%d, address=%s, hobbies=%s}"
                    .formatted(name, age, address, hobbies);
        }
    }

    // =========================================================
    // 3. CLASS WITH PROPER DEEP COPY
    // =========================================================

    static class PersonDeep {
        String name;
        int age;
        Address address;
        List<String> hobbies;

        PersonDeep(String name, int age, Address address, List<String> hobbies) {
            this.name = name;
            this.age = age;
            this.address = address;
            this.hobbies = hobbies;
        }

        // COPY CONSTRUCTOR — the recommended approach
        PersonDeep(PersonDeep other) {
            this.name = other.name;      // String is immutable — safe to share
            this.age = other.age;        // Primitive — copied by value
            this.address = new Address(other.address);  // Deep copy — new Address
            this.hobbies = new ArrayList<>(other.hobbies); // Deep copy — new list
        }

        // Static factory method (alternative to copy constructor)
        static PersonDeep copyOf(PersonDeep other) {
            return new PersonDeep(other);
        }

        @Override
        public String toString() {
            return "Person{name='%s', age=%d, address=%s, hobbies=%s}"
                    .formatted(name, age, address, hobbies);
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  CLONING: SHALLOW vs DEEP COPY");
        System.out.println("====================================\n");

        // =========================================================
        // 1. SHALLOW COPY PROBLEM
        // =========================================================
        System.out.println("--- 1. Shallow Copy Problem ---");

        Address addr = new Address("New York", "USA");
        List<String> hobbies = new ArrayList<>(List.of("Reading", "Coding"));
        PersonShallow original = new PersonShallow("Alice", 30, addr, hobbies);
        PersonShallow shallowCopy = original.clone();

        System.out.println("  Original:     " + original);
        System.out.println("  Shallow copy: " + shallowCopy);
        System.out.println("  Same object? " + (original == shallowCopy)); // false

        // Primitives are independent
        shallowCopy.age = 99;
        System.out.println("\n  After changing clone's age to 99:");
        System.out.println("  Original age: " + original.age);     // Still 30 — OK
        System.out.println("  Clone age:    " + shallowCopy.age);  // 99

        // But REFERENCE TYPES are SHARED — modifying clone affects original!
        shallowCopy.address.city = "Los Angeles"; // Changes BOTH!
        shallowCopy.hobbies.add("HACKED");        // Changes BOTH!

        System.out.println("\n  After changing clone's address and hobbies:");
        System.out.println("  Original:     " + original);     // City is LA, hobbies have HACKED!
        System.out.println("  Shallow copy: " + shallowCopy);
        System.out.println("  ^ PROBLEM: Both share the same Address and List objects!");
        System.out.println();

        // =========================================================
        // 2. DEEP COPY (Copy Constructor)
        // =========================================================
        System.out.println("--- 2. Deep Copy (Copy Constructor) ---");

        Address addr2 = new Address("London", "UK");
        List<String> hobbies2 = new ArrayList<>(List.of("Swimming", "Gaming"));
        PersonDeep original2 = new PersonDeep("Bob", 25, addr2, hobbies2);
        PersonDeep deepCopy = new PersonDeep(original2); // Copy constructor

        System.out.println("  Original:  " + original2);
        System.out.println("  Deep copy: " + deepCopy);

        // Modify the deep copy — original is NOT affected
        deepCopy.address.city = "Paris";
        deepCopy.hobbies.add("Painting");
        deepCopy.name = "Charlie";

        System.out.println("\n  After modifying deep copy:");
        System.out.println("  Original:  " + original2);  // Unchanged!
        System.out.println("  Deep copy: " + deepCopy);
        System.out.println("  Original is completely independent!");
        System.out.println();

        // =========================================================
        // 3. COLLECTION COPYING
        // =========================================================
        System.out.println("--- 3. Collection Copying ---");

        // Shallow copy of a list
        List<Address> addresses = new ArrayList<>();
        addresses.add(new Address("NYC", "USA"));
        addresses.add(new Address("Tokyo", "Japan"));

        // new ArrayList<>(list) copies the LIST, but NOT the elements
        List<Address> shallowListCopy = new ArrayList<>(addresses);
        shallowListCopy.get(0).city = "MODIFIED"; // Affects original!
        System.out.println("  Shallow list copy — original[0]: " + addresses.get(0));
        System.out.println("  ^ PROBLEM: elements are shared");

        // Deep copy of a list — must copy each element
        addresses.get(0).city = "NYC"; // Reset
        List<Address> deepListCopy = new ArrayList<>();
        for (Address a : addresses) {
            deepListCopy.add(new Address(a)); // Copy each element
        }
        deepListCopy.get(0).city = "MODIFIED";
        System.out.println("\n  Deep list copy — original[0]: " + addresses.get(0));
        System.out.println("  ^ Independent — deep copy of each element");

        // Using streams for deep copy
        List<Address> streamCopy = addresses.stream()
                .map(a -> new Address(a))
                .toList();
        System.out.println("  Stream deep copy: " + streamCopy);
        System.out.println();

        // =========================================================
        // 4. IMMUTABLE OBJECTS — NO COPY NEEDED
        // =========================================================
        System.out.println("--- 4. Immutable Objects Don't Need Copying ---");

        // String is immutable — sharing is safe
        // Integer, Double, etc. are immutable — sharing is safe
        // Records with only immutable fields are safe to share

        record ImmutablePoint(int x, int y) {}

        ImmutablePoint p1 = new ImmutablePoint(3, 4);
        ImmutablePoint p2 = p1; // "Sharing" is fine — can't be modified!
        System.out.println("  p1: " + p1);
        System.out.println("  p2: " + p2);
        System.out.println("  No copying needed — immutability eliminates the problem!");
        System.out.println();

        // =========================================================
        // 5. BEST PRACTICES
        // =========================================================
        System.out.println("--- 5. Best Practices ---");
        System.out.println("""
          1. PREFER copy constructors over Object.clone()
             - clone() is fragile, poorly designed, and easy to get wrong
             - Copy constructors are explicit and clear

          2. PREFER immutable objects — they never need copying
             - Use records, final fields, unmodifiable collections
             - Share freely without worrying about mutations

          3. When deep copying collections, copy EACH element
             - new ArrayList<>(list) is shallow!
             - list.stream().map(e -> new E(e)).toList() for deep copy

          4. Document whether your copy is shallow or deep
             - Callers need to know to avoid subtle bugs

          5. Use Cloneable only when required by a framework
             - It's a "broken" API (Effective Java, Item 13)
             - Joshua Bloch: "Cloneable is a deeply flawed interface"
        """);
    }
}
