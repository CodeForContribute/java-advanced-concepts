package com.advanced._38_networking;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.*;

/**
 * ============================================================
 * TOPIC: Networking — Sockets & HttpClient
 * ============================================================
 *
 * THEORY:
 * -------
 * Java provides two networking layers:
 *
 * LOW-LEVEL: java.net (Sockets)
 *   Raw TCP/UDP communication. You manage bytes, streams, protocols.
 *   Used when you need precise control or are implementing a custom protocol.
 *
 * HIGH-LEVEL: java.net.http.HttpClient (Java 11+)
 *   Modern, fluent API for HTTP/1.1 and HTTP/2. Supports:
 *   - Synchronous and asynchronous (CompletableFuture-based) requests
 *   - WebSocket
 *   - Automatic redirects, cookie management, authentication
 *
 * LEGACY: java.net.URLConnection / HttpURLConnection
 *   The OLD way to do HTTP. Verbose, limited. Replaced by HttpClient.
 *
 * SOCKET FUNDAMENTALS:
 * ┌─────────────────┬──────────────────────────────────────────────────┐
 * │ Class           │ Role                                             │
 * ├─────────────────┼──────────────────────────────────────────────────┤
 * │ ServerSocket    │ Listens on a port, accepts incoming connections  │
 * │ Socket          │ Represents one TCP connection (client-side)      │
 * │ DatagramSocket  │ UDP communication (connectionless, no guarantee) │
 * │ DatagramPacket  │ A single UDP packet                              │
 * └─────────────────┴──────────────────────────────────────────────────┘
 *
 * HTTP CLIENT (Java 11+):
 * ┌───────────────────────┬──────────────────────────────────────────┐
 * │ Class/Method          │ Purpose                                  │
 * ├───────────────────────┼──────────────────────────────────────────┤
 * │ HttpClient.newBuilder()│ Configure client (timeout, redirects)   │
 * │ HttpRequest.newBuilder()│ Build a request                        │
 * │ client.send()         │ Synchronous request                      │
 * │ client.sendAsync()    │ Async request → CompletableFuture        │
 * │ BodyHandlers.ofString()│ Response as String                      │
 * │ BodyHandlers.ofFile() │ Response saved to file                   │
 * │ BodyHandlers.ofLines()│ Response as Stream<String>               │
 * └───────────────────────┴──────────────────────────────────────────┘
 *
 * Key concepts covered:
 *   1. TCP Socket client + server (in-process, separate threads)
 *   2. Echo server — bidirectional communication
 *   3. Multi-client server (threaded)
 *   4. UDP DatagramSocket
 *   5. HttpClient — synchronous GET
 *   6. HttpClient — POST with JSON body
 *   7. HttpClient — async (sendAsync + CompletableFuture)
 *   8. HttpClient — timeout, redirects, headers
 * ============================================================
 */
public class NetworkingDemo {

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  NETWORKING: SOCKETS & HTTPCLIENT");
        System.out.println("====================================\n");

