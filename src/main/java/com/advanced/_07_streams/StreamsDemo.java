package com.advanced._07_streams;

import java.util.*;
import java.util.stream.*;

/**
 * ============================================================
 * TOPIC: Stream API
 * ============================================================
 *
 * What: Streams provide a declarative way to process collections
 *       of data. A stream pipeline consists of a source, zero or
 *       more intermediate operations, and a terminal operation.
 *
 * Why:  - Declarative: describe WHAT you want, not HOW to do it
 *       - Composable: chain operations into readable pipelines
 *       - Parallelizable: switch to parallel with .parallelStream()
 *       - Lazy: intermediate ops are only executed when terminal op runs
 *
 * Key concepts covered:
 *   1. Creating streams
 *   2. Intermediate operations (filter, map, flatMap, sorted, distinct, peek)
 *   3. Terminal operations (collect, forEach, reduce, count, findFirst, anyMatch)
 *   4. Collectors (toList, groupingBy, partitioningBy, joining, summarizing)
 *   5. Reducing and folding
 *   6. Parallel streams
 *   7. Custom collector
 * ============================================================
 */
public class StreamsDemo {

    record Employee(String name, String department, double salary) {}

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  STREAM API IN JAVA");
        System.out.println("====================================\n");

        List<Employee> employees = List.of(
                new Employee("Alice", "Engineering", 95000),
                new Employee("Bob", "Engineering", 88000),
                new Employee("Charlie", "Marketing", 72000),
                new Employee("Diana", "Marketing", 78000),
                new Employee("Eve", "Engineering", 105000),
                new Employee("Frank", "HR", 65000),
                new Employee("Grace", "HR", 70000),
                new Employee("Hank", "Marketing", 81000)
        );

        // =========================================================
        // 1. CREATING STREAMS
        // =========================================================
        System.out.println("--- 1. Creating Streams ---");

        // From a collection
        Stream<Employee> stream1 = employees.stream();

        // From values
        Stream<String> stream2 = Stream.of("A", "B", "C");

        // From an array
        int[] numbers = {1, 2, 3, 4, 5};
        IntStream stream3 = Arrays.stream(numbers);

        // Infinite streams with generate and iterate
        Stream<Double> randoms = Stream.generate(Math::random).limit(3);
        Stream<Integer> counting = Stream.iterate(0, n -> n + 2).limit(5);

        System.out.print("  Random values: ");
        randoms.forEach(r -> System.out.printf("%.2f ", r));
        System.out.println();

        System.out.print("  Even numbers: ");
        counting.forEach(n -> System.out.print(n + " "));
        System.out.println();

        // Stream.iterate with predicate (Java 9+) — like a for loop
        System.out.print("  Powers of 2 (< 1000): ");
        Stream.iterate(1, n -> n < 1000, n -> n * 2)
                .forEach(n -> System.out.print(n + " "));
        System.out.println("\n");

        // =========================================================
        // 2. INTERMEDIATE OPERATIONS (lazy — not executed until terminal op)
        // =========================================================
        System.out.println("--- 2. Intermediate Operations ---");

        // filter — keep elements matching a predicate
        System.out.println("  Engineers:");
        employees.stream()
                .filter(e -> e.department().equals("Engineering"))
                .forEach(e -> System.out.println("    " + e.name()));

        // map — transform each element
        System.out.print("  Names: ");
        employees.stream()
                .map(Employee::name)
                .forEach(n -> System.out.print(n + " "));
        System.out.println();

        // flatMap — one-to-many transformation, then flatten
        List<List<Integer>> nested = List.of(List.of(1, 2), List.of(3, 4), List.of(5));
        System.out.print("  flatMap: ");
        nested.stream()
                .flatMap(Collection::stream) // List<List<Int>> -> Stream<Int>
                .forEach(n -> System.out.print(n + " "));
        System.out.println();

        // sorted, distinct
        System.out.print("  Sorted distinct departments: ");
        employees.stream()
                .map(Employee::department)
                .distinct()
                .sorted()
                .forEach(d -> System.out.print(d + " "));
        System.out.println();

        // peek — useful for debugging (doesn't change elements)
        System.out.println("  Peek demo (watch the pipeline):");
        long count = employees.stream()
                .peek(e -> System.out.println("    [peek-start] " + e.name()))
                .filter(e -> e.salary() > 80000)
                .peek(e -> System.out.println("    [peek-filter] " + e.name()))
                .count();
        System.out.println("  High earners: " + count);
        System.out.println();

        // =========================================================
        // 3. TERMINAL OPERATIONS
        // =========================================================
        System.out.println("--- 3. Terminal Operations ---");

        // collect — gather results into a collection
        List<String> engineerNames = employees.stream()
                .filter(e -> e.department().equals("Engineering"))
                .map(Employee::name)
                .collect(Collectors.toList());
        System.out.println("  collect toList: " + engineerNames);

