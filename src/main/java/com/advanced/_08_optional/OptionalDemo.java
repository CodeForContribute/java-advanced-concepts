package com.advanced._08_optional;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * ============================================================
 * TOPIC: Optional in Java
 * ============================================================
 *
 * What: Optional<T> is a container that may or may not contain a
 *       non-null value. It was introduced in Java 8 to provide a
 *       better alternative to returning null.
 *
 * Why:  - Makes null-handling explicit in the API
 *       - Prevents NullPointerException through a fluent API
 *       - Encourages functional-style chaining
 *       - Serves as documentation: "this method might not return a value"
 *
 * Best practices:
 *   - Use as RETURN type, not as field, parameter, or collection element
 *   - Never call get() without isPresent() — use orElse/ifPresent instead
 *   - Prefer orElseGet() over orElse() for expensive defaults
 *   - Don't use Optional.of(null) — it throws NPE; use ofNullable()
 *
 * Key concepts covered:
 *   1. Creating Optionals
 *   2. Checking and extracting values
 *   3. Chaining with map, flatMap, filter
 *   4. orElse vs orElseGet vs orElseThrow
 *   5. Optional with streams
 *   6. Primitive optionals (OptionalInt, OptionalDouble)
 * ============================================================
 */
public class OptionalDemo {

