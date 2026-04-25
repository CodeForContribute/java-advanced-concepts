package com.advanced._21_exception_handling;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ============================================================
 * TOPIC: Advanced Exception Handling
 * ============================================================
 *
 * THEORY:
 * -------
 * Java's exception hierarchy:
 *
 *   Throwable
 *   ├── Error (JVM-level: OutOfMemoryError, StackOverflowError)
 *   │          DO NOT catch these — they indicate unrecoverable JVM failures.
 *   └── Exception
 *       ├── RuntimeException (UNCHECKED — compiler doesn't force you to handle)
 *       │   ├── NullPointerException
 *       │   ├── IllegalArgumentException
 *       │   ├── IndexOutOfBoundsException
 *       │   ├── ClassCastException
 *       │   └── ArithmeticException
 *       └── Checked Exceptions (MUST be caught or declared with 'throws')
 *           ├── IOException
 *           ├── SQLException
 *           ├── FileNotFoundException
 *           └── ClassNotFoundException
 *
 * CHECKED vs UNCHECKED:
 *   - Checked: Compiler forces you to handle (try-catch or throws).
 *     Represent recoverable conditions (file not found, network down).
 *   - Unchecked (RuntimeException): Compiler doesn't enforce handling.
 *     Represent programming bugs (null pointer, bad index).
 *
 * Key concepts covered:
 *   1. Custom exceptions (checked and unchecked)
 *   2. Try-with-resources (AutoCloseable)
 *   3. Multi-catch blocks
 *   4. Exception chaining (cause)
 *   5. finally vs try-with-resources
 *   6. Best practices
 * ============================================================
 */
public class ExceptionHandlingDemo {

    // =========================================================
    // 1. CUSTOM CHECKED EXCEPTION
    // =========================================================
    // Extends Exception → CHECKED → caller MUST handle or propagate.
    // Use when the caller can reasonably recover from the error.

    static class InsufficientFundsException extends Exception {
        private final double deficit;

        InsufficientFundsException(double deficit) {
            // Always pass a meaningful message to the parent constructor
            super("Insufficient funds. Deficit: $%.2f".formatted(deficit));
            this.deficit = deficit;
        }

        double getDeficit() {
            return deficit;
        }
    }

    // =========================================================
    // 2. CUSTOM UNCHECKED EXCEPTION
    // =========================================================
    // Extends RuntimeException → UNCHECKED → caller is NOT forced to handle.
    // Use for programming errors that shouldn't normally happen.

    static class InvalidAccountException extends RuntimeException {
        InvalidAccountException(String accountId) {
            super("Invalid account ID: " + accountId);
        }
    }

    // =========================================================
    // 3. EXCEPTION CHAINING
    // =========================================================
    // Wrap a low-level exception in a higher-level one, preserving the original cause.
    // This is crucial for debugging — never swallow the original exception.

    static class ServiceException extends Exception {
        ServiceException(String message, Throwable cause) {
            super(message, cause); // Preserves the root cause
        }
    }

    // =========================================================
    // DOMAIN CLASSES
    // =========================================================

    static class BankAccount {
        private final String id;
        private double balance;

        BankAccount(String id, double balance) {
            if (id == null || id.isBlank()) {
                throw new InvalidAccountException(id); // Unchecked — programming error
            }
            this.id = id;
            this.balance = balance;
        }

        // Throws CHECKED exception — caller must handle
        void withdraw(double amount) throws InsufficientFundsException {
            if (amount > balance) {
                throw new InsufficientFundsException(amount - balance);
            }
            balance -= amount;
        }

        double getBalance() { return balance; }

        @Override
        public String toString() {
            return "Account[%s, $%.2f]".formatted(id, balance);
        }
    }

    // =========================================================
    // 4. TRY-WITH-RESOURCES (AutoCloseable)
    // =========================================================
    // Any class implementing AutoCloseable can be used in try-with-resources.
    // close() is called automatically when the block exits (even on exception).

    static class DatabaseConnection implements AutoCloseable {
        private final String name;
        private boolean open;

        DatabaseConnection(String name) {
            this.name = name;
            this.open = true;
            System.out.println("    [DB] Opened connection: " + name);
        }

        String query(String sql) {
            if (!open) throw new IllegalStateException("Connection closed!");
            System.out.println("    [DB] Executing: " + sql);
            return "Result from " + name;
        }

        @Override
        public void close() {
            // close() is called automatically by try-with-resources
            open = false;
            System.out.println("    [DB] Closed connection: " + name);
        }
    }

    // A resource that fails on close — demonstrates suppressed exceptions
    static class FlakyResource implements AutoCloseable {
        private final String name;

        FlakyResource(String name) {
            this.name = name;
            System.out.println("    Opened " + name);
        }

        void doWork() throws Exception {
            System.out.println("    " + name + " working...");
            throw new Exception(name + " failed during work!");
        }

        @Override
        public void close() throws Exception {
            System.out.println("    Closing " + name + "...");
            throw new Exception(name + " failed during close!");
        }
    }

    // =========================================================
    // HELPER: Simulates a service that wraps exceptions
    // =========================================================
    static String fetchData(String source) throws ServiceException {
        try {
            if (source.equals("bad")) {
                throw new IOException("Connection refused to: " + source);
            }
            return "Data from " + source;
        } catch (IOException e) {
            // Wrap the low-level IOException in a higher-level ServiceException
            // This hides implementation details while preserving the root cause
            throw new ServiceException("Failed to fetch from " + source, e);
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  ADVANCED EXCEPTION HANDLING");
        System.out.println("====================================\n");

        // =========================================================
        // 1. CUSTOM CHECKED EXCEPTION
        // =========================================================
        System.out.println("--- 1. Custom Checked Exception ---");
        BankAccount account = new BankAccount("ACC-001", 500.00);
        System.out.println("  Account: " + account);

        try {
            account.withdraw(200);
            System.out.println("  After $200 withdrawal: " + account);

            account.withdraw(400); // This will fail
        } catch (InsufficientFundsException e) {
            // The compiler FORCES us to handle this
            System.out.println("  Caught: " + e.getMessage());
            System.out.println("  Deficit: $" + e.getDeficit());
        }
        System.out.println();

        // =========================================================
        // 2. CUSTOM UNCHECKED EXCEPTION
        // =========================================================
        System.out.println("--- 2. Custom Unchecked Exception ---");
        try {
            BankAccount bad = new BankAccount("", 100); // Programming error
        } catch (InvalidAccountException e) {
            // We CAN catch it, but we're not FORCED to
            System.out.println("  Caught unchecked: " + e.getMessage());
        }
        System.out.println();

        // =========================================================
        // 3. MULTI-CATCH (Java 7+)
        // =========================================================
        System.out.println("--- 3. Multi-Catch ---");

        // Instead of duplicate catch blocks, catch multiple exception types in one block
        // The variable is implicitly final in a multi-catch
        try {
            String text = null;
            // text.length();  // Would throw NullPointerException
            int[] arr = {1, 2};
            int x = arr[5]; // Throws ArrayIndexOutOfBoundsException
        } catch (NullPointerException | ArrayIndexOutOfBoundsException e) {
            // One block handles both exception types
            System.out.println("  Multi-catch caught: " + e.getClass().getSimpleName());
            System.out.println("  Message: " + e.getMessage());
        }
        System.out.println();

        // =========================================================
        // 4. EXCEPTION CHAINING
        // =========================================================
        System.out.println("--- 4. Exception Chaining ---");

        try {
            fetchData("bad");
        } catch (ServiceException e) {
            System.out.println("  High-level: " + e.getMessage());
            System.out.println("  Root cause: " + e.getCause().getClass().getSimpleName()
                    + " — " + e.getCause().getMessage());
            // The full stack trace preserves both layers:
            // ServiceException: Failed to fetch...
            //   Caused by: IOException: Connection refused...
        }
        System.out.println();

        // =========================================================
        // 5. TRY-WITH-RESOURCES
        // =========================================================
        System.out.println("--- 5. Try-With-Resources ---");

        // Single resource — automatically closed
        System.out.println("  Single resource:");
        try (DatabaseConnection db = new DatabaseConnection("primary")) {
            String result = db.query("SELECT * FROM users");
            System.out.println("    Result: " + result);
        } // db.close() called automatically here

        // Multiple resources — closed in REVERSE order of declaration
        System.out.println("\n  Multiple resources (closed in reverse):");
        try (DatabaseConnection db1 = new DatabaseConnection("primary");
             DatabaseConnection db2 = new DatabaseConnection("replica")) {
            System.out.println("    Both open, doing work...");
        } // db2 closed first, then db1

        // Real-world example with file I/O
        System.out.println("\n  File I/O with try-with-resources:");
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("exception-demo-", ".txt");
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile)) {
                writer.write("Hello from try-with-resources!");
            } // writer is automatically closed

            try (BufferedReader reader = Files.newBufferedReader(tempFile)) {
                System.out.println("    Read: " + reader.readLine());
            } // reader is automatically closed
        } catch (IOException e) {
            System.out.println("    IO Error: " + e.getMessage());
        } finally {
            // Clean up temp file
            try {
                if (tempFile != null) Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {}
        }
        System.out.println();

        // =========================================================
        // 6. SUPPRESSED EXCEPTIONS
        // =========================================================
        System.out.println("--- 6. Suppressed Exceptions ---");

        // When both the try block AND close() throw exceptions,
        // the close() exception becomes "suppressed" (not lost).
        try (FlakyResource r = new FlakyResource("FlakyRes")) {
            r.doWork(); // Throws exception
        } // close() also throws — that exception is SUPPRESSED
        catch (Exception e) {
            System.out.println("  Primary exception: " + e.getMessage());
            for (Throwable suppressed : e.getSuppressed()) {
                System.out.println("  Suppressed: " + suppressed.getMessage());
            }
        }
        System.out.println();

        // =========================================================
        // 7. BEST PRACTICES
        // =========================================================
        System.out.println("--- 7. Best Practices ---");
        System.out.println("""
          1. Catch SPECIFIC exceptions, not generic Exception/Throwable
             Bad:  catch (Exception e) { ... }
             Good: catch (IOException e) { ... }

          2. NEVER swallow exceptions silently
             Bad:  catch (Exception e) { } // Empty catch block!
             Good: catch (Exception e) { log.error("Failed", e); }

          3. Use try-with-resources for ALL closeable resources
             Streams, connections, channels — anything that implements AutoCloseable

          4. Prefer unchecked exceptions for programming errors
             Use checked exceptions only when caller can meaningfully recover

          5. Include context in exception messages
             Bad:  throw new RuntimeException("Error");
             Good: throw new RuntimeException("Failed to parse user ID: " + id);

          6. Preserve the cause when wrapping exceptions
             throw new ServiceException("Service failed", originalException);

          7. Don't use exceptions for flow control
             Bad:  try { array[i]... } catch (ArrayIndexOutOfBounds e) { ... }
             Good: if (i < array.length) { array[i]... }

          8. Clean up resources in finally or try-with-resources
             Never rely on the caller to clean up your resources
        """);
    }
}
