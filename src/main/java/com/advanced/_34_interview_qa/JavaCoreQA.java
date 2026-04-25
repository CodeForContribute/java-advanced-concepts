package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: Java Core (OOP & Language Fundamentals)
 * ============================================================
 *
 * Format per question:
 *   - CORE DISTINCTION (one-sentence mental model)
 *   - DECISION RULES / KEY DIFFERENCES
 *   - COMPARISON TABLE (where applicable)
 *   - COMMON PITFALLS
 *   - REAL-WORLD / LLD EXAMPLE
 *   - ONE-LINER TAKEAWAY
 *
 * Read the block comments above each section — the main() method
 * only prints an index. The real content lives in the comments.
 * ============================================================
 */
public class JavaCoreQA {

    /* ============================================================
     * Q1: Interface vs Abstract Class — when do we use which?
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Interface = a CAPABILITY/CONTRACT ("what something can do").
     *   Abstract class = a PARTIAL IMPLEMENTATION of a family
     *   ("what something IS, with shared code/state").
     *
     * DECISION RULES:
     *   Use an INTERFACE when:
     *     1. You're defining a capability unrelated classes can have
     *        (Comparable, Serializable, AutoCloseable, Runnable).
     *     2. You need multiple inheritance of type.
     *     3. You want any future class to plug in (API boundary / DIP).
     *     4. Implementations will share nothing except the contract.
     *
     *   Use an ABSTRACT CLASS when:
     *     1. There's a clear "is-a" hierarchy with shared state/code
     *        (AbstractList, HttpServlet, AbstractMap).
     *     2. You want a TEMPLATE METHOD — fixed skeleton, subclasses
     *        fill in steps.
     *     3. You need protected members, constructors, or instance state.
     *     4. >50% of the code will be shared across implementations.
     *
     * COMPARISON TABLE (Java 8+):
     *                           | Interface              | Abstract class
     *   Instance state (fields) | no (only public static final) | yes
     *   Constructors            | no                     | yes
     *   Multiple inheritance    | yes                    | no
     *   protected/private mbrs  | only private (Java 9+) | full access control
     *   Default methods         | yes, diamond issues    | yes, normal method
     *
     * COMMON PITFALLS:
     *   - Choosing abstract class "because it allows code reuse" when
     *     there IS no code to reuse yet — YAGNI says wait.
     *   - Forcing unrelated classes into a hierarchy just to share a helper
     *     (use composition or a static utility instead).
     *   - Forgetting that default methods can create diamond conflicts.
     *
     * REAL-WORLD / LLD EXAMPLE:
     *   JDK Collections use the "interface + skeletal abstract class" combo
     *   (Effective Java Item 20):
     *     - List           = interface (the contract)
     *     - AbstractList   = abstract class (shared iterator/equals/hashCode)
     *     - ArrayList, LinkedList extend AbstractList
     *   You get flexibility (any class can implement List) AND reuse
     *   (most implementers just extend AbstractList).
     *
     *   Payment system: PaymentProcessor = interface (Stripe/PayPal/Razorpay
     *   share nothing internally). Only introduce AbstractRetryablePayment-
     *   Processor if you find yourself copy-pasting retry/logging logic
     *   between two processors.
     *
     * ONE-LINER TAKEAWAY:
     *   Interface = contract. Abstract class = contract + shared code + state.
     *   Default to interface; reach for abstract class only when duplication
     *   between concrete classes forces your hand.
     */

