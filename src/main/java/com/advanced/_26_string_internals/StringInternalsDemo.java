package com.advanced._26_string_internals;

/**
 * ============================================================
 * TOPIC: String Internals
 * ============================================================
 *
 * THEORY:
 * -------
 * Strings in Java are IMMUTABLE objects. Once created, their value
 * cannot be changed. Any "modification" creates a NEW String object.
 *
 * STRING POOL (Intern Pool):
 *   - A special memory area in the heap (moved from PermGen to heap in Java 7)
 *   - String literals are automatically interned (stored in the pool)
 *   - "hello" == "hello" is TRUE because both point to the same pooled object
 *   - new String("hello") creates a NEW object on the heap (NOT pooled)
 *   - str.intern() manually places a string in the pool and returns the pooled version
 *
 * WHY IMMUTABLE?
 *   1. Thread-safe — can be shared across threads without synchronization
 *   2. Safe for HashMap keys — hashCode won't change after insertion
 *   3. Security — connection strings, class names can't be tampered
 *   4. String pool works BECAUSE strings are immutable
 *   5. Allows hashCode caching (computed once, reused)
 *
 * STRING vs STRINGBUILDER vs STRINGBUFFER:
 *   ┌──────────────┬─────────────┬─────────────────┬─────────────┐
 *   │              │ String      │ StringBuilder   │ StringBuffer│
 *   ├──────────────┼─────────────┼─────────────────┼─────────────┤
 *   │ Mutability   │ Immutable   │ Mutable         │ Mutable     │
 *   │ Thread-safe  │ Yes (immut.)│ NO              │ Yes (sync.) │
 *   │ Performance  │ Slow concat │ Fast            │ Slower      │
 *   │ Use when     │ Few changes │ Single thread   │ Multi-thread│
 *   └──────────────┴─────────────┴─────────────────┴─────────────┘
 *
 * Key concepts covered:
 *   1. String pool and interning
 *   2. == vs equals() for strings
 *   3. String immutability
 *   4. StringBuilder vs StringBuffer
 *   5. String concatenation internals
 *   6. Useful String methods
 *   7. Performance considerations
 * ============================================================
 */
public class StringInternalsDemo {

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  STRING INTERNALS");
        System.out.println("====================================\n");

        // =========================================================
        // 1. STRING POOL & INTERNING
        // =========================================================
        System.out.println("--- 1. String Pool & Interning ---");

        // String literals go into the STRING POOL — same content, same object
        String s1 = "Hello";
        String s2 = "Hello";
        // Both s1 and s2 point to the SAME object in the string pool
        System.out.println("  s1 = \"Hello\", s2 = \"Hello\"");
        System.out.println("  s1 == s2:      " + (s1 == s2));      // true — same pooled object
        System.out.println("  s1.equals(s2): " + s1.equals(s2));   // true — same content

        // new String() creates a NEW object on the heap (bypasses pool)
        String s3 = new String("Hello");
        System.out.println("\n  s3 = new String(\"Hello\")");
        System.out.println("  s1 == s3:      " + (s1 == s3));      // false — different objects!
        System.out.println("  s1.equals(s3): " + s1.equals(s3));   // true — same content

        // intern() returns the pooled version (or adds it to the pool)
        String s4 = s3.intern();
        System.out.println("\n  s4 = s3.intern()");
        System.out.println("  s1 == s4: " + (s1 == s4));  // true — s4 is now the pooled version

        // Compile-time constant folding — concatenation of literals is resolved at compile time
        String s5 = "Hel" + "lo"; // Compiler folds this to "Hello" at compile time
        System.out.println("\n  s5 = \"Hel\" + \"lo\"");
        System.out.println("  s1 == s5: " + (s1 == s5));  // true — compiler folded it

        // Runtime concatenation creates a new object
        String part = "lo";
        String s6 = "Hel" + part; // NOT a compile-time constant
        System.out.println("\n  s6 = \"Hel\" + part (runtime)");
        System.out.println("  s1 == s6: " + (s1 == s6));  // false — runtime concatenation
        System.out.println();

        // =========================================================
        // 2. IMMUTABILITY DEMONSTRATION
        // =========================================================
        System.out.println("--- 2. String Immutability ---");

        String original = "Hello";
        String modified = original.concat(" World"); // Creates NEW string
        String replaced = original.replace('l', 'L'); // Creates NEW string
        String upper = original.toUpperCase();         // Creates NEW string

        System.out.println("  original: " + original);   // Still "Hello" — unchanged!
        System.out.println("  concat:   " + modified);    // "Hello World"
        System.out.println("  replace:  " + replaced);    // "HeLLo"
        System.out.println("  toUpper:  " + upper);       // "HELLO"
        System.out.println("  original still: " + original); // "Hello" — immutable!

        // Every "modification" created a new String object
        // The original is never changed
        System.out.println();

        // =========================================================
        // 3. STRINGBUILDER — Mutable, single-threaded
        // =========================================================
        System.out.println("--- 3. StringBuilder ---");

        // StringBuilder modifies the SAME internal buffer — no new objects
        StringBuilder sb = new StringBuilder("Hello");
        sb.append(" World");        // Modifies in-place
        sb.insert(5, ",");          // Insert at position
        sb.replace(0, 5, "Hi");     // Replace range
        sb.delete(2, 3);            // Delete range
        sb.reverse();               // Reverse in-place
        System.out.println("  After operations: " + sb);

        sb.reverse(); // Reverse back
        System.out.println("  Reversed back: " + sb);

