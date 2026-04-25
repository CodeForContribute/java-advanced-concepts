package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: Spring Boot — Security, Actuator, Testing, AOP
 * ============================================================
 */
public class SpringAdvancedQA {

    /* ============================================================
     * Q1: How does the Spring Security filter chain work?
     * ============================================================
     *
     * MENTAL MODEL:
     *   Spring Security is a CHAIN OF SERVLET FILTERS that sits in front of
     *   your application. Each filter inspects the request and either
     *   (a) handles it (e.g., logs the user in), (b) decorates the security
     *   context, or (c) passes it down the chain. If authentication or
     *   authorization fails, a filter throws and an ExceptionTranslationFilter
     *   converts it into a 401/403.
     *
     * THE TYPICAL ORDER (simplified):
     *   1. SecurityContextPersistenceFilter
     *      Loads the SecurityContext from HttpSession (or empty for stateless).
     *
     *   2. CsrfFilter
     *      Validates CSRF token for state-changing requests.
     *
     *   3. LogoutFilter
     *      Handles /logout endpoint.
     *
     *   4. UsernamePasswordAuthenticationFilter
     *      Handles form-login POSTs.
     *
     *   5. BearerTokenAuthenticationFilter / JwtAuthenticationFilter (custom)
     *      Reads `Authorization: Bearer ...` header.
     *
     *   6. BasicAuthenticationFilter
     *      Reads `Authorization: Basic ...` header.
     *
     *   7. RequestCacheAwareFilter
     *      Restores the original request after login.
     *
     *   8. SecurityContextHolderAwareRequestFilter
     *      Wraps the request to expose getUserPrincipal etc.
     *
     *   9. AnonymousAuthenticationFilter
     *      Assigns an anonymous Authentication if none yet.
     *
     *  10. ExceptionTranslationFilter
     *      Catches AuthenticationException → 401,
     *              AccessDeniedException → 403.
     *
     *  11. AuthorizationFilter (was FilterSecurityInterceptor)
     *      Final authorization gate based on URL rules.
     *
     *   → Then DispatcherServlet → @Controller.
     *
     * WHERE IS YOUR USER LOOKUP?
     *   Inside the AuthenticationProvider (DaoAuthenticationProvider for
     *   form login). It calls UserDetailsService.loadUserByUsername(...).
     *   You typically implement that to look up the user from your DB.
     *
     * MODERN CONFIG (Spring Security 6, no WebSecurityConfigurerAdapter):
     *   @Configuration
     *   @EnableWebSecurity
     *   class SecurityConfig {
     *       @Bean
     *       SecurityFilterChain chain(HttpSecurity http) throws Exception {
     *           return http
     *               .csrf(c -> c.disable())                    // for stateless APIs
     *               .authorizeHttpRequests(a -> a
     *                   .requestMatchers("/public/**").permitAll()
     *                   .requestMatchers("/admin/**").hasRole("ADMIN")
     *                   .anyRequest().authenticated())
     *               .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
     *               .sessionManagement(s -> s.sessionCreationPolicy(STATELESS))
     *               .build();
     *       }
     *   }
     *
     * COMMON PITFALLS:
     *   - Disabling CSRF for the WHOLE app because "the API doesn't need it"
     *     while you also have form-based pages → real CSRF risk.
     *   - Configuring CORS only on @CrossOrigin → security filter rejects
     *     preflight first. Wire CORS through HttpSecurity.cors().
     *   - Using `permitAll()` on `/error` is required, otherwise error pages
     *     get a redirect loop.
     *
     * ONE-LINER TAKEAWAY:
     *   Spring Security is an ordered filter chain. Each filter does one
     *   thing; understanding the order is the fastest way to debug auth issues.
     */