    // Domain classes for examples
    record Address(String city, String zipCode) {}
    record User(String name, Address address) {
        Optional<Address> getAddress() {
            return Optional.ofNullable(address);
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  OPTIONAL IN JAVA");
        System.out.println("====================================\n");

        // =========================================================
        // 1. CREATING OPTIONALS
        // =========================================================
        System.out.println("--- 1. Creating Optionals ---");

        // of() — value MUST be non-null (throws NPE otherwise)
        Optional<String> nonEmpty = Optional.of("Hello");
        System.out.println("  Optional.of('Hello'): " + nonEmpty);

        // ofNullable() — value can be null (returns empty Optional if null)
        Optional<String> maybeNull = Optional.ofNullable(null);
        System.out.println("  Optional.ofNullable(null): " + maybeNull);

        Optional<String> maybeValue = Optional.ofNullable("World");
        System.out.println("  Optional.ofNullable('World'): " + maybeValue);

        // empty() — explicitly empty Optional
        Optional<String> empty = Optional.empty();
        System.out.println("  Optional.empty(): " + empty);
        System.out.println();

        // =========================================================
        // 2. CHECKING AND EXTRACTING VALUES
        // =========================================================
        System.out.println("--- 2. Checking and Extracting ---");

        // isPresent() / isEmpty() (isEmpty is Java 11+)
        System.out.println("  nonEmpty.isPresent(): " + nonEmpty.isPresent());
        System.out.println("  empty.isEmpty(): " + empty.isEmpty());

        // ifPresent() — execute action only if value exists
        nonEmpty.ifPresent(val -> System.out.println("  ifPresent: " + val));
        empty.ifPresent(val -> System.out.println("  This won't print"));

        // ifPresentOrElse() (Java 9+) — action if present, fallback if empty
        empty.ifPresentOrElse(
                val -> System.out.println("  Value: " + val),
                () -> System.out.println("  ifPresentOrElse: No value present!")
        );
        System.out.println();

        // =========================================================
        // 3. orElse vs orElseGet vs orElseThrow
        // =========================================================
        System.out.println("--- 3. orElse vs orElseGet vs orElseThrow ---");

        // orElse() — always evaluates the default (even if Optional has a value!)
        String result1 = empty.orElse("Default Value");
        System.out.println("  orElse: " + result1);

        // orElseGet() — lazy evaluation; default is only computed if needed
        // Prefer this when the default is expensive to compute
        String result2 = empty.orElseGet(() -> {
            System.out.println("  (Computing expensive default...)");
            return "Computed Default";
        });
        System.out.println("  orElseGet: " + result2);

        // IMPORTANT DIFFERENCE: orElse evaluates even when value is present
        System.out.println("\n  Demonstrating the difference:");
        nonEmpty.orElse(expensiveDefault("orElse"));       // expensiveDefault IS called
        nonEmpty.orElseGet(() -> expensiveDefault("orElseGet")); // expensiveDefault is NOT called

        // orElseThrow() — throw exception if empty
        try {
            empty.orElseThrow(() -> new IllegalStateException("No value!"));
        } catch (IllegalStateException e) {
            System.out.println("  orElseThrow: caught " + e.getMessage());
        }

        // or() (Java 9+) — return another Optional if empty
        Optional<String> fallback = empty.or(() -> Optional.of("Fallback"));
        System.out.println("  or(): " + fallback);
        System.out.println();

        // =========================================================
        // 4. CHAINING WITH map, flatMap, filter
        // =========================================================
        System.out.println("--- 4. Chaining (map, flatMap, filter) ---");

        // map() — transform the value inside the Optional
        Optional<Integer> nameLength = nonEmpty.map(String::length);
        System.out.println("  map (length): " + nameLength);

        // Chaining multiple maps
        Optional<String> upperTrimmed = Optional.of("  hello  ")
                .map(String::trim)
                .map(String::toUpperCase);
        System.out.println("  Chained map: " + upperTrimmed);

        // filter() — keep value only if it matches predicate
        Optional<String> filtered = Optional.of("Hello World")
                .filter(s -> s.length() > 5);
        System.out.println("  filter (length > 5): " + filtered);

        Optional<String> filteredOut = Optional.of("Hi")
                .filter(s -> s.length() > 5);
        System.out.println("  filter (length > 5): " + filteredOut);

        // flatMap() — when the mapping function itself returns an Optional
        // Use flatMap to avoid Optional<Optional<T>>
        User userWithAddress = new User("Alice", new Address("NYC", "10001"));
        User userNoAddress = new User("Bob", null);

        // Without flatMap: user.getAddress() returns Optional<Address>
        // map would give Optional<Optional<Address>> — not what we want
        // flatMap flattens it to Optional<Address>
        Optional<String> city1 = Optional.of(userWithAddress)
                .flatMap(User::getAddress)     // flatMap because getAddress returns Optional
                .map(Address::city);           // map because city() returns String
        System.out.println("  Alice's city: " + city1.orElse("Unknown"));

        Optional<String> city2 = Optional.of(userNoAddress)
                .flatMap(User::getAddress)
                .map(Address::city);
        System.out.println("  Bob's city: " + city2.orElse("Unknown"));
        System.out.println();

        // =========================================================
        // 5. OPTIONAL WITH STREAMS
        // =========================================================
        System.out.println("--- 5. Optional with Streams ---");

        List<User> users = List.of(
                new User("Alice", new Address("NYC", "10001")),
                new User("Bob", null),
                new User("Charlie", new Address("LA", "90001")),
                new User("Diana", null)
        );

        // stream() (Java 9+) — converts Optional to a 0-or-1 element stream
        // Useful for flatMapping a stream of Optionals
        List<String> cities = users.stream()
                .map(User::getAddress)           // Stream<Optional<Address>>
                .flatMap(Optional::stream)       // Stream<Address> (removes empties)
                .map(Address::city)              // Stream<String>
                .toList();
        System.out.println("  Cities (non-null): " + cities);

        // Finding first match
        Optional<User> firstNYC = users.stream()
                .filter(u -> u.getAddress()
                        .map(Address::city)
                        .filter("NYC"::equals)
                        .isPresent())
                .findFirst();
        System.out.println("  First NYC user: " + firstNYC.map(User::name).orElse("none"));
        System.out.println();

        // =========================================================
        // 6. PRIMITIVE OPTIONALS
        // =========================================================
        System.out.println("--- 6. Primitive Optionals ---");

        // OptionalInt, OptionalLong, OptionalDouble avoid boxing overhead
        OptionalInt maxVal = java.util.stream.IntStream.of(3, 1, 4, 1, 5, 9).max();
        System.out.println("  OptionalInt max: " + maxVal.orElse(-1));

        OptionalDouble avg = java.util.stream.IntStream.of(1, 2, 3, 4, 5).average();
        System.out.println("  OptionalDouble avg: " + avg.orElse(0.0));

        // Empty stream -> empty Optional
        OptionalInt emptyMax = java.util.stream.IntStream.empty().max();
        System.out.println("  Empty stream max: " + emptyMax.orElse(-1));
        System.out.println();

        // =========================================================
        // 7. ANTI-PATTERNS — What NOT to Do
        // =========================================================
        System.out.println("--- 7. Anti-Patterns ---");
        System.out.println("""
          BAD: Optional as a field
            class User { Optional<String> name; }  // Don't do this
            // Optional is not Serializable, and adds overhead for every instance
            // Use @Nullable annotation or null instead

          BAD: Optional as a method parameter
            void process(Optional<String> name) { }  // Don't do this
            // Callers must wrap values: process(Optional.of("x"))
            // Use overloaded methods or @Nullable instead

          BAD: Optional.get() without check
            optional.get()  // Throws NoSuchElementException if empty!
            // Use orElse(), orElseGet(), orElseThrow(), or ifPresent()

          BAD: if (optional.isPresent()) { return optional.get(); }
            // Use map/flatMap/orElse chains instead — more readable

          BAD: Optional.of(null)
            // Throws NullPointerException! Use ofNullable() for possibly-null values

          BAD: Returning null from a method declared to return Optional
            Optional<String> findName() { return null; }  // Never do this!
            // Always return Optional.empty() instead

          GOOD: Use Optional only as a return type to indicate "might not have a value"
        """);

        // =========================================================
        // 8. NESTED OPTIONAL HANDLING
        // =========================================================
        System.out.println("--- 8. Nested Optional Handling ---");

        // When you have Optional<Optional<T>>, you have a design problem.
        // flatMap is the tool to flatten nested Optionals.

        // Example: chain of lookups where each returns Optional
        Optional<String> result = Optional.of(42)
                .flatMap(id -> findById(id))        // Optional<User> -> might be empty
                .flatMap(user -> getEmail(user))     // Optional<String> -> might be empty
                .map(String::toUpperCase);           // Transform if present
        System.out.println("  Chained lookups: " + result.orElse("not found"));

        // Compare: without Optional (null-check pyramid)
        // User user = findById(42);
        // if (user != null) {
        //     String email = getEmail(user);
        //     if (email != null) {
        //         return email.toUpperCase();
        //     }
        // }
        // return "not found";
        System.out.println("  ^ Much cleaner than nested null checks!");
    }

    // Helper methods for nested Optional demo
    private static Optional<String> findById(int id) {
        return id > 0 ? Optional.of("user-" + id) : Optional.empty();
    }

    private static Optional<String> getEmail(String user) {
        return user != null ? Optional.of(user + "@example.com") : Optional.empty();
    }

    // Helper to demonstrate orElse vs orElseGet
    private static String expensiveDefault(String caller) {
        System.out.println("    [" + caller + "] expensiveDefault() was called!");
        return "Expensive";
    }
}
