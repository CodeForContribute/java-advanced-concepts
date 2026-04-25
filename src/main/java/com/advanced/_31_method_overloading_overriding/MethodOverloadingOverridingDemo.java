package com.advanced._31_method_overloading_overriding;

import java.util.Arrays;

/**
 * ============================================================
 * TOPIC: Method Overloading, Overriding & Varargs
 * ============================================================
 *
 * THEORY:
 * -------
 * OVERLOADING (Compile-Time Polymorphism):
 *   - Same method NAME, different PARAMETERS (number, type, or order)
 *   - Return type alone CANNOT distinguish overloaded methods
 *   - Resolved at COMPILE TIME based on the reference type
 *   - Can occur in same class or between parent-child
 *
 * OVERRIDING (Runtime Polymorphism):
 *   - Subclass provides a specific implementation for a parent method
 *   - Same name, same parameters, same or covariant return type
 *   - Resolved at RUNTIME based on the actual object type
 *   - Cannot override: static, final, or private methods
 *   - Access level cannot be MORE restrictive (public → protected is ILLEGAL)
 *
 * OVERLOADING vs OVERRIDING:
 *   ┌──────────────────┬────────────────┬────────────────┐
 *   │                  │ Overloading    │ Overriding     │
 *   ├──────────────────┼────────────────┼────────────────┤
 *   │ Parameters       │ Must differ    │ Must be same   │
 *   │ Return type      │ Can differ     │ Same/covariant │
 *   │ Access modifier  │ Can differ     │ Same or wider  │
 *   │ Exceptions       │ Can differ     │ Same or fewer  │
 *   │ Binding          │ Compile-time   │ Runtime        │
 *   │ static methods   │ Yes            │ No (hiding)    │
 *   │ @Override needed? │ No            │ Recommended    │
 *   └──────────────────┴────────────────┴────────────────┘
 *
 * VARARGS (Variable Arguments):
 *   - Allows passing 0 or more arguments of a type
 *   - Syntax: Type... name (must be the LAST parameter)
 *   - Internally converted to an array
 *   - At most ONE varargs parameter per method
 *
 * Key concepts covered:
 *   1. Method overloading rules and examples
 *   2. Method overriding rules and @Override
 *   3. Covariant return types
 *   4. Runtime polymorphism (dynamic dispatch)
 *   5. Varargs
 *   6. Method hiding (static methods)
 *   7. Common pitfalls
 * ============================================================
 */
public class MethodOverloadingOverridingDemo {

    // =========================================================
    // 1. METHOD OVERLOADING
    // =========================================================

    static class Calculator {
        // Same name, different parameter types
        int add(int a, int b) {
            System.out.println("    add(int, int)");
            return a + b;
        }

        double add(double a, double b) {
            System.out.println("    add(double, double)");
            return a + b;
        }

        // Different number of parameters
        int add(int a, int b, int c) {
            System.out.println("    add(int, int, int)");
            return a + b + c;
        }

        // Varargs — flexible number of arguments
        int add(int... numbers) {
            System.out.println("    add(int... varargs) with " + numbers.length + " args");
            return Arrays.stream(numbers).sum();
        }

        // Different parameter ORDER (valid but confusing — avoid this)
        String format(String label, int value) {
            return label + "=" + value;
        }

        String format(int value, String label) {
            return value + ":" + label;
        }

        // NOTE: Cannot overload by return type alone!
        // int calculate(int x) { return x; }
        // double calculate(int x) { return x; }  // COMPILE ERROR!
    }

    // =========================================================
    // 2. METHOD OVERRIDING
    // =========================================================

    static class Animal {
        // Method that will be overridden
        String speak() {
            return "...";
        }

        // Methods that CANNOT be overridden
        final String breathe() {      // final — cannot be overridden
            return "Breathing...";
        }

        static String kingdom() {     // static — cannot be overridden (only hidden)
            return "Animalia";
        }

        private String secret() {     // private — not visible to subclass
            return "secret";
        }

        // For covariant return type demo
        Animal create() {
            return new Animal();
        }
    }

    static class Dog extends Animal {
        // OVERRIDING: same signature, different implementation
        @Override  // Always use @Override — catches mistakes at compile time
        String speak() {
            return "Woof!";
        }

        // COVARIANT RETURN TYPE — can return a MORE specific type
        // Parent returns Animal, child returns Dog (which IS-A Animal)
        @Override
        Dog create() {  // Returns Dog instead of Animal — valid!
            return new Dog();
        }

        // This is METHOD HIDING, not overriding (static methods)
        static String kingdom() {
            return "Animalia (Dog)";
        }
    }

    static class Cat extends Animal {
        @Override
        String speak() {
            return "Meow!";
        }

        // Can call parent's version with super.method()
        String speakPolitely() {
            return "The cat says: " + super.speak() + " ...just kidding: " + speak();
        }
    }

    // =========================================================
    // 3. OVERRIDING ACCESS RULES
    // =========================================================

    static class Parent {
        protected String greet() {  // protected
            return "Hello from Parent";
        }
    }

    static class Child extends Parent {
        // Access can be SAME or WIDER (protected → public is OK)
        @Override
        public String greet() {  // Widened to public — legal
            return "Hello from Child";
        }

        // Cannot NARROW access:
        // @Override
        // private String greet() { ... }  // COMPILE ERROR! protected → private
    }