    /* ============================================================
     * Q2: Stateless JWT vs session-based authentication
     * ============================================================
     *
     * SESSION-BASED:
     *   Server stores the session (in memory, Redis, or DB). Browser holds
     *   only a session ID cookie (JSESSIONID). Each request → look up session
     *   → load user.
     *
     *   PROS:  small token (just an ID), revoke = delete server-side row,
     *          natural for server-rendered apps with form login.
     *   CONS:  sticky sessions / shared session store needed in a cluster,
     *          not great for cross-domain APIs and mobile clients.
     *
     * STATELESS JWT:
     *   Server signs a JSON Web Token containing user claims. Client stores
     *   it (in localStorage or an HttpOnly cookie) and sends it on every
     *   request: `Authorization: Bearer <token>`. Server verifies the
     *   signature — no DB lookup needed for auth.
     *
     *   PROS:  server keeps no session state → trivial to scale horizontally,
     *          works across domains/mobile, integrates with OAuth2.
     *   CONS:  bigger tokens, can't easily REVOKE (the token is valid until
     *          its exp), key rotation is non-trivial, "logout" needs a
     *          blacklist or short token lifetime + refresh tokens.
     *
     * COMPARISON TABLE:
     *                       | Session         | JWT
     *   Server state         | yes             | no
     *   Revocation           | instant         | hard (need blacklist)
     *   Cross-domain         | cookie issues   | header, no problem
     *   Token size           | small (id only) | larger (claims + sig)
     *   Best for             | classic web app | API gateway / SPA / mobile
     *
     * THE COMMON MISTAKES WITH JWT:
     *   1. Storing JWT in localStorage → vulnerable to XSS. Prefer
     *      HttpOnly + Secure + SameSite cookies.
     *   2. Using `none` signing alg or symmetric HS256 across services →
     *      use RS256 (asymmetric) so resource servers only need the public key.
     *   3. Long-lived JWTs without a rotation strategy → if leaked, valid
     *      until expiry. Use short access tokens + refresh tokens.
     *   4. Putting sensitive PII in claims — JWTs are signed, NOT encrypted
     *      by default. Anyone can base64-decode them.
     *
     * DECISION RULES:
     *   - Server-rendered web app, single origin → session is simpler.
     *   - Mobile app, SPA, microservices behind an API gateway → JWT
     *     (or a session in a shared store like Redis if revocation matters).
     *
     * ONE-LINER TAKEAWAY:
     *   Sessions = stateful, easy to revoke, awkward to scale. JWT = stateless,
     *   easy to scale, hard to revoke. Pick by your scaling and revocation needs.
     */

    /* ============================================================
     * Q3: @PreAuthorize vs @Secured vs URL-based security
     * ============================================================
     *
     * URL-BASED (in HttpSecurity):
     *   .authorizeHttpRequests(a -> a
     *       .requestMatchers("/admin/**").hasRole("ADMIN")
     *       .requestMatchers("/api/**").authenticated())
     *
     *   - Coarse-grained, per-URL.
     *   - Centralized in one place — easy to audit.
     *   - Can't express "user can edit only their OWN resources".
     *
     * @Secured (legacy):
     *   @Secured("ROLE_ADMIN")
     *   public void deleteUser(...) { ... }
     *
     *   - Method-level. Only role checks. No SpEL.
     *   - Older annotation, kept for compatibility.
     *
     * @PreAuthorize / @PostAuthorize (modern, recommended):
     *   @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
     *   public User getUser(@P("userId") long userId) { ... }
     *
     *   @PostAuthorize("returnObject.owner == authentication.name")
     *   public Document load(long id) { ... }
     *
     *   - Method-level + Spring Expression Language.
     *   - Can reference method args, the return value (post), the authentication.
     *   - Required @EnableMethodSecurity (Spring Security 6+; was
     *     @EnableGlobalMethodSecurity in 5).
     *
     * DECISION RULES:
     *   - "All admin URLs need ROLE_ADMIN" → URL-based.
     *   - "This service method needs authenticated user" → @PreAuthorize.
     *   - "User can only edit their own X" → @PreAuthorize with SpEL
     *     referencing method args.
     *   - Auditing or post-condition on the result → @PostAuthorize (with caution
     *     since the method already ran).
     *
     * COMMON PITFALLS:
     *   - Forgetting @EnableMethodSecurity → annotations silently do nothing.
     *   - Self-invocation: calling a @PreAuthorize method from the same class →
     *     proxy bypass → no check. Same trap as @Transactional.
     *   - @PostAuthorize with side effects in the method — the side effect
     *     happened even though the user couldn't see the result.
     *
     * ONE-LINER TAKEAWAY:
     *   URL-based for coarse rules, @PreAuthorize with SpEL for fine-grained
     *   "can THIS user touch THAT resource" checks.
     */

