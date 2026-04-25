package com.advanced._15_design_patterns;

/**
 * ============================================================
 * DESIGN PATTERN: Singleton
 * ============================================================
 *
 * What: Ensures a class has exactly ONE instance and provides
 *       a global access point to it.
 *
 * When: Database connections, configuration managers, thread pools,
 *       logging — anything where multiple instances would be wasteful
 *       or problematic.
 *
 * Approaches shown:
 *   1. Eager initialization
 *   2. Lazy initialization (thread-safe with double-checked locking)
 *   3. Enum singleton (recommended by Joshua Bloch)
 * ============================================================
 */
public class SingletonDemo {

    // =========================================================
    // 1. EAGER INITIALIZATION
    // =========================================================
    // Instance created at class loading time. Simple and thread-safe.
    // Downside: instance created even if never used.

    static class EagerSingleton {
        private static final EagerSingleton INSTANCE = new EagerSingleton();

        private EagerSingleton() {} // Private constructor prevents external instantiation

        public static EagerSingleton getInstance() {
            return INSTANCE;
        }

        public void doSomething() {
            System.out.println("    EagerSingleton working!");
        }
    }

    // =========================================================
    // 2. LAZY INITIALIZATION (Double-Checked Locking)
    // =========================================================
    // Instance created only when first requested.
    // Uses volatile + synchronized for thread safety.

    static class LazySingleton {
        // volatile ensures the instance is fully constructed before being visible
        private static volatile LazySingleton instance;

        private LazySingleton() {}

        public static LazySingleton getInstance() {
            if (instance == null) {                 // First check (no lock)
                synchronized (LazySingleton.class) {
                    if (instance == null) {         // Second check (with lock)
                        instance = new LazySingleton();
                    }
                }
            }
            return instance;
        }

        public void doSomething() {
            System.out.println("    LazySingleton working!");
        }
    }

    // =========================================================
    // 3. ENUM SINGLETON (Recommended)
    // =========================================================
    // The simplest and safest approach:
    //   - Thread-safe by default
    //   - Serialization-safe (no duplicate instances)
    //   - Reflection-safe (can't create via reflection)

    enum DatabaseConnection {
        INSTANCE;

        private final String url = "jdbc:mysql://localhost:3306/mydb";

        public void query(String sql) {
            System.out.println("    [DB] Executing on " + url + ": " + sql);
        }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  SINGLETON PATTERN");
        System.out.println("====================================\n");

        System.out.println("--- 1. Eager Singleton ---");
        EagerSingleton e1 = EagerSingleton.getInstance();
        EagerSingleton e2 = EagerSingleton.getInstance();
        e1.doSomething();
        System.out.println("  Same instance? " + (e1 == e2));

        System.out.println("\n--- 2. Lazy Singleton ---");
        LazySingleton l1 = LazySingleton.getInstance();
        LazySingleton l2 = LazySingleton.getInstance();
        l1.doSomething();
        System.out.println("  Same instance? " + (l1 == l2));

        System.out.println("\n--- 3. Enum Singleton (Recommended) ---");
        DatabaseConnection.INSTANCE.query("SELECT * FROM users");
        System.out.println("  Same instance? " + (DatabaseConnection.INSTANCE == DatabaseConnection.INSTANCE));

        System.out.println("\n--- 4. Bill Pugh Singleton (Holder Pattern) ---");
        BillPughSingleton bp1 = BillPughSingleton.getInstance();
        BillPughSingleton bp2 = BillPughSingleton.getInstance();
        bp1.doSomething();
        System.out.println("  Same instance? " + (bp1 == bp2));

        System.out.println("\n--- 5. Reflection Attack Demo ---");
        // Reflection can break Eager/Lazy singletons!
        // (Enum singletons are immune to this attack)
        try {
            java.lang.reflect.Constructor<EagerSingleton> constructor =
                    EagerSingleton.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            EagerSingleton rogue = constructor.newInstance();
            System.out.println("  Singleton: " + System.identityHashCode(e1));
            System.out.println("  Rogue:     " + System.identityHashCode(rogue));
            System.out.println("  Same instance? " + (e1 == rogue));
            System.out.println("  ^ BROKEN! Reflection created a second instance!");
            System.out.println("  This is why Enum singleton is the safest approach.");
        } catch (Exception ex) {
            System.out.println("  " + ex.getMessage());
        }

        System.out.println("\n--- 6. Comparison ---");
        System.out.println("""
          ┌──────────────────┬────────┬────────┬──────────┬──────────────┐
          │ Approach         │ Lazy?  │ Thread │ Reflect- │ Serializ-    │
          │                  │        │ Safe?  │ Safe?    │ ation Safe?  │
          ├──────────────────┼────────┼────────┼──────────┼──────────────┤
          │ Eager            │ No     │ Yes    │ No       │ No           │
          │ Double-Checked   │ Yes    │ Yes    │ No       │ No           │
          │ Bill Pugh/Holder │ Yes    │ Yes    │ No       │ No           │
          │ Enum (best)      │ No     │ Yes    │ Yes      │ Yes          │
          └──────────────────┴────────┴────────┴──────────┴──────────────┘

          Recommendation: Use Enum singleton unless you need lazy init AND
          the object is expensive to create. In that case, use Bill Pugh.
        """);
    }

    // =========================================================
    // 4. BILL PUGH SINGLETON (Initialization-on-Demand Holder)
    // =========================================================
    // Uses a static inner class. The inner class is not loaded until
    // getInstance() is called, making it lazy AND thread-safe
    // without synchronized.
    // This works because the JVM guarantees that static class
    // initialization is thread-safe (JLS 12.4.2).

    static class BillPughSingleton {
        private BillPughSingleton() {}

        // Inner class is NOT loaded until getInstance() is called
        private static class Holder {
            private static final BillPughSingleton INSTANCE = new BillPughSingleton();
        }

        public static BillPughSingleton getInstance() {
            return Holder.INSTANCE; // Triggers Holder class loading (thread-safe)
        }

        public void doSomething() {
            System.out.println("    BillPughSingleton working!");
        }
    }
}
