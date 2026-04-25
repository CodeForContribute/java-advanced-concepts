package com.advanced._35_pattern_matching;

import java.util.List;
import java.util.function.Function;

/**
 * ============================================================
 * TOPIC: Pattern Matching (Deep Dive)
 * ============================================================
 *
 * THEORY:
 * -------
 * Pattern matching allows you to TEST a value against a pattern
 * and, if it matches, BIND the value (or parts of it) to variables —
 * all in a single, concise expression.
 *
 * Java introduced pattern matching incrementally:
 *   Java 14 (preview) → Java 16 (stable):  instanceof patterns
 *   Java 17 (preview) → Java 21 (stable):  switch patterns
 *   Java 21:                                Record patterns, guarded patterns
 *
 * PATTERN TYPES:
 * ┌──────────────────────┬─────────────────────────────────────────────┐
 * │ Pattern              │ Example                                     │
 * ├──────────────────────┼─────────────────────────────────────────────┤
 * │ Type pattern         │ obj instanceof String s                     │
 * │ Guarded pattern      │ obj instanceof String s && s.length() > 5   │
 * │ Switch type pattern  │ case Integer i -> ...                       │
 * │ Switch guard         │ case Integer i when i > 0 -> ...            │
 * │ Record pattern       │ case Point(int x, int y) -> ...             │
 * │ Nested record pattern│ case Line(Point(int x1,_), Point(int x2,_)) │
 * │ Null pattern         │ case null -> ...                            │
 * └──────────────────────┴─────────────────────────────────────────────┘
 *
 * WHY IT MATTERS:
 *   Before: verbose if-else chains with casting
 *   After:  concise, readable, exhaustiveness-checked by compiler
 *
 * Key concepts covered:
 *   1. instanceof Pattern Matching
 *   2. Pattern Matching in switch
 *   3. Guarded Patterns (when clause)
 *   4. Record Patterns (destructuring)
 *   5. Nested Record Patterns
 *   6. Null Handling in switch
 *   7. Exhaustiveness & Sealed types
 *   8. Real-world: expression evaluator
 * ============================================================
 */
public class PatternMatchingDemo {

    // =========================================================
    // DOMAIN TYPES (Sealed hierarchy — compiler enforces exhaustiveness)
    // =========================================================

    sealed interface Shape permits Circle, Rectangle, Triangle {}
    record Circle(double radius) implements Shape {}
    record Rectangle(double width, double height) implements Shape {}
    record Triangle(double base, double height) implements Shape {}

    // Nested records for destructuring demo
    record Point(double x, double y) {}
    record Line(Point start, Point end) {}
    record ColoredShape(Shape shape, String color) {}

    // Expression tree for the evaluator demo
    sealed interface Expr permits Num, Add, Mul, Neg {}
    record Num(double value) implements Expr {}
    record Add(Expr left, Expr right) implements Expr {}
    record Mul(Expr left, Expr right) implements Expr {}
    record Neg(Expr expr) implements Expr {}

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  PATTERN MATCHING (DEEP DIVE)");
        System.out.println("====================================\n");