    /* ============================================================
     * Q4: Actuator endpoints — what to expose, what to lock down
     * ============================================================
     *
     * WHAT IS ACTUATOR?
     *   Spring Boot Actuator exposes operational endpoints over HTTP (or JMX)
     *   for monitoring, health checks, metrics, and runtime introspection.
     *   Add `spring-boot-starter-actuator` to enable.
     *
     * KEY ENDPOINTS:
     *   /health       — liveness + readiness, used by k8s probes
     *   /info         — build/version info you've populated
     *   /metrics      — Micrometer metrics (memory, threads, GC, HTTP timings)
     *   /prometheus   — Prometheus scrape format (with micrometer-registry-prometheus)
     *   /env          — environment properties (SECRETS LIVE HERE — be careful)
     *   /beans        — every Spring bean and its dependencies
     *   /mappings     — all controller mappings
     *   /loggers      — view AND change log levels at runtime
     *   /heapdump     — download an .hprof heap dump (huge file!)
     *   /threaddump   — full thread dump
     *   /shutdown     — gracefully stop the app (disabled by default)
     *
     * EXPOSURE CONFIG:
     *   management.endpoints.web.exposure.include=health,info,prometheus
     *   management.endpoint.health.show-details=when_authorized
     *   management.endpoint.health.probes.enabled=true   # k8s-style probes
     *
     * PRODUCTION CHECKLIST:
     *   1. Expose ONLY the endpoints you actually use.
     *      Default exposes /health and /info — that's a sensible baseline.
     *   2. NEVER expose /env, /beans, /heapdump, /shutdown to public traffic.
     *   3. Bind actuator to a separate port (management.server.port=9090) and
     *      restrict it at the network/firewall level.
     *   4. Or secure it with the security chain — different role from app users.
     *
     * KUBERNETES PROBES:
     *   /actuator/health/liveness   → "is the JVM alive at all?"
     *   /actuator/health/readiness  → "can it serve traffic right now?"
     *   These use the same HealthIndicator infrastructure but report different
     *   subsets of dependencies.
     *
     * COMMON PITFALLS:
     *   - "exposure.include=*" in prod → leaks /env, /beans, etc.
     *   - /env returns property VALUES — including db.password if you stored
     *     it as a plain property. Use Sanitizer or move secrets to Vault.
     *   - /heapdump on a busy app freezes it for seconds while writing.
     *
     * ONE-LINER TAKEAWAY:
     *   Actuator is essential for ops; only expose health/info/metrics by
     *   default, and lock down /env, /beans, /heapdump, /shutdown.
     */

