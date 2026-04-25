package com.advanced._25_comparable_comparator;

import java.util.*;

/**
 * ============================================================
 * TOPIC: Comparable & Comparator
 * ============================================================
 *
 * THEORY:
 * -------
 * Java provides two ways to define ordering for objects:
 *
 *   COMPARABLE<T> (java.lang):
 *     - Defines the NATURAL ordering of a class
 *     - Implemented BY the class itself: class X implements Comparable<X>
 *     - Single method: compareTo(T other)
 *     - Returns: negative (this < other), zero (equal), positive (this > other)
 *     - Used by: Collections.sort(), TreeSet, TreeMap, Arrays.sort()
 *     - One class can have only ONE natural ordering
 *
 *   COMPARATOR<T> (java.util):
 *     - Defines an EXTERNAL, custom ordering strategy
 *     - Separate class/lambda — doesn't modify the original class
 *     - Single method: compare(T o1, T o2)
 *     - Can define MULTIPLE orderings for the same class
 *     - Rich static/default methods for building complex comparators
 *
 *   When to use which?
 *     - Comparable: when there's ONE obvious natural order (age, name, ID)
 *     - Comparator: when you need multiple orderings or can't modify the class
 *
 *   CONTRACT (critical for correct behavior):
 *     1. Consistent with equals: compareTo(x)==0 should mean equals(x)==true
 *     2. Transitive: if a>b and b>c, then a>c
 *     3. Symmetric: sgn(a.compareTo(b)) == -sgn(b.compareTo(a))
 *     4. If a.compareTo(b)==0, then sgn(a.compareTo(c)) == sgn(b.compareTo(c))
 *
 * Key concepts covered:
 *   1. Implementing Comparable (natural ordering)
 *   2. Creating Comparators (custom ordering)
 *   3. Comparator factory methods (comparing, thenComparing)
 *   4. Chaining comparators
 *   5. Null-safe comparators
 *   6. Sorting with Comparable and Comparator
 * ============================================================
 */
public class ComparableComparatorDemo {

    // =========================================================
    // 1. COMPARABLE — Natural Ordering
    // =========================================================
    // The class itself defines how its instances should be ordered.
    // There can be only ONE natural ordering per class.

    static class Employee implements Comparable<Employee> {
        private final String name;
        private final String department;
        private final double salary;
        private final int age;

        Employee(String name, String department, double salary, int age) {
            this.name = name;
            this.department = department;
            this.salary = salary;
            this.age = age;
        }

        // Natural ordering: by name (alphabetical)
        @Override
        public int compareTo(Employee other) {
            // String.compareTo gives lexicographic ordering
            return this.name.compareTo(other.name);
        }

        @Override
        public String toString() {
            return "%s(%s, $%.0f, age %d)".formatted(name, department, salary, age);
        }

        // Getters
        String getName() { return name; }
        String getDepartment() { return department; }
        double getSalary() { return salary; }
        int getAge() { return age; }
    }

    // =========================================================
    // 2. COMPARABLE — Numeric ordering example
    // =========================================================

    record Temperature(double celsius) implements Comparable<Temperature> {
        @Override
        public int compareTo(Temperature other) {
            // Use Double.compare for safe double comparison
            // (handles NaN, -0.0 correctly — don't subtract doubles!)
            return Double.compare(this.celsius, other.celsius);
        }

        @Override
        public String toString() {
            return "%.1f°C".formatted(celsius);
        }
    }

    // =========================================================
    // 3. COMPARABLE — Multi-field natural ordering
    // =========================================================

