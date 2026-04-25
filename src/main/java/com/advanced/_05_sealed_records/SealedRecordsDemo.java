package com.advanced._05_sealed_records;

import java.util.List;

/**
 * ============================================================
 * TOPIC: Sealed Classes & Records (Java 16-17)
 * ============================================================
 *
 * What:
 *   - Records (Java 16): Immutable data carriers — the compiler auto-generates
 *     constructor, getters, equals(), hashCode(), and toString().
 *   - Sealed Classes (Java 17): Restrict which classes can extend/implement a
 *     type, giving you a closed set of subtypes.
 *
 * Why:
 *   - Records eliminate boilerplate for simple data holders (like Lombok @Data)
 *   - Sealed classes enable exhaustive pattern matching — the compiler knows
 *     ALL possible subtypes, so switch doesn't need a default branch.
 *   - Together, they model algebraic data types (ADTs) in Java.
 *
 * Key concepts covered:
 *   1. Records — basics, custom constructors, methods
 *   2. Sealed classes/interfaces — permits clause
 *   3. Pattern matching with sealed types
 *   4. Combining records and sealed types (ADTs)
 * ============================================================
 */
public class SealedRecordsDemo {

    // =========================================================
    // 1. RECORDS
    // =========================================================
    // A record is a transparent, immutable data carrier.
    // The compiler generates:
    //   - private final fields for each component
    //   - a canonical constructor
    //   - accessor methods (name(), age() — NOT getName(), getAge())
    //   - equals(), hashCode(), toString()

    // Basic record — just one line to define a complete data class!
    record Point(double x, double y) {
        // You can add custom methods
        double distanceTo(Point other) {
            return Math.sqrt(Math.pow(this.x - other.x, 2) + Math.pow(this.y - other.y, 2));
        }
    }

    // Record with COMPACT CONSTRUCTOR — for validation
    // No parameter list needed; parameters are implicitly available
    record Email(String address) {
        Email {
            // 'address' is implicitly available — this is the compact constructor
            if (address == null || !address.contains("@")) {
                throw new IllegalArgumentException("Invalid email: " + address);
            }
            // Implicit: this.address = address; (happens automatically)
        }
    }

    // Record with custom canonical constructor
    record Temperature(double celsius) {
        // Static factory method
        static Temperature fromFahrenheit(double f) {
            return new Temperature((f - 32) * 5 / 9);
        }

        double toFahrenheit() {
            return celsius * 9 / 5 + 32;
        }

        // Records can implement interfaces
        @Override
        public String toString() {
            return String.format("%.1f°C (%.1f°F)", celsius, toFahrenheit());
        }
    }

    // =========================================================
    // 2. SEALED CLASSES AND INTERFACES
    // =========================================================
    // 'sealed' restricts which classes can extend/implement this type.
    // Permitted subtypes must be: final, sealed, or non-sealed.

    // Sealed interface — only Shape subtypes listed in 'permits' are allowed
    sealed interface Shape permits Circle, Rectangle, Triangle {
        double area();
        double perimeter();
    }

    // 'record' is implicitly final, so it satisfies the sealed requirement
    record Circle(double radius) implements Shape {
        @Override
        public double area() { return Math.PI * radius * radius; }

        @Override
        public double perimeter() { return 2 * Math.PI * radius; }
    }

    record Rectangle(double width, double height) implements Shape {
        @Override
        public double area() { return width * height; }

        @Override
        public double perimeter() { return 2 * (width + height); }
    }

    // 'final' class — no further extension allowed
    static final class Triangle implements Shape {
        private final double a, b, c;

        Triangle(double a, double b, double c) {
            this.a = a;
            this.b = b;
            this.c = c;
        }

        @Override
        public double area() {
            double s = (a + b + c) / 2;
            return Math.sqrt(s * (s - a) * (s - b) * (s - c));
        }

        @Override
        public double perimeter() { return a + b + c; }

        @Override
        public String toString() {
            return "Triangle[a=%.1f, b=%.1f, c=%.1f]".formatted(a, b, c);
        }
    }

    // =========================================================
    // 3. PATTERN MATCHING WITH SEALED TYPES
    // =========================================================
    // Because the compiler knows ALL subtypes, you get exhaustiveness checks.
    // No 'default' needed in switch!

    static String describeShape(Shape shape) {
        // Pattern matching for switch (Java 21) — exhaustive, no default needed
        return switch (shape) {
            case Circle c -> "Circle with radius %.2f".formatted(c.radius());
            case Rectangle r -> "Rectangle %.2f x %.2f".formatted(r.width(), r.height());
            case Triangle t -> "Triangle with perimeter %.2f".formatted(t.perimeter());
            // No default needed — compiler knows these are the only possibilities!
        };
    }

    // =========================================================
    // 4. ALGEBRAIC DATA TYPE — Expression Tree
    // =========================================================
    // Sealed types + records = algebraic data types (like in Haskell or Rust)