    /* ============================================================
     * Q2: == vs .equals() vs the hashCode() contract
     * ============================================================
     *
     * CORE DISTINCTION:
     *   ==         compares REFERENCES (for objects) or VALUES (for primitives).
     *   .equals()  compares LOGICAL EQUALITY (as defined by the class).
     *   hashCode() must be CONSISTENT with equals.
     *
     * THE hashCode CONTRACT (Object javadoc):
     *   1. If a.equals(b) is true, then a.hashCode() == b.hashCode().
     *   2. If a.equals(b) is false, hash codes MAY still collide (that's OK).
     *   3. Repeated calls must return the same value (within one execution).
     *
     * DECISION RULES:
     *   - Override equals() → you MUST override hashCode(). Breaking this
     *     breaks HashMap, HashSet, distinct(), groupingBy() — silently.
     *   - Use == only for primitives and reference identity checks
     *     (e.g., `if (obj == null)` or enum comparisons).
     *   - For enums, == is preferred (faster, null-safe, type-safe).
     *
     * COMMON PITFALLS:
     *   - Strings: "a" == "a"  is TRUE (interned literals).
     *              "a" == new String("a")  is FALSE (different objects).
     *              Always use .equals() for strings.
     *   - Integer: Integer.valueOf(127) == Integer.valueOf(127) → true (cache),
     *              Integer.valueOf(128) == Integer.valueOf(128) → false.
     *   - Mutating a field used in equals/hashCode while the object is in
     *     a HashSet → the object is "lost" inside the set.
     *
     * REAL-WORLD EXAMPLE:
     *   A `User` record with equality on `id`. Put it in a HashSet. Never
     *   mutate `id` — HashSet's bucket was chosen using the OLD hashCode.
     *   Use immutable fields for equals/hashCode. Records enforce this for you.
     *
     * ONE-LINER TAKEAWAY:
     *   If you override equals, override hashCode — or your objects will
     *   mysteriously vanish from every hash-based collection.
     */

    /* ============================================================
     * Q3: final vs finally vs finalize
     * ============================================================
     *
     * CORE DISTINCTION: three unrelated concepts with confusingly similar names.
     *
     *   final     — a MODIFIER. Prevents reassignment/override/subclassing.
     *   finally   — a BLOCK. Runs after try/catch no matter what.
     *   finalize  — a METHOD on Object. Called by GC before reclaiming.
     *               DEPRECATED in Java 9+. DO NOT USE.
     *
     * DECISION RULES:
     *   - final on a variable    → reference can't be reassigned (content may still mutate).
     *   - final on a method      → cannot be overridden.
     *   - final on a class       → cannot be subclassed (e.g., String, Integer).
     *   - finally                → cleanup code (but prefer try-with-resources).
     *   - finalize               → REPLACE with java.lang.ref.Cleaner or AutoCloseable.
     *
     * COMMON PITFALLS:
     *   - `final List<String> list` does NOT make the list immutable!
     *     You can still call list.add(). Use List.copyOf() for immutability.
     *   - `return` inside finally SWALLOWS exceptions and overrides try's return.
     *   - finalize() may never run. Don't rely on it for resource cleanup.
     *
     * ONE-LINER TAKEAWAY:
     *   final = "can't change this". finally = "always run this". finalize =
     *   "never use this" — it's deprecated and dangerous.
     */

    /* ============================================================
     * Q4: Checked vs Unchecked exceptions — when to pick which?
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Checked   = caller is FORCED to handle or declare. Extends Exception.
     *   Unchecked = caller MAY handle. Extends RuntimeException.
     *
     * DECISION RULES (Effective Java Item 70-71):
     *   - Use CHECKED for recoverable conditions where the caller can
     *     reasonably take action (IOException when reading a file).
     *   - Use UNCHECKED for programming errors (IllegalArgument,
     *     NullPointerException, IllegalState).
     *   - When in doubt → unchecked. Checked exceptions force boilerplate
     *     everywhere up the call stack.
     *
     * COMPARISON TABLE:
     *                       | Checked           | Unchecked
     *   Extends             | Exception         | RuntimeException
     *   Caller must handle  | yes               | no
     *   Use for             | recoverable I/O   | bugs/invariants
     *   Examples            | IOException, SQL  | NPE, IllegalArgument
     *
     * COMMON PITFALLS:
     *   - Wrapping everything in `throws Exception` — destroys type info.
     *   - Swallowing with empty `catch` blocks — makes bugs invisible.
     *   - Checked exceptions in stream lambdas don't compile — either wrap
     *     in RuntimeException or use a helper like Throwing-Function.
     *
     * REAL-WORLD / LLD EXAMPLE:
     *   Spring and Hibernate translate JDBC's checked SQLException into
     *   unchecked DataAccessException hierarchy — so service methods don't
     *   need `throws SQLException` pollution.
     *
     * ONE-LINER TAKEAWAY:
     *   Checked = "caller can recover". Unchecked = "caller messed up".
     *   Modern Java/frameworks strongly prefer unchecked.
     */