        // Capacity management
        StringBuilder sb2 = new StringBuilder(); // Default capacity: 16
        System.out.println("  Default capacity: " + sb2.capacity());
        sb2.append("Hello World, this is a longer string!");
        System.out.println("  After append, capacity: " + sb2.capacity());
        // When capacity is exceeded, it doubles + 2: newCapacity = oldCapacity * 2 + 2

        // Method chaining — each method returns 'this'
        String result = new StringBuilder()
                .append("Hello")
                .append(", ")
                .append("World")
                .append("!")
                .toString();
        System.out.println("  Chained: " + result);
        System.out.println();

        // =========================================================
        // 4. STRINGBUFFER — Mutable, thread-safe (synchronized)
        // =========================================================
        System.out.println("--- 4. StringBuffer (Thread-Safe) ---");

        // Same API as StringBuilder, but ALL methods are synchronized
        StringBuffer buffer = new StringBuffer("Thread");
        buffer.append("-Safe");
        System.out.println("  StringBuffer: " + buffer);
        System.out.println("  Use StringBuilder unless multiple threads modify the same builder");
        System.out.println();

        // =========================================================
        // 5. CONCATENATION PERFORMANCE
        // =========================================================
        System.out.println("--- 5. Concatenation Performance ---");

        // BAD: String concatenation in a loop creates many intermediate objects
        // Each + creates a new String object → O(n²) total characters copied
        long start = System.nanoTime();
        String badConcat = "";
        for (int i = 0; i < 10000; i++) {
            badConcat += "a"; // Creates a new String every iteration!
        }
        long stringTime = System.nanoTime() - start;

        // GOOD: StringBuilder avoids intermediate objects — O(n) total
        start = System.nanoTime();
        StringBuilder goodConcat = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            goodConcat.append("a"); // Modifies the same buffer
        }
        String goodResult = goodConcat.toString();
        long builderTime = System.nanoTime() - start;

        System.out.println("  String concatenation (10K): " + stringTime / 1_000_000 + "ms");
        System.out.println("  StringBuilder (10K):        " + builderTime / 1_000_000 + "ms");
        System.out.println("  StringBuilder is ~" + (stringTime / Math.max(builderTime, 1)) + "x faster");

        // Note: Simple concatenations like "a" + "b" + "c" are optimized by the compiler
        // The loop case is where it matters
        System.out.println();

        // =========================================================
        // 6. USEFUL STRING METHODS
        // =========================================================
        System.out.println("--- 6. Useful String Methods ---");

        String text = "  Hello, World!  ";

        // Trimming and stripping
        System.out.println("  trim():        '" + text.trim() + "'");
        System.out.println("  strip():       '" + text.strip() + "'");        // Handles unicode spaces
        System.out.println("  stripLeading():" + "'" + text.stripLeading() + "'");
        System.out.println("  stripTrailing():" + "'" + text.stripTrailing() + "'");

        // Checking
        String check = "Hello World 123";
        System.out.println("\n  contains('World'): " + check.contains("World"));
        System.out.println("  startsWith('Hello'): " + check.startsWith("Hello"));
        System.out.println("  endsWith('123'): " + check.endsWith("123"));
        System.out.println("  isEmpty(): " + check.isEmpty());
        System.out.println("  isBlank(): " + "   ".isBlank());    // true — only whitespace
        System.out.println("  isEmpty(): " + "   ".isEmpty());    // false — has spaces

        // Searching
        System.out.println("\n  indexOf('o'): " + check.indexOf('o'));
        System.out.println("  lastIndexOf('o'): " + check.lastIndexOf('o'));

        // Splitting and joining
        String csv = "apple,banana,cherry";
        String[] parts = csv.split(",");
        System.out.println("\n  split: " + java.util.Arrays.toString(parts));
        String joined = String.join(" | ", parts);
        System.out.println("  join:  " + joined);

        // Substring
        System.out.println("  substring(6): " + check.substring(6));
        System.out.println("  substring(0,5): " + check.substring(0, 5));

        // charAt and toCharArray
        System.out.println("  charAt(0): " + check.charAt(0));
        System.out.println("  toCharArray(): " + new String(check.toCharArray()));

        // Conversion
        System.out.println("\n  valueOf(42): " + String.valueOf(42));
        System.out.println("  valueOf(3.14): " + String.valueOf(3.14));
        System.out.println("  valueOf(true): " + String.valueOf(true));

        // Formatting
        String formatted = "Name: %s, Age: %d, Score: %.1f".formatted("Alice", 30, 95.5);
        System.out.println("  formatted: " + formatted);

        // Repeat (Java 11)
        System.out.println("  repeat: " + "Ha".repeat(3));

        // chars() — IntStream of characters
        long vowels = "Hello World".chars()
                .filter(c -> "aeiouAEIOU".indexOf(c) >= 0)
                .count();
        System.out.println("  Vowel count in 'Hello World': " + vowels);
        System.out.println();

        // =========================================================
        // 7. BEST PRACTICES
        // =========================================================
        System.out.println("--- 7. Best Practices ---");
        System.out.println("""
          1. ALWAYS use equals() for string comparison, NEVER ==
             == compares references, equals() compares content

          2. Use StringBuilder for concatenation in loops
             String concat in loops is O(n²) — StringBuilder is O(n)

          3. Prefer "literal".equals(variable) to avoid NullPointerException
             "hello".equals(name) is null-safe
             name.equals("hello") throws NPE if name is null

          4. Use strip() instead of trim() (Java 11+)
             strip() handles Unicode whitespace, trim() only handles ASCII

          5. Don't create Strings unnecessarily
             Bad:  new String("hello") — creates extra object
             Good: "hello" — uses the string pool

          6. Use String.format() or formatted() for complex formatting
             Cleaner than multiple concatenations
        """);
    }
}
