package com.advanced._17_immutability;

import java.util.*;

/**
 * ============================================================
 * TOPIC: Immutability in Java
 * ============================================================
 *
 * What: An immutable object cannot be modified after creation.
 *       Its state is set in the constructor and never changes.
 *
 * Why:  - Thread-safe by default (no synchronization needed)
 *       - Safe to use as Map keys or Set elements
 *       - Easier to reason about (no unexpected mutations)
 *       - Can be freely shared and cached
 *
 * How to make a class immutable:
 *   1. Declare the class final (prevent subclass overriding)
 *   2. Make all fields private and final
 *   3. No setter methods
 *   4. Defensive copy of mutable fields in constructor AND getters
 *   5. Or just use a Record (Java 16+)!
 *
 * Key concepts covered:
 *   1. Creating immutable classes manually
 *   2. Defensive copying
 *   3. Records as immutable data carriers
 *   4. Unmodifiable collections
 *   5. Common pitfalls
 * ============================================================
 */
public class ImmutabilityDemo {

    // =========================================================
    // 1. IMMUTABLE CLASS (Manual)
    // =========================================================

    // final class — cannot be subclassed
    static final class ImmutablePerson {
        private final String name;
        private final int age;
        private final List<String> hobbies; // Mutable collection — needs defensive copy!

        ImmutablePerson(String name, int age, List<String> hobbies) {
            this.name = name;
            this.age = age;
            // DEFENSIVE COPY in constructor — don't store the original reference
            this.hobbies = List.copyOf(hobbies); // Returns unmodifiable copy
        }

        // Only getters, no setters
        String getName() { return name; }
        int getAge() { return age; }

        // Return unmodifiable view — the internal list is already unmodifiable
        // via List.copyOf(), but if it were a regular ArrayList, you'd do:
        // return Collections.unmodifiableList(hobbies);
        List<String> getHobbies() { return hobbies; }

        // "Wither" method — returns a NEW instance with one field changed
        ImmutablePerson withName(String newName) {
            return new ImmutablePerson(newName, this.age, this.hobbies);
        }

        ImmutablePerson withAge(int newAge) {
            return new ImmutablePerson(this.name, newAge, this.hobbies);
        }

        @Override
        public String toString() {
            return "Person{name='%s', age=%d, hobbies=%s}".formatted(name, age, hobbies);
        }
    }

    // =========================================================
    // 2. WHY DEFENSIVE COPY MATTERS
    // =========================================================

    // BAD: No defensive copy — external code can mutate internal state
    static final class BrokenImmutable {
        private final List<String> items;

        BrokenImmutable(List<String> items) {
            this.items = items; // BAD: stores the SAME reference
        }

        List<String> getItems() {
            return items; // BAD: exposes internal mutable list
        }
    }

    // =========================================================
    // 3. RECORD — Immutable by default (Java 16+)
    // =========================================================
    // Records are the simplest way to create immutable data carriers.
    // Fields are automatically private, final, with accessors.
    // BUT: if a field is a mutable type (List, Map), you still need
    // a defensive copy in a compact constructor!

