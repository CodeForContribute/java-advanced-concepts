package com.advanced._15_design_patterns;

/**
 * ============================================================
 * DESIGN PATTERN: Builder
 * ============================================================
 *
 * What: Separates the construction of a complex object from its
 *       representation, allowing step-by-step construction.
 *
 * When: - Object has many optional parameters
 *       - Telescoping constructors are getting unwieldy
 *       - You want immutable objects with a readable creation API
 * ============================================================
 */
public class BuilderDemo {

    // =========================================================
    // BUILDER PATTERN
    // =========================================================
    // The class is immutable (all fields final), but the builder
    // lets you set fields incrementally before creating the object.

    static class HttpRequest {
        private final String method;
        private final String url;
        private final String body;
        private final String contentType;
        private final int timeout;
        private final boolean followRedirects;

        // Private constructor — only the Builder can create instances
        private HttpRequest(Builder builder) {
            this.method = builder.method;
            this.url = builder.url;
            this.body = builder.body;
            this.contentType = builder.contentType;
            this.timeout = builder.timeout;
            this.followRedirects = builder.followRedirects;
        }

        @Override
        public String toString() {
            return "HttpRequest{method='%s', url='%s', body='%s', contentType='%s', timeout=%d, followRedirects=%b}"
                    .formatted(method, url, body, contentType, timeout, followRedirects);
        }

        // The Builder — a static inner class
        static class Builder {
            // Required parameters
            private final String method;
            private final String url;

            // Optional parameters with defaults
            private String body = "";
            private String contentType = "text/plain";
            private int timeout = 30_000;
            private boolean followRedirects = true;

            // Builder constructor takes required params
            Builder(String method, String url) {
                this.method = method;
                this.url = url;
            }

            // Each setter returns 'this' for fluent chaining
            Builder body(String body) {
                this.body = body;
                return this;
            }

            Builder contentType(String contentType) {
                this.contentType = contentType;
                return this;
            }

            Builder timeout(int timeout) {
                this.timeout = timeout;
                return this;
            }

            Builder followRedirects(boolean followRedirects) {
                this.followRedirects = followRedirects;
                return this;
            }

            // build() creates the immutable object
            HttpRequest build() {
                // Validate here if needed
                if (url == null || url.isBlank()) {
                    throw new IllegalStateException("URL is required");
                }
                return new HttpRequest(this);
            }
        }
    }

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  BUILDER PATTERN");
        System.out.println("====================================\n");

        // Minimal request — just required fields
        HttpRequest get = new HttpRequest.Builder("GET", "https://api.example.com/users")
                .build();
        System.out.println("  GET:  " + get);

        // Full request — with optional fields
        HttpRequest post = new HttpRequest.Builder("POST", "https://api.example.com/users")
                .body("{\"name\": \"Alice\"}")
                .contentType("application/json")
                .timeout(5000)
                .followRedirects(false)
                .build();
        System.out.println("  POST: " + post);

        // Compare with telescoping constructor approach (what Builder avoids):
        // new HttpRequest("POST", "https://...", "{...}", "application/json", 5000, false)
        // ^ Which parameter is which? Hard to read, easy to mix up!

        System.out.println();
        System.out.println("--- Validation ---");
        try {
            new HttpRequest.Builder("GET", "").build();
        } catch (IllegalStateException e) {
            System.out.println("  Build failed: " + e.getMessage());
        }

        System.out.println();
        System.out.println("--- Builder Pattern Variants ---");
        System.out.println("""
          1. CLASSIC BUILDER (shown above)
             - Static inner Builder class
             - Fluent chaining with 'return this'
             - build() produces the final immutable object

          2. LOMBOK @Builder
             - Generates the Builder at compile time
             - Zero boilerplate
             - Common in Spring Boot apps

          3. STEP BUILDER
             - Forces a specific order of required fields
             - Each step returns a different interface
             - Compile-time guarantee that required fields are set

          4. RECORD + BUILDER
             - Record holds the data (immutability built-in)
             - Static Builder nested inside the record
             - Best of both worlds in modern Java

          WHEN NOT TO USE:
            - Fewer than 4-5 parameters → just use a constructor
            - All parameters are required → no benefit over a constructor
        """);
    }
}