        // toList() shorthand (Java 16+) — returns unmodifiable list
        List<String> names = employees.stream().map(Employee::name).toList();
        System.out.println("  toList(): " + names);

        // reduce — combine all elements into one
        double totalSalary = employees.stream()
                .mapToDouble(Employee::salary)
                .sum();
        System.out.println("  Total salary (sum): $" + totalSalary);

        // reduce with identity and accumulator
        Optional<String> allNames = employees.stream()
                .map(Employee::name)
                .reduce((a, b) -> a + ", " + b);
        System.out.println("  reduce (join): " + allNames.orElse(""));

        // findFirst, findAny
        Optional<Employee> firstEngineer = employees.stream()
                .filter(e -> e.department().equals("Engineering"))
                .findFirst();
        System.out.println("  findFirst engineer: " + firstEngineer.map(Employee::name).orElse("none"));

        // anyMatch, allMatch, noneMatch
        boolean anyHighEarner = employees.stream().anyMatch(e -> e.salary() > 100000);
        boolean allPositive = employees.stream().allMatch(e -> e.salary() > 0);
        System.out.println("  anyMatch(salary > 100k): " + anyHighEarner);
        System.out.println("  allMatch(salary > 0): " + allPositive);

        // min, max
        Optional<Employee> topEarner = employees.stream()
                .max(Comparator.comparingDouble(Employee::salary));
        System.out.println("  Top earner: " + topEarner.map(e -> e.name() + " $" + e.salary()).orElse("none"));
        System.out.println();

        // =========================================================
        // 4. COLLECTORS (advanced)
        // =========================================================
        System.out.println("--- 4. Collectors ---");

        // groupingBy — group elements by a classifier
        Map<String, List<Employee>> byDept = employees.stream()
                .collect(Collectors.groupingBy(Employee::department));
        System.out.println("  groupingBy department:");
        byDept.forEach((dept, emps) -> System.out.println("    " + dept + ": " +
                emps.stream().map(Employee::name).collect(Collectors.joining(", "))));

        // groupingBy with downstream collector
        Map<String, Double> avgSalaryByDept = employees.stream()
                .collect(Collectors.groupingBy(
                        Employee::department,
                        Collectors.averagingDouble(Employee::salary)
                ));
        System.out.println("  Average salary by dept: " + avgSalaryByDept);

        // groupingBy + counting
        Map<String, Long> countByDept = employees.stream()
                .collect(Collectors.groupingBy(Employee::department, Collectors.counting()));
        System.out.println("  Count by dept: " + countByDept);

        // partitioningBy — split into two groups (true/false)
        Map<Boolean, List<Employee>> partitioned = employees.stream()
                .collect(Collectors.partitioningBy(e -> e.salary() > 80000));
        System.out.println("  Partition (salary > 80k):");
        System.out.println("    High: " + partitioned.get(true).stream().map(Employee::name).toList());
        System.out.println("    Low:  " + partitioned.get(false).stream().map(Employee::name).toList());

        // joining
        String nameString = employees.stream()
                .map(Employee::name)
                .collect(Collectors.joining(", ", "[", "]"));
        System.out.println("  joining: " + nameString);

        // summarizingDouble — get count, sum, min, avg, max in one pass
        DoubleSummaryStatistics stats = employees.stream()
                .collect(Collectors.summarizingDouble(Employee::salary));
        System.out.println("  Salary stats: " + stats);

        // toMap
        Map<String, Double> nameToSalary = employees.stream()
                .collect(Collectors.toMap(Employee::name, Employee::salary));
        System.out.println("  toMap: " + nameToSalary);
        System.out.println();

        // =========================================================
        // 5. REDUCE AND FOLD
        // =========================================================
        System.out.println("--- 5. Reduce ---");

        // Three forms of reduce:
        // 1. reduce(BinaryOperator) -> Optional
        Optional<Integer> sum1 = List.of(1, 2, 3, 4, 5).stream().reduce(Integer::sum);
        System.out.println("  reduce(op): " + sum1.orElse(0));

        // 2. reduce(identity, BinaryOperator) -> T
        int sum2 = List.of(1, 2, 3, 4, 5).stream().reduce(0, Integer::sum);
        System.out.println("  reduce(identity, op): " + sum2);

        // 3. reduce(identity, accumulator, combiner) — for parallel streams
        int sum3 = List.of(1, 2, 3, 4, 5).parallelStream()
                .reduce(0, Integer::sum, Integer::sum);
        System.out.println("  reduce(identity, accum, combiner): " + sum3);
        System.out.println();

        // =========================================================
        // 6. PARALLEL STREAMS
        // =========================================================
        System.out.println("--- 6. Parallel Streams ---");

