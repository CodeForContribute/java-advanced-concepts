package com.advanced._40_annotation_processing;

import java.lang.annotation.*;
import java.lang.reflect.*;
import java.util.*;

/**
 * ============================================================
 * TOPIC: Annotation Processing
 * ============================================================
 *
 * THEORY:
 * -------
 * Annotation processing operates at TWO distinct phases:
 *
 * 1. COMPILE-TIME (javax.annotation.processing.AbstractProcessor)
 *    - Runs during javac compilation
 *    - Can inspect annotated elements and GENERATE new source files
 *    - Cannot modify existing source files (design constraint)
 *    - Used by: Lombok, Dagger, MapStruct, AutoValue, Hibernate Validator
 *
 * 2. RUNTIME (java.lang.reflect)
 *    - Read annotations at runtime via the Reflection API
 *    - Used by: Spring, JUnit, Jackson, JAX-RS, JPA
 *
 * ANNOTATION ANATOMY:
 *   @interface declares an annotation type.
 *   Elements (methods) define annotation attributes.
 *   Default values are optional.
 *
 * META-ANNOTATIONS (annotations on annotations):
 * ┌──────────────────┬────────────────────────────────────────────────────┐
 * │ Meta-annotation  │ Meaning                                            │
 * ├──────────────────┼────────────────────────────────────────────────────┤
 * │ @Retention       │ How long the annotation survives:                  │
 * │                  │   SOURCE  → discarded after compilation            │
 * │                  │   CLASS   → stored in .class, not in JVM (default) │
 * │                  │   RUNTIME → accessible via reflection at runtime   │
 * │ @Target          │ Where the annotation can appear:                   │
 * │                  │   TYPE, FIELD, METHOD, PARAMETER, CONSTRUCTOR,     │
 * │                  │   LOCAL_VARIABLE, ANNOTATION_TYPE, PACKAGE,        │
 * │                  │   TYPE_PARAMETER, TYPE_USE, MODULE                 │
 * │ @Inherited       │ Annotation on class is inherited by subclasses     │
 * │ @Documented      │ Include annotation in generated Javadoc            │
 * │ @Repeatable      │ Same annotation can appear multiple times          │
 * └──────────────────┴────────────────────────────────────────────────────┘
 *
 * COMPILE-TIME PROCESSOR LIFECYCLE:
 *   1. javac finds processors via ServiceLoader (META-INF/services)
 *   2. Processor.init(ProcessingEnvironment) called once
 *   3. Processor.process(Set<TypeElement>, RoundEnvironment) called each round
 *   4. Processor returns true to "claim" annotations, false to pass along
 *   5. Process repeats until no new files are generated
 *
 * Key concepts covered:
 *   1. Defining custom annotations (all retention levels)
 *   2. Repeatable annotations
 *   3. Runtime annotation reading via reflection
 *   4. Annotation on fields, methods, parameters, type use
 *   5. Building a mini validation framework (runtime processing)
 *   6. Building a mini ORM-like mapper (runtime processing)
 *   7. Compile-time processing (AbstractProcessor skeleton)
 *   8. Real-world annotation patterns
 * ============================================================
 */
public class AnnotationProcessingDemo {

    // =========================================================
    // 1. CUSTOM ANNOTATION DEFINITIONS
    // =========================================================

    /** Marks a class as a REST controller — SOURCE retention (just for tooling) */
    @Retention(RetentionPolicy.SOURCE)
    @Target(ElementType.TYPE)
    @interface RestController {
        String basePath() default "/";
    }

