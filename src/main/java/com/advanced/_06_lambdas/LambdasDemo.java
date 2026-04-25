package com.advanced._06_lambdas;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.*;

/**
 * ============================================================
 * TOPIC: Lambda Expressions & Functional Interfaces
 * ============================================================
 *
 * What: Lambdas are anonymous functions that can be passed as
 *       arguments. A functional interface has exactly ONE abstract
 *       method and can be the target of a lambda expression.
 *
 * Why:  - Concise alternative to anonymous inner classes
 *       - Enables functional programming style in Java
 *       - Foundation for the Stream API
 *       - Makes code more readable and composable
 *
 * Key concepts covered:
 *   1. Lambda syntax variations
 *   2. Built-in functional interfaces (Predicate, Function, Consumer, Supplier, etc.)
 *   3. Method references (4 types)
 *   4. Composing functions (andThen, compose, and, or)
 *   5. Effectively final variables and closures
 *   6. Custom functional interfaces
 * ============================================================
 */
public class LambdasDemo {

    // =========================================================
    // 6. CUSTOM FUNCTIONAL INTERFACE
    // =========================================================
    @FunctionalInterface
    interface TriFunction<A, B, C, R> {
        R apply(A a, B b, C c);
    }

    @FunctionalInterface
    interface Validator<T> {
        boolean validate(T input);

        // Functional interfaces CAN have default methods
        default Validator<T> and(Validator<T> other) {
            return input -> this.validate(input) && other.validate(input);
        }

        default Validator<T> or(Validator<T> other) {
            return input -> this.validate(input) || other.validate(input);
        }

        default Validator<T> negate() {
            return input -> !this.validate(input);
        }
    }

    // Helper class for method reference examples
    static class StringUtils {
        static boolean isUpperCase(String s) {
            return s.equals(s.toUpperCase());
        }

