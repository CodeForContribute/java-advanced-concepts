package com.advanced._13_nio;

import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.stream.Stream;

/**
 * ============================================================
 * TOPIC: NIO (New I/O) — java.nio & java.nio.file
 * ============================================================
 *
 * What: Java NIO provides an alternative to the classic java.io API
 *       with better performance, non-blocking I/O, and a modern
 *       file system API (Path, Files).
 *
 * Why:  - Path/Files API is more intuitive than File
 *       - Channels and Buffers enable efficient bulk data transfer
 *       - Non-blocking I/O for scalable network servers
 *       - WatchService monitors file system changes
 *       - Better error handling (specific exceptions, not boolean returns)
 *
 * Key concepts covered:
 *   1. Path and Files API
 *   2. Reading and writing files
 *   3. Directory operations (list, walk, find)
 *   4. Channels and Buffers
 *   5. File copying, moving, deleting
 *   6. File attributes
 *   7. WatchService (file system monitoring)
 * ============================================================
 */
public class NioDemo {

    // =========================================================
    // MAIN — Run all examples
    // =========================================================
    public static void main(String[] args) throws Exception {
        System.out.println("====================================");
        System.out.println("  NIO (New I/O)");
        System.out.println("====================================\n");

        // Create a temp directory for our demos
        Path tempDir = Files.createTempDirectory("nio-demo-");
        System.out.println("  Temp directory: " + tempDir);
        System.out.println();

        // =========================================================
        // 1. PATH API
        // =========================================================
        System.out.println("--- 1. Path API ---");

        // Creating paths
        Path path1 = Path.of("/home", "user", "documents", "file.txt");
        Path path2 = Path.of("relative/path/file.txt");

        System.out.println("  Path: " + path1);
        System.out.println("  File name: " + path1.getFileName());
        System.out.println("  Parent: " + path1.getParent());
        System.out.println("  Root: " + path1.getRoot());
        System.out.println("  Name count: " + path1.getNameCount());

        // Path resolution and relativization
        Path base = Path.of("/home/user");
        Path resolved = base.resolve("docs/file.txt"); // /home/user/docs/file.txt
        System.out.println("  Resolved: " + resolved);

        Path relative = Path.of("/home/user/docs").relativize(Path.of("/home/user/pics"));
        System.out.println("  Relative: " + relative); // ../pics

        // Normalize — removes redundant elements
        Path messy = Path.of("/home/user/../user/./docs");
        System.out.println("  Normalized: " + messy.normalize());
        System.out.println();

        // =========================================================
        // 2. READING AND WRITING FILES
        // =========================================================
        System.out.println("--- 2. Reading & Writing Files ---");

        Path testFile = tempDir.resolve("test.txt");

        // Write string to file (creates file if not exists)
        Files.writeString(testFile, "Hello, NIO!\nLine 2\nLine 3\n");
        System.out.println("  Wrote to: " + testFile.getFileName());

        // Read entire file as string
        String content = Files.readString(testFile);
        System.out.println("  readString: " + content.trim());

        // Read all lines as List<String>
        List<String> lines = Files.readAllLines(testFile);
        System.out.println("  readAllLines: " + lines);

        // Read as stream (lazy — good for large files)
        System.out.print("  lines() stream: ");
        try (Stream<String> lineStream = Files.lines(testFile)) {
            lineStream.map(String::toUpperCase).forEach(l -> System.out.print(l + " "));
        }
        System.out.println();

        // Write lines
        Path listFile = tempDir.resolve("list.txt");
        Files.write(listFile, List.of("Apple", "Banana", "Cherry"));

        // Append to file
        Files.writeString(testFile, "Line 4 (appended)\n", StandardOpenOption.APPEND);
        System.out.println("  After append: " + Files.readAllLines(testFile).size() + " lines");

        // Read bytes
        byte[] bytes = Files.readAllBytes(testFile);
        System.out.println("  File size: " + bytes.length + " bytes");
        System.out.println();

        // =========================================================
        // 3. DIRECTORY OPERATIONS
        // =========================================================
        System.out.println("--- 3. Directory Operations ---");

        // Create directory structure
        Path subDir = Files.createDirectories(tempDir.resolve("sub/nested"));
        Files.writeString(subDir.resolve("nested.txt"), "Nested file");
        Files.writeString(tempDir.resolve("root.txt"), "Root file");
        Files.writeString(tempDir.resolve("data.csv"), "a,b,c");

        // List directory contents (non-recursive)
        System.out.println("  Directory listing:");
        try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(tempDir)) {
            for (Path entry : dirStream) {
                System.out.println("    " + entry.getFileName()
                        + (Files.isDirectory(entry) ? " [DIR]" : ""));
            }
        }

