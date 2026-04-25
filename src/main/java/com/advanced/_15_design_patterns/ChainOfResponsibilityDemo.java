package com.advanced._15_design_patterns;

import java.util.*;

/**
 * ============================================================
 * PATTERN: Chain of Responsibility (Behavioral)
 * ============================================================
 *
 * INTENT:
 *   Pass a request along a chain of handlers. Each handler decides to
 *   process the request, modify it, short-circuit, and/or forward it.
 *   The SENDER doesn't know which handler (if any) will handle it.
 *
 * SHAPE:
 *   Handler #1 → Handler #2 → Handler #3 → end
 *   Each handler has a reference to the NEXT and a method like handle(req).
 *
 * WHERE YOU'VE SEEN IT IN JAVA:
 *   - Servlet Filters + FilterChain.doFilter(req, res).
 *   - Spring Security's filter chain (auth, CSRF, CORS, authz, …).
 *   - Spring Interceptors (HandlerInterceptor).
 *   - Logging frameworks (Logger parents forward up the hierarchy).
 *   - HTTP client / server middleware (Netty pipeline, OkHttp Interceptors).
 *
 * VARIANTS:
 *   PURE CHAIN  — each handler either fully handles or forwards.
 *   PIPELINE    — every handler runs; each contributes (before/after).
 *   MIDDLEWARE  — handler receives `next`, can run code before AND after
 *                 calling next() (Spring Filter, Express.js, Gin).
 *
 * TRADEOFFS:
 *   + Decouple sender from receiver; add / reorder handlers freely.
 *   + Each handler has single responsibility.
 *   − "It just passed through without doing anything" bugs are annoying to
 *     debug — add logging and an explicit fallthrough policy.
 * ============================================================
 */
public class ChainOfResponsibilityDemo {

    // =========================================================
    // Request passed through the chain
    // =========================================================
    static final class HttpRequest {
        final String method;
        final String path;
        final Map<String, String> headers;
        boolean authenticated = false;
        String user;
        HttpRequest(String method, String path, Map<String, String> h) {
            this.method = method; this.path = path; this.headers = h;
        }
    }

    // =========================================================
    // Middleware-style handler
    // =========================================================
    @FunctionalInterface
    interface Middleware {
        /** Return true = continue to next; false = short-circuit. */
        boolean handle(HttpRequest req, Iterator<Middleware> next);
    }

    /** The runner wires the list into a chain. */
    static boolean run(HttpRequest req, List<Middleware> chain) {
        Iterator<Middleware> it = chain.iterator();
        return invokeNext(req, it);
    }

    static boolean invokeNext(HttpRequest req, Iterator<Middleware> it) {
        if (!it.hasNext()) return true;
        return it.next().handle(req, it);
    }

    // =========================================================
    // Concrete middlewares
    // =========================================================
    static final Middleware LOGGING = (req, next) -> {
        long t = System.nanoTime();
        System.out.println("  [log]  → " + req.method + " " + req.path);
        boolean ok = invokeNext(req, next);
        System.out.printf("  [log]  ← %s (%s) %.2fms%n",
                req.path, ok ? "ok" : "rejected",
                (System.nanoTime() - t) / 1_000_000.0);
        return ok;
    };

    static final Middleware AUTH = (req, next) -> {
        String h = req.headers.get("Authorization");
        if (h == null || !h.startsWith("Bearer ")) {
            System.out.println("  [auth] 401 missing token");
            return false;                                      // SHORT-CIRCUIT
        }
        req.authenticated = true;
        req.user = h.substring("Bearer ".length());
        return invokeNext(req, next);
    };

    static final Middleware RATE_LIMIT = new Middleware() {
        private final Map<String, Integer> hits = new HashMap<>();
        @Override public boolean handle(HttpRequest req, Iterator<Middleware> next) {
            int n = hits.merge(req.user, 1, Integer::sum);
            if (n > 3) {
                System.out.println("  [rl]   429 for " + req.user);
                return false;
            }
            return invokeNext(req, next);
        }
    };

    static final Middleware HANDLER = (req, next) -> {
        System.out.println("  [app]  200 " + req.path + " for " + req.user);
        return true;
    };

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  CHAIN OF RESPONSIBILITY");
        System.out.println("====================================\n");

        List<Middleware> chain = List.of(LOGGING, AUTH, RATE_LIMIT, HANDLER);

        System.out.println("-- anon request --");
        run(new HttpRequest("GET", "/home", Map.of()), chain);

        System.out.println("\n-- bob, 5 requests --");
        for (int i = 0; i < 5; i++)
            run(new HttpRequest("GET", "/api/data",
                    Map.of("Authorization", "Bearer bob")), chain);

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - The "next callback" form is the modern middleware pattern
              (Express, Koa, Spring Filter). More flexible than a linked list.
            - Ordering is a CONTRACT: auth before authz, CORS before everything,
              logging outermost so it captures both paths.
            - Prefer stateless handlers; if you need per-request state, thread
              it through the request object, not through the chain itself.
            """);
    }
}
