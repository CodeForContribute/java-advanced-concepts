package com.advanced._36_jpms;

import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReference;
import java.util.Optional;
import java.util.Set;

/**
 * ============================================================
 * TOPIC: Java Platform Module System (JPMS) — Java 9+
 * ============================================================
 *
 * THEORY:
 * -------
 * JPMS (Project Jigsaw) introduced strong encapsulation at the
 * module level. Before Java 9, all public types in all packages on
 * the classpath were accessible to everyone. JPMS lets you declare
 * WHAT your module exposes and WHAT it needs.
 *
 * KEY CONCEPTS:
 * ┌─────────────────┬──────────────────────────────────────────────────────┐
 * │ Directive        │ Meaning                                             │
 * ├─────────────────┼──────────────────────────────────────────────────────┤
 * │ module           │ Declares a named module                             │
 * │ requires         │ This module depends on another module               │
 * │ requires static  │ Compile-time only dependency (optional at runtime)  │
 * │ requires transitive│ Re-exports dependency to consumers               │
 * │ exports          │ Makes a package accessible to all other modules     │
 * │ exports ... to   │ Makes a package accessible only to named modules    │
 * │ opens            │ Opens a package to deep reflection (runtime only)   │
 * │ opens ... to     │ Opens a package to specific modules for reflection  │
 * │ uses             │ Declares this module consumes a service             │
 * │ provides ... with│ Declares this module provides a service impl        │
 * └─────────────────┴──────────────────────────────────────────────────────┘
 *
 * MODULE-INFO.JAVA (the module declaration file):
 * -----------------------------------------------
 * Every module has a module-info.java at its SOURCE ROOT (not in a package).
 *
 *   // File: src/module-info.java
 *   module com.myapp.core {
 *       requires java.sql;                    // needs JDBC module
 *       requires transitive java.logging;     // consumers also get java.logging
 *       exports com.myapp.core.api;           // public API for all
 *       exports com.myapp.core.spi to com.myapp.plugin;  // restricted export
 *       opens   com.myapp.core.model to com.fasterxml.jackson.databind;  // for reflection
 *       uses    com.myapp.core.spi.PaymentProvider;       // service consumer
 *       provides com.myapp.core.spi.PaymentProvider       // service provider
 *           with com.myapp.core.impl.StripePaymentProvider;
 *   }
 *
 * CLASSPATH vs MODULE PATH:
 *   --class-path / -cp    : old way, unnamed module, no encapsulation
 *   --module-path / -p    : new way, named modules, strong encapsulation
 *   Both can coexist for migration (automatic modules bridge the gap)
 *
 * MODULE TYPES:
 *   Named module          : has module-info.java, full JPMS features
 *   Automatic module      : JAR on module path WITHOUT module-info.java
 *                           (module name derived from JAR filename)
 *   Unnamed module        : Everything on the classpath (backward compat)
 *
 * JDK IS NOW MODULAR:
 *   java --list-modules   : shows ~70+ built-in JDK modules
 *   java.base is always available (implicitly required by all modules)
 *   java.sql, java.logging, java.xml etc. must be declared explicitly
 *
 * Key concepts covered:
 *   1. Viewing the JDK's own module system at runtime
 *   2. Inspecting module descriptors via reflection
 *   3. Module layer and boot layer
 *   4. Module system APIs
 *   5. Annotated module-info.java examples (all directives)
 *   6. Service Loader pattern (uses / provides)
 *   7. Open modules vs normal modules
 *   8. Migration strategies
 * ============================================================
 */
public class JPMSDemo {

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  JAVA PLATFORM MODULE SYSTEM (JPMS)");
        System.out.println("====================================\n");