        // Walk directory tree (recursive)
        System.out.println("  Walk (recursive):");
        try (Stream<Path> walkStream = Files.walk(tempDir)) {
            walkStream.forEach(p -> {
                String indent = "    " + " ".repeat(
                        (int) (p.getNameCount() - tempDir.getNameCount()) * 2);
                System.out.println(indent + p.getFileName()
                        + (Files.isDirectory(p) ? "/" : ""));
            });
        }

        // Find files matching a pattern
        System.out.println("  Find .txt files:");
        try (Stream<Path> found = Files.find(tempDir, 10,
                (path, attrs) -> path.toString().endsWith(".txt") && attrs.isRegularFile())) {
            found.forEach(p -> System.out.println("    " + tempDir.relativize(p)));
        }
        System.out.println();

        // =========================================================
        // 4. CHANNELS AND BUFFERS
        // =========================================================
        System.out.println("--- 4. Channels & Buffers ---");

        // ByteBuffer — the fundamental NIO data container
        // Channels read/write data from/to Buffers

        // Write using FileChannel
        Path channelFile = tempDir.resolve("channel.txt");
        try (FileChannel writeChannel = FileChannel.open(channelFile,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            ByteBuffer writeBuffer = ByteBuffer.wrap("Hello via Channel!".getBytes(StandardCharsets.UTF_8));
            writeChannel.write(writeBuffer);
        }

        // Read using FileChannel
        try (FileChannel readChannel = FileChannel.open(channelFile, StandardOpenOption.READ)) {
            ByteBuffer readBuffer = ByteBuffer.allocate(64);

            // Buffer has: position (current), limit (end of data), capacity (max)
            readChannel.read(readBuffer); // Reads into buffer, advances position

            readBuffer.flip(); // Switch from write mode to read mode (position=0, limit=position)

            byte[] data = new byte[readBuffer.remaining()];
            readBuffer.get(data);
            System.out.println("  Channel read: " + new String(data, StandardCharsets.UTF_8));
        }

        // Buffer operations explained
        ByteBuffer buf = ByteBuffer.allocate(10);
        System.out.println("  Buffer: capacity=" + buf.capacity()
                + ", position=" + buf.position() + ", limit=" + buf.limit());

        buf.put((byte) 'A');
        buf.put((byte) 'B');
        buf.put((byte) 'C');
        System.out.println("  After put(A,B,C): position=" + buf.position());

        buf.flip(); // Prepare for reading
        System.out.println("  After flip: position=" + buf.position() + ", limit=" + buf.limit());

        System.out.print("  Read: ");
        while (buf.hasRemaining()) {
            System.out.print((char) buf.get());
        }
        System.out.println();

        buf.clear(); // Reset for reuse (doesn't erase data, just resets pointers)
        System.out.println("  After clear: position=" + buf.position() + ", limit=" + buf.limit());
        System.out.println();

        // =========================================================
        // 5. FILE COPY, MOVE, DELETE
        // =========================================================
        System.out.println("--- 5. Copy, Move, Delete ---");

        Path source = tempDir.resolve("test.txt");
        Path copy = tempDir.resolve("test_copy.txt");
        Path moved = tempDir.resolve("test_moved.txt");

        // Copy
        Files.copy(source, copy, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("  Copied: " + copy.getFileName() + " (" + Files.size(copy) + " bytes)");

        // Move (rename)
        Files.move(copy, moved, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("  Moved to: " + moved.getFileName());
        System.out.println("  Original exists? " + Files.exists(copy));

        // Delete
        Files.delete(moved);
        System.out.println("  Deleted: " + moved.getFileName());
        // Files.deleteIfExists() won't throw if file doesn't exist
        System.out.println();

        // =========================================================
        // 6. FILE ATTRIBUTES
        // =========================================================
        System.out.println("--- 6. File Attributes ---");

        Path attrFile = tempDir.resolve("test.txt");
        BasicFileAttributes attrs = Files.readAttributes(attrFile, BasicFileAttributes.class);

        System.out.println("  Size: " + attrs.size() + " bytes");
        System.out.println("  Created: " + attrs.creationTime());
        System.out.println("  Modified: " + attrs.lastModifiedTime());
        System.out.println("  Is regular file: " + attrs.isRegularFile());
        System.out.println("  Is directory: " + attrs.isDirectory());
        System.out.println("  Is readable: " + Files.isReadable(attrFile));
        System.out.println("  Is writable: " + Files.isWritable(attrFile));
        System.out.println();

        // =========================================================
        // CLEANUP
        // =========================================================
        System.out.println("--- Cleanup ---");
        // Delete temp directory recursively
        Files.walkFileTree(tempDir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
        System.out.println("  Cleaned up temp directory.");
        System.out.println();

        // =========================================================
        // 7. WATCHSERVICE — File System Monitoring
        // =========================================================
        System.out.println("--- 7. WatchService ---");

        // WatchService monitors a directory for changes (create, modify, delete).
        // It's event-driven — no polling needed.
        // Common uses: hot-reload config files, auto-build on save, file sync.

        Path watchDir = Files.createTempDirectory("watch-demo-");
        try (WatchService watcher = FileSystems.getDefault().newWatchService()) {
            // Register for CREATE, MODIFY, DELETE events
            watchDir.register(watcher,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_MODIFY,
                    StandardWatchEventKinds.ENTRY_DELETE);

            // Create a file in a separate thread to trigger an event
            new Thread(() -> {
                try {
                    Thread.sleep(100);
                    Files.writeString(watchDir.resolve("watched.txt"), "Hello!");
                } catch (Exception e) { }
            }).start();

            // Poll for events (with timeout so we don't block forever)
            WatchKey key = watcher.poll(2, java.util.concurrent.TimeUnit.SECONDS);
            if (key != null) {
                for (WatchEvent<?> event : key.pollEvents()) {
                    System.out.println("  Event: " + event.kind().name()
                            + " → " + event.context());
                }
                key.reset(); // Must reset to receive future events
            }
        }

        // Cleanup watch dir
        Files.walkFileTree(watchDir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }
            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
        System.out.println();

        // =========================================================
        // 8. DIRECT vs HEAP BUFFERS
        // =========================================================
        System.out.println("--- 8. Direct vs Heap Buffers ---");
        System.out.println("""
          HEAP BUFFER (ByteBuffer.allocate()):
            - Stored in JVM heap, subject to GC
            - Extra copy: JVM heap → native memory → OS for I/O
            - Good for: most general-purpose use

          DIRECT BUFFER (ByteBuffer.allocateDirect()):
            - Stored in native memory (outside JVM heap)
            - No extra copy for I/O operations (zero-copy)
            - Slower to allocate, but faster for I/O
            - Not subject to GC (freed when no references remain)
            - Good for: long-lived buffers with heavy I/O (network servers)

          MAPPED BUFFER (FileChannel.map()):
            - Maps a file directly into memory (memory-mapped I/O)
            - OS handles paging — extremely fast for large files
            - Changes to the buffer are written to the file automatically
            - Good for: large files that need random access
        """);
    }
}
