package com.advanced._24_interfaces_advanced;

import java.util.List;
import java.util.function.Predicate;

/**
 * ============================================================
 * TOPIC: Advanced Interfaces
 * ============================================================
 *
 * THEORY:
 * -------
 * Interfaces in Java have evolved significantly:
 *
 *   Java 7:  Only abstract methods and constants
 *   Java 8:  + default methods, + static methods
 *   Java 9:  + private methods (helper methods for defaults)
 *
 * ABSTRACT CLASS vs INTERFACE:
 *   ┌──────────────────┬──────────────────┬──────────────────┐
 *   │                  │ Abstract Class   │ Interface        │
 *   ├──────────────────┼──────────────────┼──────────────────┤
 *   │ Inheritance      │ Single           │ Multiple         │
 *   │ Constructors     │ Yes              │ No               │
 *   │ Instance fields  │ Yes              │ No (only static) │
 *   │ Access modifiers │ Any              │ public (default) │
 *   │ State            │ Can have state   │ Stateless        │
 *   │ When to use      │ IS-A + shared    │ CAN-DO behavior  │
 *   │                  │ state/behavior   │ (capability)     │
 *   └──────────────────┴──────────────────┴──────────────────┘
 *
 *   Rule of thumb: Prefer interfaces. Use abstract class only when
 *   you need constructors, instance fields, or shared state.
 *
 * Key concepts covered:
 *   1. Default methods (Java 8)
 *   2. Static methods in interfaces (Java 8)
 *   3. Private methods in interfaces (Java 9)
 *   4. Diamond problem (multiple inheritance conflict)
 *   5. Interface evolution (adding methods without breaking)
 *   6. Functional interface design
 *   7. Marker interfaces vs annotations
 * ============================================================
 */
public class InterfacesAdvancedDemo {

    // =========================================================
    // 1. DEFAULT METHODS (Java 8)
    // =========================================================
    // Default methods provide a body in the interface itself.
    // Classes CAN override them but don't HAVE to.
    // Added to allow interface evolution without breaking existing implementations.

    interface Loggable {
        String getName();

        // Default method — has an implementation
        // Classes get this behavior "for free" without implementing it
        default void log(String message) {
            System.out.println("    [LOG " + getName() + "] " + message);
        }

        // Default methods can call other interface methods
        default void logError(String error) {
            log("ERROR: " + error);
        }
    }

    interface Auditable {
        String getName();

        default void audit(String action) {
            System.out.println("    [AUDIT " + getName() + "] " + action);
        }
    }

    // =========================================================
    // 2. STATIC METHODS IN INTERFACES (Java 8)
    // =========================================================
    // Utility methods that belong to the interface conceptually.
    // Called via InterfaceName.method(), NOT inherited by implementing classes.

    interface StringValidator {
        boolean isValid(String input);

        // Static factory methods — convenient way to create common validators
        static StringValidator nonEmpty() {
            return input -> input != null && !input.isEmpty();
        }

        static StringValidator maxLength(int max) {
            return input -> input != null && input.length() <= max;
        }

        static StringValidator matchesPattern(String regex) {
            return input -> input != null && input.matches(regex);
        }

        // Combine validators using default method
        default StringValidator and(StringValidator other) {
            return input -> this.isValid(input) && other.isValid(input);
        }
    }

    // =========================================================
    // 3. PRIVATE METHODS IN INTERFACES (Java 9)
    // =========================================================
    // Helper methods used by default methods — not visible to implementing classes.
    // Avoid code duplication within an interface.

    interface Reportable {
        String getData();

        default String htmlReport() {
            return wrapInTag("html",
                    wrapInTag("body",
                            wrapInTag("h1", "Report") +
                            wrapInTag("p", getData())));
        }

        default String xmlReport() {
            return wrapInTag("report",
                    wrapInTag("data", getData()));
        }

        // Private helper — used by both default methods above
        // Not visible to implementing classes or external code
        private String wrapInTag(String tag, String content) {
            return "<%s>%s</%s>".formatted(tag, content, tag);
        }
    }

    // =========================================================
    // 4. DIAMOND PROBLEM
    // =========================================================
    // When a class implements two interfaces with the same default method,
    // it MUST override the method to resolve the conflict.

    interface InterfaceA {
        default String greet() {
            return "Hello from A";
        }
    }

    interface InterfaceB {
        default String greet() {
            return "Hello from B";
        }
    }

    // This class implements BOTH interfaces that have greet()
    // It MUST provide its own implementation to resolve the conflict
    static class DiamondResolver implements InterfaceA, InterfaceB {
        @Override
        public String greet() {
            // Can explicitly call either parent's default:
            String fromA = InterfaceA.super.greet(); // Call A's default
            String fromB = InterfaceB.super.greet(); // Call B's default
            return fromA + " & " + fromB;
        }
    }

