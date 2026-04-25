package com.advanced._15_design_patterns;

import java.lang.reflect.*;

/**
 * ============================================================
 * PATTERN: Proxy (Structural)
 * ============================================================
 *
 * INTENT:
 *   Provide a SURROGATE for another object to control access to it — add
 *   behavior WITHOUT modifying the subject or its callers.
 *
 * COMMON FLAVORS:
 *   VIRTUAL proxy   — lazy initialization (don't load the real thing yet).
 *   PROTECTION proxy — access control / auth checks.
 *   REMOTE proxy    — stands in for an object in another process (RMI, gRPC stub).
 *   SMART proxy     — reference counting, caching, logging, metrics.
 *
 * WHERE YOU'VE SEEN IT IN JAVA:
 *   - Spring AOP — every @Transactional, @Cacheable, @Async works via a proxy.
 *   - Hibernate lazy associations — proxies that hit the DB on first access.
 *   - java.lang.reflect.Proxy — dynamic proxy for interfaces.
 *   - Mockito mocks — bytecode-generated proxies over your class.
 *
 * PROXY vs DECORATOR:
 *   Decorator ADDS behavior on an interface the caller knows.
 *   Proxy CONTROLS ACCESS to an object the caller usually isn't aware is proxied.
 *   Mechanically similar; intent differs.
 * ============================================================
 */
public class ProxyDemo {

    interface ImageLoader {
        byte[] load(String path);
    }

    /** REAL SUBJECT — expensive to construct. */
    static final class RealImageLoader implements ImageLoader {
        private final String path;
        private final byte[] bytes;
        RealImageLoader(String path) {
            this.path = path;
            System.out.println("  [real] reading " + path + " from disk…");
            this.bytes = new byte[1024];                       // pretend disk I/O
        }
        @Override public byte[] load(String p) { return bytes; }
    }

    /** VIRTUAL PROXY — defers loading until first use. */
    static final class LazyImageLoader implements ImageLoader {
        private final String path;
        private volatile RealImageLoader real;                 // double-checked locking
        LazyImageLoader(String path) { this.path = path; }
        @Override public byte[] load(String p) {
            if (real == null) {
                synchronized (this) {
                    if (real == null) real = new RealImageLoader(path);
                }
            }
            return real.load(p);
        }
    }

    /** PROTECTION PROXY — enforces auth. */
    static final class SecureImageLoader implements ImageLoader {
        private final ImageLoader delegate;
        private final String userRole;
        SecureImageLoader(ImageLoader d, String role) { this.delegate = d; this.userRole = role; }
        @Override public byte[] load(String p) {
            if (!"admin".equals(userRole) && p.contains("secret"))
                throw new SecurityException("access denied: " + p);
            return delegate.load(p);
        }
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  PROXY");
        System.out.println("====================================\n");

        System.out.println("-- Virtual proxy (lazy) --");
        ImageLoader lazy = new LazyImageLoader("photo.jpg");
        System.out.println("  constructed (no disk yet)");
        lazy.load("photo.jpg");                                // first call triggers load

        System.out.println("\n-- Protection proxy --");
        ImageLoader sec = new SecureImageLoader(new RealImageLoader("public.jpg"), "user");
        try { sec.load("secret.jpg"); }
        catch (SecurityException e) { System.out.println("  " + e.getMessage()); }

        System.out.println("\n-- Dynamic proxy (JDK reflection) --");
        ImageLoader loggedTarget = new RealImageLoader("banner.png");
        ImageLoader logged = (ImageLoader) Proxy.newProxyInstance(
                ImageLoader.class.getClassLoader(),
                new Class<?>[]{ImageLoader.class},
                (prox, method, params) -> {
                    long t = System.nanoTime();
                    Object r = method.invoke(loggedTarget, params);
                    System.out.printf("  logged %s(%s) took %d µs%n",
                            method.getName(), params[0], (System.nanoTime() - t) / 1000);
                    return r;
                });
        logged.load("banner.png");

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Spring AOP uses CGLIB (class) or JDK (interface) dynamic proxy.
              Self-invocation (this.method()) bypasses the proxy → aspect doesn't fire.
            - Hibernate's lazy proxy is the cause of LazyInitializationException
              when the session closes before the proxy is materialized.
            - For high-performance cross-cutting concerns, ByteBuddy /
              bytecode weaving is faster than reflection-based proxies.
            """);
    }
}
