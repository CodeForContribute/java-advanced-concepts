package com.advanced._27_type_system;

/**
 * ============================================================
 * TOPIC: Java Type System — Autoboxing, Casting & Type Promotion
 * ============================================================
 *
 * THEORY:
 * -------
 * Java has two categories of types:
 *
 *   PRIMITIVE TYPES (8 total, stored on stack):
 *     byte (1B), short (2B), int (4B), long (8B)
 *     float (4B), double (8B)
 *     char (2B), boolean
 *
 *   REFERENCE TYPES (stored on heap, reference on stack):
 *     Classes, Interfaces, Arrays, Enums, Records
 *     Wrapper classes: Byte, Short, Integer, Long, Float, Double, Character, Boolean
 *
 * AUTOBOXING & UNBOXING (Java 5+):
 *   - Autoboxing:  primitive → wrapper  (int → Integer) automatically
 *   - Unboxing:    wrapper → primitive  (Integer → int) automatically
 *   - The compiler inserts Integer.valueOf() and intValue() calls
 *
 * TYPE PROMOTION (Widening):
 *   byte → short → int → long → float → double
 *   char → int
 *   Happens AUTOMATICALLY when a smaller type is used where a larger is expected.
 *
 * TYPE CASTING (Narrowing):
 *   Requires EXPLICIT cast when going from larger to smaller type.
 *   May lose data (truncation, precision loss).
 *
 * Key concepts covered:
 *   1. Autoboxing and Unboxing
 *   2. Integer cache (-128 to 127)
 *   3. Type promotion (widening)
 *   4. Explicit casting (narrowing)
 *   5. Upcasting and downcasting (reference types)
 *   6. ClassCastException and instanceof
 *   7. Common pitfalls
 * ============================================================
 */
public class TypeSystemDemo {

    // Hierarchy for reference type casting demos
    static class Animal {
        String speak() { return "..."; }
    }

    static class Dog extends Animal {
        @Override
        String speak() { return "Woof!"; }
        String fetch() { return "Fetching ball!"; }
    }

    static class Cat extends Animal {
        @Override
        String speak() { return "Meow!"; }
        String purr() { return "Purrrr..."; }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  TYPE SYSTEM: AUTOBOXING, CASTING");
        System.out.println("====================================\n");

        // =========================================================
        // 1. AUTOBOXING & UNBOXING
        // =========================================================
        System.out.println("--- 1. Autoboxing & Unboxing ---");

        // AUTOBOXING: primitive → wrapper (compiler adds Integer.valueOf())
        Integer boxed = 42;         // Compiler: Integer.valueOf(42)
        Double boxedD = 3.14;       // Compiler: Double.valueOf(3.14)
        Boolean boxedB = true;      // Compiler: Boolean.valueOf(true)

        System.out.println("  Autoboxed Integer: " + boxed);
        System.out.println("  Autoboxed Double: " + boxedD);
        System.out.println("  Autoboxed Boolean: " + boxedB);

        // UNBOXING: wrapper → primitive (compiler adds .intValue())
        int unboxed = boxed;        // Compiler: boxed.intValue()
        double unboxedD = boxedD;   // Compiler: boxedD.doubleValue()
        System.out.println("  Unboxed int: " + unboxed);
        System.out.println("  Unboxed double: " + unboxedD);

        // Autoboxing in expressions — the wrapper is unboxed for arithmetic
        Integer a = 10;
        Integer b = 20;
        int sum = a + b;  // Compiler: a.intValue() + b.intValue()
        System.out.println("  a + b = " + sum);

        // DANGER: Unboxing null throws NullPointerException!
        Integer nullInt = null;
        try {
            int crash = nullInt; // Compiler: nullInt.intValue() → NPE!
        } catch (NullPointerException e) {
            System.out.println("  Unboxing null → NullPointerException!");
        }
        System.out.println();

        // =========================================================
        // 2. INTEGER CACHE (-128 to 127)
        // =========================================================
        System.out.println("--- 2. Integer Cache ---");

        // Java caches Integer objects for values -128 to 127.
        // Integer.valueOf(n) returns the cached object for these values.
        // This means == works for small values but FAILS for large ones!

        Integer x1 = 127;  // valueOf(127) → cached object
        Integer x2 = 127;  // valueOf(127) → SAME cached object
        System.out.println("  127 == 127:   " + (x1 == x2));   // true — same cached object

        Integer y1 = 128;  // valueOf(128) → NEW object (outside cache)
        Integer y2 = 128;  // valueOf(128) → DIFFERENT new object
        System.out.println("  128 == 128:   " + (y1 == y2));   // false — different objects!
        System.out.println("  128 equals 128: " + y1.equals(y2)); // true — correct way

        // This is why you should ALWAYS use .equals() for wrapper comparison!
        // The cache range can be extended with -XX:AutoBoxCacheMax=<N>

        // Same cache exists for: Byte, Short, Long (-128 to 127), Character (0 to 127)
        System.out.println();

        // =========================================================
        // 3. TYPE PROMOTION (Widening — automatic)
        // =========================================================
        System.out.println("--- 3. Type Promotion (Widening) ---");

        // Smaller types are automatically promoted to larger types
        // byte → short → int → long → float → double

        byte byteVal = 42;
        short shortVal = byteVal;     // byte → short (automatic)
        int intVal = shortVal;         // short → int (automatic)
        long longVal = intVal;         // int → long (automatic)
        float floatVal = longVal;      // long → float (automatic, may lose precision!)
        double doubleVal = floatVal;   // float → double (automatic)