    sealed interface Expr permits Num, Add, Mul, Neg {
    }
    record Num(double value) implements Expr {}
    record Add(Expr left, Expr right) implements Expr {}
    record Mul(Expr left, Expr right) implements Expr {}
    record Neg(Expr operand) implements Expr {}

    // Recursive evaluation using pattern matching
    static double evaluate(Expr expr) {
        return switch (expr) {
            case Num n -> n.value();
            case Add a -> evaluate(a.left()) + evaluate(a.right());
            case Mul m -> evaluate(m.left()) * evaluate(m.right());
            case Neg n -> -evaluate(n.operand());
        };
    }

    static String prettyPrint(Expr expr) {
        return switch (expr) {
            case Num n -> String.valueOf(n.value());
            case Add a -> "(%s + %s)".formatted(prettyPrint(a.left()), prettyPrint(a.right()));
            case Mul m -> "(%s * %s)".formatted(prettyPrint(m.left()), prettyPrint(m.right()));
            case Neg n -> "(-%s)".formatted(prettyPrint(n.operand()));
        };
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  SEALED CLASSES & RECORDS");
        System.out.println("====================================\n");

        // 1. Records
        System.out.println("--- 1. Records ---");
        Point p1 = new Point(0, 0);
        Point p2 = new Point(3, 4);
        System.out.println("  p1 = " + p1);
        System.out.println("  p2 = " + p2);
        System.out.println("  Distance: " + p1.distanceTo(p2));
        // Accessor methods use component names (no get prefix)
        System.out.println("  p2.x() = " + p2.x() + ", p2.y() = " + p2.y());
        // equals() is auto-generated based on all components
        System.out.println("  new Point(3,4).equals(p2)? " + new Point(3, 4).equals(p2));

        Email email = new Email("user@example.com");
        System.out.println("  Email: " + email);

        Temperature temp = Temperature.fromFahrenheit(98.6);
        System.out.println("  Body temp: " + temp);
        System.out.println();

        // 2. Sealed Classes
        System.out.println("--- 2. Sealed Interfaces & Pattern Matching ---");
        List<Shape> shapes = List.of(
                new Circle(5),
                new Rectangle(4, 6),
                new Triangle(3, 4, 5)
        );

        for (Shape shape : shapes) {
            System.out.printf("  %-45s area=%.2f, perimeter=%.2f%n",
                    describeShape(shape), shape.area(), shape.perimeter());
        }
        System.out.println();

        // 3. Algebraic Data Type — Expression Tree
        System.out.println("--- 3. Expression Tree (ADT) ---");
        // Represents: -(3 + 4) * 2
        Expr expr = new Mul(
                new Neg(new Add(new Num(3), new Num(4))),
                new Num(2)
        );
        System.out.println("  Expression: " + prettyPrint(expr));
        System.out.println("  Result:     " + evaluate(expr));

        // Represents: (2 + 3) * (4 + 5)
        Expr expr2 = new Mul(
                new Add(new Num(2), new Num(3)),
                new Add(new Num(4), new Num(5))
        );
        System.out.println("  Expression: " + prettyPrint(expr2));
        System.out.println("  Result:     " + evaluate(expr2));
        System.out.println();

        // =========================================================
        // 4. RECORD LIMITATIONS
        // =========================================================
        System.out.println("--- 4. Record Limitations ---");
        System.out.println("""
          Records CANNOT:
            - Extend another class (always extend java.lang.Record)
            - Declare instance fields beyond their components
            - Be abstract
            - Have mutable state

          Records CAN:
            - Implement interfaces
            - Declare static fields and methods
            - Have static nested classes
            - Override accessor methods
            - Use compact constructors for validation/normalization

          Records are implicitly: final, java.lang.Record subclass
        """);

        // Validation via compact constructor — should throw
        try {
            new Email("invalid-email");
        } catch (IllegalArgumentException e) {
            System.out.println("  Invalid email rejected: " + e.getMessage());
        }
        System.out.println();

        // =========================================================
        // 5. non-sealed EXAMPLE
        // =========================================================
        System.out.println("--- 5. non-sealed Classes ---");
        System.out.println("""
          Sealed class permits must be: final, sealed, or non-sealed

          final         — no further subclasses allowed (closed)
          sealed        — further restricted to named subtypes
          non-sealed    — OPENS the hierarchy again (anyone can extend)

          Example:
            sealed interface Vehicle permits Car, Truck { }
            final class Car implements Vehicle { }
            non-sealed class Truck implements Vehicle { }  // Opens up
            class PickupTruck extends Truck { }            // Allowed!
            class SportsTruck extends Truck { }            // Allowed!

          non-sealed is useful when you want to close most of a hierarchy
          but allow extension for specific branches (e.g., plugins).
        """);
    }
}
