package com.advanced._14_serialization;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ============================================================
 * TOPIC: Serialization in Java
 * ============================================================
 *
 * What: Serialization converts an object's state into a byte stream
 *       that can be saved to a file, sent over a network, or stored
 *       in a database. Deserialization reconstructs the object.
 *
 * Why:  - Persist object state (save/load game, cache)
 *       - Send objects over the network (RMI, messaging)
 *       - Deep copy objects
 *
 * Caveats:
 *       - Security risk: deserialization can execute arbitrary code
 *       - Versioning: changes to class can break deserialization
 *       - Performance: Java serialization is slow (prefer JSON/Protobuf for APIs)
 *       - Modern alternatives: JSON (Jackson/Gson), Protocol Buffers, Records
 *
 * Key concepts covered:
 *   1. Serializable interface
 *   2. serialVersionUID
 *   3. transient keyword (skip fields)
 *   4. Custom serialization (writeObject/readObject)
 *   5. Externalizable interface
 *   6. Deep copy via serialization
 * ============================================================
 */
public class SerializationDemo {

    // =========================================================
    // 1. BASIC SERIALIZABLE
    // =========================================================
    // Implementing Serializable is a "marker" — it has no methods.
    // The JVM uses reflection to serialize all non-transient fields.

    static class Employee implements Serializable {
        // serialVersionUID ensures that sender and receiver have compatible classes.
        // If you change the class and the UID doesn't match, deserialization fails
        // with InvalidClassException. If you omit it, Java auto-generates one
        // (but it changes with ANY class modification, even adding a comment!).
        @Serial
        private static final long serialVersionUID = 1L;

        private String name;
        private int age;
        private double salary;

        // transient — this field will NOT be serialized
        // Use for: sensitive data, cached values, non-serializable objects
        private transient String password;

        // static fields are NOT serialized (they belong to the class, not instances)
        static String company = "TechCorp";

        Employee(String name, int age, double salary, String password) {
            this.name = name;
            this.age = age;
            this.salary = salary;
            this.password = password;
        }

        @Override
        public String toString() {
            return "Employee{name='%s', age=%d, salary=%.0f, password='%s', company='%s'}"
                    .formatted(name, age, salary, password, company);
        }
    }

    // =========================================================
    // 2. CUSTOM SERIALIZATION
    // =========================================================
    // Override writeObject/readObject for custom serialization logic.
    // Common uses: encrypt sensitive data, validate state, serialize
    // non-serializable fields.

    static class SecureAccount implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        private String accountId;
        private transient String secret; // Won't be auto-serialized

        SecureAccount(String accountId, String secret) {
            this.accountId = accountId;
            this.secret = secret;
        }

        // Custom serialization — encrypt the secret before writing
        @Serial
        private void writeObject(ObjectOutputStream out) throws IOException {
            out.defaultWriteObject(); // Serialize non-transient fields normally
            // Write the transient field manually (could encrypt here)
            out.writeObject(encrypt(secret));
            System.out.println("    [Custom writeObject] Encrypted and wrote secret");
        }

