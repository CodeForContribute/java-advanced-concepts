package com.advanced._16_solid;

import java.util.List;

/**
 * ============================================================
 * TOPIC: SOLID Principles
 * ============================================================
 *
 * SOLID is a set of five design principles that make software
 * designs more understandable, flexible, and maintainable.
 *
 *   S — Single Responsibility Principle
 *   O — Open/Closed Principle
 *   L — Liskov Substitution Principle
 *   I — Interface Segregation Principle
 *   D — Dependency Inversion Principle
 *
 * Each principle is shown with a BAD (violating) example
 * and a GOOD (following) example.
 * ============================================================
 */
public class SolidPrinciplesDemo {

    // =========================================================
    // S — SINGLE RESPONSIBILITY PRINCIPLE (SRP)
    // =========================================================
    // "A class should have only one reason to change."
    // Each class should do ONE thing and do it well.

    // BAD: This class has 3 responsibilities
    static class BadEmployee {
        String name;
        double salary;

        String generateReport() { return "Report for " + name; }  // Reporting concern
        void saveToDatabase() { /* DB logic */ }                    // Persistence concern
        void sendEmail() { /* Email logic */ }                      // Communication concern
    }

    // GOOD: Each responsibility in its own class
    record Employee(String name, double salary) {}

    static class EmployeeReporter {
        String generateReport(Employee emp) {
            return "Report for " + emp.name();
        }
    }

    static class EmployeeRepository {
        void save(Employee emp) { System.out.println("    Saved " + emp.name() + " to DB"); }
    }

    static class EmailService {
        void send(String to, String msg) { System.out.println("    Sent email to " + to); }
    }

    // =========================================================
    // O — OPEN/CLOSED PRINCIPLE (OCP)
    // =========================================================
    // "Open for extension, closed for modification."
    // Add new behavior without changing existing code.

    // BAD: Adding a new shape requires modifying this method
    static double badCalculateArea(String shapeType, double... dims) {
        return switch (shapeType) {
            case "circle" -> Math.PI * dims[0] * dims[0];
            case "rectangle" -> dims[0] * dims[1];
            // Adding "triangle" requires modifying this method!
            default -> throw new IllegalArgumentException("Unknown shape");
        };
    }

    // GOOD: New shapes extend the interface — no modification needed
    interface Shape {
        double area();
    }

    record Circle(double radius) implements Shape {
        @Override
        public double area() { return Math.PI * radius * radius; }
    }

    record Rectangle(double width, double height) implements Shape {
        @Override
        public double area() { return width * height; }
    }

    // Adding Triangle doesn't modify ANY existing code
    record Triangle(double base, double height) implements Shape {
        @Override
        public double area() { return 0.5 * base * height; }
    }

    // =========================================================
    // L — LISKOV SUBSTITUTION PRINCIPLE (LSP)
    // =========================================================
    // "Subtypes must be substitutable for their base types."
    // If code works with a base class, it should work with any subclass.

    // BAD: Square violates LSP — changing width also changes height
    static class BadRectangle {
        protected int width, height;
        void setWidth(int w) { width = w; }
        void setHeight(int h) { height = h; }
        int area() { return width * height; }
    }

    static class BadSquare extends BadRectangle {
        @Override
        void setWidth(int w) { width = w; height = w; } // Breaks expectations!
        @Override
        void setHeight(int h) { width = h; height = h; }
    }

    // GOOD: Use separate types or immutable shapes
    // (The Shape interface above already does this correctly — Circle and Rectangle
    //  are independent, not trying to inherit from each other)

    // =========================================================
    // I — INTERFACE SEGREGATION PRINCIPLE (ISP)
    // =========================================================
    // "Clients should not be forced to depend on methods they don't use."
    // Prefer small, focused interfaces over large, monolithic ones.

    // BAD: One fat interface forces classes to implement irrelevant methods
    interface BadWorker {
        void work();
        void eat();      // Robots don't eat!
        void sleep();    // Robots don't sleep!
    }

    // GOOD: Split into focused interfaces
    interface Workable { void work(); }
    interface Eatable { void eat(); }
    interface Sleepable { void sleep(); }

    // Human implements all three
    static class Human implements Workable, Eatable, Sleepable {
        @Override
        public void work() { System.out.println("    Human working"); }
        @Override
        public void eat() { System.out.println("    Human eating"); }
        @Override
        public void sleep() { System.out.println("    Human sleeping"); }
    }

