package com.advanced._15_design_patterns;

/**
 * ============================================================
 * PATTERN: Template Method (Behavioral)
 * ============================================================
 *
 * INTENT:
 *   Define the SKELETON of an algorithm in a base class; let subclasses fill
 *   in specific steps without changing the algorithm's structure.
 *
 * SHAPE:
 *   abstract class X {
 *     final void run() {               // the TEMPLATE (usually final)
 *       step1();                       // concrete step
 *       doStep2();                     // hook — subclass implements
 *       step3();
 *     }
 *     protected abstract void doStep2();
 *   }
 *
 * WHERE YOU'VE SEEN IT IN JAVA:
 *   - InputStream / OutputStream (read/write are templates; subclasses override
 *     the primitive read(byte[]) or write(int)).
 *   - Spring's JdbcTemplate, RestTemplate, TransactionTemplate, KafkaTemplate.
 *   - Servlet HttpServlet.service() → doGet/doPost hooks.
 *   - java.util.AbstractList — you override get()/size() and inherit iterator,
 *     contains, indexOf, subList for free.
 *
 * TRADEOFFS:
 *   + Forces a consistent algorithm across variants.
 *   + Shared code lives in one place.
 *   − Inheritance-based — tight coupling. Consider STRATEGY if you want
 *     composition over inheritance or runtime-swappable behavior.
 *   − "Hollywood Principle": don't call us, we'll call you. Can be confusing
 *     for readers who expect to see the flow top-down.
 * ============================================================
 */
public class TemplateMethodDemo {

    /** Template: the order-processing algorithm is FIXED, details vary. */
    static abstract class OrderProcessor {

        /** The template — final so subclasses can't break the flow. */
        public final void process(Order o) {
            validate(o);
            charge(o);
            ship(o);
            if (sendReceipt()) sendReceipt(o);                 // hook with a default
        }

        protected void validate(Order o) {
            if (o.total() <= 0) throw new IllegalArgumentException("bad total");
        }

        protected abstract void charge(Order o);               // MUST override
        protected abstract void ship(Order o);                 // MUST override

        /** Hook: subclasses MAY override to skip the receipt step. */
        protected boolean sendReceipt() { return true; }

        private void sendReceipt(Order o) {
            System.out.println("  receipt emailed for order " + o.id());
        }
    }

    record Order(String id, double total) {}

    /** Concrete: physical goods — credit card + warehouse shipment. */
    static final class PhysicalOrderProcessor extends OrderProcessor {
        @Override protected void charge(Order o) {
            System.out.println("  [physical] charging card for $" + o.total());
        }
        @Override protected void ship(Order o) {
            System.out.println("  [physical] packing + shipping " + o.id());
        }
    }

    /** Concrete: digital goods — pay + email link; no physical shipment. */
    static final class DigitalOrderProcessor extends OrderProcessor {
        @Override protected void charge(Order o) {
            System.out.println("  [digital] charging card for $" + o.total());
        }
        @Override protected void ship(Order o) {
            System.out.println("  [digital] email download link for " + o.id());
        }
    }

    /** Concrete: internal free order — no charge, no receipt. */
    static final class FreeOrderProcessor extends OrderProcessor {
        @Override protected void charge(Order o) {
            System.out.println("  [free] skipped charge");
        }
        @Override protected void ship(Order o) {
            System.out.println("  [free] email download link for " + o.id());
        }
        @Override protected boolean sendReceipt() { return false; }   // HOOK override
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  TEMPLATE METHOD");
        System.out.println("====================================\n");

        OrderProcessor[] processors = {
                new PhysicalOrderProcessor(),
                new DigitalOrderProcessor(),
                new FreeOrderProcessor()
        };
        for (OrderProcessor p : processors) {
            System.out.println("-- " + p.getClass().getSimpleName() + " --");
            p.process(new Order("O-" + p.getClass().getSimpleName().charAt(0), 99.00));
            System.out.println();
        }

        System.out.println("""
            ──────────────────────────────────────────────────
            TALKING POINTS:
            - process() is FINAL so the order of steps is a guarantee, not
              a suggestion. Subclasses vary the PIECES, never the skeleton.
            - Mix with STRATEGY: the charge step could accept a PaymentStrategy
              instead of being overridable — more flexibility, less inheritance.
            - Spring's *Template classes are textbook examples; connections,
              transactions, error translation live in the template.
            """);
    }
}
