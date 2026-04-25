package com.advanced._20_modern_java;

import java.util.List;
import java.util.Map;

/**
 * ============================================================
 * TOPIC: Modern Java Features (Java 14-21)
 * ============================================================
 *
 * What: Java has been releasing features rapidly since Java 9's
 *       six-month release cycle. This covers the most impactful
 *       language features from recent releases.
 *
 * Key concepts covered:
 *   1. Switch Expressions (Java 14)
 *   2. Text Blocks (Java 15)
 *   3. Pattern Matching for instanceof (Java 16)
 *   4. Pattern Matching for switch (Java 21)
 *   5. Guarded Patterns (Java 21)
 *   6. Record Patterns (Java 21)
 *   7. String improvements
 * ============================================================
 */
public class ModernJavaDemo {

    // Domain types for pattern matching demos
    sealed interface Animal permits Dog, Cat, Fish {}
    record Dog(String name, String breed) implements Animal {}
    record Cat(String name, boolean indoor) implements Animal {}
    record Fish(String name, String waterType) implements Animal {}

    // Nested records for record patterns
    record Point(int x, int y) {}
    record Line(Point start, Point end) {}

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  MODERN JAVA FEATURES (14-21)");
        System.out.println("====================================\n");

        // =========================================================
        // 1. SWITCH EXPRESSIONS (Java 14)
        // =========================================================
        System.out.println("--- 1. Switch Expressions ---");

        // OLD style: switch as a statement (fall-through, break required)
        // NEW style: switch as an expression (returns a value, no fall-through)

        int dayNumber = 3;

        // Arrow syntax — no fall-through, no break needed
        String dayName = switch (dayNumber) {
            case 1 -> "Monday";
            case 2 -> "Tuesday";
            case 3 -> "Wednesday";
            case 4 -> "Thursday";
            case 5 -> "Friday";
            case 6, 7 -> "Weekend"; // Multiple labels
            default -> "Invalid";
        };
        System.out.println("  Day " + dayNumber + " = " + dayName);

        // Switch expression with blocks (use 'yield' to return value)
        String category = switch (dayNumber) {
            case 1, 2, 3, 4, 5 -> {
                System.out.println("  (It's a weekday)");
                yield "Weekday"; // 'yield' returns value from a block
            }
            case 6, 7 -> {
                yield "Weekend";
            }
            default -> "Unknown";
        };
        System.out.println("  Category: " + category);
        System.out.println();

        // =========================================================
        // 2. TEXT BLOCKS (Java 15)
        // =========================================================
        System.out.println("--- 2. Text Blocks ---");

        // Old way — painful string concatenation/escaping
        String oldJson = "{\n  \"name\": \"Alice\",\n  \"age\": 30\n}";

        // New way — text blocks with """ delimiters
        String json = """
                {
                  "name": "Alice",
                  "age": 30
                }
                """;
        System.out.println("  JSON text block:");
        System.out.println(json);

        // Text blocks preserve relative indentation
        // The closing """ position determines the base indentation
        String html = """
                <html>
                    <body>
                        <p>Hello!</p>
                    </body>
                </html>
                """;
        System.out.println("  HTML text block:");
        System.out.println(html);

        // String formatting with text blocks
        String template = """
                Dear %s,
                Your order #%d has been shipped.
                Total: $%.2f
                """.formatted("Bob", 12345, 99.99);
        System.out.println("  Formatted text block:");
        System.out.println(template);

        // =========================================================
        // 3. PATTERN MATCHING FOR instanceof (Java 16)
        // =========================================================
        System.out.println("--- 3. Pattern Matching for instanceof ---");

        Object obj = "Hello, Pattern Matching!";

        // OLD way: cast after instanceof check
        if (obj instanceof String) {
            String s = (String) obj; // Redundant cast
            System.out.println("  Old way: " + s.toUpperCase());
        }

        // NEW way: pattern variable binds automatically
        if (obj instanceof String s) {
            // 's' is already cast and available here!
            System.out.println("  New way: " + s.toUpperCase());
        }

        // Works with negation too
        Object value = 42;
        if (!(value instanceof String s)) {
            System.out.println("  Not a string: " + value);
        }

        // Combine with logical operators
        Object mixed = "Hello";
        if (mixed instanceof String s && s.length() > 3) {
            System.out.println("  Long string: " + s);
        }
        System.out.println();

        // =========================================================
        // 4. PATTERN MATCHING FOR switch (Java 21)
        // =========================================================
        System.out.println("--- 4. Pattern Matching for switch ---");

        List<Animal> animals = List.of(
                new Dog("Rex", "Labrador"),
                new Cat("Whiskers", true),
                new Fish("Nemo", "saltwater"),
                new Cat("Luna", false)
        );

        for (Animal animal : animals) {
            String description = switch (animal) {
                case Dog d -> d.name() + " is a " + d.breed() + " dog";
                case Cat c -> c.name() + " is an " + (c.indoor() ? "indoor" : "outdoor") + " cat";
                case Fish f -> f.name() + " lives in " + f.waterType() + " water";
                // No default needed — sealed interface, all cases covered!
            };
            System.out.println("  " + description);
        }
        System.out.println();