    // =========================================================
    // 4. VARARGS
    // =========================================================

    // Varargs is syntactic sugar for arrays
    static String joinStrings(String separator, String... parts) {
        // 'parts' is actually a String[] array
        return String.join(separator, parts);
    }

    // Varargs must be the LAST parameter
    // static void bad(int... nums, String s) { }  // COMPILE ERROR!

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  OVERLOADING, OVERRIDING & VARARGS");
        System.out.println("====================================\n");

        // =========================================================
        // 1. OVERLOADING
        // =========================================================
        System.out.println("--- 1. Method Overloading ---");
        Calculator calc = new Calculator();

        // The compiler chooses the BEST matching overload at compile time
        System.out.println("  add(1, 2) = " + calc.add(1, 2));            // add(int, int)
        System.out.println("  add(1.0, 2.0) = " + calc.add(1.0, 2.0));   // add(double, double)
        System.out.println("  add(1, 2, 3) = " + calc.add(1, 2, 3));     // add(int, int, int)
        System.out.println("  add(1,2,3,4,5) = " + calc.add(1, 2, 3, 4, 5)); // add(int... varargs)

        // TYPE PROMOTION in overloading: byte/short/char → int → long → float → double
        byte b = 5;
        System.out.println("  add(byte, byte): ");
        calc.add(b, b); // Promoted to add(int, int) — byte → int
        System.out.println();

        // =========================================================
        // 2. OVERRIDING (Runtime Polymorphism)
        // =========================================================
        System.out.println("--- 2. Method Overriding ---");

        // The ACTUAL object type determines which method runs (not the reference type)
        Animal animal1 = new Dog();   // Reference: Animal, Object: Dog
        Animal animal2 = new Cat();   // Reference: Animal, Object: Cat
        Animal animal3 = new Animal();

        // Dynamic dispatch — resolved at RUNTIME
        System.out.println("  animal1.speak(): " + animal1.speak()); // "Woof!" — Dog's version
        System.out.println("  animal2.speak(): " + animal2.speak()); // "Meow!" — Cat's version
        System.out.println("  animal3.speak(): " + animal3.speak()); // "..."   — Animal's version

        // Polymorphic behavior in action
        Animal[] animals = {new Dog(), new Cat(), new Animal()};
        System.out.print("  Polymorphic loop: ");
        for (Animal a : animals) {
            System.out.print(a.speak() + " "); // Each calls its OWN version
        }
        System.out.println("\n");

        // =========================================================
        // 3. COVARIANT RETURN TYPE
        // =========================================================
        System.out.println("--- 3. Covariant Return Type ---");
        Dog dog = new Dog();
        Dog created = dog.create(); // Returns Dog, not Animal — covariant
        System.out.println("  dog.create() returns: " + created.getClass().getSimpleName());
        System.out.println();

        // =========================================================
        // 4. METHOD HIDING (static methods)
        // =========================================================
        System.out.println("--- 4. Static Method Hiding ---");

        // Static methods are resolved by REFERENCE type (compile-time), not object type
        Animal dogAsAnimal = new Dog();
        System.out.println("  Animal.kingdom(): " + Animal.kingdom());     // "Animalia"
        System.out.println("  Dog.kingdom():    " + Dog.kingdom());        // "Animalia (Dog)"
        System.out.println("  dogAsAnimal.kingdom(): " + dogAsAnimal.kingdom()); // "Animalia" — NOT Dog's!
        // ^ This calls Animal.kingdom() because the reference type is Animal
        // Static methods are NOT polymorphic — this is HIDING, not overriding
        System.out.println();

        // =========================================================
        // 5. super.method()
        // =========================================================
        System.out.println("--- 5. Calling super ---");
        Cat cat = new Cat();
        System.out.println("  " + cat.speakPolitely());
        System.out.println();

        // =========================================================
        // 6. VARARGS
        // =========================================================
        System.out.println("--- 6. Varargs ---");

        // Can pass individual arguments
        System.out.println("  join: " + joinStrings(", ", "A", "B", "C"));

        // Can pass zero arguments
        System.out.println("  join (empty): '" + joinStrings(", ") + "'");

        // Can pass an array explicitly
        String[] arr = {"X", "Y", "Z"};
        System.out.println("  join (array): " + joinStrings("-", arr));
        System.out.println();

        // =========================================================
        // 7. COMMON PITFALLS
        // =========================================================
        System.out.println("--- 7. Common Pitfalls ---");
        System.out.println("""
          1. OVERLOADING AMBIGUITY with varargs:
             void foo(int... a) and void foo(int a, int b)
             foo(1, 2) is ambiguous! Compiler prefers the specific version,
             but be careful with overlapping signatures.

          2. OVERRIDING requires @Override annotation:
             Without it, a typo creates a NEW method instead of overriding.
             speak() vs spek() — @Override catches this at compile time.

          3. STATIC methods cannot be overridden:
             They are hidden (resolved by reference type, not object type).
             Never depend on polymorphism for static methods.

          4. PRIVATE methods are not inherited:
             A subclass can define a method with the same name,
             but it's a completely new method — not an override.

          5. EXCEPTION restriction in overriding:
             Override can throw FEWER checked exceptions, not MORE.
             Parent throws IOException → child can throw FileNotFoundException
             (a subclass of IOException) but NOT Exception (wider).
        """);
    }
}
