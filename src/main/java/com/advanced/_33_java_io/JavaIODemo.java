package com.advanced._33_java_io;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ============================================================
 * TOPIC: Classic Java I/O (java.io)
 * ============================================================
 *
 * THEORY:
 * -------
 * Java I/O is based on the concept of STREAMS — ordered sequences
 * of data flowing from a source to a destination.
 *
 * TWO CATEGORIES:
 *
 *   BYTE STREAMS (binary data: images, audio, serialization)
 *   ├── InputStream (abstract base for reading bytes)
 *   │   ├── FileInputStream       — read bytes from a file
 *   │   ├── ByteArrayInputStream  — read from byte array
 *   │   ├── BufferedInputStream   — DECORATOR: adds buffering
 *   │   ├── DataInputStream       — reads primitive types
 *   │   └── ObjectInputStream     — reads serialized objects
 *   └── OutputStream (abstract base for writing bytes)
 *       ├── FileOutputStream      — write bytes to a file
 *       ├── ByteArrayOutputStream — write to byte array
 *       ├── BufferedOutputStream  — DECORATOR: adds buffering
 *       ├── DataOutputStream      — writes primitive types
 *       └── ObjectOutputStream    — writes serialized objects
 *
 *   CHARACTER STREAMS (text data: .txt, .csv, .json)
 *   ├── Reader (abstract base for reading characters)
 *   │   ├── FileReader            — read chars from file
 *   │   ├── StringReader          — read from string
 *   │   ├── BufferedReader        — adds buffering + readLine()
 *   │   └── InputStreamReader     — BRIDGE: bytes → chars (with charset)
 *   └── Writer (abstract base for writing characters)
 *       ├── FileWriter            — write chars to file
 *       ├── StringWriter          — write to string
 *       ├── BufferedWriter        — adds buffering
 *       ├── PrintWriter           — adds print/println/printf
 *       └── OutputStreamWriter    — BRIDGE: chars → bytes (with charset)
 *
 * DECORATOR PATTERN IN I/O:
 *   Java I/O heavily uses the Decorator pattern:
 *   new BufferedReader(new InputStreamReader(new FileInputStream("file.txt"), "UTF-8"))
 *   Each wrapper adds functionality: FileInputStream → charset conversion → buffering
 *
 * ALWAYS use try-with-resources for streams!
 *
 * Key concepts covered:
 *   1. Byte streams (FileInputStream/FileOutputStream)
 *   2. Character streams (FileReader/FileWriter)
 *   3. Buffered streams (performance)
 *   4. DataInputStream/DataOutputStream (primitives)
 *   5. PrintWriter (formatted output)
 *   6. Console and System.in reading
 *   7. Decorator pattern in I/O
 * ============================================================
 */
public class JavaIODemo {

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  CLASSIC JAVA I/O (java.io)");
        System.out.println("====================================\n");

        // Create temp directory for demos
        Path tempDir = Files.createTempDirectory("io-demo-");

        // =========================================================
        // 1. BYTE STREAMS — FileOutputStream / FileInputStream
        // =========================================================
        System.out.println("--- 1. Byte Streams ---");

        File byteFile = tempDir.resolve("bytes.dat").toFile();

        // Writing bytes
        try (FileOutputStream fos = new FileOutputStream(byteFile)) {
            fos.write(72);                    // Write single byte (H)
            fos.write(101);                   // e
            fos.write("llo World!".getBytes()); // Write byte array
            // flush() is called automatically by close()
        }
        System.out.println("  Wrote " + byteFile.length() + " bytes");

        // Reading bytes
        try (FileInputStream fis = new FileInputStream(byteFile)) {
            System.out.print("  Read bytes: ");
            int byteRead;
            while ((byteRead = fis.read()) != -1) { // -1 = end of stream
                System.out.print((char) byteRead);
            }
            System.out.println();
        }

        // Reading into a buffer (more efficient for large files)
        try (FileInputStream fis = new FileInputStream(byteFile)) {
            byte[] buffer = new byte[1024];
            int bytesRead = fis.read(buffer); // Reads up to buffer.length bytes
            System.out.println("  Buffer read: " + new String(buffer, 0, bytesRead));
        }
        System.out.println();

