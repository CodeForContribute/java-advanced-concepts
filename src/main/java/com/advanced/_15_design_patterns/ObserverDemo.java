package com.advanced._15_design_patterns;

import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * DESIGN PATTERN: Observer (Publish-Subscribe)
 * ============================================================
 *
 * What: Defines a one-to-many dependency between objects. When one
 *       object (subject) changes state, all its dependents (observers)
 *       are notified automatically.
 *
 * When: - Event handling systems
 *       - GUI frameworks (button click listeners)
 *       - Notification systems
 *       - Reactive programming foundations
 * ============================================================
 */
public class ObserverDemo {

    // =========================================================
    // OBSERVER INTERFACES
    // =========================================================

    @FunctionalInterface
    interface Observer<T> {
        void update(T event);
    }

    interface EventPublisher<T> {
        void subscribe(Observer<T> observer);
        void unsubscribe(Observer<T> observer);
        void publish(T event);
    }

    // =========================================================
    // CONCRETE IMPLEMENTATION
    // =========================================================

    // Event types
    record StockPrice(String symbol, double price) {}

    // The Subject — publishes events to observers
    static class StockExchange implements EventPublisher<StockPrice> {
        private final List<Observer<StockPrice>> observers = new ArrayList<>();

        @Override
        public void subscribe(Observer<StockPrice> observer) {
            observers.add(observer);
        }

        @Override
        public void unsubscribe(Observer<StockPrice> observer) {
            observers.remove(observer);
        }

        @Override
        public void publish(StockPrice event) {
            // Notify all observers
            observers.forEach(obs -> obs.update(event));
        }

        // Business method that triggers notifications
        void updatePrice(String symbol, double price) {
            System.out.println("  [Exchange] " + symbol + " -> $" + price);
            publish(new StockPrice(symbol, price));
        }
    }

    // Concrete Observer 1
    static class TradingBot implements Observer<StockPrice> {
        private final String name;

        TradingBot(String name) { this.name = name; }

        @Override
        public void update(StockPrice event) {
            if (event.price() < 150) {
                System.out.println("    [" + name + "] BUY " + event.symbol() + " at $" + event.price());
            } else {
                System.out.println("    [" + name + "] HOLD " + event.symbol());
            }
        }
    }

    // Concrete Observer 2
    static class PriceLogger implements Observer<StockPrice> {
        @Override
        public void update(StockPrice event) {
            System.out.println("    [Logger] Recorded " + event.symbol() + " = $" + event.price());
        }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  OBSERVER PATTERN");
        System.out.println("====================================\n");

        StockExchange exchange = new StockExchange();

        // Subscribe observers
        TradingBot bot1 = new TradingBot("AggressiveBot");
        TradingBot bot2 = new TradingBot("ConservativeBot");
        PriceLogger logger = new PriceLogger();

        exchange.subscribe(bot1);
        exchange.subscribe(bot2);
        exchange.subscribe(logger);

        // Price changes notify all observers
        exchange.updatePrice("AAPL", 145.50);
        System.out.println();
        exchange.updatePrice("AAPL", 155.00);
        System.out.println();

        // Unsubscribe one observer
        System.out.println("  (Unsubscribing ConservativeBot)");
        exchange.unsubscribe(bot2);
        exchange.updatePrice("AAPL", 140.00);
        System.out.println();

        // Lambda as observer (since Observer is @FunctionalInterface)
        System.out.println("  (Adding lambda observer)");
        exchange.subscribe(event ->
                System.out.println("    [Lambda] Alert! " + event.symbol() + " is $" + event.price()));
        exchange.updatePrice("GOOGL", 2800.00);

        System.out.println();
        System.out.println("--- Observer Pattern Pitfalls ---");
        System.out.println("""
          1. MEMORY LEAKS — "lapsed listener" problem
             - Subject holds strong refs to observers → observers never GC'd
             - Fix: unsubscribe() in cleanup, or use WeakReference<Observer>

          2. NOTIFICATION ORDER — observers are notified in subscription order
             - Don't rely on ordering for correctness
             - One slow observer blocks the others (use async dispatch if needed)

          3. CONCURRENT MODIFICATION
             - If an observer unsubscribes during publish(), you get CME
             - Fix: iterate over a snapshot, or use CopyOnWriteArrayList

          4. EXCEPTION HANDLING
             - One observer throwing shouldn't break the others
             - Wrap update() calls in try/catch inside publish()

          REAL-WORLD EQUIVALENTS:
            - java.beans.PropertyChangeSupport (built into JDK)
            - Reactive Streams (Publisher/Subscriber — Java 9+)
            - Spring ApplicationEventPublisher
            - RxJava / Project Reactor (reactive extensions)
        """);
    }
}