    /* ============================================================
     * Q5: Is Java pass-by-value or pass-by-reference?
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Java is ALWAYS pass-by-value. Period. No exceptions.
     *   What confuses people: for objects, the VALUE being passed is
     *   a REFERENCE (a pointer). So mutations through that reference
     *   ARE visible to the caller — but REASSIGNING the parameter is NOT.
     *
     * PROOF BY EXAMPLE:
     *   void reassign(List<String> l)  { l = new ArrayList<>(); }  // caller unaffected
     *   void mutate(List<String> l)    { l.add("x"); }             // caller SEES "x"
     *
     *   void swap(Integer a, Integer b) { Integer t=a; a=b; b=t; } // does nothing
     *
     * DECISION RULES:
     *   - If you need to "return" a mutated object, mutate through the ref.
     *   - If you need to return a new object, return it (don't try to
     *     reassign the parameter — that never works in Java).
     *
     * COMMON PITFALLS:
     *   - "Java passes objects by reference" — wrong. It passes reference
     *     VALUES by value. Reassigning the parameter inside the method
     *     does not affect the caller.
     *
     * ONE-LINER TAKEAWAY:
     *   Java is pass-by-value. For objects, the value happens to be a
     *   reference — so you can mutate through it, but you can't reassign it.
     */

    /* ============================================================
     * Q6: Method Overloading vs Overriding
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Overloading  = COMPILE-TIME polymorphism. Same name, different params.
     *                  Resolved by static types at compile time.
     *   Overriding   = RUNTIME polymorphism. Subclass redefines an inherited
     *                  method. Resolved by actual object type at runtime.
     *
     * KEY RULES:
     *   Overloading:
     *     - Must differ in parameter types/count (NOT just return type).
     *     - Can be in same class or inherited.
     *     - Access modifier/return type can change freely.
     *
     *   Overriding:
     *     - Same signature as parent.
     *     - Return type must be same or covariant.
     *     - Cannot REDUCE visibility (public→private is illegal).
     *     - Cannot throw BROADER checked exceptions than parent.
     *     - Use @Override to catch mistakes at compile time.
     *
     * THE CLASSIC GOTCHA — Overload resolution on null:
     *   void f(Object o) {...}
     *   void f(String s) {...}
     *   f(null);  // Calls f(String) — most specific type wins.
     *
     *   Add `void f(Integer i)` and `f(null)` becomes ambiguous → compile error.
     *
     * COMMON PITFALLS:
     *   - Thinking `int area()` and `double area()` are overloaded — they're
     *     not. Return type alone isn't enough; it's a compile error.
     *   - Overriding equals(Object) vs accidentally overloading equals(MyType).
     *     Missing @Override lets this slip silently.
     *
     * ONE-LINER TAKEAWAY:
     *   Overloading = compile-time, picked by static type. Overriding =
     *   runtime, picked by actual object type. Always use @Override.
     */

