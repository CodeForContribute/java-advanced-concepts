package com.advanced._30_regex;

import java.util.List;
import java.util.regex.*;

/**
 * ============================================================
 * TOPIC: Regular Expressions (java.util.regex)
 * ============================================================
 *
 * THEORY:
 * -------
 * Regular expressions (regex) are patterns used to match character
 * combinations in strings. Java's regex engine uses the java.util.regex
 * package with two main classes:
 *
 *   Pattern  — compiled regex (immutable, thread-safe, reusable)
 *   Matcher  — engine that performs match operations on a string
 *
 * COMMON REGEX SYNTAX:
 *   .       any character (except newline)
 *   \d      digit [0-9]           \D  non-digit
 *   \w      word char [a-zA-Z0-9_] \W  non-word
 *   \s      whitespace             \S  non-whitespace
 *   [abc]   character class (a or b or c)
 *   [^abc]  negated class (not a, b, or c)
 *   [a-z]   range
 *
 * QUANTIFIERS:
 *   *       0 or more (greedy)
 *   +       1 or more (greedy)
 *   ?       0 or 1 (optional)
 *   {n}     exactly n
 *   {n,}    n or more
 *   {n,m}   between n and m
 *   *?      0 or more (lazy/reluctant)
 *   *+      0 or more (possessive — no backtracking)
 *
 * ANCHORS:
 *   ^       start of string
 *   $       end of string
 *   \b      word boundary
 *
 * GROUPS:
 *   (...)   capturing group
 *   (?:...) non-capturing group
 *   (?<name>...) named group
 *   |       alternation (or)
 *
 * NOTE: In Java strings, backslash must be doubled: "\\d" for \d
 *
 * Key concepts covered:
 *   1. Pattern and Matcher basics
 *   2. Character classes and quantifiers
 *   3. Capturing groups and named groups
 *   4. Common patterns (email, phone, date)
 *   5. find(), replaceAll(), split()
 *   6. Lookahead and lookbehind
 *   7. Performance tips
 * ============================================================
 */
public class RegexDemo {

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  REGULAR EXPRESSIONS");
        System.out.println("====================================\n");

        // =========================================================
        // 1. BASIC MATCHING
        // =========================================================
        System.out.println("--- 1. Basic Matching ---");

        // String.matches() — checks if ENTIRE string matches pattern
        // (Internally compiles a new Pattern each call — avoid in loops!)
        System.out.println("  '12345'.matches('\\\\d+'): " + "12345".matches("\\d+"));
        System.out.println("  'hello'.matches('[a-z]+'): " + "hello".matches("[a-z]+"));
        System.out.println("  'Hello'.matches('[a-z]+'): " + "Hello".matches("[a-z]+")); // false — H is uppercase

        // Pattern.compile() — compile once, reuse many times (PREFERRED)
        Pattern digitPattern = Pattern.compile("\\d+");
        Matcher matcher = digitPattern.matcher("abc123def456");
        System.out.println("  Pattern.matches: " + digitPattern.matcher("12345").matches());
        System.out.println();

        // =========================================================
        // 2. FIND — Search within a string
        // =========================================================
        System.out.println("--- 2. find() — Search within String ---");

        // find() finds the NEXT match anywhere in the string (not full match)
        Pattern wordPattern = Pattern.compile("\\b[A-Z]\\w+"); // Words starting with uppercase
        Matcher wordMatcher = wordPattern.matcher("Hello World, this is Java Programming");

        System.out.print("  Capitalized words: ");
        while (wordMatcher.find()) {
            System.out.print("'" + wordMatcher.group() + "' ");
            // group() returns the matched text
            // start() and end() return match positions
        }
        System.out.println();

        // Find all numbers
        Matcher numMatcher = digitPattern.matcher("Price: $42, Qty: 5, Total: $210");
        System.out.print("  Numbers found: ");
        while (numMatcher.find()) {
            System.out.print(numMatcher.group() + " ");
        }
        System.out.println("\n");

        // =========================================================
        // 3. CAPTURING GROUPS
        // =========================================================
        System.out.println("--- 3. Capturing Groups ---");