    /* ============================================================
     * Q5: @SpringBootTest vs @WebMvcTest vs @DataJpaTest — slice tests
     * ============================================================
     *
     * @SpringBootTest:
     *   - Loads the FULL application context (every bean Spring would create).
     *   - Slowest. Use for end-to-end integration tests.
     *   - Optional: webEnvironment = RANDOM_PORT to start a real Tomcat.
     *
     * @WebMvcTest(MyController.class):
     *   - Loads ONLY the web layer: controllers, ControllerAdvice, filters,
     *     interceptors, message converters. Mocks MockMvc.
     *   - DOES NOT load services, repositories, JPA, security beans.
     *   - You provide collaborators with @MockBean.
     *   - Fast. Use for "controller returns 400 on bad input" tests.
     *
     * @DataJpaTest:
     *   - Loads ONLY JPA components: EntityManager, repositories, DataSource.
     *   - Uses an in-memory DB by default (H2). Override with @AutoConfigureTestDatabase.
     *   - Each test runs in a transaction that's ROLLED BACK at the end.
     *   - Use for repository/JPQL tests.
     *
     * OTHER SLICES:
     *   @JsonTest         — Jackson + JsonTesters
     *   @RestClientTest   — RestTemplate/WebClient with MockRestServiceServer
     *   @WebFluxTest      — reactive equivalent of @WebMvcTest
     *
     * DECISION RULES:
     *   - Test the controller mapping, validation, JSON shape → @WebMvcTest.
     *   - Test the repository's custom query → @DataJpaTest.
     *   - Test the full stack (HTTP → controller → service → DB) →
     *     @SpringBootTest with RANDOM_PORT and TestRestTemplate.
     *   - Test pure service logic with no Spring at all → plain JUnit + Mockito.
     *
     * SPEED COMPARISON:
     *   Slice tests are 5-20x faster than @SpringBootTest because they
     *   load fewer beans. Spring caches contexts across tests, so use
     *   the SAME slice annotations everywhere to maximize cache hits.
     *
     * COMMON PITFALLS:
     *   - @WebMvcTest doesn't load your custom security config — you get
     *     401 unexpectedly. Either import your config or use @AutoConfigureMockMvc.
     *   - @DataJpaTest with H2 may pass tests that fail on real Postgres
     *     (different SQL dialects). Use Testcontainers for production parity.
     *   - Mixing @SpringBootTest and slice tests in the same suite kills
     *     the context cache. Pick one approach per package.
     *
     * ONE-LINER TAKEAWAY:
     *   Match the slice to the layer you're testing. Reach for full
     *   @SpringBootTest only when you really need an end-to-end run.
     */

    /* ============================================================
     * Q6: @MockBean vs @Mock vs @Spy
     * ============================================================
     *
     * @Mock (Mockito):
     *   - Pure Mockito. Creates a mock object. NO Spring context.
     *   - Use in plain JUnit tests with @ExtendWith(MockitoExtension.class).
     *
     * @Spy (Mockito):
     *   - Wraps a REAL object so you can stub SOME methods and let others
     *     run normally.
     *   - Useful for partial mocks, but a smell — if you need it, your
     *     class probably has too many responsibilities.
     *
     * @MockBean (Spring Boot Test, since 1.4):
     *   - Replaces a bean in the SPRING CONTEXT with a Mockito mock for the
     *     test's duration. Other beans that depend on it get the mock.
     *   - Use in @SpringBootTest / @WebMvcTest / @DataJpaTest.
     *   - DRAWBACK: each unique combination of @MockBean DESTROYS the
     *     context cache for other tests → slower test suite.
     *
     * DEPRECATION NOTE:
     *   @MockBean is deprecated in Spring Boot 3.4+ in favor of
     *   @MockitoBean (and @MockitoSpyBean for spies), introduced in
     *   Spring Framework 6.2. Same idea, modernized API.
     *
     * EXAMPLE:
     *   @WebMvcTest(UserController.class)
     *   class UserControllerTest {
     *       @Autowired MockMvc mvc;
     *       @MockBean UserService userService;     // mock injected into controller
     *
     *       @Test
     *       void getUser_returns404_whenMissing() throws Exception {
     *           when(userService.find(1L)).thenReturn(Optional.empty());
     *           mvc.perform(get("/users/1")).andExpect(status().isNotFound());
     *       }
     *   }
     *
     * DECISION RULES:
     *   - Pure unit test, no Spring → @Mock.
     *   - Spring slice test, need to fake a collaborator → @MockBean.
     *   - Want to keep most behavior of a real bean and stub one method →
     *     @Spy / @SpyBean — but reconsider the design first.
     *
     * COMMON PITFALLS:
     *   - @MockBean on a bean that's @Lazy or @Scope("prototype") → confusing
     *     interactions with the proxy. Test the real thing instead.
     *   - Mocking a final method/class without mockito-inline → silent failure.
     *   - Using @MockBean per test method → context cache thrashes; unify
     *     mocks at the class level.
     *
     * ONE-LINER TAKEAWAY:
     *   @Mock for plain JUnit, @MockBean for Spring tests. @MockBean is
     *   convenient but kills context caching — use it sparingly.
     */