    /* ============================================================
     * Q7: Static vs Instance — when is static wrong?
     * ============================================================
     *
     * CORE DISTINCTION:
     *   static  = belongs to the CLASS. One copy, shared, no `this`.
     *   instance = belongs to the OBJECT. Each instance has its own state.
     *
     * USE STATIC WHEN:
     *   - Pure function with no state (Math.max, Collections.sort).
     *   - Factory method (List.of, Optional.of).
     *   - Constant (public static final).
     *   - Utility class (Objects, Arrays, Files).
     *
     * DO NOT USE STATIC WHEN:
     *   - You want polymorphism — static methods can't be overridden.
     *   - You want to mock it in tests — static is hard to stub (requires
     *     Mockito-inline/PowerMock).
     *   - You need per-instance state — static fields are shared globally.
     *   - You want dependency injection — static resists DI.
     *
     * THE HIDDEN PITFALL — static mutable state:
     *   public static List<Order> cache = new ArrayList<>();  // global singleton
     *   This is thread-unsafe, untestable, and leaks memory forever.
     *   If you need "one copy", use a Spring singleton bean — not a static field.
     *
     * COMMON PITFALLS:
     *   - Static initializer exceptions → NoClassDefFoundError on every
     *     subsequent use of the class (permanent failure).
     *   - Calling overridable methods from a static context is impossible.
     *
     * ONE-LINER TAKEAWAY:
     *   Static is great for stateless utilities and constants. Static mutable
     *   state is a code smell — it's a global disguised as a class member.
     */

    /* ============================================================
     * Q8: String pool, intern(), and why new String("a") != "a"
     * ============================================================
     *
     * CORE DISTINCTION:
     *   String literals live in the STRING POOL (a special region of the heap).
     *   `new String("a")` forces a DIFFERENT object on the regular heap, even
     *   though the content is identical.
     *
     * THE POOL:
     *   - Literals ("hello") are automatically interned at class load.
     *   - "a" + "b" (compile-time constants) → interned "ab".
     *   - s1 + s2 (runtime concat) → NEW String, NOT in pool.
     *   - str.intern() → returns the pool version (adds it if missing).
     *
     * EXAMPLE:
     *   String a = "hello";
     *   String b = "hello";
     *   String c = new String("hello");
     *   String d = c.intern();
     *   a == b          // true  (both from pool)
     *   a == c          // false (c is new heap object)
     *   a == d          // true  (intern() returns pool version)
     *   a.equals(c)     // true  (content equality)
     *
     * DECISION RULES:
     *   - Use .equals() for string comparison, period.
     *   - Use == only for enum comparisons or identity checks.
     *   - Avoid `new String(literal)` — it's always redundant.
     *   - intern() can reduce memory if you have TONS of duplicate strings,
     *     but it also fights GC. Profile before using.
     *
     * COMMON PITFALLS:
     *   - switch(str) compares by equals, not ==. That's safe.
     *   - Reading strings from a file/DB gives you NEW objects — they won't
     *     == even if content matches a literal. Use .equals().
     *
     * ONE-LINER TAKEAWAY:
     *   String literals are interned and shared. `new String(...)` isn't.
     *   Always compare strings with .equals().
     */

    /* ============================================================
     * Q9: Autoboxing pitfalls — Integer cache, == on boxed types
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Autoboxing converts int ↔ Integer automatically. The gotcha: Integer
     *   values in [-128, 127] are CACHED — outside that range, each box
     *   creates a new object.
     *
     * THE CACHE:
     *   Integer a = 127; Integer b = 127;  a == b → TRUE  (cached)
     *   Integer a = 128; Integer b = 128;  a == b → FALSE (different objects)
     *
     *   (Cache bound can be raised via -XX:AutoBoxCacheMax, but don't rely on it.)
     *
     * DECISION RULES:
     *   - NEVER use == on boxed types. Always .equals() or intValue().
     *   - Prefer `int` over `Integer` when null isn't a valid value.
     *   - Beware `map.get(key)` returning `null` → unboxing NPE.
     *   - `long x = Integer.MAX_VALUE + 1;` → overflows BEFORE promotion.
     *     Cast first: `long x = (long) Integer.MAX_VALUE + 1;`.
     *
     * PERFORMANCE PITFALL:
     *   Long sum = 0L;
     *   for (long i = 0; i < 1_000_000; i++) sum += i;
     *   // Each += creates a NEW Long object. ~1M boxing allocs.
     *   // Fix: use `long sum = 0L;` (primitive).
     *
     * REAL-WORLD EXAMPLE:
     *   Map<String, Integer> counts = ...;
     *   int x = counts.get("missing");  // NullPointerException — not zero!
     *   Fix: counts.getOrDefault("missing", 0);
     *
     * ONE-LINER TAKEAWAY:
     *   Use primitives when you can. If you must use boxed types, never ==,
     *   and watch for unboxing NPEs.
     */

