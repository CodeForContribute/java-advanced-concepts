package com.advanced._15_design_patterns;

/**
 * ============================================================
 * DESIGN PATTERN: Factory Method & Abstract Factory
 * ============================================================
 *
 * What: Delegates object creation to subclasses or factory methods,
 *       so client code doesn't need to know the concrete class.
 *
 * When: - You don't know the exact type of object needed until runtime
 *       - You want to centralize and encapsulate creation logic
 *       - You want to return different implementations based on input
 * ============================================================
 */
public class FactoryDemo {

    // =========================================================
    // 1. SIMPLE FACTORY (Static Factory Method)
    // =========================================================

    interface Notification {
        void send(String message);
    }

    static class EmailNotification implements Notification {
        @Override
        public void send(String message) {
            System.out.println("    [EMAIL] " + message);
        }
    }

    static class SMSNotification implements Notification {
        @Override
        public void send(String message) {
            System.out.println("    [SMS] " + message);
        }
    }

    static class PushNotification implements Notification {
        @Override
        public void send(String message) {
            System.out.println("    [PUSH] " + message);
        }
    }

    // Factory method — client doesn't need to know concrete classes
    static Notification createNotification(String type) {
        return switch (type.toUpperCase()) {
            case "EMAIL" -> new EmailNotification();
            case "SMS" -> new SMSNotification();
            case "PUSH" -> new PushNotification();
            default -> throw new IllegalArgumentException("Unknown type: " + type);
        };
    }

    // =========================================================
    // 2. ABSTRACT FACTORY
    // =========================================================
    // Creates families of related objects without specifying concrete classes.

    interface Button {
        void render();
    }

    interface TextField {
        void render();
    }

    // Family 1: Light theme
    static class LightButton implements Button {
        @Override
        public void render() { System.out.println("    [Light Button] rendered"); }
    }

    static class LightTextField implements TextField {
        @Override
        public void render() { System.out.println("    [Light TextField] rendered"); }
    }

    // Family 2: Dark theme
    static class DarkButton implements Button {
        @Override
        public void render() { System.out.println("    [Dark Button] rendered"); }
    }

    static class DarkTextField implements TextField {
        @Override
        public void render() { System.out.println("    [Dark TextField] rendered"); }
    }

    // Abstract factory interface
    interface UIFactory {
        Button createButton();
        TextField createTextField();
    }

    static class LightThemeFactory implements UIFactory {
        @Override
        public Button createButton() { return new LightButton(); }
        @Override
        public TextField createTextField() { return new LightTextField(); }
    }

    static class DarkThemeFactory implements UIFactory {
        @Override
        public Button createButton() { return new DarkButton(); }
        @Override
        public TextField createTextField() { return new DarkTextField(); }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  FACTORY PATTERN");
        System.out.println("====================================\n");

        // Simple Factory
        System.out.println("--- 1. Simple Factory ---");
        Notification email = createNotification("email");
        Notification sms = createNotification("sms");
        Notification push = createNotification("push");
        email.send("Welcome aboard!");
        sms.send("Your OTP is 1234");
        push.send("You have a new message");

        // Abstract Factory
        System.out.println("\n--- 2. Abstract Factory ---");
        UIFactory lightFactory = new LightThemeFactory();
        UIFactory darkFactory = new DarkThemeFactory();

        System.out.println("  Light theme:");
        lightFactory.createButton().render();
        lightFactory.createTextField().render();

        System.out.println("  Dark theme:");
        darkFactory.createButton().render();
        darkFactory.createTextField().render();

        System.out.println();
        System.out.println("--- 3. Factory Variants ---");
        System.out.println("""
          SIMPLE FACTORY (shown above):
            - A single method decides which class to instantiate
            - Not a GoF pattern, but widely used
            - Downside: adding a new type means modifying the factory (OCP violation)

          FACTORY METHOD (GoF):
            - Abstract method in a base class, overridden by subclasses
            - Each subclass decides which concrete class to create
            - Example: Collection.iterator() — each collection returns its own iterator

          ABSTRACT FACTORY (shown above):
            - Creates FAMILIES of related objects
            - Use when products must be used together (e.g., UI widgets for one theme)
            - Swapping the factory swaps the entire family at once

          STATIC FACTORY METHOD (Effective Java, Item 1):
            - A static method that returns an instance
            - Advantages over constructors:
                1. Descriptive names (Color.fromRGB vs new Color(r,g,b))
                2. Not required to return a NEW instance — enables caching
                3. Can return a SUBTYPE (Collections.unmodifiableList)
                4. Can return different types based on parameters
            - Examples: List.of(), Optional.of(), Integer.valueOf(), LocalDate.of()
        """);
    }
}