        // =========================================================
        // 2. CHARACTER STREAMS — FileWriter / FileReader
        // =========================================================
        System.out.println("--- 2. Character Streams ---");

        File charFile = tempDir.resolve("text.txt").toFile();

        // FileWriter — writes characters (uses platform default charset)
        try (FileWriter fw = new FileWriter(charFile)) {
            fw.write("Hello, Character Streams!\n");
            fw.write("Line 2: Java I/O\n");
            fw.write("Line 3: Unicode works: café, über, 日本語\n");
        }
        System.out.println("  Wrote text file");

        // FileReader — reads characters
        try (FileReader fr = new FileReader(charFile)) {
            char[] buffer = new char[256];
            int charsRead;
            System.out.println("  Reading characters:");
            while ((charsRead = fr.read(buffer)) != -1) {
                System.out.print("  " + new String(buffer, 0, charsRead));
            }
        }
        System.out.println();

        // =========================================================
        // 3. BUFFERED STREAMS — Performance boost
        // =========================================================
        System.out.println("--- 3. Buffered Streams ---");

        // Without buffering: each read/write is a system call (SLOW)
        // With buffering: reads/writes in chunks (8KB default buffer)
        // ALWAYS wrap streams in BufferedReader/BufferedWriter for files

        File bufferedFile = tempDir.resolve("buffered.txt").toFile();