    record ImmutableAddress(String street, String city, List<String> tags) {
        // Compact constructor for defensive copy
        ImmutableAddress {
            tags = List.copyOf(tags); // Defensive copy of mutable field
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  IMMUTABILITY IN JAVA");
        System.out.println("====================================\n");

        // 1. Immutable Class
        System.out.println("--- 1. Immutable Class ---");
        ImmutablePerson alice = new ImmutablePerson("Alice", 30,
                List.of("Reading", "Coding", "Hiking"));
        System.out.println("  Original: " + alice);

        // "Wither" pattern — creates a new object, original unchanged
        ImmutablePerson olderAlice = alice.withAge(31);
        System.out.println("  After withAge(31): " + olderAlice);
        System.out.println("  Original unchanged: " + alice);
        System.out.println("  Same object? " + (alice == olderAlice));
        System.out.println();

        // 2. Defensive Copy Demo
        System.out.println("--- 2. Why Defensive Copy Matters ---");

        // GOOD: ImmutablePerson uses List.copyOf()
        List<String> mutableHobbies = new ArrayList<>(List.of("Swimming", "Dancing"));
        ImmutablePerson person = new ImmutablePerson("Bob", 25, mutableHobbies);
        mutableHobbies.add("HACKED!"); // Modify original list
        System.out.println("  Good (defensive copy): " + person.getHobbies());
        // "HACKED!" is NOT in the person's hobbies — defensive copy protected us

        // BAD: BrokenImmutable stores the reference
        List<String> mutableItems = new ArrayList<>(List.of("A", "B"));
        BrokenImmutable broken = new BrokenImmutable(mutableItems);
        mutableItems.add("HACKED!");
        System.out.println("  Bad (no defensive copy): " + broken.getItems());
        // "HACKED!" IS in the list — internal state was mutated!

        // Trying to modify the good immutable's list throws exception
        try {
            person.getHobbies().add("Nope");
        } catch (UnsupportedOperationException e) {
            System.out.println("  Modification blocked: UnsupportedOperationException");
        }
        System.out.println();

        // 3. Records
        System.out.println("--- 3. Records (Immutable by Default) ---");
        ImmutableAddress addr = new ImmutableAddress("123 Main St", "NYC",
                List.of("home", "primary"));
        System.out.println("  Address: " + addr);
        System.out.println("  city: " + addr.city());
        System.out.println("  tags: " + addr.tags());
        System.out.println();

        // 4. Unmodifiable Collections
        System.out.println("--- 4. Unmodifiable Collections ---");

        // List.of() — unmodifiable from creation
        List<String> immutableList = List.of("A", "B", "C");
        System.out.println("  List.of(): " + immutableList);

        // List.copyOf() — unmodifiable copy of existing collection
        List<String> mutable = new ArrayList<>(List.of("X", "Y"));
        List<String> copied = List.copyOf(mutable);
        mutable.add("Z"); // Original changes, copy doesn't
        System.out.println("  Original after add: " + mutable);
        System.out.println("  List.copyOf(): " + copied);

        // Collections.unmodifiableList() — wraps existing list (view, not copy!)
        List<String> original = new ArrayList<>(List.of("1", "2"));
        List<String> view = Collections.unmodifiableList(original);
        original.add("3"); // This WILL be reflected in the view!
        System.out.println("  unmodifiableList (view): " + view); // Shows 1, 2, 3!
        System.out.println("  ^ Warning: unmodifiableList is a VIEW, not a copy!");

        // Map.of() and Set.of() — also unmodifiable
        Map<String, Integer> immutableMap = Map.of("a", 1, "b", 2);
        Set<String> immutableSet = Set.of("x", "y", "z");
        System.out.println("  Map.of(): " + immutableMap);
        System.out.println("  Set.of(): " + immutableSet);
        System.out.println();

        // 5. NESTED MUTABLE OBJECT EDGE CASE
        System.out.println("--- 5. Nested Mutable Object Pitfall ---");

        // Even with defensive copy of the outer list, elements INSIDE
        // might still be mutable! A shallow copy is not enough.
        record Box(StringBuilder label) {}

        StringBuilder sb2 = new StringBuilder("original");
        Box box = new Box(sb2);
        sb2.append("-HACKED"); // Mutates the label INSIDE the box!
        System.out.println("  Box label: " + box.label());
        System.out.println("  ^ Record is 'immutable' but its StringBuilder isn't!");
        System.out.println("  FIX: only store immutable types, or deep-copy in compact constructor");
        System.out.println();

        // 6. Summary
        System.out.println("--- 6. Immutability Checklist ---");
        System.out.println("""
          1. Make class final
          2. Make all fields private final
          3. No setters — use "wither" methods instead
          4. Defensive copy mutable objects in constructor AND getters
          5. Use List.of(), Map.of(), Set.of() for collections
          6. Or just use Records! (with compact constructor for mutable fields)
        """);
    }
}
