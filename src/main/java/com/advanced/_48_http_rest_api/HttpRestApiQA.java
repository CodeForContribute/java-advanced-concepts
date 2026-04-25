package com.advanced._48_http_rest_api;

/**
 * ============================================================
 * INTERVIEW Q&A: HTTP, REST, and API Design
 * ============================================================
 */
public class HttpRestApiQA {

    /* ============================================================
     * Q1: HTTP methods — GET, POST, PUT, PATCH, DELETE semantics
     * ============================================================
     *
     * THE TABLE YOU MUST KNOW COLD:
     *
     *   METHOD   SAFE   IDEMPOTENT   TYPICAL USE
     *   GET      yes    yes          fetch resource; cacheable
     *   HEAD     yes    yes          like GET without body (checks, size)
     *   OPTIONS  yes    yes          CORS preflight, capability discovery
     *   POST     no     no           create child resource or non-idempotent action
     *   PUT      no     yes          replace entire resource at known URI
     *   PATCH    no     no*          partial update (JSON Patch / Merge Patch)
     *   DELETE   no     yes          remove resource
     *
     *   * PATCH is idempotent if the patch is absolute (JSON Merge Patch with
     *     fixed values). Not idempotent for "add $10 to balance" style ops.
     *
     * SAFE = does not change server state (read-only).
     * IDEMPOTENT = calling N times == calling once (same end state).
     *
     * DESIGN RULES:
     *   - POST /charges is NOT idempotent → require Idempotency-Key header
     *     on any non-idempotent action that might be retried. Server stores
     *     (key → response) for ~24h so the retry returns the same answer.
     *   - PUT replaces the whole resource. If the client omits a field, it's
     *     gone. Partial update → PATCH.
     *   - "Action" endpoints (POST /orders/123/cancel) are fine in REST when
     *     the action doesn't fit a CRUD verb.
     *
     * ONE-LINER TAKEAWAY:
     *   Safe & idempotent = cheap to retry. Non-idempotent = needs an
     *   idempotency key. Know which is which for every endpoint.
     */

    /* ============================================================
     * Q2: Status codes — what signal do they send?
     * ============================================================
     *
     * 2xx — SUCCESS
     *   200 OK                — generic success with body
     *   201 Created           — new resource; include Location header
     *   202 Accepted          — async, will process later
     *   204 No Content        — success, nothing to return (typical for DELETE)
     *
     * 3xx — REDIRECTION
     *   301 Moved Permanently — cached by browsers/proxies; use carefully
     *   302 Found             — temporary redirect
     *   304 Not Modified      — conditional GET cache hit (ETag / If-None-Match)
     *
     * 4xx — CLIENT ERROR (don't retry without changing request)
     *   400 Bad Request           — malformed syntax / validation failure
     *   401 Unauthorized          — no / invalid credentials (misnamed: really "unauthenticated")
     *   403 Forbidden             — authenticated but not allowed
     *   404 Not Found             — resource doesn't exist
     *   405 Method Not Allowed    — include Allow header with permitted methods
     *   409 Conflict              — state conflict (duplicate, version mismatch)
     *   410 Gone                  — permanently deleted (different from 404)
     *   412 Precondition Failed   — If-Match ETag mismatch (optimistic locking)
     *   415 Unsupported Media Type — wrong Content-Type
     *   422 Unprocessable Entity  — syntactically valid but semantically wrong
     *   429 Too Many Requests     — rate limited; include Retry-After
     *
     * 5xx — SERVER ERROR (safe to retry IDEMPOTENT ops with backoff)
     *   500 Internal Server Error — unhandled exception
     *   502 Bad Gateway           — upstream sent garbage
     *   503 Service Unavailable   — overloaded / maintenance; include Retry-After
     *   504 Gateway Timeout       — upstream didn't respond
     *
     * COMMON MISTAKES:
     *   - 200 with {"error": true} in body. Breaks HTTP tooling, monitoring,
     *     and caching. Use a 4xx/5xx with a body describing the error.
     *   - 401 vs 403. 401 = "I don't know who you are". 403 = "I know you but
     *     you can't do this".
     *   - Returning 500 for validation errors. Use 400 or 422.
     *
     * ONE-LINER TAKEAWAY:
     *   The HTTP status IS part of your API contract. Clients, proxies, and
     *   monitoring all rely on it — don't lie with 200s.
     */