        demo1_instanceof();
        demo2_switchPatterns();
        demo3_guardedPatterns();
        demo4_recordPatterns();
        demo5_nestedRecordPatterns();
        demo6_nullHandling();
        demo7_exhaustiveness();
        demo8_expressionEvaluator();
    }

    // =========================================================
    // 1. INSTANCEOF PATTERN MATCHING
    // =========================================================
    static void demo1_instanceof() {
        System.out.println("--- 1. instanceof Pattern Matching ---");

        Object[] objects = { "Hello World", 42, 3.14, List.of(1, 2, 3), null };

        for (Object obj : objects) {
            // OLD WAY (pre Java 16):
            //   if (obj instanceof String) {
            //       String s = (String) obj;  // explicit cast needed
            //       System.out.println(s.toUpperCase());
            //   }

            // NEW WAY: test + cast + bind in one step
            if (obj instanceof String s) {
                // 's' is already a String — no explicit cast needed
                // 's' is ONLY in scope where the pattern is guaranteed to match
                System.out.println("  String (length=" + s.length() + "): " + s.toUpperCase());

            } else if (obj instanceof Integer i) {
                System.out.println("  Integer (doubled): " + (i * 2));

            } else if (obj instanceof Double d && d > 3.0) {
                // Guarded instanceof: both the type check AND the condition must hold
                System.out.println("  Double > 3.0: " + d);

            } else if (obj instanceof List<?> list && !list.isEmpty()) {
                System.out.println("  Non-empty List (size=" + list.size() + "): " + list);

            } else if (obj == null) {
                System.out.println("  null value");

            } else {
                System.out.println("  Other: " + obj);
            }
        }
        System.out.println();
    }

    // =========================================================
    // 2. PATTERN MATCHING IN SWITCH
    // =========================================================
    static void demo2_switchPatterns() {
        System.out.println("--- 2. Pattern Matching in switch ---");

        Object[] values = { "Java", 21, 3.14f, true, List.of("a") };

        for (Object val : values) {
            // Switch can now match on TYPE (not just constants)
            String description = switch (val) {
                case String s  -> "String of length " + s.length();
                case Integer i -> "Integer: " + i;
                case Float f   -> "Float: " + f;
                case Boolean b -> "Boolean: " + b;
                case List<?> l -> "List with " + l.size() + " elements";
                default        -> "Unknown: " + val.getClass().getSimpleName();
            };
            System.out.println("  " + description);
        }
        System.out.println();

        // Switch on sealed type — area calculation
        List<Shape> shapes = List.of(
            new Circle(5.0),
            new Rectangle(4.0, 6.0),
            new Triangle(3.0, 8.0)
        );

        System.out.println("  Shape areas:");
        for (Shape shape : shapes) {
            double area = switch (shape) {
                case Circle c       -> Math.PI * c.radius() * c.radius();
                case Rectangle r    -> r.width() * r.height();
                case Triangle t     -> 0.5 * t.base() * t.height();
                // No 'default' needed — sealed type makes this exhaustive!
            };
            System.out.printf("    %-30s => area = %.2f%n", shape, area);
        }
        System.out.println();
    }

    // =========================================================
    // 3. GUARDED PATTERNS (when clause)
    // =========================================================
    static void demo3_guardedPatterns() {
        System.out.println("--- 3. Guarded Patterns (when) ---");

        // 'when' adds an extra condition to a pattern case
        // The pattern must match AND the when-guard must be true

        List<Object> data = List.of(-5, 0, 7, "hi", "hello world", 3.14);

        for (Object item : data) {
            String result = switch (item) {
                case Integer i when i < 0  -> "Negative integer: " + i;
                case Integer i when i == 0 -> "Zero";
                case Integer i             -> "Positive integer: " + i;
                case String s  when s.length() <= 3  -> "Short string: \"" + s + "\"";
                case String s  when s.contains(" ")  -> "String with space: \"" + s + "\"";
                case String s                        -> "Other string: \"" + s + "\"";
                case Double d  when d > 3.0          -> "Large double: " + d;
                default -> "Other: " + item;
            };
            System.out.println("  " + result);
        }
        System.out.println();
    }

    // =========================================================
    // 4. RECORD PATTERNS (Destructuring)
    // =========================================================
    static void demo4_recordPatterns() {
        System.out.println("--- 4. Record Patterns (destructuring) ---");

        // Record patterns let you destructure a record's components inline
        // Instead of:  if (s instanceof Circle c) { double r = c.radius(); ... }
        // You write:   if (s instanceof Circle(double r)) { ... }

        List<Shape> shapes = List.of(
            new Circle(5.0),
            new Rectangle(3.0, 4.0),
            new Triangle(6.0, 8.0)
        );

        for (Shape shape : shapes) {
            String desc = switch (shape) {
                // Destructure the record fields directly in the pattern
                case Circle(double r)            -> String.format("Circle r=%.1f, circumference=%.2f", r, 2 * Math.PI * r);
                case Rectangle(double w, double h) -> String.format("Rectangle %,.1fx%.1f, perimeter=%.1f", w, h, 2*(w+h));
                case Triangle(double b, double h) -> String.format("Triangle base=%.1f height=%.1f", b, h);
            };
            System.out.println("  " + desc);
        }
        System.out.println();

        // Record pattern in instanceof
        Object obj = new Circle(7.0);
        if (obj instanceof Circle(double r)) {
            System.out.println("  Destructured Circle radius: " + r);
        }
        System.out.println();
    }

    // =========================================================
    // 5. NESTED RECORD PATTERNS
    // =========================================================
    static void demo5_nestedRecordPatterns() {
        System.out.println("--- 5. Nested Record Patterns ---");

        Line line = new Line(new Point(1.0, 2.0), new Point(4.0, 6.0));

        // Destructure a Line which contains two Points
        if (line instanceof Line(Point(double x1, double y1), Point(double x2, double y2))) {
            double length = Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2));
            System.out.printf("  Line from (%.0f,%.0f) to (%.0f,%.0f), length=%.2f%n",
                x1, y1, x2, y2, length);
        }

        // Nested in switch — extract color + shape fields in one shot
        List<ColoredShape> coloredShapes = List.of(
            new ColoredShape(new Circle(3.0), "red"),
            new ColoredShape(new Rectangle(2.0, 5.0), "blue"),
            new ColoredShape(new Triangle(4.0, 3.0), "green")
        );

        System.out.println("  Colored shapes:");
        for (ColoredShape cs : coloredShapes) {
            String desc = switch (cs) {
                // Nested: destructure ColoredShape → then destructure inner Shape
                case ColoredShape(Circle(double r), String c)
                    -> String.format("    %s circle, r=%.1f", c, r);
                case ColoredShape(Rectangle(double w, double h), String c)
                    -> String.format("    %s rectangle, %.1fx%.1f", c, w, h);
                case ColoredShape(Triangle(double b, double h), String c)
                    -> String.format("    %s triangle, b=%.1f h=%.1f", c, b, h);
            };
            System.out.println(desc);
        }
        System.out.println();
    }

    // =========================================================
    // 6. NULL HANDLING IN SWITCH
    // =========================================================
    static void demo6_nullHandling() {
        System.out.println("--- 6. Null Handling in switch ---");

        // Pre-Java 21: switch(null) threw NullPointerException
        // Java 21: you can explicitly handle null in a case

        List<String> values = List.of("hello", "", "world");
        Object[] withNulls = { "hello", null, 42, null, "" };

        for (Object obj : withNulls) {
            String result = switch (obj) {
                case null           -> "null value (handled safely!)";
                case String s when s.isEmpty() -> "empty string";
                case String s       -> "String: " + s;
                case Integer i      -> "Integer: " + i;
                default             -> "other: " + obj;
            };
            System.out.println("  " + result);
        }
        System.out.println();
    }

    // =========================================================
    // 7. EXHAUSTIVENESS & SEALED TYPES
    // =========================================================
    static void demo7_exhaustiveness() {
        System.out.println("--- 7. Exhaustiveness & Sealed Types ---");

        // When switching on a sealed type, the compiler VERIFIES
        // that all permitted subtypes are covered.
        // Adding a new subtype to the sealed interface = compile error
        // in switches that don't handle it. This is a huge safety win.

        Shape[] shapes = { new Circle(2.0), new Rectangle(3.0, 5.0), new Triangle(4.0, 6.0) };

        for (Shape shape : shapes) {
            // This switch is EXHAUSTIVE — compiler knows Circle, Rectangle,
            // Triangle are the ONLY possible shapes (sealed)
            String name = switch (shape) {
                case Circle c    -> "Circle";
                case Rectangle r -> "Rectangle";
                case Triangle t  -> "Triangle";
                // No default needed — sealed hierarchy is fully covered
            };
            System.out.println("  Shape: " + name);
        }
        System.out.println();

        // IMPORTANT: If Shape were NOT sealed, 'default' would be REQUIRED
        // because any class could implement Shape at runtime.
        System.out.println("  [Note] Sealed + pattern switch = compile-time exhaustiveness guarantee");
        System.out.println();
    }

    // =========================================================
    // 8. REAL-WORLD: EXPRESSION TREE EVALUATOR
    // =========================================================
    // Classic use case: pattern matching makes recursive tree operations clean.
    // This models an AST (Abstract Syntax Tree) evaluator.

    static double evaluate(Expr expr) {
        return switch (expr) {
            case Num(double v)          -> v;
            case Add(Expr l, Expr r)    -> evaluate(l) + evaluate(r);
            case Mul(Expr l, Expr r)    -> evaluate(l) * evaluate(r);
            case Neg(Expr e)            -> -evaluate(e);
        };
    }

    static String prettyPrint(Expr expr) {
        return switch (expr) {
            case Num(double v)          -> String.valueOf(v);
            case Add(Expr l, Expr r)    -> "(" + prettyPrint(l) + " + " + prettyPrint(r) + ")";
            case Mul(Expr l, Expr r)    -> "(" + prettyPrint(l) + " * " + prettyPrint(r) + ")";
            case Neg(Expr e)            -> "-" + prettyPrint(e);
        };
    }

    static void demo8_expressionEvaluator() {
        System.out.println("--- 8. Real-world: Expression Tree Evaluator ---");

        // Represents: (2 + 3) * -(4 + 1)
        Expr expr = new Mul(
            new Add(new Num(2), new Num(3)),
            new Neg(new Add(new Num(4), new Num(1)))
        );

        System.out.println("  Expression: " + prettyPrint(expr));
        System.out.println("  Result:     " + evaluate(expr));
        System.out.println();

        // Simpler: 10 + -5
        Expr simple = new Add(new Num(10), new Neg(new Num(5)));
        System.out.println("  Expression: " + prettyPrint(simple));
        System.out.println("  Result:     " + evaluate(simple));
        System.out.println();

        System.out.println("  [Pattern matching + sealed types = exhaustive, no-cast, no-default needed]");
        System.out.println();
    }
}
