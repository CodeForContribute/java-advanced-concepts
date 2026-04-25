package com.advanced._19_classloading;

import java.lang.reflect.Method;

/**
 * ============================================================
 * TOPIC: Class Loading in Java
 * ============================================================
 *
 * What: The ClassLoader subsystem loads, links, and initializes
 *       classes at runtime. Java uses a delegation hierarchy:
 *
 *       Bootstrap ClassLoader (JDK core: java.lang, java.util, etc.)
 *           ↑ delegates to parent
 *       Platform ClassLoader (extension modules)
 *           ↑ delegates to parent
 *       Application ClassLoader (classpath — your code)
 *           ↑ delegates to parent
 *       Custom ClassLoaders (plugins, hot-reloading)
 *
 * Loading process:
 *   1. LOADING — reads .class bytecode into memory
 *   2. LINKING — verify bytecode, prepare static fields, resolve symbols
 *   3. INITIALIZATION — run static initializers and static blocks
 *
 * Why:  - Understanding helps debug ClassNotFoundException/NoClassDefFoundError
 *       - Custom classloaders enable plugin systems, hot-reloading
 *       - Used by app servers (Tomcat), OSGi, module systems
 *
 * Key concepts covered:
 *   1. ClassLoader hierarchy
 *   2. How class loading works
 *   3. Loading classes dynamically (Class.forName)
 *   4. Custom ClassLoader
 *   5. Common classloading errors
 * ============================================================
 */
public class ClassLoadingDemo {

    // Static initializer — runs when class is loaded
    static {
        System.out.println("  [Static Init] ClassLoadingDemo class initialized!");
    }

    // =========================================================
    // HELPER CLASSES
    // =========================================================

    static class LazyClass {
        static {
            System.out.println("    [Static Init] LazyClass initialized!");
        }

        static String getMessage() {
            return "Hello from LazyClass!";
        }
    }

    // =========================================================
    // CUSTOM CLASS LOADER
    // =========================================================
    // A simple custom ClassLoader that demonstrates the concept.
    // In practice, custom classloaders load bytecode from non-standard
    // sources (network, encrypted files, generated code).

    static class SimpleClassLoader extends ClassLoader {
        // Override findClass (not loadClass) to maintain delegation model
        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            System.out.println("    [CustomLoader] Attempting to find class: " + name);

            // In a real implementation, you would:
            // 1. Read bytecode from a custom source (network, file, etc.)
            // 2. Call defineClass() with the bytecode bytes
            // For this demo, we delegate to the parent
            throw new ClassNotFoundException(
                    "Custom loader demo — delegating to parent for: " + name);
        }

        @Override
        public Class<?> loadClass(String name) throws ClassNotFoundException {
            System.out.println("    [CustomLoader] loadClass called for: " + name);
            // First, check if the class has already been loaded
            Class<?> loadedClass = findLoadedClass(name);
            if (loadedClass != null) {
                System.out.println("    [CustomLoader] Already loaded: " + name);
                return loadedClass;
            }
            // Delegate to parent (standard behavior)
            return super.loadClass(name);
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  CLASS LOADING IN JAVA");
        System.out.println("====================================\n");

        // =========================================================
        // 1. CLASSLOADER HIERARCHY
        // =========================================================
        System.out.println("--- 1. ClassLoader Hierarchy ---");

        // Your application's classloader
        ClassLoader appLoader = ClassLoadingDemo.class.getClassLoader();
        System.out.println("  App ClassLoader: " + appLoader);

        // Platform classloader (parent of app classloader)
        ClassLoader platformLoader = appLoader.getParent();
        System.out.println("  Platform ClassLoader: " + platformLoader);

        // Bootstrap classloader (parent of platform) — returns null in Java
        ClassLoader bootstrapLoader = platformLoader.getParent();
        System.out.println("  Bootstrap ClassLoader: " + bootstrapLoader + " (null = native code)");

        // Core JDK classes are loaded by bootstrap
        System.out.println("  String's loader: " + String.class.getClassLoader() + " (bootstrap)");
        System.out.println("  This class's loader: " + ClassLoadingDemo.class.getClassLoader());
        System.out.println();

        // =========================================================
        // 2. LAZY CLASS INITIALIZATION
        // =========================================================
        System.out.println("--- 2. Lazy Class Initialization ---");
        System.out.println("  LazyClass is NOT yet initialized...");

        // Class.forName() loads AND initializes the class
        System.out.println("  Calling Class.forName():");
        Class<?> clazz = Class.forName(
                "com.advanced._19_classloading.ClassLoadingDemo$LazyClass");
        System.out.println("  Class loaded: " + clazz.getSimpleName());

        // Note: Just referencing LazyClass.class would NOT trigger static init!
        // Class.forName() does trigger it (with default initialize=true)

        // You can also load WITHOUT initializing:
        // Class.forName("ClassName", false, classLoader);
        System.out.println();

        // =========================================================
        // 3. DYNAMIC CLASS LOADING
        // =========================================================
        System.out.println("--- 3. Dynamic Class Loading ---");

        // Load and use a class known only at runtime
        String className = "java.util.ArrayList";
        Class<?> dynamicClass = Class.forName(className);
        Object instance = dynamicClass.getDeclaredConstructor().newInstance();

        // Call methods via reflection
        Method addMethod = dynamicClass.getMethod("add", Object.class);
        addMethod.invoke(instance, "Dynamic!");
        addMethod.invoke(instance, "Loading!");

        Method sizeMethod = dynamicClass.getMethod("size");
        System.out.println("  Dynamically loaded " + className);
        System.out.println("  Added items, size = " + sizeMethod.invoke(instance));
        System.out.println();

        // =========================================================
        // 4. CUSTOM CLASS LOADER DEMO
        // =========================================================
        System.out.println("--- 4. Custom ClassLoader ---");

        SimpleClassLoader customLoader = new SimpleClassLoader();
        try {
            // This will show our custom loader's delegation process
            Class<?> loaded = customLoader.loadClass("java.lang.String");
            System.out.println("  Loaded: " + loaded.getName() + " via delegation");
        } catch (ClassNotFoundException e) {
            System.out.println("  Not found: " + e.getMessage());
        }
        System.out.println();

        // =========================================================
        // 5. CLASS IDENTITY
        // =========================================================
        System.out.println("--- 5. Class Identity ---");
        System.out.println("""
          A class in Java is uniquely identified by BOTH its name AND its classloader.
          The SAME class loaded by TWO different classloaders are considered DIFFERENT types!

          This is why:
            - ClassCastException can occur even with "same" class name
            - Application servers use separate classloaders per web app
            - Plugin systems use custom classloaders for isolation
        """);

        // =========================================================
        // 6. COMMON ERRORS
        // =========================================================
        System.out.println("--- 6. Common ClassLoading Errors ---");
        System.out.println("""
          ClassNotFoundException:
            - Thrown by Class.forName() or ClassLoader.loadClass()
            - The class file wasn't found on the classpath
            - Fix: Check classpath, verify dependency is included

          NoClassDefFoundError:
            - Class was available at COMPILE time but not at RUNTIME
            - Or class initialization (static block) threw an exception
            - Fix: Check runtime classpath matches compile classpath

          LinkageError / ClassCircularityError:
            - Two classloaders loaded incompatible versions of a class
            - Fix: Ensure single source of truth for shared classes

          UnsupportedClassVersionError:
            - Class compiled with newer Java than runtime
            - Fix: Compile with matching -target or upgrade runtime
        """);
    }
}
