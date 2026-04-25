package com.advanced._03_annotations;

import java.lang.annotation.*;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * ============================================================
 * TOPIC: Annotations in Java
 * ============================================================
 *
 * What: Annotations are metadata that provide information about
 *       code but don't directly affect its execution. They can
 *       be processed at compile-time or runtime via reflection.
 *
 * Why:  - Replace boilerplate configuration (XML, etc.)
 *       - Enable frameworks (Spring, JPA, JUnit) to auto-discover behavior
 *       - Provide compile-time checks (@Override, @Deprecated)
 *       - Support code generation and documentation
 *
 * Key concepts covered:
 *   1. Built-in annotations (@Override, @Deprecated, @SuppressWarnings, @FunctionalInterface)
 *   2. Meta-annotations (@Target, @Retention, @Documented, @Inherited, @Repeatable)
 *   3. Custom annotations
 *   4. Runtime annotation processing with reflection
 *   5. Repeatable annotations
 * ============================================================
 */
public class AnnotationsDemo {

    // =========================================================
    // 1. BUILT-IN ANNOTATIONS
    // =========================================================

    static class Animal {
        // @Deprecated marks this method as no longer recommended
        // The 'since' and 'forRemoval' attributes were added in Java 9
        @Deprecated(since = "2.0", forRemoval = true)
        public String getSound() {
            return "...";
        }

        public String makeSound() {
            return "Generic animal sound";
        }
    }

    static class Dog extends Animal {
        // @Override ensures this method actually overrides a parent method.
        // If the parent method signature changes, you get a compile error.
        @Override
        public String makeSound() {
            return "Woof!";
        }
    }

    // @FunctionalInterface ensures the interface has exactly ONE abstract method.
    // This makes it usable as a lambda target.
    @FunctionalInterface
    interface Transformer<T> {
        T transform(T input);
        // Adding a second abstract method here would cause a compile error
    }

    // =========================================================
    // 2. CUSTOM ANNOTATIONS
    // =========================================================
    // To create a custom annotation, use @interface.
    // Meta-annotations control how your annotation behaves:
    //
    // @Target     — WHERE can this annotation be applied? (METHOD, FIELD, TYPE, etc.)
    // @Retention  — WHEN is it available?
    //               SOURCE  = discarded by compiler (like @Override)
    //               CLASS   = in .class file but not at runtime (default)
    //               RUNTIME = available via reflection at runtime
    // @Documented — include in Javadoc
    // @Inherited  — subclasses inherit the annotation

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface TestMethod {
        String description() default "No description";
        int priority() default 0;
    }

    // Custom annotation for fields — like a mini validation framework
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface NotNull {
        String message() default "Field must not be null";
    }

    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface Range {
        int min();
        int max();
        String message() default "Value out of range";
    }

    // =========================================================
    // 3. REPEATABLE ANNOTATIONS (Java 8+)
    // =========================================================
    // Allows the same annotation to be applied multiple times.
    // Requires a "container" annotation.

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Repeatable(Roles.class)  // Points to the container
    @interface Role {
        String value();
    }

    // Container annotation — holds an array of @Role
    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @interface Roles {
        Role[] value();
    }

    // =========================================================
    // 4. USING CUSTOM ANNOTATIONS
    // =========================================================

    static class UserService {
        @TestMethod(description = "Tests user creation", priority = 1)
        public void testCreateUser() {
            System.out.println("    [PASS] User created successfully");
        }

        @TestMethod(description = "Tests user deletion", priority = 2)
        public void testDeleteUser() {
            System.out.println("    [PASS] User deleted successfully");
        }

        public void helperMethod() {
            // This method is NOT annotated — should be skipped by our processor
        }
    }

    // Class with validation annotations
    static class Product {
        @NotNull(message = "Product name cannot be null")
        String name;

        @Range(min = 0, max = 10000, message = "Price must be between 0 and 10000")
        int price;

        Product(String name, int price) {
            this.name = name;
            this.price = price;
        }
    }

    @Role("ADMIN")
    @Role("MANAGER")    // Same annotation applied twice — repeatable!
    @Role("USER")
    static class AdminUser { }

    // =========================================================
    // 5. RUNTIME ANNOTATION PROCESSING (via Reflection)
    // =========================================================

    // Simple test runner that finds and runs @TestMethod methods
    static void runTests(Class<?> clazz) throws Exception {
        System.out.println("  Running tests in: " + clazz.getSimpleName());
        Object instance = clazz.getDeclaredConstructor().newInstance();

        for (Method method : clazz.getDeclaredMethods()) {
            if (method.isAnnotationPresent(TestMethod.class)) {
                TestMethod annotation = method.getAnnotation(TestMethod.class);
                System.out.println("    Test: " + annotation.description()
                        + " (priority=" + annotation.priority() + ")");
                method.invoke(instance);
            }
        }
    }