    // Robot only implements what it needs
    static class Robot implements Workable {
        @Override
        public void work() { System.out.println("    Robot working"); }
        // No forced eat() or sleep()!
    }

    // =========================================================
    // D — DEPENDENCY INVERSION PRINCIPLE (DIP)
    // =========================================================
    // "High-level modules should not depend on low-level modules.
    //  Both should depend on abstractions."

    // BAD: High-level class depends on concrete low-level class
    static class MySQLDatabase {
        void save(String data) { System.out.println("    MySQL: saved " + data); }
    }
    static class BadUserService {
        private final MySQLDatabase db = new MySQLDatabase(); // Tight coupling!
        void createUser(String name) { db.save(name); }
    }

    // GOOD: Both depend on an abstraction (interface)
    interface Database {
        void save(String data);
    }

    static class MySQLDB implements Database {
        @Override
        public void save(String data) { System.out.println("    MySQL: saved " + data); }
    }

    static class PostgresDB implements Database {
        @Override
        public void save(String data) { System.out.println("    Postgres: saved " + data); }
    }

    // High-level class depends on abstraction, not implementation
    static class UserService {
        private final Database db; // Depends on interface!

        UserService(Database db) { // Injected via constructor
            this.db = db;
        }

        void createUser(String name) {
            db.save(name);
        }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  SOLID PRINCIPLES");
        System.out.println("====================================\n");

        // S — Single Responsibility
        System.out.println("--- S: Single Responsibility ---");
        Employee emp = new Employee("Alice", 90000);
        System.out.println("  " + new EmployeeReporter().generateReport(emp));
        new EmployeeRepository().save(emp);
        new EmailService().send("alice@co.com", "Welcome!");
        System.out.println();

        // O — Open/Closed
        System.out.println("--- O: Open/Closed ---");
        List<Shape> shapes = List.of(new Circle(5), new Rectangle(4, 6), new Triangle(3, 8));
        for (Shape s : shapes) {
            System.out.printf("  %s: area = %.2f%n", s.getClass().getSimpleName(), s.area());
        }
        System.out.println();

        // L — Liskov Substitution
        System.out.println("--- L: Liskov Substitution ---");
        BadRectangle rect = new BadRectangle();
        rect.setWidth(5);
        rect.setHeight(10);
        System.out.println("  Rectangle area (5x10): " + rect.area()); // 50 ✓

        BadRectangle square = new BadSquare();
        square.setWidth(5);
        square.setHeight(10); // Oops! Also sets width to 10
        System.out.println("  Square area (set 5, then 10): " + square.area()); // 100, not 50! ✗
        System.out.println("  ^ LSP violated: Square behaves differently than Rectangle");
        System.out.println();

        // I — Interface Segregation
        System.out.println("--- I: Interface Segregation ---");
        new Human().work();
        new Human().eat();
        new Robot().work();
        // Robot doesn't need eat() or sleep() — clean!
        System.out.println();

        // D — Dependency Inversion
        System.out.println("--- D: Dependency Inversion ---");
        UserService mysqlService = new UserService(new MySQLDB());
        UserService pgService = new UserService(new PostgresDB());
        mysqlService.createUser("Bob");
        pgService.createUser("Charlie");
        System.out.println("  (Easy to swap databases — no code change in UserService!)");
        System.out.println();

        // =========================================================
        // TRADE-OFFS AND PRACTICAL NOTES
        // =========================================================
        System.out.println("--- Trade-offs ---");
        System.out.println("""
          SOLID is a guideline, not a law. Over-applying it leads to:

          SRP taken too far:
            - Classes with a single method (over-fragmentation)
            - Hard to navigate (10 classes where 1 would do)
            - Rule of thumb: "reason to change" = a stakeholder/concern

          OCP taken too far:
            - Premature abstraction — interfaces for things with one impl
            - "Hypothetical future requirement" trap
            - Rule of thumb: wait for the SECOND variant before abstracting

          LSP violations:
            - Often signal a broken 'is-a' relationship (Square is NOT a Rectangle in code)
            - Use composition ("has-a") or separate types when inheritance breaks

          ISP taken too far:
            - Dozens of single-method interfaces
            - Rule of thumb: interfaces should reflect client needs, not implementation

          DIP in practice:
            - Not every dependency needs an interface
            - 'new' is OK for value types, framework classes, stable APIs
            - Inject things that vary (strategies, I/O, time, randomness)

          The goal is MAINTAINABLE code — not SOLID compliance.
        """);
    }
}