        demo1_tcpEchoServer();
        demo2_multiClientServer();
        demo3_udpSocket();
        demo4_httpClientGet();
        demo5_httpClientPost();
        demo6_httpClientAsync();
        demo7_httpClientConfig();
    }

    // =========================================================
    // 1. TCP ECHO SERVER + CLIENT (in-process, threaded)
    // =========================================================
    static void demo1_tcpEchoServer() {
        System.out.println("--- 1. TCP Echo Server + Client ---");

        int port = findFreePort();
        CountDownLatch serverReady = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);

        // SERVER THREAD
        Thread serverThread = Thread.ofVirtual().start(() -> {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                serverReady.countDown(); // Signal: server is listening

                // accept() blocks until a client connects — returns a Socket
                try (Socket clientSocket = serverSocket.accept();
                     // Wrap streams in readers/writers for text comms
                     BufferedReader in  = new BufferedReader(
                         new InputStreamReader(clientSocket.getInputStream()));
                     PrintWriter    out = new PrintWriter(clientSocket.getOutputStream(), true)) {

                    String line;
                    // Read lines from client, echo them back
                    while ((line = in.readLine()) != null) {
                        System.out.println("  [Server] Received: " + line);
                        out.println("ECHO: " + line); // auto-flush (true above)
                        if (line.equals("BYE")) break;
                    }
                }
            } catch (IOException e) {
                System.err.println("  [Server] Error: " + e.getMessage());
            } finally {
                done.countDown();
            }
        });

        // CLIENT THREAD
        Thread clientThread = Thread.ofVirtual().start(() -> {
            try {
                serverReady.await(); // Wait for server to be ready

                try (Socket socket = new Socket("localhost", port);
                     PrintWriter   out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in  = new BufferedReader(
                         new InputStreamReader(socket.getInputStream()))) {

                    String[] messages = { "Hello Server", "How are you?", "BYE" };
                    for (String msg : messages) {
                        out.println(msg);
                        String response = in.readLine();
                        System.out.println("  [Client] Sent: " + msg + " → Got: " + response);
                    }
                }
            } catch (Exception e) {
                System.err.println("  [Client] Error: " + e.getMessage());
            }
        });

        // Wait for server to finish
        try {
            done.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println();
    }

    // =========================================================
    // 2. MULTI-CLIENT SERVER (handles N clients concurrently)
    // =========================================================
    static void demo2_multiClientServer() {
        System.out.println("--- 2. Multi-Client Server ---");

        int port = findFreePort();
        int numClients = 3;
        CountDownLatch serverReady  = new CountDownLatch(1);
        CountDownLatch allDone      = new CountDownLatch(numClients);

        // SERVER — spawns a virtual thread per accepted connection
        Thread.ofVirtual().start(() -> {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                serverReady.countDown();
                // Accept numClients connections
                for (int i = 0; i < numClients; i++) {
                    Socket client = serverSocket.accept();
                    // Each client gets its own virtual thread — no thread pool needed!
                    Thread.ofVirtual().start(() -> handleClient(client));
                }
            } catch (IOException e) {
                System.err.println("  [Server] " + e.getMessage());
            }
        });

        // CLIENTS — all connect concurrently
        try {
            serverReady.await();
            for (int i = 0; i < numClients; i++) {
                final int clientId = i + 1;
                Thread.ofVirtual().start(() -> {
                    try (Socket socket = new Socket("localhost", port);
                         PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                         BufferedReader in = new BufferedReader(
                             new InputStreamReader(socket.getInputStream()))) {

                        out.println("Hello from client " + clientId);
                        String response = in.readLine();
                        System.out.println("  [Client" + clientId + "] → " + response);
                    } catch (IOException e) {
                        System.err.println("  [Client" + clientId + "] Error: " + e.getMessage());
                    } finally {
                        allDone.countDown();
                    }
                });
            }
            allDone.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println();
    }

    // Each client handled in its own thread (called by the multi-client server)
    static void handleClient(Socket socket) {
        try (socket;
             BufferedReader in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter    out = new PrintWriter(socket.getOutputStream(), true)) {

            String msg = in.readLine();
            System.out.println("  [Server] Handling: \"" + msg + "\" on thread " + Thread.currentThread().getName());
            out.println("ACK: " + msg);
        } catch (IOException e) {
            System.err.println("  [handleClient] Error: " + e.getMessage());
        }
    }

    // =========================================================
    // 3. UDP DatagramSocket
    // =========================================================
    static void demo3_udpSocket() {
        System.out.println("--- 3. UDP DatagramSocket ---");
        System.out.println("  [Note] UDP is connectionless — no handshake, no guarantee of delivery");
        System.out.println("  [Use cases] DNS, gaming, streaming, VoIP — latency > reliability");

        int port = findFreePort();
        CountDownLatch serverReady = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);

        // UDP SERVER
        Thread.ofVirtual().start(() -> {
            try (DatagramSocket serverSocket = new DatagramSocket(port)) {
                byte[] buf = new byte[256];
                serverReady.countDown();

                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                serverSocket.receive(packet); // Blocks until a packet arrives

                String received = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                System.out.println("  [UDP Server] Received: " + received);

                // Reply back to sender
                byte[] reply = ("UDP-ACK: " + received).getBytes(StandardCharsets.UTF_8);
                DatagramPacket response = new DatagramPacket(
                    reply, reply.length, packet.getAddress(), packet.getPort());
                serverSocket.send(response);
            } catch (IOException e) {
                System.err.println("  [UDP Server] Error: " + e.getMessage());
            } finally {
                done.countDown();
            }
        });

        // UDP CLIENT
        Thread.ofVirtual().start(() -> {
            try {
                serverReady.await();
                try (DatagramSocket clientSocket = new DatagramSocket()) {
                    byte[] data = "Hello UDP!".getBytes(StandardCharsets.UTF_8);
                    InetAddress address = InetAddress.getByName("localhost");

                    // Send packet (fire-and-forget — no connection setup)
                    DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
                    clientSocket.send(packet);

                    // Wait for reply
                    byte[] replyBuf = new byte[256];
                    DatagramPacket reply = new DatagramPacket(replyBuf, replyBuf.length);
                    clientSocket.setSoTimeout(3000); // 3s timeout
                    clientSocket.receive(reply);

                    String replyStr = new String(reply.getData(), 0, reply.getLength(), StandardCharsets.UTF_8);
                    System.out.println("  [UDP Client] Got reply: " + replyStr);
                }
            } catch (Exception e) {
                System.err.println("  [UDP Client] Error: " + e.getMessage());
            }
        });

        try { done.await(5, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        System.out.println();
    }

    // =========================================================
    // 4. HttpClient — Synchronous GET (Java 11+)
    // =========================================================
    static void demo4_httpClientGet() {
        System.out.println("--- 4. HttpClient — Synchronous GET ---");

        HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)   // prefer HTTP/2
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://httpbin.org/get"))
            .header("Accept", "application/json")
            .header("User-Agent", "JavaNetworkingDemo/1.0")
            .GET()
            .timeout(Duration.ofSeconds(10))
            .build();

        try {
            // send() is SYNCHRONOUS — blocks until response arrives
            HttpResponse<String> response = client.send(request, BodyHandlers.ofString());

            System.out.println("  Status    : " + response.statusCode());
            System.out.println("  Version   : " + response.version());
            System.out.println("  Content-Type: "
                + response.headers().firstValue("content-type").orElse("N/A"));
            // Print first 200 chars of body
            String body = response.body();
            System.out.println("  Body (truncated): " + body.substring(0, Math.min(200, body.length())) + "...");
        } catch (Exception e) {
            System.out.println("  [Skipped — no network access]: " + e.getMessage());
        }
        System.out.println();
    }

    // =========================================================
    // 5. HttpClient — POST with JSON body
    // =========================================================
    static void demo5_httpClientPost() {
        System.out.println("--- 5. HttpClient — POST with JSON ---");

        HttpClient client = HttpClient.newHttpClient();

        String jsonBody = """
                {
                  "name": "Alice",
                  "job": "Engineer"
                }
                """;

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://httpbin.org/post"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .timeout(Duration.ofSeconds(10))
            .build();

        try {
            HttpResponse<String> response = client.send(request, BodyHandlers.ofString());
            System.out.println("  POST status: " + response.statusCode());
            // httpbin.org echoes back the JSON it received
            String body = response.body();
            int jsonStart = body.indexOf("\"json\"");
            if (jsonStart > 0) {
                System.out.println("  Echoed JSON: " + body.substring(jsonStart, Math.min(jsonStart + 80, body.length())));
            }
        } catch (Exception e) {
            System.out.println("  [Skipped — no network access]: " + e.getMessage());
        }
        System.out.println();
    }

    // =========================================================
    // 6. HttpClient — Async with CompletableFuture
    // =========================================================
    static void demo6_httpClientAsync() {
        System.out.println("--- 6. HttpClient — Async (sendAsync) ---");

        HttpClient client = HttpClient.newHttpClient();

        // Build 3 requests
        String[] urls = {
            "https://httpbin.org/delay/1",
            "https://httpbin.org/get",
            "https://httpbin.org/uuid"
        };

        // sendAsync() returns immediately with a CompletableFuture
        // All 3 fire concurrently without blocking
        @SuppressWarnings("unchecked")
        CompletableFuture<HttpResponse<String>>[] futures = new CompletableFuture[urls.length];

        for (int i = 0; i < urls.length; i++) {
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(urls[i]))
                .timeout(Duration.ofSeconds(10))
                .build();
            futures[i] = client.sendAsync(req, BodyHandlers.ofString());
        }

        // Process results as they arrive (non-blocking pipeline)
        CompletableFuture<Void> allDone = CompletableFuture.allOf(futures);

        try {
            allDone.get(15, TimeUnit.SECONDS); // Wait for ALL
            System.out.println("  All async requests completed:");
            for (int i = 0; i < futures.length; i++) {
                HttpResponse<String> resp = futures[i].get();
                System.out.printf("    [%s] → %d%n", urls[i].substring(20), resp.statusCode());
            }
        } catch (Exception e) {
            System.out.println("  [Skipped — no network access]: " + e.getClass().getSimpleName());
        }
        System.out.println();
    }

    // =========================================================
    // 7. HttpClient — Configuration Reference
    // =========================================================
    static void demo7_httpClientConfig() {
        System.out.println("--- 7. HttpClient Configuration Reference ---");
        System.out.println();

        System.out.println("""
            HTTPCLIENT BUILDER OPTIONS:
            ┌─────────────────────────────┬─────────────────────────────────────────┐
            │ Option                      │ Description                             │
            ├─────────────────────────────┼─────────────────────────────────────────┤
            │ .version(HTTP_1_1 | HTTP_2) │ Protocol version preference             │
            │ .connectTimeout(Duration)   │ Max time to establish connection        │
            │ .followRedirects(NEVER|     │ Redirect policy                         │
            │   ALWAYS|NORMAL)            │ NORMAL = follow all except HTTPS→HTTP   │
            │ .authenticator(auth)        │ HTTP Basic/Digest auth                  │
            │ .cookieHandler(handler)     │ Cookie management                       │
            │ .proxy(selector)            │ Proxy configuration                     │
            │ .sslContext(ctx)            │ Custom SSL/TLS context                  │
            │ .executor(exec)             │ Custom executor for async tasks         │
            └─────────────────────────────┴─────────────────────────────────────────┘

            BODY PUBLISHERS (request body):
              BodyPublishers.ofString(s)         — from String
              BodyPublishers.ofByteArray(bytes)  — from byte[]
              BodyPublishers.ofFile(path)        — from file
              BodyPublishers.noBody()            — no body (GET, DELETE)

            BODY HANDLERS (response body):
              BodyHandlers.ofString()            — body as String
              BodyHandlers.ofByteArray()         — body as byte[]
              BodyHandlers.ofFile(path)          — save body to file
              BodyHandlers.ofLines()             — body as Stream<String>
              BodyHandlers.ofInputStream()       — body as InputStream (streaming)
              BodyHandlers.discarding()          — discard body (status check only)

            AUTHENTICATION EXAMPLE:
              HttpClient.newBuilder()
                .authenticator(new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication("user", "pass".toCharArray());
                    }
                })
                .build();

            WEBSOCKET (Java 11+):
              client.newWebSocketBuilder()
                  .buildAsync(URI.create("wss://echo.websocket.org"), listener)
                  .thenAccept(ws -> {
                      ws.sendText("Hello!", true);
                  });
            """);
    }

    // =========================================================
    // UTILITY: find an available port
    // =========================================================
    static int findFreePort() {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        } catch (IOException e) {
            throw new RuntimeException("No free port found", e);
        }
    }
}
