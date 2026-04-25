package com.advanced._02_enums;

import java.util.EnumMap;
import java.util.EnumSet;

/**
 * ============================================================
 * TOPIC: Advanced Enums in Java
 * ============================================================
 *
 * What: Enums in Java are far more powerful than simple constants.
 *       They are full classes that can have fields, methods,
 *       constructors, and even abstract methods.
 *
 * Why:  - Type-safe constants (no invalid values)
 *       - Can encapsulate behavior alongside state
 *       - Built-in support for iteration, comparison, serialization
 *       - EnumSet and EnumMap provide optimized collections
 *
 * Key concepts covered:
 *   1. Enums with fields and constructors
 *   2. Enums with methods
 *   3. Enums with abstract methods (constant-specific behavior)
 *   4. Enums implementing interfaces
 *   5. EnumSet and EnumMap
 *   6. Enum utility methods (valueOf, values, ordinal)
 * ============================================================
 */
public class AdvancedEnumsDemo {

    // =========================================================
    // 1. ENUM WITH FIELDS AND CONSTRUCTORS
    // =========================================================
    // Each enum constant can have associated data.
    // The constructor is implicitly private (enums can't be instantiated).

    enum Planet {
        MERCURY(3.303e+23, 2.4397e6),
        VENUS(4.869e+24, 6.0518e6),
        EARTH(5.976e+24, 6.37814e6),
        MARS(6.421e+23, 3.3972e6);

        private final double mass;    // in kilograms
        private final double radius;  // in meters

        // Constructor — always private (even without the keyword)
        Planet(double mass, double radius) {
            this.mass = mass;
            this.radius = radius;
        }

        // Methods can use the fields
        double surfaceGravity() {
            final double G = 6.67300E-11;
            return G * mass / (radius * radius);
        }

        double surfaceWeight(double otherMass) {
            return otherMass * surfaceGravity();
        }
    }

    // =========================================================
    // 2. ENUM WITH ABSTRACT METHODS
    // =========================================================
    // Each constant MUST provide its own implementation.
    // This is the "strategy enum pattern" — each constant defines its behavior.

    enum Operation {
        ADD("+") {
            @Override
            public double apply(double x, double y) { return x + y; }
        },
        SUBTRACT("-") {
            @Override
            public double apply(double x, double y) { return x - y; }
        },
        MULTIPLY("*") {
            @Override
            public double apply(double x, double y) { return x * y; }
        },
        DIVIDE("/") {
            @Override
            public double apply(double x, double y) {
                if (y == 0) throw new ArithmeticException("Division by zero");
                return x / y;
            }
        };

        private final String symbol;

        Operation(String symbol) {
            this.symbol = symbol;
        }

        // Abstract method — each constant must implement
        public abstract double apply(double x, double y);

        @Override
        public String toString() {
            return symbol;
        }
    }

    // =========================================================
    // 3. ENUM IMPLEMENTING AN INTERFACE
    // =========================================================
    // Enums can implement interfaces, making them pluggable into
    // systems that work with the interface type.

    interface Describable {
        String describe();
    }

    enum Season implements Describable {
        SPRING("Warm and rainy"),
        SUMMER("Hot and sunny"),
        AUTUMN("Cool and colorful"),
        WINTER("Cold and snowy");

        private final String description;

        Season(String description) {
            this.description = description;
        }

        @Override
        public String describe() {
            return name() + ": " + description;
        }
    }

    // =========================================================
    // 4. ENUM WITH STATE MACHINE BEHAVIOR
    // =========================================================
    // Enums can model state machines where each state knows
    // which states it can transition to.

    enum TrafficLight {
        RED {
            @Override
            TrafficLight next() { return GREEN; }
        },
        GREEN {
            @Override
            TrafficLight next() { return YELLOW; }
        },
        YELLOW {
            @Override
            TrafficLight next() { return RED; }
        };

        abstract TrafficLight next();
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  ADVANCED ENUMS IN JAVA");
        System.out.println("====================================\n");

        // 1. Enums with Fields
        System.out.println("--- 1. Enum with Fields (Planet) ---");
        double earthWeight = 75.0; // kg
        double mass = earthWeight / Planet.EARTH.surfaceGravity();
        for (Planet p : Planet.values()) {
            System.out.printf("  Your weight on %s is %6.2f N%n", p, p.surfaceWeight(mass));
        }
        System.out.println();

