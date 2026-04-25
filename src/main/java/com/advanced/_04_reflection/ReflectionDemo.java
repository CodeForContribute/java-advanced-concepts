package com.advanced._04_reflection;

import java.lang.reflect.*;

/**
 * ============================================================
 * TOPIC: Reflection API in Java
 * ============================================================
 *
 * What: Reflection allows you to inspect and manipulate classes,
 *       methods, fields, and constructors at RUNTIME, even if
 *       you don't know the class at compile time.
 *
 * Why:  - Frameworks use it extensively (Spring, Hibernate, JUnit)
 *       - Enables dependency injection, ORM mapping, serialization
 *       - Allows building generic tools (debuggers, IDE features)
 *       - Enables plugin architectures and dynamic loading
 *
 * Caveats:
 *       - Slower than direct code (no compile-time optimizations)
 *       - Bypasses access control (can break encapsulation)
 *       - No compile-time type safety
 *       - Use sparingly — prefer direct code when possible
 *
 * Key concepts covered:
 *   1. Inspecting classes (fields, methods, constructors)
 *   2. Creating instances dynamically
 *   3. Invoking methods dynamically
 *   4. Accessing and modifying private fields
 *   5. Working with generics via reflection
 *   6. Dynamic proxy
 * ============================================================
 */
public class ReflectionDemo {

    // Sample class to reflect upon
    static class Person {
        public String name;
        private int age;
        protected String email;

        public Person() {
            this("Unknown", 0);
        }

        public Person(String name, int age) {
            this.name = name;
            this.age = age;
            this.email = name.toLowerCase() + "@example.com";
        }

        public String greet() {
            return "Hi, I'm " + name + " (age " + age + ")";
        }

        private String getSecret() {
            return "My secret: I love Java!";
        }

        public String greetWith(String greeting) {
            return greeting + ", I'm " + name;
        }

        @Override
        public String toString() {
            return "Person{name='" + name + "', age=" + age + "}";
        }
    }

    // Interface for dynamic proxy demo
    interface Greeter {
        String sayHello(String name);
        String sayGoodbye(String name);
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  REFLECTION API IN JAVA");
        System.out.println("====================================\n");

        // =========================================================
        // 1. INSPECTING CLASSES
        // =========================================================
        System.out.println("--- 1. Inspecting a Class ---");

        // Three ways to get a Class object:
        Class<?> clazz = Person.class;                          // Way 1: .class literal
        // Class<?> clazz2 = Class.forName("com.advanced._04_reflection.ReflectionDemo$Person"); // Way 2
        // Class<?> clazz3 = new Person().getClass();           // Way 3: .getClass()

        System.out.println("  Class name: " + clazz.getName());
        System.out.println("  Simple name: " + clazz.getSimpleName());
        System.out.println("  Superclass: " + clazz.getSuperclass().getSimpleName());

        // List all declared fields (includes private, excludes inherited)
        System.out.println("\n  Declared fields:");
        for (Field field : clazz.getDeclaredFields()) {
            System.out.printf("    %-12s %-10s %s%n",
                    Modifier.toString(field.getModifiers()),
                    field.getType().getSimpleName(),
                    field.getName());
        }

        // List all declared methods
        System.out.println("\n  Declared methods:");
        for (Method method : clazz.getDeclaredMethods()) {
            System.out.printf("    %-12s %-10s %s(%s)%n",
                    Modifier.toString(method.getModifiers()),
                    method.getReturnType().getSimpleName(),
                    method.getName(),
                    formatParams(method.getParameterTypes()));
        }

        // List constructors
        System.out.println("\n  Constructors:");
        for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            System.out.printf("    %s(%s)%n",
                    constructor.getName(),
                    formatParams(constructor.getParameterTypes()));
        }
        System.out.println();

        // =========================================================
        // 2. CREATING INSTANCES DYNAMICALLY
        // =========================================================
        System.out.println("--- 2. Dynamic Instance Creation ---");

        // Using no-arg constructor
        Constructor<?> noArgCtor = clazz.getDeclaredConstructor();
        Object person1 = noArgCtor.newInstance();
        System.out.println("  No-arg constructor: " + person1);

        // Using parameterized constructor
        Constructor<?> paramCtor = clazz.getDeclaredConstructor(String.class, int.class);
        Object person2 = paramCtor.newInstance("Alice", 30);
        System.out.println("  Param constructor:  " + person2);
        System.out.println();

        // =========================================================
        // 3. INVOKING METHODS DYNAMICALLY
        // =========================================================
        System.out.println("--- 3. Dynamic Method Invocation ---");

        // Public method — no special access needed
        Method greetMethod = clazz.getDeclaredMethod("greet");
        String result = (String) greetMethod.invoke(person2);
        System.out.println("  greet(): " + result);