    // Simple validator that checks @NotNull and @Range
    static void validate(Object obj) throws IllegalAccessException {
        Class<?> clazz = obj.getClass();
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            Object value = field.get(obj);

            if (field.isAnnotationPresent(NotNull.class)) {
                if (value == null) {
                    NotNull ann = field.getAnnotation(NotNull.class);
                    System.out.println("    VALIDATION FAILED: " + ann.message());
                } else {
                    System.out.println("    @NotNull OK: " + field.getName() + " = " + value);
                }
            }

            if (field.isAnnotationPresent(Range.class)) {
                Range ann = field.getAnnotation(Range.class);
                int intValue = (int) value;
                if (intValue < ann.min() || intValue > ann.max()) {
                    System.out.println("    VALIDATION FAILED: " + ann.message()
                            + " (got " + intValue + ")");
                } else {
                    System.out.println("    @Range OK: " + field.getName() + " = " + intValue);
                }
            }
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  ANNOTATIONS IN JAVA");
        System.out.println("====================================\n");

        // 1. Built-in Annotations
        System.out.println("--- 1. Built-in Annotations ---");
        Dog dog = new Dog();
        System.out.println("  Dog.makeSound(): " + dog.makeSound());

        Transformer<String> upper = String::toUpperCase;
        System.out.println("  Transformer: " + upper.transform("hello"));

        @SuppressWarnings("deprecation")
        String sound = new Animal().getSound();
        System.out.println("  Deprecated method: " + sound);
        System.out.println();

        // 2 & 3. Custom Annotations — Runtime Processing
        System.out.println("--- 2. Custom Annotation Processing (Test Runner) ---");
        runTests(UserService.class);
        System.out.println();

        // 4. Validation Annotations
        System.out.println("--- 3. Validation Annotations ---");
        System.out.println("  Valid product:");
        validate(new Product("Laptop", 999));
        System.out.println("  Invalid product (null name, price out of range):");
        validate(new Product(null, 50000));
        System.out.println();

        // 5. Repeatable Annotations
        System.out.println("--- 4. Repeatable Annotations ---");
        Role[] roles = AdminUser.class.getAnnotationsByType(Role.class);
        System.out.print("  AdminUser roles: ");
        for (Role role : roles) {
            System.out.print(role.value() + " ");
        }
        System.out.println("\n");

        // =========================================================
        // 5. @Inherited DEMO
        // =========================================================
        System.out.println("--- 5. @Inherited Annotation ---");
        // @Inherited makes the annotation visible on subclasses.
        // Only works for CLASS annotations, not methods or fields.
        // The subclass must NOT override the annotation.

        System.out.println("  SubService has @Auditable from parent? "
                + SubService.class.isAnnotationPresent(Auditable.class));
        System.out.println("  (Works because @Auditable is @Inherited)");
        System.out.println();

        // =========================================================
        // 6. ARRAY-VALUED ANNOTATION
        // =========================================================
        System.out.println("--- 6. Array-Valued Annotation ---");
        Permissions perms = SecureResource.class.getAnnotation(Permissions.class);
        System.out.println("  Required permissions: "
                + String.join(", ", perms.value()));
        System.out.println();

        // =========================================================
        // 7. META-ANNOTATION CHEATSHEET
        // =========================================================
        System.out.println("--- 7. Meta-Annotation Cheatsheet ---");
        System.out.println("""
          @Target       — WHERE the annotation can be applied
                          TYPE, FIELD, METHOD, PARAMETER, CONSTRUCTOR,
                          LOCAL_VARIABLE, ANNOTATION_TYPE, PACKAGE,
                          TYPE_PARAMETER, TYPE_USE (Java 8+)
          @Retention    — WHEN the annotation is visible
                          SOURCE  — stripped by compiler (@Override)
                          CLASS   — in .class file, not at runtime (default)
                          RUNTIME — available via reflection
          @Documented   — include in Javadoc
          @Inherited    — subclass inherits the annotation (class level only)
          @Repeatable   — allow multiple applications of same annotation
        """);
    }

    // Supporting types for new demos
    @Inherited
    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @interface Auditable {
        String value() default "default-audit";
    }

    @Auditable("base-service")
    static class BaseService { }

    // SubService automatically has @Auditable via @Inherited
    static class SubService extends BaseService { }

    // Array-valued annotation — use curly braces for multiple values
    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @interface Permissions {
        String[] value(); // Array element
    }

    @Permissions({"READ", "WRITE", "DELETE"})
    static class SecureResource { }
}