        boolean isNotEmpty(String s) {
            return !s.isEmpty();
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  LAMBDAS & FUNCTIONAL INTERFACES");
        System.out.println("====================================\n");

        // =========================================================
        // 1. LAMBDA SYNTAX VARIATIONS
        // =========================================================
        System.out.println("--- 1. Lambda Syntax Variations ---");

        // Full verbose form
        Comparator<String> comp1 = (String a, String b) -> { return a.compareTo(b); };

        // Type inference — compiler knows the types from context
        Comparator<String> comp2 = (a, b) -> { return a.compareTo(b); };

        // Single expression — braces and return are optional
        Comparator<String> comp3 = (a, b) -> a.compareTo(b);

        // Single parameter — parentheses optional
        Function<String, Integer> length = s -> s.length();

        // No parameters
        Supplier<String> greeting = () -> "Hello!";

        // Multi-line body
        Function<Integer, String> classifier = n -> {
            if (n < 0) return "negative";
            else if (n == 0) return "zero";
            else return "positive";
        };

        System.out.println("  Greeting: " + greeting.get());
        System.out.println("  Length of 'hello': " + length.apply("hello"));
        System.out.println("  Classify -5: " + classifier.apply(-5));
        System.out.println();

        // =========================================================
        // 2. BUILT-IN FUNCTIONAL INTERFACES
        // =========================================================
        System.out.println("--- 2. Built-in Functional Interfaces ---");

        // Predicate<T> — takes T, returns boolean
        Predicate<String> isLong = s -> s.length() > 5;
        System.out.println("  Predicate: 'hello' is long? " + isLong.test("hello"));
        System.out.println("  Predicate: 'wonderful' is long? " + isLong.test("wonderful"));

        // Function<T,R> — takes T, returns R
        Function<String, Integer> toLength = String::length;
        System.out.println("  Function: length of 'Java' = " + toLength.apply("Java"));

        // Consumer<T> — takes T, returns void (side effect)
        Consumer<String> printer = s -> System.out.println("  Consumer: " + s);
        printer.accept("Hello from Consumer!");

        // Supplier<T> — takes nothing, returns T
        Supplier<Double> randomSupplier = Math::random;
        System.out.println("  Supplier: random = " + randomSupplier.get());

        // UnaryOperator<T> — takes T, returns T (special case of Function<T,T>)
        UnaryOperator<String> shout = s -> s.toUpperCase() + "!!!";
        System.out.println("  UnaryOperator: " + shout.apply("hello"));

        // BinaryOperator<T> — takes (T,T), returns T
        BinaryOperator<Integer> add = Integer::sum;
        System.out.println("  BinaryOperator: 3 + 7 = " + add.apply(3, 7));

        // BiFunction<T,U,R> — takes (T,U), returns R
        BiFunction<String, Integer, String> repeat = (s, n) -> s.repeat(n);
        System.out.println("  BiFunction: " + repeat.apply("Ha", 3));

        // BiPredicate<T,U> — takes (T,U), returns boolean
        BiPredicate<String, Integer> lengthCheck = (s, len) -> s.length() == len;
        System.out.println("  BiPredicate: 'Java' has length 4? " + lengthCheck.test("Java", 4));
        System.out.println();

        // =========================================================
        // 3. METHOD REFERENCES (4 types)
        // =========================================================
        System.out.println("--- 3. Method References ---");
        List<String> names = Arrays.asList("Charlie", "Alice", "Bob", "Diana");

        // Type 1: Reference to a static method — ClassName::staticMethod
        names.stream().filter(StringUtils::isUpperCase); // same as s -> StringUtils.isUpperCase(s)
        System.out.println("  Static method ref: Integer.parseInt = " +
                ((Function<String, Integer>) Integer::parseInt).apply("42"));

        // Type 2: Reference to an instance method of a particular object
        StringUtils utils = new StringUtils();
        long nonEmpty = names.stream().filter(utils::isNotEmpty).count(); // same as s -> utils.isNotEmpty(s)
        System.out.println("  Instance method ref: non-empty names = " + nonEmpty);

        // Type 3: Reference to an instance method of an arbitrary object of a type
        // String::toLowerCase is called ON each element: s -> s.toLowerCase()
        names.stream().map(String::toLowerCase).forEach(s -> System.out.print("  " + s));
        System.out.println();

        // Type 4: Constructor reference — ClassName::new
        Function<String, StringBuilder> sbCreator = StringBuilder::new;
        StringBuilder sb = sbCreator.apply("Built by constructor ref!");
        System.out.println("  Constructor ref: " + sb);
        System.out.println();

        // =========================================================
        // 4. COMPOSING FUNCTIONS
        // =========================================================
        System.out.println("--- 4. Composing Functions ---");

        // Function composition
        Function<String, String> trim = String::trim;
        Function<String, String> toUpper = String::toUpperCase;
        Function<String, String> addBang = s -> s + "!";

        // andThen: trim -> toUpper -> addBang
        Function<String, String> pipeline = trim.andThen(toUpper).andThen(addBang);
        System.out.println("  andThen pipeline: " + pipeline.apply("  hello world  "));

        // compose: addBang is applied FIRST, then toUpper
        Function<String, String> reversed = toUpper.compose(addBang);
        System.out.println("  compose: " + reversed.apply("hello"));

        // Predicate composition
        Predicate<Integer> isPositive = n -> n > 0;
        Predicate<Integer> isEven = n -> n % 2 == 0;
        Predicate<Integer> isPositiveAndEven = isPositive.and(isEven);
        Predicate<Integer> isPositiveOrEven = isPositive.or(isEven);
        Predicate<Integer> isNotPositive = isPositive.negate();

        System.out.println("  4 is positive AND even? " + isPositiveAndEven.test(4));
        System.out.println("  -2 is positive OR even? " + isPositiveOrEven.test(-2));
        System.out.println("  -5 is NOT positive? " + isNotPositive.test(-5));
        System.out.println();

        // =========================================================
        // 5. CLOSURES AND EFFECTIVELY FINAL
        // =========================================================
        System.out.println("--- 5. Closures (Effectively Final) ---");

        // A lambda can capture local variables, but they must be "effectively final"
        // (assigned only once, even if not declared 'final')
        String prefix = "Hello"; // effectively final — never reassigned
        Function<String, String> greeter = name -> prefix + ", " + name + "!";
        System.out.println("  " + greeter.apply("Alice"));

        // This would NOT compile:
        // prefix = "Hi";  // Reassigning makes it non-effectively-final
        // Function<String, String> g2 = name -> prefix + name; // COMPILE ERROR

        // Workaround: use an array or AtomicReference for mutable state
        int[] counter = {0}; // Arrays are effectively final (the reference, not contents)
        Consumer<String> countingPrinter = s -> {
            counter[0]++;
            System.out.println("  [" + counter[0] + "] " + s);
        };
        countingPrinter.accept("First");
        countingPrinter.accept("Second");
        countingPrinter.accept("Third");
        System.out.println();

        // =========================================================
        // 6. CUSTOM FUNCTIONAL INTERFACES
        // =========================================================
        System.out.println("--- 6. Custom Functional Interfaces ---");

        // TriFunction — three parameters
        TriFunction<String, String, String, String> fullName =
                (first, middle, last) -> first + " " + middle + " " + last;
        System.out.println("  TriFunction: " + fullName.apply("John", "Michael", "Doe"));

        // Custom Validator with composition
        Validator<String> hasLength = s -> s.length() >= 8;
        Validator<String> hasDigit = s -> s.chars().anyMatch(Character::isDigit);
        Validator<String> hasUpper = s -> s.chars().anyMatch(Character::isUpperCase);

        Validator<String> strongPassword = hasLength.and(hasDigit).and(hasUpper);

        String pw1 = "Hello1234";
        String pw2 = "weak";
        System.out.println("  '" + pw1 + "' is strong password? " + strongPassword.validate(pw1));
        System.out.println("  '" + pw2 + "' is strong password? " + strongPassword.validate(pw2));
        System.out.println();

        // =========================================================
        // 7. LAMBDAS vs ANONYMOUS INNER CLASSES
        // =========================================================
        System.out.println("--- 7. Lambda vs Anonymous Inner Class ---");
        System.out.println("""
          ANONYMOUS INNER CLASS:
            - 'this' refers to the anonymous class instance
            - Creates a new class file (Outer$1.class)
            - Has its own scope — can shadow outer variables
            - Can implement interfaces with multiple methods

          LAMBDA:
            - 'this' refers to the ENCLOSING class
            - No separate class file (uses invokedynamic)
            - Shares scope with enclosing method (no shadowing)
            - Only works for functional interfaces (single abstract method)
            - Faster and more memory-efficient
        """);

        // Demonstrate 'this' difference
        Runnable lambdaRunnable = () -> {
            // 'this' here = LambdasDemo instance (if called from instance method)
        };
        Runnable anonymousRunnable = new Runnable() {
            @Override
            public void run() {
                // 'this' here = this Runnable anonymous class instance
            }
        };
        System.out.println("  Lambda and anonymous class compiled differently.");
        System.out.println();

        // =========================================================
        // 8. LAZY EVALUATION WITH SUPPLIER
        // =========================================================
        System.out.println("--- 8. Lazy Evaluation with Supplier ---");

        // Supplier is useful for deferring expensive computations
        Supplier<String> expensiveComputation = () -> {
            System.out.println("    (computing expensive result...)");
            return "Result at " + System.nanoTime();
        };

        // Computation doesn't happen until .get() is called
        System.out.println("  Supplier created (no computation yet)");
        String result1 = expensiveComputation.get();
        System.out.println("  First call:  " + result1);
        String result2 = expensiveComputation.get();
        System.out.println("  Second call: " + result2);
        System.out.println("  (Each get() recomputes — wrap in memoization for caching)");
    }
}