        // Groups are defined with parentheses: (...)
        // group(0) = entire match, group(1) = first group, etc.
        String dateString = "Date: 2024-12-25, Updated: 2024-01-15";
        Pattern datePattern = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})");
        Matcher dateMatcher = datePattern.matcher(dateString);

        while (dateMatcher.find()) {
            System.out.println("  Full match: " + dateMatcher.group(0));
            System.out.println("    Year:  " + dateMatcher.group(1));
            System.out.println("    Month: " + dateMatcher.group(2));
            System.out.println("    Day:   " + dateMatcher.group(3));
        }

        // NAMED GROUPS — more readable: (?<name>pattern)
        System.out.println("\n  Named groups:");
        Pattern namedDate = Pattern.compile("(?<year>\\d{4})-(?<month>\\d{2})-(?<day>\\d{2})");
        Matcher namedMatcher = namedDate.matcher("2024-12-25");
        if (namedMatcher.find()) {
            System.out.println("    Year: " + namedMatcher.group("year"));
            System.out.println("    Month: " + namedMatcher.group("month"));
            System.out.println("    Day: " + namedMatcher.group("day"));
        }
        System.out.println();

        // =========================================================
        // 4. COMMON PATTERNS
        // =========================================================
        System.out.println("--- 4. Common Patterns ---");

        // Email (simplified)
        Pattern emailPattern = Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$");
        for (String email : List.of("user@example.com", "bad@", "test.name+tag@domain.co.uk")) {
            boolean valid = emailPattern.matcher(email).matches();
            System.out.println("  Email '" + email + "': " + (valid ? "VALID" : "INVALID"));
        }

        // Phone number (US format)
        Pattern phonePattern = Pattern.compile("^\\(?\\d{3}\\)?[-.\\s]?\\d{3}[-.\\s]?\\d{4}$");
        for (String phone : List.of("(555) 123-4567", "555-123-4567", "5551234567", "123")) {
            boolean valid = phonePattern.matcher(phone).matches();
            System.out.println("  Phone '" + phone + "': " + (valid ? "VALID" : "INVALID"));
        }

        // Strong password: 8+ chars, uppercase, lowercase, digit, special char
        Pattern pwPattern = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%]).{8,}$");
        for (String pw : List.of("Str0ng!Pass", "weakpass", "NoSpecial1", "Sh0!")) {
            boolean valid = pwPattern.matcher(pw).matches();
            System.out.println("  Password '" + pw + "': " + (valid ? "STRONG" : "WEAK"));
        }
        System.out.println();

        // =========================================================
        // 5. REPLACE AND SPLIT
        // =========================================================
        System.out.println("--- 5. Replace and Split ---");

        // replaceAll — replace all matches
        String input = "Call 555-1234 or 555-5678 for details";
        String redacted = input.replaceAll("\\d{3}-\\d{4}", "XXX-XXXX");
        System.out.println("  replaceAll: " + redacted);

        // replaceFirst — replace only first match
        String first = input.replaceFirst("\\d{3}-\\d{4}", "XXX-XXXX");
        System.out.println("  replaceFirst: " + first);

        // Replace with captured groups — $1 refers to group 1
        String reformatted = "2024-12-25".replaceAll(
                "(\\d{4})-(\\d{2})-(\\d{2})", "$2/$3/$1");
        System.out.println("  Reformat date: " + reformatted); // 12/25/2024

        // split() — split by regex
        String csv = "apple,,banana, ,cherry";
        String[] parts = csv.split(",\\s*"); // Comma followed by optional whitespace
        System.out.println("  split: " + java.util.Arrays.toString(parts));
        System.out.println();

        // =========================================================
        // 6. LOOKAHEAD AND LOOKBEHIND
        // =========================================================
        System.out.println("--- 6. Lookahead & Lookbehind ---");

        // Positive Lookahead: (?=...) — matches if followed by pattern
        // "Find 'foo' only if followed by 'bar'"
        Pattern lookahead = Pattern.compile("\\d+(?= dollars)");
        Matcher laMatch = lookahead.matcher("I have 100 dollars and 50 euros");
        if (laMatch.find()) {
            System.out.println("  Lookahead (?= dollars): " + laMatch.group()); // "100"
        }

        // Negative Lookahead: (?!...) — matches if NOT followed by pattern
        Pattern negLookahead = Pattern.compile("\\d+(?! dollars)");
        Matcher nlaMatch = negLookahead.matcher("I have 100 dollars and 50 euros");
        while (nlaMatch.find()) {
            System.out.println("  Neg lookahead (?! dollars): " + nlaMatch.group());
        }

        // Positive Lookbehind: (?<=...) — matches if preceded by pattern
        Pattern lookbehind = Pattern.compile("(?<=\\$)\\d+");
        Matcher lbMatch = lookbehind.matcher("Price: $42 and $100");
        System.out.print("  Lookbehind (?<=$): ");
        while (lbMatch.find()) {
            System.out.print(lbMatch.group() + " ");
        }
        System.out.println("\n");

        // =========================================================
        // 7. GREEDY vs LAZY QUANTIFIERS
        // =========================================================
        System.out.println("--- 7. Greedy vs Lazy ---");

        String html = "<b>bold</b> and <i>italic</i>";

        // Greedy (default): matches as MUCH as possible
        Matcher greedy = Pattern.compile("<.+>").matcher(html);
        if (greedy.find()) {
            System.out.println("  Greedy <.+>:  " + greedy.group());
            // Matches: "<b>bold</b> and <i>italic</i>" — too much!
        }

        // Lazy (reluctant): matches as LITTLE as possible
        Matcher lazy = Pattern.compile("<.+?>").matcher(html);
        System.out.print("  Lazy <.+?>:   ");
        while (lazy.find()) {
            System.out.print(lazy.group() + " ");
        }
        System.out.println("\n");

        // =========================================================
        // 8. PERFORMANCE TIPS
        // =========================================================
        System.out.println("--- 8. Performance Tips ---");
        System.out.println("""
          1. COMPILE ONCE, use many times:
             Bad:  str.matches("\\\\d+") in a loop (compiles every call)
             Good: Pattern p = Pattern.compile("\\\\d+"); p.matcher(str).matches();

          2. Use non-capturing groups (?:...) when you don't need the group value
             (?:abc)+ is faster than (abc)+ if you don't need group(1)

          3. Be specific — [0-9] is faster than \\d in some engines

          4. Avoid catastrophic backtracking:
             Bad:  (a+)+ on input "aaaaaaaaaaab" — exponential backtracking
             Good: Use possessive quantifiers (a++) or atomic groups

          5. Pattern is immutable and thread-safe — safe to share as static final
             static final Pattern EMAIL = Pattern.compile("...");

          6. Use \\b (word boundary) for word matching instead of \\s
        """);
    }
}