    /* ============================================================
     * Q10: Comparable vs Comparator — natural vs external ordering
     * ============================================================
     *
     * CORE DISTINCTION:
     *   Comparable<T>   — "I know how to order myself." Implemented BY the class.
     *                     One canonical, natural order.
     *                     Method: int compareTo(T other)
     *
     *   Comparator<T>   — "I know how to compare two of these." An EXTERNAL strategy.
     *                     You can have many different Comparators for one class.
     *                     Method: int compare(T a, T b)
     *
     * DECISION RULES:
     *   - There's ONE obvious natural order (numbers, dates, strings)?
     *     → Comparable.
     *   - Need to sort the same class multiple ways (by name, by salary, by date)?
     *     → Comparator.
     *   - Can't modify the class source (legacy, third-party)?
     *     → Comparator.
     *
     * MODERN Comparator API (Java 8+):
     *   Comparator<Employee> byName = Comparator.comparing(Employee::name);
     *   Comparator<Employee> bySalaryDesc =
     *       Comparator.comparingDouble(Employee::salary).reversed();
     *   Comparator<Employee> byDeptThenName =
     *       Comparator.comparing(Employee::dept).thenComparing(Employee::name);
     *
     * COMMON PITFALLS:
     *   - compareTo must be CONSISTENT WITH equals — or TreeSet/TreeMap will
     *     behave strangely (two "equal" elements but only one in the set).
     *   - Integer subtraction for compare → (a - b) OVERFLOWS for large values.
     *     Use Integer.compare(a, b) instead.
     *   - Returning arbitrary non-{-1,0,1} values is fine — only the sign matters.
     *
     * REAL-WORLD / LLD EXAMPLE:
     *   `LocalDate` implements Comparable (one natural chronological order).
     *   `Employee` should NOT implement Comparable (no obvious natural order —
     *   by name? salary? hire date?). Provide named Comparators instead.
     *
     * ONE-LINER TAKEAWAY:
     *   Comparable = the one natural order the class itself defines. Comparator =
     *   any number of external, pluggable orders — prefer this when you're unsure.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: Java Core");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1.  Interface vs abstract class (LLD)
            Q2.  == vs .equals() vs hashCode() contract
            Q3.  final vs finally vs finalize
            Q4.  Checked vs unchecked exceptions
            Q5.  Pass-by-value vs pass-by-reference
            Q6.  Overloading vs overriding
            Q7.  Static vs instance — when static is wrong
            Q8.  String pool, intern(), new String("a") != "a"
            Q9.  Autoboxing pitfalls & Integer cache
            Q10. Comparable vs Comparator

          Format per question:
            - Core distinction (one-sentence mental model)
            - Decision rules
            - Comparison table (where applicable)
            - Common pitfalls
            - Real-world / LLD example
            - One-liner takeaway
        """);

        // Runnable demonstrations for a few questions:

        // Q2: == vs equals
        String a = "hello";
        String b = new String("hello");
        System.out.println("  [Q2] 'hello' == new String('hello'): " + (a == b));
        System.out.println("  [Q2] 'hello'.equals(new String('hello')): " + a.equals(b));

        // Q9: Integer cache
        Integer x1 = 127, x2 = 127;
        Integer y1 = 128, y2 = 128;
        System.out.println("  [Q9] Integer 127 == 127: " + (x1 == x2) + " (cached)");
        System.out.println("  [Q9] Integer 128 == 128: " + (y1 == y2) + " (outside cache)");
    }
}