    /* ============================================================
     * Q3: REST maturity + Richardson Model
     * ============================================================
     *
     * RICHARDSON MATURITY MODEL:
     *   Level 0 — one URI, one verb (POST). RPC over HTTP.
     *   Level 1 — multiple resources (/users, /orders) but one verb.
     *   Level 2 — uses HTTP verbs and status codes properly. ("pragmatic REST")
     *   Level 3 — HATEOAS: responses contain links to next valid actions.
     *             Rare in practice; adds complexity most clients don't use.
     *
     * MOST REAL APIs ARE LEVEL 2. Don't apologize for it in interviews —
     * acknowledge the tradeoff.
     *
     * REST vs RPC:
     *   REST is resource-oriented (nouns, state transfer, uniform interface).
     *   RPC is method-oriented (verbs, procedure calls). gRPC is modern RPC.
     *
     * WHEN REST vs WHEN gRPC:
     *   REST/JSON  — public APIs, browsers, ecosystem maturity, caching.
     *   gRPC/proto — internal service-to-service, strong schemas, streaming,
     *                lower latency, polyglot. Needs HTTP/2.
     *   GraphQL    — client-driven queries, aggregation across services.
     *                Great for mobile/BFF; complex authz and caching.
     *
     * ONE-LINER TAKEAWAY:
     *   REST wins on HTTP-native tooling + caching. gRPC wins on internal
     *   performance + schema. GraphQL wins when clients need flexibility.
     */

    /* ============================================================
     * Q4: Versioning, pagination, filtering
     * ============================================================
     *
     * VERSIONING STRATEGIES:
     *   URI version        /v1/users            — easy to route; breaks "cool URIs"
     *   Header version     Accept: application/vnd.api.v1+json — invisible in browser
     *   Query param        /users?v=1           — hacky but trivial
     *   Content negotiation — server picks latest compatible version
     *
     *   Rule: once published, NEVER break a version. Add v2 and deprecate v1
     *   with Sunset header and telemetry on who still calls it.
     *
     * PAGINATION:
     *   OFFSET / LIMIT
     *     /users?offset=200&limit=50
     *     + Simple, jump to any page.
     *     − OFFSET 100000 is slow (DB skips 100k rows). Inconsistent if data
     *       mutates during paging (duplicates/skips).
     *
     *   CURSOR / KEYSET
     *     /users?after=eyJpZCI6MTIzfQ&limit=50
     *     Next page = "id > last_seen_id" (indexed scan).
     *     + Stable even under writes; fast even at page 1000.
     *     − Can't random-jump to page N.
     *
     *   Use cursor pagination for anything beyond ~1000 rows. Encode cursor
     *   (base64 JSON) so clients treat it as opaque.
     *
     * FILTERING / SORTING:
     *   /users?status=active&sort=-createdAt,name
     *   Prefer allowlist of sortable fields (to prevent full-table scans on
     *   unindexed columns → DoS vector).
     *
     * SPARSE FIELDSETS:
     *   /users?fields=id,name  — return fewer fields, save bandwidth.
     *
     * ONE-LINER TAKEAWAY:
     *   URI versioning + cursor pagination + allowlisted sort/filter is the
     *   robust default. Only expose random-page access for admin tools.
     */

    /* ============================================================
     * Q5: Caching, ETags, conditional requests
     * ============================================================
     *
     * CACHE-CONTROL DIRECTIVES:
     *   public                — any cache may store
     *   private               — only the client browser may cache
     *   no-cache              — always revalidate before using
     *   no-store              — don't store at all (sensitive data)
     *   max-age=N             — fresh for N seconds
     *   stale-while-revalidate=N — use stale up to N sec while refreshing in background
     *
     * ETAG FLOW (optimistic strategy):
     *   1. Client GETs /users/123 → ETag: "v4"
     *   2. Later GET /users/123 with If-None-Match: "v4"
     *   3. Server compares; if unchanged → 304 Not Modified (no body).
     *
     * CONDITIONAL WRITE (optimistic locking):
     *   PUT /users/123  If-Match: "v4"
     *     → 200 if version matches (server bumps to v5)
     *     → 412 Precondition Failed if it's now v5 (someone else updated first)
     *
     * WEAK vs STRONG ETAG:
     *   "abc" strong: byte-for-byte identical.
     *   W/"abc" weak: semantically equivalent (acceptable for gzip diff etc.)
     *
     * VARY HEADER:
     *   Vary: Accept-Encoding   — cache per encoding (gzip/brotli separately)
     *   Vary: Authorization     — don't cache across users (or use private)
     *
     * ONE-LINER TAKEAWAY:
     *   ETags turn GET-then-PUT into a safe optimistic update. Cache-Control
     *   on GETs saves huge amounts of server load at the edge.
     */