    /** Maps a method to an HTTP endpoint — CLASS retention */
    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.METHOD)
    @interface GetMapping {
        String value();
    }

    /** Marks a field as required (non-null, non-empty) — RUNTIME retention for validation */
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.FIELD, ElementType.PARAMETER })
    @Documented
    @interface NotBlank {
        String message() default "Field must not be blank";
    }

    /** Validates a numeric field's range */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Range {
        long min() default Long.MIN_VALUE;
        long max() default Long.MAX_VALUE;
        String message() default "Value out of range";
    }

    /** Email format validation */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Email {
        String message() default "Invalid email format";
    }

    /** Max string length */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface MaxLength {
        int value();
        String message() default "String exceeds max length";
    }

    // =========================================================
    // 2. REPEATABLE ANNOTATIONS
    // =========================================================

    /** A single scheduling rule */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @Repeatable(Schedules.class) // Must specify the container annotation
    @interface Schedule {
        String cron();
        String description() default "";
    }

    /** Container for repeatable @Schedule */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface Schedules {
        Schedule[] value();
    }

    // =========================================================
    // 3. DATABASE MAPPING ANNOTATIONS (mini-ORM)
    // =========================================================

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @interface Table {
        String name();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Column {
        String name() default ""; // empty = use field name
        boolean nullable() default true;
        boolean primaryKey() default false;
    }

    // =========================================================
    // 4. ANNOTATED DOMAIN CLASSES
    // =========================================================

    @Table(name = "users")
    static class User {
        @Column(primaryKey = true)
        private int id;

        @Column(name = "full_name", nullable = false)
        @NotBlank
        @MaxLength(100)
        private String name;

        @Column
        @Email
        private String email;

        @Column
        @Range(min = 0, max = 150, message = "Age must be 0-150")
        private int age;

        User(int id, String name, String email, int age) {
            this.id = id; this.name = name; this.email = email; this.age = age;
        }

        @Override public String toString() {
            return "User{id=%d, name='%s', email='%s', age=%d}".formatted(id, name, email, age);
        }
    }

    // A class with repeated @Schedule on a method
    static class ReportService {
        @Schedule(cron = "0 0 * * *",  description = "Daily midnight report")
        @Schedule(cron = "0 8 * * 1",  description = "Monday morning summary")
        @Schedule(cron = "0 0 1 * *",  description = "Monthly report")
        public void generateReport() {
            System.out.println("  Generating report...");
        }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  ANNOTATION PROCESSING");
        System.out.println("====================================\n");

        demo1_annotationBasics();
        demo2_repeatableAnnotations();
        demo3_validationFramework();
        demo4_miniOrm();
        demo5_compiletimeProcessor();
        demo6_realWorldPatterns();
    }

    // =========================================================
    // 1. ANNOTATION BASICS AT RUNTIME
    // =========================================================
    static void demo1_annotationBasics() throws Exception {
        System.out.println("--- 1. Reading Annotations at Runtime ---");

        Class<User> clazz = User.class;

        // Class-level annotation
        if (clazz.isAnnotationPresent(Table.class)) {
            Table table = clazz.getAnnotation(Table.class);
            System.out.println("  @Table(name=\"" + table.name() + "\") on class " + clazz.getSimpleName());
        }

        // Field-level annotations
        System.out.println("  Fields:");
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            List<String> annos = new ArrayList<>();

            if (field.isAnnotationPresent(Column.class)) {
                Column col = field.getAnnotation(Column.class);
                String colName = col.name().isEmpty() ? field.getName() : col.name();
                annos.add("@Column(name=\"" + colName + "\", pk=" + col.primaryKey() + ")");
            }
            for (Annotation a : field.getAnnotations()) {
                String simpleName = a.annotationType().getSimpleName();
                if (!simpleName.equals("Column")) {
                    annos.add("@" + simpleName);
                }
            }
            System.out.printf("    %-8s: %s%n", field.getName(), annos);
        }
        System.out.println();
    }

    // =========================================================
    // 2. REPEATABLE ANNOTATIONS
    // =========================================================
    static void demo2_repeatableAnnotations() throws Exception {
        System.out.println("--- 2. Repeatable Annotations ---");

        Method method = ReportService.class.getMethod("generateReport");

        // getAnnotationsByType() handles both single and repeated annotations
        Schedule[] schedules = method.getAnnotationsByType(Schedule.class);

        System.out.println("  Schedules on generateReport():");
        for (Schedule s : schedules) {
            System.out.printf("    cron=\"%s\"  desc=\"%s\"%n", s.cron(), s.description());
        }
        System.out.println("  (Stored in container: " + method.getAnnotation(Schedules.class) + ")");
        System.out.println();
    }

    // =========================================================
    // 3. RUNTIME VALIDATION FRAMEWORK
    // =========================================================
    // Demonstrates how frameworks like Hibernate Validator work internally.

    record ValidationError(String field, String message) {}

    static List<ValidationError> validate(Object obj) throws IllegalAccessException {
        List<ValidationError> errors = new ArrayList<>();
        Class<?> clazz = obj.getClass();

        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            Object value = field.get(obj);
            String fieldName = field.getName();

            // @NotBlank
            if (field.isAnnotationPresent(NotBlank.class)) {
                NotBlank ann = field.getAnnotation(NotBlank.class);
                if (value == null || value.toString().isBlank()) {
                    errors.add(new ValidationError(fieldName, ann.message()));
                }
            }

            // @MaxLength
            if (field.isAnnotationPresent(MaxLength.class) && value instanceof String s) {
                MaxLength ann = field.getAnnotation(MaxLength.class);
                if (s.length() > ann.value()) {
                    errors.add(new ValidationError(fieldName,
                        ann.message() + " (max=" + ann.value() + ", actual=" + s.length() + ")"));
                }
            }

            // @Email
            if (field.isAnnotationPresent(Email.class) && value instanceof String s) {
                Email ann = field.getAnnotation(Email.class);
                if (!s.matches("^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$")) {
                    errors.add(new ValidationError(fieldName, ann.message()));
                }
            }

            // @Range
            if (field.isAnnotationPresent(Range.class) && value instanceof Number n) {
                Range ann = field.getAnnotation(Range.class);
                long val = n.longValue();
                if (val < ann.min() || val > ann.max()) {
                    errors.add(new ValidationError(fieldName, ann.message()));
                }
            }
        }
        return errors;
    }

    static void demo3_validationFramework() throws Exception {
        System.out.println("--- 3. Runtime Validation Framework ---");

        User valid = new User(1, "Alice Johnson", "alice@example.com", 30);
        User invalid = new User(2, "", "not-an-email", 200);

        for (User user : new User[]{ valid, invalid }) {
            List<ValidationError> errors = validate(user);
            if (errors.isEmpty()) {
                System.out.println("  ✓ " + user.name + " passed validation");
            } else {
                System.out.println("  ✗ Validation errors for: " + (user.name.isBlank() ? "(blank)" : user.name));
                errors.forEach(e -> System.out.println("      " + e.field() + ": " + e.message()));
            }
        }
        System.out.println();
    }

    // =========================================================
    // 4. MINI ORM — generate INSERT SQL from annotations
    // =========================================================
    static String generateInsertSQL(Object entity) throws IllegalAccessException {
        Class<?> clazz = entity.getClass();
        Table table = clazz.getAnnotation(Table.class);
        if (table == null) throw new IllegalArgumentException("Not a @Table class");

        List<String> columns = new ArrayList<>();
        List<String> values  = new ArrayList<>();

        for (Field field : clazz.getDeclaredFields()) {
            if (!field.isAnnotationPresent(Column.class)) continue;
            Column col = field.getAnnotation(Column.class);
            if (col.primaryKey()) continue; // skip PK (auto-generated)

            field.setAccessible(true);
            String colName = col.name().isEmpty() ? field.getName() : col.name();
            Object val = field.get(entity);

            columns.add(colName);
            values.add(val instanceof String ? "'" + val + "'" : String.valueOf(val));
        }

        return "INSERT INTO %s (%s) VALUES (%s)".formatted(
            table.name(),
            String.join(", ", columns),
            String.join(", ", values));
    }

    static void demo4_miniOrm() throws Exception {
        System.out.println("--- 4. Mini ORM — generate SQL from annotations ---");

        User user = new User(0, "Bob Smith", "bob@test.com", 28);
        String sql = generateInsertSQL(user);
        System.out.println("  Generated SQL: " + sql);
        System.out.println();
    }

    // =========================================================
    // 5. COMPILE-TIME PROCESSOR (AbstractProcessor skeleton)
    // =========================================================
    static void demo5_compiletimeProcessor() {
        System.out.println("--- 5. Compile-Time Annotation Processor ---");
        System.out.println();

        System.out.println("""
            HOW COMPILE-TIME PROCESSING WORKS:
            ──────────────────────────────────
            1. Write a class extending AbstractProcessor
            2. Register it in META-INF/services/javax.annotation.processing.Processor
            3. javac discovers and runs it during compilation

            SKELETON:

            @SupportedAnnotationTypes("com.myapp.Table")
            @SupportedSourceVersion(SourceVersion.RELEASE_21)
            public class TableProcessor extends AbstractProcessor {

                @Override
                public boolean process(Set<? extends TypeElement> annotations,
                                       RoundEnvironment roundEnv) {

                    for (Element elem : roundEnv.getElementsAnnotatedWith(Table.class)) {
                        if (elem.getKind() != ElementKind.CLASS) continue;

                        TypeElement classElem = (TypeElement) elem;
                        Table tableAnn = classElem.getAnnotation(Table.class);

                        // Inspect fields
                        for (Element enclosed : classElem.getEnclosedElements()) {
                            if (enclosed.getKind() == ElementKind.FIELD) {
                                Column col = enclosed.getAnnotation(Column.class);
                                if (col != null) {
                                    // Process the field...
                                }
                            }
                        }

                        // Generate a new source file
                        generateRepositoryClass(classElem, tableAnn);
                    }
                    return true; // claimed — don't pass to other processors
                }

                private void generateRepositoryClass(TypeElement entity, Table table) {
                    String className = entity.getSimpleName() + "Repository";
                    try {
                        JavaFileObject file = processingEnv.getFiler()
                            .createSourceFile("com.myapp.generated." + className);
                        try (PrintWriter w = new PrintWriter(file.openWriter())) {
                            w.println("package com.myapp.generated;");
                            w.println("public class " + className + " {");
                            w.println("  public void save(Object entity) { /* ... */ }");
                            w.println("  public Object findById(int id) { /* ... */ }");
                            w.println("}");
                        }
                    } catch (IOException e) {
                        processingEnv.getMessager()
                            .printMessage(Diagnostic.Kind.ERROR, e.getMessage());
                    }
                }
            }

            REAL-WORLD TOOLS USING THIS:
              Lombok       → @Data, @Builder, @Getter/@Setter (generates boilerplate)
              Dagger 2     → @Component, @Module, @Inject (DI code gen)
              MapStruct    → @Mapper (generates type-safe bean mappers)
              AutoValue    → @AutoValue (generates immutable value classes)
              Micronaut    → @Controller, @Inject (replaces Spring's runtime reflection)
            """);
    }

    // =========================================================
    // 6. REAL-WORLD ANNOTATION PATTERNS
    // =========================================================
    static void demo6_realWorldPatterns() {
        System.out.println("--- 6. Real-World Annotation Patterns ---");
        System.out.println();

        System.out.println("""
            PATTERN 1: Marker Annotation (no attributes)
              @Retention(RUNTIME) @Target(TYPE)
              public @interface Entity {}
              // Usage: if (cls.isAnnotationPresent(Entity.class)) { ... }

            PATTERN 2: Single-Value Annotation (implicit 'value')
              @Retention(RUNTIME) @Target(METHOD)
              public @interface Timeout { int value(); }
              // Usage: @Timeout(5000) — shorthand for @Timeout(value=5000)

            PATTERN 3: Annotation with defaults
              @Retention(RUNTIME)
              public @interface Retry {
                int attempts() default 3;
                long delayMs() default 1000;
                Class<? extends Throwable>[] retryOn() default { Exception.class };
              }

            PATTERN 4: Compose annotations (meta-annotation / stereotype)
              @Retention(RUNTIME) @Target(TYPE)
              @Component @Transactional @Scope("singleton")
              public @interface Service {}
              // Now @Service implies @Component + @Transactional + @Scope
              // Spring's @RestController = @Controller + @ResponseBody

            PATTERN 5: TYPE_USE — annotate any type occurrence
              public void process(@NotNull String input,
                                  List<@NonNull String> items) { ... }
              // @NotNull appears on the String TYPE, not the parameter declaration

            RETENTION QUICK REFERENCE:
              SOURCE  → Lombok @Data, @Builder (javac reads, discards)
              CLASS   → Bytecode tools, Proguard config (in .class, not runtime)
              RUNTIME → Spring, JUnit, Hibernate (readable via reflection)

            ANNOTATION ATTRIBUTE TYPES (only these are allowed):
              - Primitive types (int, long, boolean, ...)
              - String
              - Class<?> or parameterized Class
              - Enum
              - Another annotation type
              - Arrays of any of the above
              (No generics, no null defaults — use "" or -1 as sentinels)
            """);
    }
}