    record Student(String name, double gpa, int year) implements Comparable<Student> {
        @Override
        public int compareTo(Student other) {
            // Multi-field comparison: first by GPA (descending), then by name
            int gpaCompare = Double.compare(other.gpa, this.gpa); // Reversed for descending
            if (gpaCompare != 0) return gpaCompare;
            return this.name.compareTo(other.name);
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  COMPARABLE & COMPARATOR");
        System.out.println("====================================\n");

        List<Employee> employees = new ArrayList<>(List.of(
                new Employee("Charlie", "Engineering", 95000, 35),
                new Employee("Alice", "Marketing", 78000, 28),
                new Employee("Bob", "Engineering", 88000, 32),
                new Employee("Diana", "HR", 72000, 45),
                new Employee("Eve", "Marketing", 105000, 30),
                new Employee("Alice", "Engineering", 92000, 25) // Duplicate name
        ));

        // =========================================================
        // 1. NATURAL ORDERING (Comparable)
        // =========================================================
        System.out.println("--- 1. Natural Ordering (Comparable.compareTo) ---");

        // Collections.sort uses compareTo() — the natural ordering
        Collections.sort(employees);
        System.out.println("  Sorted by name (natural order):");
        employees.forEach(e -> System.out.println("    " + e));

        // TreeSet also uses natural ordering
        TreeSet<Temperature> temps = new TreeSet<>();
        temps.addAll(List.of(new Temperature(30.0), new Temperature(20.5),
                new Temperature(25.3), new Temperature(20.5)));
        System.out.println("\n  TreeSet (temperatures): " + temps);

        // Multi-field Comparable
        List<Student> students = new ArrayList<>(List.of(
                new Student("Alice", 3.8, 3),
                new Student("Bob", 3.9, 2),
                new Student("Charlie", 3.8, 1),
                new Student("Diana", 3.9, 3)
        ));
        Collections.sort(students);
        System.out.println("\n  Students (GPA desc, then name):");
        students.forEach(s -> System.out.println("    " + s));
        System.out.println();

        // =========================================================
        // 2. COMPARATOR — Custom ordering
        // =========================================================
        System.out.println("--- 2. Comparator (Custom Ordering) ---");

        // Sort by salary (ascending) — using lambda
        employees.sort((e1, e2) -> Double.compare(e1.getSalary(), e2.getSalary()));
        System.out.println("  By salary (ascending):");
        employees.forEach(e -> System.out.println("    " + e));
        System.out.println();

        // =========================================================
        // 3. COMPARATOR FACTORY METHODS
        // =========================================================
        System.out.println("--- 3. Comparator Factory Methods ---");

        // Comparator.comparing() — extract a key and compare by it
        Comparator<Employee> byAge = Comparator.comparingInt(Employee::getAge);
        employees.sort(byAge);
        System.out.println("  By age (comparingInt):");
        employees.forEach(e -> System.out.println("    " + e));

        // Reversed order
        employees.sort(Comparator.comparingDouble(Employee::getSalary).reversed());
        System.out.println("\n  By salary descending (reversed):");
        employees.forEach(e -> System.out.println("    " + e));
        System.out.println();

        // =========================================================
        // 4. CHAINING COMPARATORS (thenComparing)
        // =========================================================
        System.out.println("--- 4. Chaining Comparators ---");

        // Sort by department, then by salary descending, then by name
        Comparator<Employee> complex = Comparator
                .comparing(Employee::getDepartment)
                .thenComparing(Comparator.comparingDouble(Employee::getSalary).reversed())
                .thenComparing(Employee::getName);

        employees.sort(complex);
        System.out.println("  By department → salary desc → name:");
        employees.forEach(e -> System.out.println("    " + e));
        System.out.println();

        // =========================================================
        // 5. NULL-SAFE COMPARATORS
        // =========================================================
        System.out.println("--- 5. Null-Safe Comparators ---");

        List<String> withNulls = new ArrayList<>(Arrays.asList("Charlie", null, "Alice", null, "Bob"));

        // nullsFirst — nulls come before non-null values
        withNulls.sort(Comparator.nullsFirst(Comparator.naturalOrder()));
        System.out.println("  nullsFirst: " + withNulls);

        // nullsLast — nulls come after non-null values
        withNulls.sort(Comparator.nullsLast(Comparator.naturalOrder()));
        System.out.println("  nullsLast:  " + withNulls);

        // Combining with other comparators
        List<Employee> withNullDept = new ArrayList<>(List.of(
                new Employee("Alice", "Engineering", 90000, 30),
                new Employee("Bob", "HR", 80000, 25)
        ));
        withNullDept.sort(Comparator.comparing(Employee::getDepartment,
                Comparator.nullsLast(Comparator.naturalOrder())));
        System.out.println("  Null-safe department sort: OK");
        System.out.println();

        // =========================================================
        // 6. COMMON COMPARATOR PATTERNS
        // =========================================================
        System.out.println("--- 6. Common Patterns ---");

        List<String> words = Arrays.asList("banana", "Apple", "cherry", "avocado", "Blueberry");

        // Case-insensitive sorting
        words.sort(String.CASE_INSENSITIVE_ORDER);
        System.out.println("  Case-insensitive: " + words);

        // Sort by length, then alphabetically
        words.sort(Comparator.comparingInt(String::length)
                .thenComparing(Comparator.naturalOrder()));
        System.out.println("  By length, then alpha: " + words);

        // Natural order and reverse
        List<Integer> numbers = new ArrayList<>(List.of(3, 1, 4, 1, 5, 9));
        numbers.sort(Comparator.naturalOrder());
        System.out.println("  Natural order: " + numbers);
        numbers.sort(Comparator.reverseOrder());
        System.out.println("  Reverse order: " + numbers);
        System.out.println();

        // =========================================================
        // 7. COMPARISON PITFALLS
        // =========================================================
        System.out.println("--- 7. Common Pitfalls ---");
        System.out.println("""
          1. DON'T subtract integers for comparison (overflow risk!):
             Bad:  (a, b) -> a.getAge() - b.getAge()  // Integer overflow!
             Good: Integer.compare(a.getAge(), b.getAge())
             Good: Comparator.comparingInt(Employee::getAge)

          2. DON'T subtract doubles/floats (precision issues):
             Bad:  (a, b) -> (int)(a.getSalary() - b.getSalary())
             Good: Double.compare(a.getSalary(), b.getSalary())

          3. Comparable should be consistent with equals():
             If a.compareTo(b) == 0, then a.equals(b) should be true
             TreeSet uses compareTo, not equals — inconsistency causes bugs

          4. Always handle null explicitly:
             Use Comparator.nullsFirst() or nullsLast()
             NullPointerException in comparators = silent sorting bugs
        """);
    }
}