    /* ============================================================
     * Q6: Authentication & authorization — cookies, JWT, OAuth2
     * ============================================================
     *
     * SESSION COOKIES:
     *   Server stores session; sets Set-Cookie: sid=abc; HttpOnly; Secure; SameSite=Lax
     *   + Server can revoke instantly (delete session row).
     *   − Horizontal scaling needs sticky sessions or shared session store.
     *
     * JWT (stateless bearer token):
     *   header.payload.signature  — base64url, signed (HS256 symmetric or RS256 asymmetric).
     *   + Stateless; API gateways / services verify signature alone.
     *   − Hard to REVOKE before expiry. Large (headers grow). Choose short expiry +
     *     refresh token. Never store secrets in JWT.
     *
     * OAUTH2 FLOWS:
     *   AUTHORIZATION CODE + PKCE — standard for web/mobile apps.
     *       User redirects to IdP → IdP returns code → app exchanges for tokens.
     *       PKCE (code_verifier/code_challenge) prevents code-interception attacks.
     *   CLIENT CREDENTIALS        — service-to-service (machine identity).
     *   DEVICE CODE               — TVs / CLI ("enter this code at https://...")
     *   PASSWORD                  — DEPRECATED. Don't use.
     *   IMPLICIT                  — DEPRECATED (use code+PKCE instead).
     *
     * OIDC: OpenID Connect = OAuth2 + identity. Adds id_token (JWT with user claims).
     *
     * AUTHORIZATION MODELS:
     *   RBAC  — roles with permissions. Simple, coarse-grained.
     *   ABAC  — policy against attributes (who, what, when, where).
     *   ReBAC — relationship-based (Google Zanzibar, SpiceDB, OpenFGA).
     *           "can Alice view doc X?" = graph query. Scales to sharing UX.
     *
     * CSRF:
     *   Cookie-based auth is vulnerable (browser auto-sends cookies). Mitigations:
     *   SameSite=Lax/Strict, CSRF token in header, double-submit cookie pattern.
     *   Bearer-token APIs (Authorization header) are NOT vulnerable — no auto-send.
     *
     * ONE-LINER TAKEAWAY:
     *   Web app + server session = cookies. API for many clients = OAuth2 Auth
     *   Code + PKCE → JWT. Keep JWT short-lived; use refresh tokens for lifetime.
     */

    /* ============================================================
     * Q7: Rate limiting, quotas, and abuse protection
     * ============================================================
     *
     *   PER-USER limits     — after auth, X req/sec per user-id
     *   PER-IP limits       — before auth, X req/sec per source IP
     *   PER-ENDPOINT limits — expensive endpoints get lower quotas
     *   GLOBAL limits       — protect shared infra (DB, downstream API)
     *
     * ALGORITHMS (details in _43_lld_case_studies/RateLimiterDesign.java):
     *   Token bucket — allows bursts up to capacity, refills at steady rate.
     *   Leaky bucket — smooths into a fixed output rate.
     *   Sliding window log / counter — precise but more memory.
     *
     * RESPONSES:
     *   429 Too Many Requests
     *   Retry-After: 30
     *   X-RateLimit-Limit: 100
     *   X-RateLimit-Remaining: 0
     *   X-RateLimit-Reset: 1708000000
     *
     * ABUSE PROTECTION:
     *   - CAPTCHAs / device attestation on signup endpoints.
     *   - Exponential-backoff on auth failure to prevent credential stuffing.
     *   - Web Application Firewall (CloudFlare, AWS WAF) for L7 floods.
     *
     * ONE-LINER TAKEAWAY:
     *   Apply limits at multiple granularities (IP + user + endpoint).
     *   Always return 429 with Retry-After so well-behaved clients back off.
     */

    /* ============================================================
     * Q8: API design mistakes to call out in review
     * ============================================================
     *
     *   1. UNBOUNDED LIST ENDPOINTS — "/users" returns 1M rows. Always paginate
     *      and cap max limit.
     *
     *   2. LEAKY ABSTRACTIONS — exposing DB column names, SQL errors, stack
     *      traces. Wrap errors: {error: {code, message, details}}.
     *
     *   3. INCONSISTENT ERROR SHAPES — one endpoint returns a string, another
     *      an object. Standardize (RFC 7807 Problem Details: type/title/status/detail).
     *
     *   4. NO CORRELATION ID — can't trace a request across services. Require
     *      X-Request-Id (generate if missing) and pass through everywhere.
     *
     *   5. SENSITIVE DATA IN URL — passwords, tokens in query string. URLs
     *      are logged in access logs, proxies, browser history. Use headers or body.
     *
     *   6. CHATTY APIs — N+1 over HTTP. "get user, then for each order get items".
     *      Offer bulk endpoints or GraphQL-like field selection.
     *
     *   7. MUTATING GET — GET /orders/123/delete. Bots, prefetchers, and link
     *      scanners will call GETs. Never use GET for mutations.
     *
     *   8. MISSING DEPRECATION PATH — drop a field → everyone breaks. Add a
     *      Sunset header + release notes + telemetry before removal.
     *
     *   9. NO CLIENT BACKOFF GUIDANCE — 500 without Retry-After → clients
     *      hammer in a retry loop. Always signal when to retry.
     *
     * ONE-LINER TAKEAWAY:
     *   Consistent errors, correlation IDs, sane pagination, and clear
     *   deprecation are the low-effort habits of a mature API.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  HTTP / REST API — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. HTTP methods — safety & idempotency
          Q2. Status codes — 2xx / 3xx / 4xx / 5xx semantics
          Q3. REST maturity, REST vs gRPC vs GraphQL
          Q4. Versioning, pagination (offset vs cursor), filtering
          Q5. Caching, ETags, conditional requests
          Q6. Auth — cookies / JWT / OAuth2 / RBAC vs ABAC vs ReBAC
          Q7. Rate limiting & abuse protection
          Q8. API design anti-patterns
          """);
    }
}