        // parallelStream() distributes work across ForkJoinPool threads
        long start = System.currentTimeMillis();
        List.of(1, 2, 3, 4, 5).parallelStream()
                .map(n -> {
                    try { Thread.sleep(100); } catch (InterruptedException e) { }
                    return n * n;
                })
                .toList();
        long parallelTime = System.currentTimeMillis() - start;

        start = System.currentTimeMillis();
        List.of(1, 2, 3, 4, 5).stream()
                .map(n -> {
                    try { Thread.sleep(100); } catch (InterruptedException e) { }
                    return n * n;
                })
                .toList();
        long sequentialTime = System.currentTimeMillis() - start;

        System.out.println("  Sequential time: ~" + sequentialTime + "ms");
        System.out.println("  Parallel time:   ~" + parallelTime + "ms");
        System.out.println("  (Parallel is faster because sleep() runs concurrently)");
        System.out.println();

        // =========================================================
        // 7. CUSTOM COLLECTOR
        // =========================================================
        System.out.println("--- 7. Custom Collector ---");

        String result = employees.stream()
                .map(Employee::name)
                .collect(Collector.of(
                        () -> new StringJoiner(", ", "{ ", " }"),  // supplier
                        StringJoiner::add,                          // accumulator
                        StringJoiner::merge,                        // combiner (for parallel)
                        StringJoiner::toString                      // finisher
                ));
        System.out.println("  Custom collector: " + result);
        System.out.println();

        // =========================================================
        // 8. STREAM LAZINESS (Proof)
        // =========================================================
        // Intermediate operations are NOT executed until a terminal operation runs.
        // This is critical to understand — streams do NOT process eagerly.
        System.out.println("--- 8. Stream Laziness (Proof) ---");

        System.out.println("  Creating stream with peek (no terminal op):");
        var lazyStream = List.of("A", "B", "C", "D", "E").stream()
                .peek(s -> System.out.println("    [peek] " + s)) // Nothing prints!
                .filter(s -> !s.equals("C"))
                .map(String::toLowerCase);
        System.out.println("  (Nothing printed above — no terminal operation yet!)");

        System.out.println("  Now calling findFirst() — only processes until first match:");
        String firstResult = lazyStream.findFirst().orElse("none");
        System.out.println("  Result: " + firstResult);
        System.out.println("  (Only 'A' was peeked — short-circuit stopped after first match!)");

        // Streams cannot be reused
        System.out.println("\n  Stream reuse:");
        var usedStream = List.of(1, 2, 3).stream();
        usedStream.count(); // Terminal op — stream consumed
        try {
            usedStream.count(); // Second terminal op on same stream
        } catch (IllegalStateException e) {
            System.out.println("  IllegalStateException: stream has already been consumed!");
        }
        System.out.println();

        // =========================================================
        // 9. mapMulti (Java 16+) — Replacement for filter+map
        // =========================================================
        System.out.println("--- 9. mapMulti (Java 16+) ---");

        // mapMulti is like flatMap but uses an imperative approach with Consumer
        // Useful when the mapping is conditional or produces 0/1/many elements
        List<Object> mixed = List.of(1, "hello", 2.5, "world", 42, true);

        List<String> stringsOnly = mixed.stream()
                .<String>mapMulti((element, consumer) -> {
                    if (element instanceof String s) {
                        consumer.accept(s.toUpperCase());
                    }
                })
                .toList();
        System.out.println("  Strings from mixed list: " + stringsOnly);
        System.out.println();

        // =========================================================
        // 10. COMMON INTERVIEW PATTERNS
        // =========================================================
        System.out.println("--- 10. Common Interview Patterns ---");

        // Find second highest salary
        employees.stream()
                .mapToDouble(Employee::salary)
                .distinct()
                .sorted()
                .skip(employees.stream().mapToDouble(Employee::salary).distinct().count() - 2)
                .findFirst()
                .ifPresent(s -> System.out.println("  Second highest salary: $" + s));

        // Flatten nested collections
        List<List<String>> nestedNames = List.of(
                List.of("Alice", "Bob"),
                List.of("Charlie"),
                List.of("Diana", "Eve")
        );
        List<String> flat = nestedNames.stream()
                .flatMap(Collection::stream)
                .sorted()
                .toList();
        System.out.println("  Flattened & sorted: " + flat);

        // Frequency map using Collectors
        List<String> words = List.of("apple", "banana", "apple", "cherry", "banana", "apple");
        Map<String, Long> freq = words.stream()
                .collect(Collectors.groupingBy(w -> w, Collectors.counting()));
        System.out.println("  Word frequency: " + freq);

        // Most common word
        words.stream()
                .collect(Collectors.groupingBy(w -> w, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .ifPresent(e -> System.out.println("  Most common: " + e.getKey() + " (" + e.getValue() + "x)"));
    }
}
