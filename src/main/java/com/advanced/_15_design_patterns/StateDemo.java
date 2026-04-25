package com.advanced._15_design_patterns;

/**
 * ============================================================
 * PATTERN: State (Behavioral)
 * ============================================================
 *
 * INTENT:
 *   An object's behavior depends on its state; replace explicit if/else
 *   state machines with polymorphic STATE objects. The object delegates all
 *   behavior to its current state, and transitions by swapping the state.
 *
 * SHAPE:
 *   Context { state; event() → state.event(this); transitionTo(next) }
 *   interface State { void event(Context ctx); }
 *
 * STATE vs STRATEGY:
 *   Mechanically similar (both swap a behavior object). Difference:
 *     Strategy — chosen BY THE CLIENT, usually stays fixed for the object's life.
 *     State    — owned BY THE OBJECT, changes as the object evolves.
 *
 * WHERE YOU'VE SEEN IT IN JAVA:
 *   - TCP connection lifecycle (LISTEN, SYN_SENT, ESTABLISHED, …).
 *   - Order workflow (CREATED → PAID → SHIPPED → DELIVERED → RETURNED).
 *   - JVM Thread state machine (NEW / RUNNABLE / BLOCKED / WAITING / TERMINATED).
 *   - Circuit breaker (CLOSED / OPEN / HALF_OPEN — see microservices module).
 *
 * WHEN TO USE:
 *   - Many methods, all starting with "if (state == X) ...".
 *   - State transitions themselves have rules you want to enforce centrally.
 *   - You want to add a NEW STATE without touching the 20 existing methods.
 *
 * HEAVY STATE MACHINES:
 *   For real workflows with parallel states, timers, compensations — use a
 *   workflow engine (Temporal, Flowable, Spring Statemachine) instead of
 *   rolling your own.
 * ============================================================
 */
public class StateDemo {

    // =========================================================
    // CONTEXT — what the outside world sees
    // =========================================================
    static final class Order {
        private OrderState state = new Created();
        private final String id;
        Order(String id) { this.id = id; }

        void pay()    { state.pay(this); }
        void ship()   { state.ship(this); }
        void deliver(){ state.deliver(this); }
        void cancel() { state.cancel(this); }

        void transitionTo(OrderState next) {
            System.out.printf("  %s: %s → %s%n",
                    id, state.getClass().getSimpleName(), next.getClass().getSimpleName());
            this.state = next;
        }

        String state() { return state.getClass().getSimpleName(); }
    }

    // =========================================================
    // STATE interface with DEFAULT "not allowed" responses
    // =========================================================
    interface OrderState {
        default void pay(Order o)     { reject("pay"); }
        default void ship(Order o)    { reject("ship"); }
        default void deliver(Order o) { reject("deliver"); }
        default void cancel(Order o)  { reject("cancel"); }
        default void reject(String op) {
            throw new IllegalStateException(op + " not allowed in " + getClass().getSimpleName());
        }
    }

    static final class Created implements OrderState {
        @Override public void pay(Order o)    { o.transitionTo(new Paid()); }
        @Override public void cancel(Order o) { o.transitionTo(new Cancelled()); }
    }

    static final class Paid implements OrderState {
        @Override public void ship(Order o)   { o.transitionTo(new Shipped()); }
        @Override public void cancel(Order o) { o.transitionTo(new Refunded()); }
    }

    static final class Shipped implements OrderState {
        @Override public void deliver(Order o) { o.transitionTo(new Delivered()); }
    }

    static final class Delivered implements OrderState {}     // terminal
    static final class Cancelled implements OrderState {}     // terminal
    static final class Refunded implements OrderState {}      // terminal

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  STATE");
        System.out.println("====================================\n");

        Order o = new Order("O-1");
        o.pay();                                               // Created → Paid
        o.ship();                                              // Paid → Shipped
        o.deliver();                                           // Shipped → Delivered

        try { o.cancel(); }                                    // not allowed in Delivered
        catch (IllegalStateException e) { System.out.println("  ✗ " + e.getMessage()); }

        System.out.println();
        Order o2 = new Order("O-2");
        o2.pay();
        o2.cancel();                                           // Paid → Refunded
        System.out.println("  final state: " + o2.state());

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Default "reject" in the interface gives you a closed state
              machine: any unhandled transition throws, instead of silently
              doing nothing.
            - Each state class captures WHAT'S LEGAL, not what's illegal —
              easier to reason about than exhaustive switch statements.
            - For persistence, store the state name as a column and re-hydrate
              the right State class on load.
            - Prefer enums + a transition TABLE if transitions are simple (no
              per-state behavior). Prefer classes when each state has methods.
            """);
    }
}