        // Custom deserialization — decrypt the secret after reading
        @Serial
        private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
            in.defaultReadObject(); // Deserialize non-transient fields normally
            // Read and decrypt the transient field
            this.secret = decrypt((String) in.readObject());
            System.out.println("    [Custom readObject] Read and decrypted secret");
        }

        // Simple "encryption" for demo purposes
        private static String encrypt(String s) { return "ENC:" + s; }
        private static String decrypt(String s) { return s.replace("ENC:", ""); }

        @Override
        public String toString() {
            return "SecureAccount{id='%s', secret='%s'}".formatted(accountId, secret);
        }
    }

    // =========================================================
    // 3. EXTERNALIZABLE
    // =========================================================
    // Externalizable gives you FULL control over serialization.
    // You must implement writeExternal() and readExternal().
    // Unlike Serializable, NOTHING is auto-serialized.
    // Requires a public no-arg constructor!

    static class Product implements Externalizable {
        private String name;
        private double price;
        private int quantity;

        // REQUIRED: public no-arg constructor for Externalizable
        public Product() {}

        Product(String name, double price, int quantity) {
            this.name = name;
            this.price = price;
            this.quantity = quantity;
        }

        @Override
        public void writeExternal(ObjectOutput out) throws IOException {
            // You control exactly what gets written and in what order
            out.writeUTF(name);
            out.writeDouble(price);
            out.writeInt(quantity);
            System.out.println("    [Externalizable] writeExternal called");
        }

        @Override
        public void readExternal(ObjectInput in) throws IOException {
            // Must read in the SAME order as written
            this.name = in.readUTF();
            this.price = in.readDouble();
            this.quantity = in.readInt();
            System.out.println("    [Externalizable] readExternal called");
        }

        @Override
        public String toString() {
            return "Product{name='%s', price=%.2f, qty=%d}".formatted(name, price, quantity);
        }
    }

    // =========================================================
    // HELPER: Serialize/Deserialize methods
    // =========================================================
    static byte[] serialize(Object obj) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(obj);
        }
        return baos.toByteArray();
    }

    @SuppressWarnings("unchecked")
    static <T> T deserialize(byte[] data) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data))) {
            return (T) ois.readObject();
        }
    }

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  SERIALIZATION IN JAVA");
        System.out.println("====================================\n");

        // =========================================================
        // 1. BASIC SERIALIZATION
        // =========================================================
        System.out.println("--- 1. Basic Serializable ---");

        Employee emp = new Employee("Alice", 30, 95000, "s3cret");
        System.out.println("  Before: " + emp);

        // Serialize to file
        Path tempFile = Files.createTempFile("serial-", ".dat");
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(tempFile.toFile()))) {
            oos.writeObject(emp);
        }
        System.out.println("  Serialized to: " + tempFile.getFileName()
                + " (" + Files.size(tempFile) + " bytes)");

        // Deserialize from file
        Employee deserialized;
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(tempFile.toFile()))) {
            deserialized = (Employee) ois.readObject();
        }
        System.out.println("  After:  " + deserialized);
        System.out.println("  Note: password is null (transient field)");
        System.out.println("  Note: company is from class, not serialized data");
        Files.delete(tempFile);
        System.out.println();

        // =========================================================
        // 2. CUSTOM SERIALIZATION
        // =========================================================
        System.out.println("--- 2. Custom Serialization ---");

        SecureAccount account = new SecureAccount("ACC-001", "my-api-key");
        System.out.println("  Before: " + account);

        byte[] accountBytes = serialize(account);
        System.out.println("  Serialized: " + accountBytes.length + " bytes");

        SecureAccount restored = deserialize(accountBytes);
        System.out.println("  After:  " + restored);
        System.out.println();

        // =========================================================
        // 3. EXTERNALIZABLE
        // =========================================================
        System.out.println("--- 3. Externalizable ---");

        Product product = new Product("Laptop", 999.99, 50);
        System.out.println("  Before: " + product);

        byte[] productBytes = serialize(product);
        System.out.println("  Serialized: " + productBytes.length + " bytes");

        Product restoredProduct = deserialize(productBytes);
        System.out.println("  After:  " + restoredProduct);
        System.out.println();

        // =========================================================
        // 4. DEEP COPY VIA SERIALIZATION
        // =========================================================
        System.out.println("--- 4. Deep Copy via Serialization ---");

        Employee original = new Employee("Bob", 25, 75000, "pass");
        Employee deepCopy = deserialize(serialize(original));

        System.out.println("  Original: " + original);
        System.out.println("  Deep copy: " + deepCopy);
        System.out.println("  Same object? " + (original == deepCopy));
        System.out.println("  Equals? " + original.name.equals(deepCopy.name));
        System.out.println();

        // =========================================================
        // 5. OBJECTINPUTFILTER (Java 9+) — Security
        // =========================================================
        System.out.println("--- 5. ObjectInputFilter (Security) ---");

        // Deserialization is dangerous — an attacker can craft malicious
        // byte streams that execute arbitrary code when deserialized.
        // ObjectInputFilter whitelists which classes can be deserialized.

        byte[] empBytes = serialize(new Employee("Eve", 28, 80000, "pass"));

        try (ObjectInputStream filtered = new ObjectInputStream(
                new ByteArrayInputStream(empBytes))) {
            // Allow ONLY Employee class and core Java types
            filtered.setObjectInputFilter(filterInfo -> {
                Class<?> clazz = filterInfo.serialClass();
                if (clazz != null) {
                    // Allow our Employee class and java.lang types
                    if (clazz.getName().startsWith("com.advanced._14_serialization")) {
                        return ObjectInputFilter.Status.ALLOWED;
                    }
                    if (clazz.getName().startsWith("java.lang")) {
                        return ObjectInputFilter.Status.ALLOWED;
                    }
                    System.out.println("  REJECTED class: " + clazz.getName());
                    return ObjectInputFilter.Status.REJECTED;
                }
                return ObjectInputFilter.Status.UNDECIDED;
            });

            Employee filteredEmp = (Employee) filtered.readObject();
            System.out.println("  Filtered deserialization: " + filteredEmp.name);
        }
        System.out.println("  ObjectInputFilter prevents deserialization attacks!");
        System.out.println();

        // =========================================================
        // 6. readResolve AND SINGLETON PATTERN
        // =========================================================
        System.out.println("--- 6. readResolve (Singleton Protection) ---");

        // Problem: Deserialization creates a NEW object, bypassing constructors.
        // For singletons, this means you get TWO instances!
        // Solution: readResolve() — return the canonical instance after deserialization.

        System.out.println("  readResolve() replaces deserialized object with canonical instance.");
        System.out.println("  Pattern:");
        System.out.println("    @Serial");
        System.out.println("    private Object readResolve() { return INSTANCE; }");
        System.out.println();

        // =========================================================
        // 7. SERIALIZATION BEST PRACTICES
        // =========================================================
        System.out.println("--- 7. Best Practices ---");
        System.out.println("""
          1. Always declare serialVersionUID explicitly
          2. Use 'transient' for sensitive or derived data
          3. Consider Externalizable for full control
          4. Prefer modern formats (JSON, Protobuf) for external APIs
          5. Use ObjectInputFilter (Java 9+) to whitelist classes
          6. readResolve() protects singletons from deserialization
          7. Immutable objects (records) are naturally safe to serialize
          8. Never deserialize untrusted data without filtering
        """);
    }
}