    /* ============================================================
     * Q7: AOP proxy caveats — self-invocation, private/final, JDK vs CGLIB
     * ============================================================
     *
     * HOW SPRING AOP WORKS:
     *   At bean creation time, Spring wraps the target object in a PROXY.
     *   When another bean calls a method, the call goes proxy → advice →
     *   target. When you call this.method() inside the target, the proxy
     *   isn't involved → no advice runs.
     *
     * THE CAVEATS:
     *
     *   1. SELF-INVOCATION
     *      this.cachedMethod() inside the same bean bypasses the proxy →
     *      @Cacheable, @Transactional, @Async, @PreAuthorize, custom @Aspect
     *      ALL silently skip their advice.
     *      Fix: move the method to another bean, or self-inject.
     *
     *   2. PRIVATE METHODS
     *      Proxies (both JDK and CGLIB) cannot intercept private calls.
     *      @Transactional on a private method does nothing.
     *      Fix: make it package-private or public.
     *
     *   3. FINAL METHODS / FINAL CLASSES (CGLIB only)
     *      CGLIB extends the target class. final classes can't be subclassed,
     *      final methods can't be overridden → no advice.
     *      Fix: drop final, or use JDK proxies (only works for interfaces).
     *
     *   4. STATIC METHODS
     *      Belong to the class, not the instance → not proxyable. Don't put
     *      AOP annotations on them.
     *
     *   5. JDK PROXY vs CGLIB PROXY
     *      - JDK proxy: implements the bean's INTERFACES. Used when the bean
     *        implements at least one interface.
     *      - CGLIB proxy: subclasses the bean's CLASS. Used when no interfaces,
     *        or when proxyTargetClass = true.
     *      - Spring Boot defaults to CGLIB (proxyTargetClass = true) since 2.x.
     *
     *   6. CONSTRUCTORS aren't intercepted — the target is constructed first,
     *      then wrapped. Don't put AOP annotations on constructors.
     *
     * HOW TO SPOT SELF-INVOCATION BUGS:
     *   - "@Transactional rollback didn't happen" → check if you called the
     *     transactional method from another method in the same class.
     *   - "@Cacheable returns a fresh result every time" → same.
     *   - "@Async runs synchronously" → same.
     *
     * THE FIXES (in order of preference):
     *   1. Move the advised method to a different bean (best — also better design).
     *   2. Self-inject (@Autowired private MyService self; self.method();).
     *   3. ApplicationContext.getBean(MyService.class).method() — works but ugly.
     *   4. Switch to AspectJ load-time weaving — heavy, rare.
     *
     * COMMON PITFALLS:
     *   - "@Async on a Service that calls another @Async method on `this` —
     *     only the FIRST call is async."
     *   - JPA repository methods can't be advised — they're proxies themselves
     *     and Spring composes them; adding @Transactional has subtle interactions.
     *
     * ONE-LINER TAKEAWAY:
     *   Spring AOP only intercepts external calls through the proxy. Avoid
     *   self-invocation, private/final methods, and constructors when you
     *   need @Transactional, @Cacheable, @Async, or @PreAuthorize to fire.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: Spring Advanced");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1. Spring Security filter chain
            Q2. Stateless JWT vs session-based authentication
            Q3. @PreAuthorize vs @Secured vs URL-based security
            Q4. Actuator endpoints — what to expose, what to lock down
            Q5. @SpringBootTest vs @WebMvcTest vs @DataJpaTest
            Q6. @MockBean vs @Mock vs @Spy
            Q7. AOP proxy caveats — self-invocation, private/final, JDK vs CGLIB
        """);
    }
}