        // Method with parameters
        Method greetWith = clazz.getDeclaredMethod("greetWith", String.class);
        result = (String) greetWith.invoke(person2, "Howdy");
        System.out.println("  greetWith('Howdy'): " + result);

        // Private method — must setAccessible(true)
        Method secretMethod = clazz.getDeclaredMethod("getSecret");
        secretMethod.setAccessible(true); // Bypass access control
        result = (String) secretMethod.invoke(person2);
        System.out.println("  getSecret() [private]: " + result);
        System.out.println();

        // =========================================================
        // 4. ACCESSING AND MODIFYING PRIVATE FIELDS
        // =========================================================
        System.out.println("--- 4. Accessing Private Fields ---");

        Field ageField = clazz.getDeclaredField("age");
        ageField.setAccessible(true); // Required for private fields

        System.out.println("  Before: age = " + ageField.get(person2));
        ageField.set(person2, 31); // Modify the private field
        System.out.println("  After:  age = " + ageField.get(person2));
        System.out.println("  Person: " + person2);
        System.out.println();

        // =========================================================
        // 5. CHECKING MODIFIERS
        // =========================================================
        System.out.println("--- 5. Checking Modifiers ---");
        for (Field field : clazz.getDeclaredFields()) {
            int mods = field.getModifiers();
            System.out.printf("  %-10s -> public=%b, private=%b, protected=%b, final=%b%n",
                    field.getName(),
                    Modifier.isPublic(mods),
                    Modifier.isPrivate(mods),
                    Modifier.isProtected(mods),
                    Modifier.isFinal(mods));
        }
        System.out.println();

        // =========================================================
        // 6. DYNAMIC PROXY
        // =========================================================
        // Creates an implementation of an interface at runtime.
        // The InvocationHandler intercepts all method calls.
        // This is how frameworks like Spring AOP and Mockito work.

        System.out.println("--- 6. Dynamic Proxy ---");

        Greeter proxy = (Greeter) Proxy.newProxyInstance(
                Greeter.class.getClassLoader(),
                new Class[]{Greeter.class},
                (Object proxyObj, Method method, Object[] methodArgs) -> {
                    // This handler is called for EVERY method invocation on the proxy
                    System.out.println("    [Proxy] Method called: " + method.getName());
                    System.out.println("    [Proxy] Args: " + java.util.Arrays.toString(methodArgs));

                    // Provide dynamic implementations
                    return switch (method.getName()) {
                        case "sayHello" -> "Hello, " + methodArgs[0] + "!";
                        case "sayGoodbye" -> "Goodbye, " + methodArgs[0] + "!";
                        default -> "Unknown method";
                    };
                }
        );

        System.out.println("  " + proxy.sayHello("World"));
        System.out.println("  " + proxy.sayGoodbye("World"));
        System.out.println("  Proxy class: " + proxy.getClass().getName());
        System.out.println();

        // =========================================================
        // 7. Class.forName() — Dynamic Class Loading
        // =========================================================
        System.out.println("--- 7. Class.forName() ---");
        // Class.forName() loads a class by its fully-qualified name as a string.
        // This is how JDBC drivers, plugins, and frameworks discover classes at runtime.

        String className = "java.util.ArrayList";
        Class<?> dynamicClass = Class.forName(className);
        System.out.println("  Loaded: " + dynamicClass.getName());
        System.out.println("  Is List? " + java.util.List.class.isAssignableFrom(dynamicClass));

        // Create instance and use it via reflection
        Object dynamicList = dynamicClass.getDeclaredConstructor().newInstance();
        Method addMethod = dynamicClass.getMethod("add", Object.class);
        addMethod.invoke(dynamicList, "dynamic");
        addMethod.invoke(dynamicList, "invocation");
        System.out.println("  Dynamic list: " + dynamicList);
        System.out.println();

        // =========================================================
        // 8. PERFORMANCE & SECURITY CAVEATS
        // =========================================================
        System.out.println("--- 8. Caveats ---");
        System.out.println("""
          PERFORMANCE:
            - Reflection is 10-100x slower than direct invocation
            - JIT cannot inline reflective calls as aggressively
            - Cache Method/Field objects (don't look up repeatedly)
            - For hot paths, consider MethodHandle (java.lang.invoke) or LambdaMetafactory

          SECURITY (Java 9+):
            - Modules restrict reflective access ('opens' directive required)
            - setAccessible(true) may fail on JDK internals
            - Module system enforces strong encapsulation by default

          ALTERNATIVES:
            - MethodHandle — faster than Method.invoke()
            - VarHandle    — faster than Field.get/set()
            - Records      — built-in introspection via getRecordComponents()
            - ServiceLoader — idiomatic plugin discovery via META-INF/services
        """);
    }

    // Helper to format parameter types
    private static String formatParams(Class<?>[] params) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < params.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(params[i].getSimpleName());
        }
        return sb.toString();
    }
}
