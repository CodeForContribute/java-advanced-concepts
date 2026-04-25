package com.advanced._15_design_patterns;

import java.util.*;

/**
 * ============================================================
 * PATTERN: Adapter (Structural)
 * ============================================================
 *
 * INTENT:
 *   Convert the interface of a class into another interface clients expect.
 *   Let classes work together that couldn't otherwise because of incompatible
 *   APIs.
 *
 * TWO FLAVORS:
 *   OBJECT ADAPTER (composition) — adapter HAS-A adaptee. Flexible; works
 *                                   with any subclass. THIS IS THE DEFAULT.
 *   CLASS ADAPTER (inheritance)  — adapter IS-A adaptee. Possible in Java
 *                                   only when there's one class to adapt and
 *                                   one interface to implement. Rarely used.
 *
 * WHERE YOU'VE SEEN IT IN JAVA:
 *   - java.util.Arrays.asList(T...) returns a List VIEW over a T[] (adapter).
 *   - java.io.InputStreamReader adapts InputStream (bytes) to Reader (chars).
 *   - java.util.Collections.enumeration(Collection) adapts Iterator → Enumeration.
 *   - Spring MVC HandlerAdapter — adapts various controller types to one interface.
 *   - Driver shims (JDBC wrappers, logging-facade adapters like slf4j-over-log4j).
 *
 * ADAPTER vs FACADE:
 *   Adapter preserves the contract SHAPE — same operations, different interface.
 *   Facade SIMPLIFIES a complex subsystem with a new, narrower interface.
 *
 * ADAPTER vs DECORATOR:
 *   Adapter changes the INTERFACE. Decorator keeps the interface, adds BEHAVIOR.
 * ============================================================
 */
public class AdapterDemo {

    // =========================================================
    // Target interface that OUR code wants to use
    // =========================================================
    interface PaymentGateway {
        boolean charge(String customerId, long cents, String currency);
    }

    // =========================================================
    // Legacy third-party SDK with an incompatible API
    // =========================================================
    static final class LegacyStripeSdk {
        /** Only takes dollars as double, returns boolean "status". */
        public String chargeCard(String card, double dollars) {
            System.out.printf("  [stripe] charged %s $%.2f%n", card, dollars);
            return "OK";
        }
    }

    /** Another legacy SDK with yet another shape. */
    static final class LegacyPaypalSdk {
        public int pay(Map<String, Object> req) {
            System.out.println("  [paypal] " + req);
            return 0;                                          // 0 = success
        }
    }

    // =========================================================
    // OBJECT ADAPTERS — composition + translation
    // =========================================================
    static final class StripeAdapter implements PaymentGateway {
        private final LegacyStripeSdk stripe;
        StripeAdapter(LegacyStripeSdk stripe) { this.stripe = stripe; }

        @Override public boolean charge(String customerId, long cents, String currency) {
            if (!"USD".equals(currency))
                throw new IllegalArgumentException("Stripe here only does USD");
            double dollars = cents / 100.0;
            String status = stripe.chargeCard(customerId, dollars);
            return "OK".equals(status);
        }
    }

    static final class PaypalAdapter implements PaymentGateway {
        private final LegacyPaypalSdk paypal;
        PaypalAdapter(LegacyPaypalSdk paypal) { this.paypal = paypal; }

        @Override public boolean charge(String customerId, long cents, String currency) {
            int rc = paypal.pay(Map.of(
                    "payer", customerId,
                    "amount", cents,
                    "curr", currency));
            return rc == 0;
        }
    }

    // =========================================================
    // DEMO — our code only talks to PaymentGateway
    // =========================================================
    static void placeOrder(PaymentGateway gw, String user, long cents) {
        boolean ok = gw.charge(user, cents, "USD");
        System.out.println("  order " + (ok ? "placed" : "failed"));
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  ADAPTER");
        System.out.println("====================================\n");

        System.out.println("-- Stripe (legacy API adapted) --");
        placeOrder(new StripeAdapter(new LegacyStripeSdk()), "cus_123", 4999);

        System.out.println("\n-- PayPal (legacy API adapted) --");
        placeOrder(new PaypalAdapter(new LegacyPaypalSdk()), "user@ex.com", 4999);

        System.out.println("\n-- Arrays.asList as a built-in adapter --");
        String[] arr = {"a", "b", "c"};
        List<String> view = Arrays.asList(arr);               // adapter: array → List
        System.out.println("  " + view);

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Use adapter at the BOUNDARY with third-party/legacy code. Your
              core stays in your domain language; adapters absorb translation.
            - This is the pragmatic anti-corruption layer from DDD.
            - Writing a tiny adapter now is much cheaper than leaking a
              vendor's API shape through every layer of your code.
            """);
    }
}