        System.out.println("  byte 42 → short: " + shortVal);
        System.out.println("  → int: " + intVal);
        System.out.println("  → long: " + longVal);
        System.out.println("  → float: " + floatVal);
        System.out.println("  → double: " + doubleVal);

        // char → int promotion
        char c = 'A';
        int charAsInt = c; // 'A' = 65
        System.out.println("  char 'A' → int: " + charAsInt);

        // Promotion in expressions
        byte b1 = 10;
        byte b2 = 20;
        // byte result = b1 + b2;  // COMPILE ERROR! Result is promoted to int
        int result = b1 + b2;      // Correct — arithmetic promotes to at least int
        System.out.println("  byte + byte = int: " + result);

        // Precision loss: long → float (float has only 24 bits of mantissa)
        long bigLong = 123456789012345L;
        float asFloat = bigLong; // Precision loss!
        System.out.println("\n  Precision loss (long → float):");
        System.out.println("  long:  " + bigLong);
        System.out.println("  float: " + (long) asFloat); // Different!
        System.out.println();

        // =========================================================
        // 4. EXPLICIT CASTING (Narrowing — may lose data)
        // =========================================================
        System.out.println("--- 4. Explicit Casting (Narrowing) ---");

        // Larger types require explicit cast to fit into smaller types
        double pi = 3.99;
        int truncated = (int) pi;    // Truncates decimal part (NOT rounded!)
        System.out.println("  (int) 3.99 = " + truncated + " (truncated, not rounded)");

        // Overflow during narrowing — wraps around silently!
        int bigInt = 130;
        byte narrowed = (byte) bigInt; // 130 doesn't fit in byte (-128 to 127)
        System.out.println("  (byte) 130 = " + narrowed + " (overflow! 130 - 256 = -126)");

        long bigNumber = 3_000_000_000L;
        int overflowed = (int) bigNumber;
        System.out.println("  (int) 3,000,000,000L = " + overflowed + " (overflow!)");

        // char casting
        int num = 65;
        char ch = (char) num;
        System.out.println("  (char) 65 = '" + ch + "'");

        // double → long
        double large = 1.23e15;
        long asLong = (long) large;
        System.out.println("  (long) 1.23e15 = " + asLong);
        System.out.println();

        // =========================================================
        // 5. UPCASTING & DOWNCASTING (Reference Types)
        // =========================================================
        System.out.println("--- 5. Upcasting & Downcasting ---");

        // UPCASTING: subclass → superclass (always safe, implicit)
        Dog dog = new Dog();
        Animal animal = dog;  // Implicit upcast — always safe
        System.out.println("  Upcasted: animal.speak() = " + animal.speak()); // Calls Dog.speak()!
        // animal.fetch();  // COMPILE ERROR — Animal type doesn't know about fetch()

        // DOWNCASTING: superclass → subclass (may fail, requires explicit cast)
        // Must use instanceof to check first!
        if (animal instanceof Dog d) {
            // Pattern matching instanceof — 'd' is already cast
            System.out.println("  Downcasted: d.fetch() = " + d.fetch());
        }

        // Unsafe downcast — ClassCastException at runtime
        Animal myCat = new Cat();
        try {
            Dog fakeDog = (Dog) myCat; // RUNTIME ERROR — Cat is not a Dog!
        } catch (ClassCastException e) {
            System.out.println("  ClassCastException: Cat cannot be cast to Dog!");
        }

        // Safe downcasting pattern
        Animal unknown = new Cat();
        if (unknown instanceof Cat cat) {
            System.out.println("  Safe downcast: " + cat.purr());
        } else if (unknown instanceof Dog d) {
            System.out.println("  It's a dog: " + d.fetch());
        }
        System.out.println();

        // =========================================================
        // 6. NUMERIC COMPARISON PITFALLS
        // =========================================================
        System.out.println("--- 6. Comparison Pitfalls ---");

        // float/double comparison
        double d1 = 0.1 + 0.2;
        double d2 = 0.3;
        System.out.println("  0.1 + 0.2 == 0.3: " + (d1 == d2)); // false!
        System.out.println("  0.1 + 0.2 = " + d1);
        System.out.println("  Fix: Math.abs(d1 - d2) < 1e-9: " + (Math.abs(d1 - d2) < 1e-9));

        // Integer overflow
        int maxInt = Integer.MAX_VALUE;
        System.out.println("\n  MAX_VALUE: " + maxInt);
        System.out.println("  MAX_VALUE + 1: " + (maxInt + 1)); // Wraps to MIN_VALUE!
        System.out.println("  Use Math.addExact() for safe arithmetic:");
        try {
            Math.addExact(maxInt, 1);
        } catch (ArithmeticException e) {
            System.out.println("  ArithmeticException: integer overflow detected!");
        }
        System.out.println();

        // =========================================================
        // 7. BEST PRACTICES
        // =========================================================
        System.out.println("--- 7. Best Practices ---");
        System.out.println("""
          1. Use .equals() for wrapper comparison, NEVER ==
             (Integer cache makes == unreliable)

          2. Watch for NullPointerException when unboxing
             Integer x = null; int y = x; // NPE!

          3. Use primitives over wrappers when possible
             Wrappers have overhead: heap allocation, garbage collection

          4. Beware of narrowing casts — data loss is silent
             (int) 3.99 = 3 (truncated), (byte) 130 = -126 (overflow)

          5. Use Math.addExact/multiplyExact to detect overflow
             Throws ArithmeticException instead of silently wrapping

          6. Don't compare floats/doubles with ==
             Use Math.abs(a - b) < epsilon or BigDecimal for money

          7. In expressions, byte/short are promoted to int automatically
             byte b = 10 + 20; // ERROR — result is int, needs cast
        """);
    }
}