    // =========================================================
    // 5. PRACTICAL EXAMPLES
    // =========================================================

    // A service that implements both Loggable and Auditable
    static class UserService implements Loggable, Auditable {
        @Override
        public String getName() {
            return "UserService";
        }

        void createUser(String name) {
            log("Creating user: " + name);     // From Loggable default
            audit("CREATE_USER: " + name);      // From Auditable default
            System.out.println("    User '" + name + "' created!");
        }
    }

    // Reportable implementation
    static class SalesReport implements Reportable {
        @Override
        public String getData() {
            return "Revenue: $1,000,000";
        }
    }

    // =========================================================
    // 6. INTERFACE EVOLUTION EXAMPLE
    // =========================================================
    // Demonstrates how default methods allow adding new API without breaking old code

    // Version 1 of the API
    interface Collection_V1 {
        int size();
        boolean isEmpty();
    }

    // Version 2 — added stream() without breaking existing implementations!
    interface Collection_V2 extends Collection_V1 {
        // Existing implementations don't need to change
        default String stream() {
            return "Default stream implementation";
        }
    }

    static class OldImplementation implements Collection_V2 {
        // Only implements V1 methods — still works!
        @Override
        public int size() { return 42; }
        @Override
        public boolean isEmpty() { return false; }
        // stream() is inherited from default — no breakage!
    }

    // =========================================================
    // 7. MARKER INTERFACE vs ANNOTATION
    // =========================================================
    // Marker interface: empty interface used to "tag" classes
    // Example: Serializable, Cloneable, RandomAccess

    interface Deletable {
        // Marker — no methods. Indicates the object can be deleted.
    }

    interface Archivable {
        // Marker — indicates the object can be archived.
    }

    static class Document implements Deletable, Archivable {
        String title;
        Document(String title) { this.title = title; }
    }

    static void processItem(Object item) {
        if (item instanceof Deletable) {
            System.out.println("    Can be deleted");
        }
        if (item instanceof Archivable) {
            System.out.println("    Can be archived");
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  ADVANCED INTERFACES");
        System.out.println("====================================\n");

        // 1. Default Methods
        System.out.println("--- 1. Default Methods ---");
        UserService service = new UserService();
        service.createUser("Alice");
        System.out.println();

        // 2. Static Methods
        System.out.println("--- 2. Static Interface Methods ---");
        StringValidator emailValidator = StringValidator.nonEmpty()
                .and(StringValidator.maxLength(50))
                .and(StringValidator.matchesPattern(".*@.*\\..*"));

        System.out.println("  'test@mail.com' valid? " + emailValidator.isValid("test@mail.com"));
        System.out.println("  '' valid? " + emailValidator.isValid(""));
        System.out.println("  'no-at-sign' valid? " + emailValidator.isValid("no-at-sign"));
        System.out.println();

        // 3. Private Methods
        System.out.println("--- 3. Private Methods (HTML/XML Reports) ---");
        SalesReport report = new SalesReport();
        System.out.println("  HTML: " + report.htmlReport());
        System.out.println("  XML:  " + report.xmlReport());
        System.out.println();

        // 4. Diamond Problem
        System.out.println("--- 4. Diamond Problem Resolution ---");
        DiamondResolver resolver = new DiamondResolver();
        System.out.println("  " + resolver.greet());
        System.out.println("  (Resolved by explicitly calling InterfaceA.super.greet()");
        System.out.println("   and InterfaceB.super.greet())");
        System.out.println();

        // 5. Interface Evolution
        System.out.println("--- 5. Interface Evolution ---");
        OldImplementation old = new OldImplementation();
        System.out.println("  size(): " + old.size());
        System.out.println("  stream(): " + old.stream() + " (default — no breakage!)");
        System.out.println();

        // 6. Marker Interfaces
        System.out.println("--- 6. Marker Interfaces ---");
        Document doc = new Document("Contract.pdf");
        processItem(doc);
        System.out.println();

        // 7. Summary
        System.out.println("--- 7. When to Use What ---");
        System.out.println("""
          DEFAULT METHODS:
            - Provide shared behavior across implementations
            - Evolve interfaces without breaking existing code
            - Example: List.sort(), Collection.stream()

          STATIC METHODS:
            - Factory methods (StringValidator.nonEmpty())
            - Utility methods related to the interface
            - NOT inherited by implementing classes

          PRIVATE METHODS:
            - Helper methods for default methods
            - Reduce duplication within the interface
            - Not visible outside the interface

          ABSTRACT CLASS (when interface isn't enough):
            - Need constructors or instance state
            - Need non-public methods
            - Need to define a template (Template Method pattern)
        """);
    }
}
