package com.advanced._15_design_patterns;

/**
 * ============================================================
 * DESIGN PATTERN: Decorator
 * ============================================================
 *
 * What: Attaches additional behavior to an object dynamically.
 *       Decorators wrap the original object and add functionality
 *       before/after delegating to it.
 *
 * When: - Add features without modifying existing classes
 *       - Combine behaviors flexibly (logging + caching + retry)
 *       - Alternative to subclassing (avoids class explosion)
 *
 * Real-world: Java I/O streams are decorators!
 *   new BufferedReader(new InputStreamReader(new FileInputStream(file)))
 * ============================================================
 */
public class DecoratorDemo {

    // =========================================================
    // COMPONENT INTERFACE
    // =========================================================

    interface DataSource {
        void writeData(String data);
        String readData();
    }

    // =========================================================
    // CONCRETE COMPONENT — The base object being decorated
    // =========================================================

    static class StringDataSource implements DataSource {
        private String data = "";

        @Override
        public void writeData(String data) {
            this.data = data;
            System.out.println("    [StringDataSource] Wrote: " + data);
        }

        @Override
        public String readData() {
            System.out.println("    [StringDataSource] Read: " + data);
            return data;
        }
    }

    // =========================================================
    // BASE DECORATOR — Wraps a DataSource
    // =========================================================

    static abstract class DataSourceDecorator implements DataSource {
        protected final DataSource wrappee;

        DataSourceDecorator(DataSource source) {
            this.wrappee = source;
        }
    }

    // =========================================================
    // CONCRETE DECORATORS — Each adds one behavior
    // =========================================================

    // Decorator 1: Encryption
    static class EncryptionDecorator extends DataSourceDecorator {
        EncryptionDecorator(DataSource source) {
            super(source);
        }

        @Override
        public void writeData(String data) {
            String encrypted = encrypt(data);
            System.out.println("    [Encryption] Encrypting data");
            wrappee.writeData(encrypted);
        }

        @Override
        public String readData() {
            String data = wrappee.readData();
            System.out.println("    [Encryption] Decrypting data");
            return decrypt(data);
        }

        private String encrypt(String data) {
            // Simple Caesar cipher for demo
            StringBuilder sb = new StringBuilder();
            for (char c : data.toCharArray()) {
                sb.append((char) (c + 3));
            }
            return sb.toString();
        }

        private String decrypt(String data) {
            StringBuilder sb = new StringBuilder();
            for (char c : data.toCharArray()) {
                sb.append((char) (c - 3));
            }
            return sb.toString();
        }
    }

    // Decorator 2: Compression (simulated)
    static class CompressionDecorator extends DataSourceDecorator {
        CompressionDecorator(DataSource source) {
            super(source);
        }

        @Override
        public void writeData(String data) {
            System.out.println("    [Compression] Compressing " + data.length() + " chars");
            wrappee.writeData(data); // In real code, compress here
        }

        @Override
        public String readData() {
            String data = wrappee.readData();
            System.out.println("    [Compression] Decompressing data");
            return data;
        }
    }

    // Decorator 3: Logging
    static class LoggingDecorator extends DataSourceDecorator {
        LoggingDecorator(DataSource source) {
            super(source);
        }

        @Override
        public void writeData(String data) {
            System.out.println("    [Log] Writing data of length " + data.length());
            wrappee.writeData(data);
        }

        @Override
        public String readData() {
            System.out.println("    [Log] Reading data");
            return wrappee.readData();
        }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  DECORATOR PATTERN");
        System.out.println("====================================\n");

        // Plain data source
        System.out.println("--- 1. Plain DataSource ---");
        DataSource plain = new StringDataSource();
        plain.writeData("Hello World");
        plain.readData();

        // Wrap with encryption
        System.out.println("\n--- 2. With Encryption ---");
        DataSource encrypted = new EncryptionDecorator(new StringDataSource());
        encrypted.writeData("Secret");
        String result = encrypted.readData();
        System.out.println("  Final result: " + result);

        // Stack multiple decorators: Logging -> Compression -> Encryption -> Storage
        System.out.println("\n--- 3. Stacked: Log + Compress + Encrypt ---");
        DataSource fullStack = new LoggingDecorator(
                new CompressionDecorator(
                        new EncryptionDecorator(
                                new StringDataSource()
                        )
                )
        );
        fullStack.writeData("Important Data");
        System.out.println();
        String decoded = fullStack.readData();
        System.out.println("  Final result: " + decoded);
    }
}