        demo1_inspectCurrentModule();
        demo2_jdkModules();
        demo3_moduleDescriptorAPI();
        demo4_serviceLoader();
        demo5_moduleInfoExamples();
        demo6_migrationStrategies();
    }

    // =========================================================
    // 1. INSPECT THE CURRENT MODULE AT RUNTIME
    // =========================================================
    static void demo1_inspectCurrentModule() {
        System.out.println("--- 1. Current Module at Runtime ---");

        // Every class belongs to a module. This project runs on the classpath
        // (unnamed module), but we can still inspect via the Module API.
        Module currentModule = JPMSDemo.class.getModule();

        System.out.println("  Module name   : " + currentModule.getName());
        System.out.println("  Is named?     : " + currentModule.isNamed());
        // Unnamed module = running on classpath (not module path)
        System.out.println("  Is open?      : " + currentModule.isOpen("com.advanced._36_jpms"));

        // Check java.base — always available
        Module javaBase = Object.class.getModule();
        System.out.println("\n  java.base module:");
        System.out.println("    Name  : " + javaBase.getName());
        System.out.println("    Named?: " + javaBase.isNamed());
        System.out.println("    Exports java.lang?: "
            + javaBase.getDescriptor().exports().stream()
                .anyMatch(e -> e.source().equals("java.lang") && !e.isQualified()));
        System.out.println();
    }

    // =========================================================
    // 2. INSPECT JDK MODULES VIA ModuleFinder + ModuleLayer
    // =========================================================
    static void demo2_jdkModules() {
        System.out.println("--- 2. JDK Module Inventory ---");

        // ModuleLayer.boot() is the layer containing all platform modules
        ModuleLayer bootLayer = ModuleLayer.boot();

        // Show first 10 JDK modules sorted
        System.out.println("  First 10 JDK modules (sorted):");
        bootLayer.modules().stream()
            .map(Module::getName)
            .sorted()
            .limit(10)
            .forEach(name -> System.out.println("    " + name));

        long total = bootLayer.modules().stream().count();
        System.out.println("  ... (" + total + " total JDK modules)");
        System.out.println();

        // Find a specific module
        Optional<Module> sqlModule = bootLayer.findModule("java.sql");
        sqlModule.ifPresent(m -> {
            System.out.println("  java.sql module found:");
            System.out.println("    Packages exported: "
                + m.getDescriptor().exports().stream()
                    .filter(e -> !e.isQualified())
                    .map(ModuleDescriptor.Exports::source)
                    .toList());
        });
        System.out.println();
    }

    // =========================================================
    // 3. MODULE DESCRIPTOR API
    // =========================================================
    static void demo3_moduleDescriptorAPI() {
        System.out.println("--- 3. Module Descriptor API ---");

        // Examine java.logging module descriptor
        ModuleLayer.boot().findModule("java.logging").ifPresent(module -> {
            ModuleDescriptor desc = module.getDescriptor();

            System.out.println("  Module: " + desc.name());
            System.out.println("  Version: " + desc.version().map(Object::toString).orElse("(none)"));

            System.out.println("  Requires (first 5):");
            desc.requires().stream()
                .limit(5)
                .forEach(r -> {
                    String mods = r.modifiers().isEmpty() ? "" : " " + r.modifiers();
                    System.out.println("    requires" + mods + " " + r.name());
                });

            System.out.println("  Exports:");
            desc.exports().stream()
                .filter(e -> !e.isQualified())
                .forEach(e -> System.out.println("    exports " + e.source()));

            System.out.println("  Qualified exports (first 3):");
            desc.exports().stream()
                .filter(ModuleDescriptor.Exports::isQualified)
                .limit(3)
                .forEach(e -> System.out.println("    exports " + e.source() + " to " + e.targets()));
        });
        System.out.println();
    }

    // =========================================================
    // 4. SERVICE LOADER PATTERN (uses / provides)
    // =========================================================
    // ServiceLoader is the runtime mechanism backing the 'uses'/'provides'
    // directives. It decouples API from implementation.

    // Service interface (would live in an API module)
    interface Logger {
        void log(String message);
        String name();
    }

    // Implementation 1 (would live in impl module A)
    static class ConsoleLogger implements Logger {
        @Override public void log(String message) { System.out.println("  [CONSOLE] " + message); }
        @Override public String name() { return "ConsoleLogger"; }
    }

    // Implementation 2 (would live in impl module B)
    static class PrefixLogger implements Logger {
        private final String prefix;
        PrefixLogger(String prefix) { this.prefix = prefix; }
        @Override public void log(String message) { System.out.println("  [" + prefix + "] " + message); }
        @Override public String name() { return "PrefixLogger[" + prefix + "]"; }
    }

    static void demo4_serviceLoader() {
        System.out.println("--- 4. Service Loader Pattern ---");
        System.out.println();

        // In a modular project, module-info.java would declare:
        //
        // In the API module:
        //   module com.myapp.api {
        //       exports com.myapp.api;
        //   }
        //
        // In the consumer module:
        //   module com.myapp.app {
        //       requires com.myapp.api;
        //       uses com.myapp.api.Logger;   // tells JVM this module needs a Logger impl
        //   }
        //
        // In an implementation module:
        //   module com.myapp.console {
        //       requires com.myapp.api;
        //       provides com.myapp.api.Logger
        //           with com.myapp.console.ConsoleLogger;
        //   }
        //
        // At runtime, ServiceLoader discovers all providers on the module path:
        //   ServiceLoader<Logger> loader = ServiceLoader.load(Logger.class);
        //   loader.forEach(l -> l.log("Hello"));

        // Demonstrating the ServiceLoader API directly (without module config):
        System.out.println("  ServiceLoader discovers implementations at runtime.");
        System.out.println("  Requires META-INF/services or module-info provides directive.");
        System.out.println();

        // Simulating what ServiceLoader does conceptually:
        java.util.ServiceLoader<java.nio.file.spi.FileSystemProvider> fsLoader =
            java.util.ServiceLoader.load(java.nio.file.spi.FileSystemProvider.class);

        System.out.println("  Built-in FileSystemProviders (discovered by ServiceLoader):");
        fsLoader.stream()
            .map(java.util.ServiceLoader.Provider::get)
            .forEach(p -> System.out.println("    " + p.getScheme() + " -> " + p.getClass().getName()));
        System.out.println();
    }

    // =========================================================
    // 5. ANNOTATED MODULE-INFO.JAVA EXAMPLES
    // =========================================================
    static void demo5_moduleInfoExamples() {
        System.out.println("--- 5. module-info.java Reference ---");
        System.out.println();

        String example = """
            // ---- COMPREHENSIVE module-info.java EXAMPLE ----

            // 1. SIMPLE MODULE — minimal declaration
            module com.myapp.util {
                // implicitly: requires java.base
            }

            // 2. MODULE WITH DEPENDENCIES AND EXPORTS
            module com.myapp.core {
                // --- requires ---
                requires java.sql;                        // needs JDBC
                requires java.logging;                    // needs java.util.logging
                requires static java.annotation;          // compile-only, optional at runtime
                requires transitive com.myapp.util;       // consumers of 'core' also get 'util'
                                                          // (transitive = re-exported dependency)

                // --- exports ---
                exports com.myapp.core.api;               // public API accessible to ALL modules
                exports com.myapp.core.spi
                    to com.myapp.plugin, com.myapp.test;  // restricted: only these modules can use it

                // --- opens (for deep reflection) ---
                opens com.myapp.core.model;               // open to ALL (e.g., any serialization lib)
                opens com.myapp.core.internal
                    to com.fasterxml.jackson.databind;    // only Jackson can reflect into this package

                // --- service consumer ---
                uses com.myapp.core.spi.PaymentProvider;  // declares intent to load PaymentProvider impls

                // --- service provider ---
                provides com.myapp.core.spi.PaymentProvider
                    with com.myapp.core.impl.StripeProvider,
                         com.myapp.core.impl.PayPalProvider;
            }

            // 3. OPEN MODULE — all packages open to reflection (migration-friendly)
            open module com.myapp.legacy {
                requires java.sql;
                exports com.myapp.legacy.api;
                // All packages in this module are open for deep reflection
                // (equivalent to 'opens' on every package)
            }
            """;

        System.out.println(example);
    }

    // =========================================================
    // 6. MIGRATION STRATEGIES
    // =========================================================
    static void demo6_migrationStrategies() {
        System.out.println("--- 6. Migration Strategies ---");
        System.out.println();

        System.out.println("""
            CLASSPATH (Legacy) vs MODULE PATH (JPMS):
            ┌─────────────────────────┬──────────────────────────────────────┐
            │ Classpath               │ Module Path                          │
            ├─────────────────────────┼──────────────────────────────────────┤
            │ No encapsulation        │ Strong encapsulation                 │
            │ All publics accessible  │ Only exported packages accessible    │
            │ No dependency graph     │ Explicit requires declarations       │
            │ Classpath hell          │ Reliable configuration               │
            │ No versioning           │ Module versions possible             │
            └─────────────────────────┴──────────────────────────────────────┘

            MIGRATION PATHS:
            1. BOTTOM-UP: Modularize leaves of the dependency tree first.
               Libraries with no external deps → then add consumers.

            2. TOP-DOWN: Add module-info.java to your app; use --add-reads and
               --add-exports for non-modular library JARs on the module path
               (they become 'automatic modules').

            3. UNNAMED MODULE COMPATIBILITY:
               JARs on --class-path form the 'unnamed module'.
               Named modules CANNOT require the unnamed module.
               But unnamed module CAN access all named modules' exports.

            HELPFUL JVM FLAGS FOR MIGRATION:
              --add-opens  java.base/java.lang=ALL-UNNAMED
                  → Opens java.lang to all code (classpath); use for reflection
              --add-exports java.base/sun.misc=com.myapp
                  → Exports internal package to your module
              --add-reads  com.myapp=ALL-UNNAMED
                  → Lets your module read everything in the unnamed module
              --illegal-access=warn  (Java 11–16)
                  → Logs illegal reflective access instead of throwing
            """);
    }
}