        // BufferedWriter wraps FileWriter
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(bufferedFile))) {
            for (int i = 1; i <= 5; i++) {
                bw.write("Line " + i + ": Some content here");
                bw.newLine(); // Platform-independent line separator
            }
        }
        System.out.println("  Wrote buffered file");

        // BufferedReader wraps FileReader — adds readLine()
        try (BufferedReader br = new BufferedReader(new FileReader(bufferedFile))) {
            String line;
            System.out.println("  Reading with readLine():");
            while ((line = br.readLine()) != null) { // null = end of file
                System.out.println("    " + line);
            }
        }

        // BufferedReader.lines() returns a Stream (Java 8+)
        try (BufferedReader br = new BufferedReader(new FileReader(bufferedFile))) {
            long lineCount = br.lines().count();
            System.out.println("  Line count via stream: " + lineCount);
        }
        System.out.println();

        // =========================================================
        // 4. DATA STREAMS — Read/Write Primitive Types
        // =========================================================
        System.out.println("--- 4. DataInputStream / DataOutputStream ---");

        File dataFile = tempDir.resolve("data.bin").toFile();

        // DataOutputStream writes primitives in a portable binary format
        try (DataOutputStream dos = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(dataFile)))) {
            dos.writeInt(42);
            dos.writeDouble(3.14159);
            dos.writeBoolean(true);
            dos.writeUTF("Hello, Data Streams!"); // UTF-modified encoding
        }
        System.out.println("  Wrote primitive data (" + dataFile.length() + " bytes)");

        // DataInputStream reads them back in the SAME ORDER
        try (DataInputStream dis = new DataInputStream(
                new BufferedInputStream(new FileInputStream(dataFile)))) {
            int intVal = dis.readInt();        // Must read in same order!
            double doubleVal = dis.readDouble();
            boolean boolVal = dis.readBoolean();
            String strVal = dis.readUTF();

            System.out.println("  Read int:     " + intVal);
            System.out.println("  Read double:  " + doubleVal);
            System.out.println("  Read boolean: " + boolVal);
            System.out.println("  Read string:  " + strVal);
        }
        System.out.println();

        // =========================================================
        // 5. PRINTWRITER — Formatted output
        // =========================================================
        System.out.println("--- 5. PrintWriter ---");

        File printFile = tempDir.resolve("formatted.txt").toFile();

        // PrintWriter provides print(), println(), printf() methods
        // Never throws IOException — check with checkError() instead
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(printFile)))) {
            pw.println("Name: Alice");
            pw.println("Age: 30");
            pw.printf("Score: %.2f%%%n", 95.5); // %n = platform-independent newline
            pw.printf("%-10s | %5d | %8.2f%n", "Item", 42, 19.99);
        }

        // Read back to verify
        try (BufferedReader br = new BufferedReader(new FileReader(printFile))) {
            System.out.println("  PrintWriter output:");
            br.lines().forEach(line -> System.out.println("    " + line));
        }
        System.out.println();

        // =========================================================
        // 6. BYTE-TO-CHARACTER BRIDGE
        // =========================================================
        System.out.println("--- 6. InputStreamReader / OutputStreamWriter ---");

        // These bridge classes convert between byte streams and character streams
        // Essential when you have an InputStream but need characters (e.g., System.in)

        File bridgeFile = tempDir.resolve("bridge.txt").toFile();

        // OutputStreamWriter: chars → bytes (with explicit charset)
        try (OutputStreamWriter osw = new OutputStreamWriter(
                new FileOutputStream(bridgeFile), "UTF-8")) {
            osw.write("Written with explicit UTF-8 charset: café\n");
        }

        // InputStreamReader: bytes → chars (with explicit charset)
        try (InputStreamReader isr = new InputStreamReader(
                new FileInputStream(bridgeFile), "UTF-8");
             BufferedReader br = new BufferedReader(isr)) {
            System.out.println("  Bridge read: " + br.readLine());
        }

        // Common pattern: reading System.in with BufferedReader
        // BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        // String userInput = reader.readLine();
        System.out.println("  System.in bridge: new BufferedReader(new InputStreamReader(System.in))");
        System.out.println();

        // =========================================================
        // 7. STRING STREAMS
        // =========================================================
        System.out.println("--- 7. StringReader / StringWriter ---");

        // StringWriter — writes characters to an internal StringBuffer
        StringWriter sw = new StringWriter();
        PrintWriter printer = new PrintWriter(sw);
        printer.println("Line 1");
        printer.println("Line 2");
        printer.printf("Formatted: %d%n", 42);
        printer.flush();
        System.out.println("  StringWriter content: " + sw.toString().strip());

        // StringReader — reads characters from a String
        try (StringReader sr = new StringReader("Hello\nWorld");
             BufferedReader br = new BufferedReader(sr)) {
            System.out.print("  StringReader lines: ");
            br.lines().forEach(line -> System.out.print(line + " "));
            System.out.println();
        }
        System.out.println();

        // =========================================================
        // 8. FILE CLASS (Legacy — prefer java.nio.file.Path)
        // =========================================================
        System.out.println("--- 8. File Class (Legacy) ---");

        File dir = tempDir.toFile();
        System.out.println("  getName():       " + dir.getName());
        System.out.println("  getAbsolutePath(): " + dir.getAbsolutePath());
        System.out.println("  isDirectory():   " + dir.isDirectory());
        System.out.println("  exists():        " + dir.exists());

        // List files in directory
        File[] files = dir.listFiles();
        if (files != null) {
            System.out.println("  Files in temp dir:");
            for (File f : files) {
                System.out.printf("    %-20s %6d bytes%n", f.getName(), f.length());
            }
        }
        System.out.println();

        // =========================================================
        // CLEANUP
        // =========================================================
        System.out.println("--- Cleanup ---");
        Files.walk(tempDir)
                .sorted(java.util.Comparator.reverseOrder())
                .forEach(p -> { try { Files.delete(p); } catch (IOException ignored) {} });
        System.out.println("  Cleaned up temp directory.");
        System.out.println();

        // =========================================================
        // 9. SUMMARY — When to use what
        // =========================================================
        System.out.println("--- 9. When to Use What ---");
        System.out.println("""
          TEXT FILES:
            BufferedReader/BufferedWriter (wrap FileReader/FileWriter)
            Or better: Files.readString(), Files.lines() (NIO — see module 13)

          BINARY FILES:
            BufferedInputStream/BufferedOutputStream (wrap FileInputStream/FileOutputStream)
            DataInputStream/DataOutputStream for primitives

          FORMATTED OUTPUT:
            PrintWriter (to file) or System.out (to console)

          NETWORK/SYSTEM STREAMS:
            InputStreamReader/OutputStreamWriter to bridge byte↔char

          MODERN JAVA (prefer these):
            java.nio.file.Files.readString(path)
            java.nio.file.Files.writeString(path, content)
            java.nio.file.Files.lines(path) — lazy stream
            java.nio.file.Files.readAllLines(path)

          ALWAYS:
            Use try-with-resources for ALL streams
            Use Buffered wrappers for file I/O (huge performance gain)
        """);
    }
}
