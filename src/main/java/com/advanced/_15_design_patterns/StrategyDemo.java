package com.advanced._15_design_patterns;

import java.util.List;

/**
 * ============================================================
 * DESIGN PATTERN: Strategy
 * ============================================================
 *
 * What: Defines a family of algorithms, encapsulates each one,
 *       and makes them interchangeable. The algorithm varies
 *       independently from clients that use it.
 *
 * When: - Multiple algorithms for the same task (sorting, compression)
 *       - You want to switch algorithms at runtime
 *       - You want to eliminate conditional statements (if/switch)
 * ============================================================
 */
public class StrategyDemo {

    // =========================================================
    // STRATEGY INTERFACE
    // =========================================================

    @FunctionalInterface
    interface PricingStrategy {
        double calculatePrice(double basePrice, int quantity);
    }

    // =========================================================
    // CONCRETE STRATEGIES
    // =========================================================

    static class RegularPricing implements PricingStrategy {
        @Override
        public double calculatePrice(double basePrice, int quantity) {
            return basePrice * quantity;
        }
    }

    static class BulkPricing implements PricingStrategy {
        @Override
        public double calculatePrice(double basePrice, int quantity) {
            double discount = quantity >= 100 ? 0.20 : quantity >= 50 ? 0.10 : 0;
            return basePrice * quantity * (1 - discount);
        }
    }

    static class PremiumPricing implements PricingStrategy {
        @Override
        public double calculatePrice(double basePrice, int quantity) {
            return basePrice * quantity * 1.15; // 15% premium for priority service
        }
    }

    // =========================================================
    // CONTEXT — Uses a strategy
    // =========================================================

    static class ShoppingCart {
        private final List<Item> items;
        private PricingStrategy strategy;

        record Item(String name, double price, int quantity) {}

        ShoppingCart(List<Item> items, PricingStrategy strategy) {
            this.items = items;
            this.strategy = strategy;
        }

        // Strategy can be changed at runtime
        void setStrategy(PricingStrategy strategy) {
            this.strategy = strategy;
        }

        double calculateTotal() {
            return items.stream()
                    .mapToDouble(item -> strategy.calculatePrice(item.price(), item.quantity()))
                    .sum();
        }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  STRATEGY PATTERN");
        System.out.println("====================================\n");

        var items = List.of(
                new ShoppingCart.Item("Widget", 10.0, 100),
                new ShoppingCart.Item("Gadget", 25.0, 50)
        );

        ShoppingCart cart = new ShoppingCart(items, new RegularPricing());

        System.out.println("  Regular pricing: $" + cart.calculateTotal());

        cart.setStrategy(new BulkPricing());
        System.out.println("  Bulk pricing:    $" + cart.calculateTotal());

        cart.setStrategy(new PremiumPricing());
        System.out.println("  Premium pricing: $" + cart.calculateTotal());

        // Lambda strategy — since PricingStrategy is a functional interface
        cart.setStrategy((price, qty) -> price * qty * 0.50); // 50% off!
        System.out.println("  Lambda (50% off): $" + cart.calculateTotal());
    }
}