        // Pattern matching with general Object types
        System.out.println("  Type-based dispatch:");
        for (Object o : List.of(42, "hello", 3.14, true, List.of(1, 2))) {
            String type = switch (o) {
                case Integer i -> "Integer: " + i;
                case String s -> "String: " + s;
                case Double d -> "Double: " + d;
                case Boolean b -> "Boolean: " + b;
                default -> "Other: " + o.getClass().getSimpleName();
            };
            System.out.println("    " + type);
        }
        System.out.println();

        // =========================================================
        // 5. GUARDED PATTERNS (Java 21)
        // =========================================================
        System.out.println("--- 5. Guarded Patterns (when clause) ---");

        for (Animal animal : animals) {
            String msg = switch (animal) {
                case Dog d when d.breed().equals("Labrador") -> d.name() + " is a Lab! Good boy!";
                case Dog d -> d.name() + " is a " + d.breed();
                case Cat c when c.indoor() -> c.name() + " stays inside";
                case Cat c -> c.name() + " goes outside";
                case Fish f -> f.name() + " swims";
            };
            System.out.println("  " + msg);
        }
        System.out.println();

        // =========================================================
        // 6. RECORD PATTERNS (Java 21)
        // =========================================================
        System.out.println("--- 6. Record Patterns (Destructuring) ---");

        // Record patterns let you destructure records directly in patterns
        Line line = new Line(new Point(0, 0), new Point(3, 4));

        // Destructure nested records in one pattern!
        if (line instanceof Line(Point(var x1, var y1), Point(var x2, var y2))) {
            double length = Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2));
            System.out.println("  Line from (%d,%d) to (%d,%d)".formatted(x1, y1, x2, y2));
            System.out.println("  Length: " + length);
        }

        // Record patterns in switch
        Object shape = new Point(5, 10);
        String desc = switch (shape) {
            case Point(var x, var y) when x == 0 && y == 0 -> "Origin";
            case Point(var x, var y) -> "Point at (%d, %d)".formatted(x, y);
            default -> "Not a point";
        };
        System.out.println("  " + desc);
        System.out.println();

        // =========================================================
        // 7. STRING IMPROVEMENTS
        // =========================================================
        System.out.println("--- 7. String Improvements ---");

        // strip() (Java 11) — like trim() but handles Unicode whitespace
        String padded = "  \u2000 Hello \u2000  ";
        System.out.println("  strip(): '" + padded.strip() + "'");
        System.out.println("  trim():  '" + padded.trim() + "'"); // Doesn't handle \u2000

        // isBlank() (Java 11)
        System.out.println("  '  '.isBlank(): " + "  ".isBlank());

        // repeat() (Java 11)
        System.out.println("  'Ha'.repeat(3): " + "Ha".repeat(3));

        // indent() (Java 12) — adds/removes leading spaces per line
        String indented = "line1\nline2".indent(4);
        System.out.println("  indent(4): " + indented.strip());

        // stripIndent() (Java 15) — remove common leading whitespace
        String multiline = """
                    Hello
                    World
                """;
        System.out.println("  Text block auto-strips indent: '" + multiline.strip() + "'");

        // Map.of() and Map.entry() convenience (Java 9)
        Map<String, Integer> map = Map.ofEntries(
                Map.entry("one", 1),
                Map.entry("two", 2),
                Map.entry("three", 3)
        );
        System.out.println("  Map.ofEntries: " + map);
        System.out.println();

        // =========================================================
        // 8. UNNAMED PATTERNS (Java 21 preview)
        // =========================================================
        System.out.println("--- 8. Unnamed Patterns (Preview in Java 21) ---");
        System.out.println("""
          Java 21 previews unnamed variables and patterns with '_':

          // Ignore components you don't need
          case Point(var x, _) -> "x=" + x;

          // Ignore exception variables
          try { ... } catch (Exception _) { ... }

          // Ignore unused lambda parameters
          map.forEach((_, value) -> process(value));

          Finalized in Java 22. Until then, use 'var' with a throwaway name.
        """);

        // =========================================================
        // 9. KEY RELEASE HIGHLIGHTS
        // =========================================================
        System.out.println("--- 9. Feature Timeline ---");
        System.out.println("""
          Java 9  — Modules, var in lambda, collection factories (List.of, Map.of)
          Java 10 — Local var inference (var x = ...)
          Java 11 — HTTP Client, String.strip/isBlank/repeat
          Java 14 — Switch expressions, records (preview)
          Java 15 — Text blocks, sealed classes (preview)
          Java 16 — Pattern matching for instanceof, records (final)
          Java 17 — Sealed classes (final), LTS release
          Java 19 — Virtual threads (preview), structured concurrency
          Java 21 — Virtual threads (final), pattern matching switch,
                    record patterns, sequenced collections, LTS release
        """);
    }
}