        // 2. Abstract Methods in Enums
        System.out.println("--- 2. Abstract Methods (Operation) ---");
        double x = 10, y = 3;
        for (Operation op : Operation.values()) {
            System.out.printf("  %s %s %s = %s%n", x, op, y, op.apply(x, y));
        }
        System.out.println();

        // 3. Enum Implementing Interface
        System.out.println("--- 3. Enum Implementing Interface ---");
        for (Season season : Season.values()) {
            System.out.println("  " + season.describe());
        }
        // Can be used as the interface type:
        Describable d = Season.SUMMER;
        System.out.println("  As Describable: " + d.describe());
        System.out.println();

        // 4. State Machine
        System.out.println("--- 4. State Machine (TrafficLight) ---");
        TrafficLight light = TrafficLight.RED;
        for (int i = 0; i < 6; i++) {
            System.out.println("  Current: " + light);
            light = light.next();
        }
        System.out.println();

        // 5. EnumSet — highly optimized Set for enum types (uses bit vector internally)
        System.out.println("--- 5. EnumSet ---");
        EnumSet<Season> warmSeasons = EnumSet.of(Season.SPRING, Season.SUMMER);
        EnumSet<Season> coldSeasons = EnumSet.complementOf(warmSeasons);
        EnumSet<Season> allSeasons = EnumSet.allOf(Season.class);

        System.out.println("  Warm seasons: " + warmSeasons);
        System.out.println("  Cold seasons: " + coldSeasons);
        System.out.println("  All seasons:  " + allSeasons);
        System.out.println();

        // 6. EnumMap — optimized Map with enum keys (uses array internally)
        System.out.println("--- 6. EnumMap ---");
        EnumMap<Season, String> activities = new EnumMap<>(Season.class);
        activities.put(Season.SPRING, "Gardening");
        activities.put(Season.SUMMER, "Swimming");
        activities.put(Season.AUTUMN, "Hiking");
        activities.put(Season.WINTER, "Skiing");

        activities.forEach((season, activity) ->
                System.out.println("  " + season + " -> " + activity));
        System.out.println();

        // 7. Utility Methods
        System.out.println("--- 7. Enum Utility Methods ---");
        System.out.println("  valueOf(\"EARTH\"): " + Planet.valueOf("EARTH"));
        System.out.println("  EARTH.ordinal(): " + Planet.EARTH.ordinal());
        System.out.println("  EARTH.name():    " + Planet.EARTH.name());
        System.out.println("  Comparing: EARTH.compareTo(MARS) = " + Planet.EARTH.compareTo(Planet.MARS));

        // valueOf with invalid name throws IllegalArgumentException
        try {
            Planet.valueOf("PLUTO");
        } catch (IllegalArgumentException e) {
            System.out.println("  valueOf(\"PLUTO\"): " + e.getMessage());
        }
        System.out.println();

        // =========================================================
        // 8. ENUM vs static final CONSTANTS
        // =========================================================
        System.out.println("--- 8. Enum vs Static Final Constants ---");
        System.out.println("""
          static final int RED = 0;     vs     enum Color { RED, GREEN, BLUE }
          static final int GREEN = 1;
          static final int BLUE = 2;

          PROBLEMS with int constants:
            - No type safety: any int is accepted where Color is expected
            - No namespace: RED could conflict with other RED constants
            - Brittle: adding/removing values breaks switch statements silently
            - No iteration: can't loop over all values
            - No methods: can't attach behavior

          ENUMS solve all of these:
            - Type-safe: only Color.RED/GREEN/BLUE are valid
            - Namespaced: Color.RED vs TrafficLight.RED
            - Switch exhaustiveness checked by compiler (with sealed types)
            - values() for iteration, name()/ordinal() for metadata
            - Can have fields, methods, implement interfaces
            - Thread-safe singleton instances (guaranteed by JVM)
            - Serialization-safe (no duplicate instances)
        """);

        // =========================================================
        // 9. ENUM SINGLETON PATTERN
        // =========================================================
        System.out.println("--- 9. Enum Singleton (Effective Java) ---");
        System.out.println("  Joshua Bloch: 'A single-element enum is the best way");
        System.out.println("  to implement a singleton.' (Effective Java, Item 3)");
        System.out.println("  - Thread-safe (JVM guarantees)");
        System.out.println("  - Serialization-safe (no extra instances)");
        System.out.println("  - Reflection-safe (can't create enum instances via reflection)");
    }
}
