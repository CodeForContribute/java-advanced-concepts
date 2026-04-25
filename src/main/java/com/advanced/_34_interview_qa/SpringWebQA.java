package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: Spring Boot — Web & REST
 * ============================================================
 */
public class SpringWebQA {

    /* ============================================================
     * Q1: @Controller vs @RestController vs @ResponseBody
     * ============================================================
     *
     * CORE DISTINCTION:
     *   @Controller    — returns a VIEW NAME; Spring looks it up via a
     *                    ViewResolver (Thymeleaf, JSP, etc.) and renders HTML.
     *   @RestController = @Controller + @ResponseBody on every method.
     *                    Returns the object directly, serialized to JSON
     *                    (or whatever HttpMessageConverter supports).
     *   @ResponseBody  — method-level: "don't look up a view, serialize
     *                    the return value into the response body."
     *
     * EXAMPLE:
     *   @Controller
     *   class HomeController {
     *       @GetMapping("/home")
     *       String home(Model m) {
     *           m.addAttribute("user", ...);
     *           return "home";              // renders templates/home.html
     *       }
     *
     *       @GetMapping("/api/user")
     *       @ResponseBody                   // serialize to JSON instead
     *       User userJson() { return ...; }
     *   }
     *
     *   // Equivalently:
     *   @RestController
     *   class UserApi {
     *       @GetMapping("/api/user") User user() { return ...; }  // always JSON
     *   }
     *
     * DECISION RULES:
     *   - Building a JSON REST API → @RestController.
     *   - Returning server-rendered HTML → @Controller.
     *   - Mixed → @Controller + @ResponseBody where needed.
     *
     * COMMON PITFALLS:
     *   - Using @RestController but returning a String expecting a view →
     *     you get the literal string in the response body, not a rendered page.
     *   - Returning a Page<Entity> directly without a DTO → leaking entity
     *     fields (lazy proxies, JPA metadata) into JSON.
     *
     * ONE-LINER TAKEAWAY:
     *   @RestController = "always JSON, never views". Use it for REST APIs
     *   and @Controller for MVC pages.
     */

    /* ============================================================
     * Q2: Filter vs Interceptor vs AOP @Aspect
     * ============================================================
     *
     * THREE LAYERS, EACH CLOSER TO YOUR CONTROLLER:
     *
     *   1. SERVLET FILTER (jakarta.servlet.Filter)
     *      - Lowest level. Runs before Spring's DispatcherServlet even sees
     *        the request. Can short-circuit entirely.
     *      - Operates on ServletRequest/Response — no Spring context.
     *      - Use for: auth (Spring Security), CORS, GZIP, logging raw requests.
     *
     *   2. HandlerInterceptor (Spring MVC)
     *      - Runs AFTER DispatcherServlet determined the handler, before/after
     *        the controller method.
     *      - Three hooks: preHandle, postHandle, afterCompletion.
     *      - Has access to the HandlerMethod (controller method reflection).
     *      - Use for: request timing, MDC setup, locale, per-controller auth.
     *
     *   3. AOP @Aspect (@Around @Before @After)
     *      - Runs around any Spring-managed bean method, not just controllers.
     *      - Access to method arguments, return value, exceptions — fully typed.
     *      - Use for: method-level caching, @Transactional (AOP underneath),
     *        retry, audit logging, method security (@PreAuthorize).
     *
     * REQUEST PIPELINE VISUAL:
     *   Request → Filter chain → DispatcherServlet → HandlerInterceptor
     *           → AOP advice → Controller method → AOP advice (return)
     *           → HandlerInterceptor (postHandle) → Filter chain (out)
     *           → Response
     *
     * DECISION TABLE:
     *   Cross-cutting concern                     | Tool
     *   ----------------------------------------- | -------------------
     *   Auth, CORS, GZIP, request logging         | Filter
     *   Request timing, MDC, per-handler logic    | HandlerInterceptor
     *   Method-level caching / retry / audit      | AOP @Aspect
     *   Transaction boundaries                    | @Transactional (AOP)
     *
     * COMMON PITFALLS:
     *   - Trying to access Spring beans from a raw Filter → awkward.
     *     Use DelegatingFilterProxy or OncePerRequestFilter.
     *   - Interceptor runs only for @RequestMapping handlers, not for
     *     static resources or error pages.
     *   - AOP on self-invocation (calling `this.other()` inside the same
     *     class) → proxy is bypassed → advice doesn't run.
     *
     * ONE-LINER TAKEAWAY:
     *   Filter < Interceptor < AOP in terms of "how Spring-aware". Pick the
     *   leftmost tool that gives you the access you need.
     */

    /* ============================================================
     * Q3: @ExceptionHandler vs @ControllerAdvice vs ResponseStatusException
     * ============================================================
     *
     * @ExceptionHandler:
     *   A method inside a @Controller/@RestController that handles
     *   exceptions thrown by that controller.
     *
     *   @RestController
     *   class UserController {
     *       @ExceptionHandler(UserNotFoundException.class)
     *       ResponseEntity<ErrorResponse> handle(UserNotFoundException e) {
     *           return ResponseEntity.status(404).body(new ErrorResponse(e.getMessage()));
     *       }
     *   }
     *
     * @ControllerAdvice / @RestControllerAdvice:
     *   A BEAN-LEVEL container for @ExceptionHandler/@InitBinder/@ModelAttribute
     *   methods that apply ACROSS controllers.
     *   @RestControllerAdvice = @ControllerAdvice + @ResponseBody.
     *
     *   @RestControllerAdvice
     *   class GlobalExceptionHandler {
     *       @ExceptionHandler(MethodArgumentNotValidException.class)
     *       ResponseEntity<?> handleValidation(...) { ... }
     *
     *       @ExceptionHandler(Exception.class)
     *       ResponseEntity<?> handleAny(Exception e) { ... }
     *   }
     *
     * ResponseStatusException:
     *   A built-in runtime exception you throw to return a status code:
     *     throw new ResponseStatusException(NOT_FOUND, "User not found");
     *   Handy for quick 404/400 responses without defining a custom exception.
     *
     * @ResponseStatus:
     *   Annotation on a custom exception class:
     *     @ResponseStatus(HttpStatus.NOT_FOUND)
     *     class UserNotFoundException extends RuntimeException {}
     *
     * RESOLUTION ORDER:
     *   1. @ExceptionHandler inside the same controller.
     *   2. @ControllerAdvice methods (more specific match wins).
     *   3. Spring's default ResponseEntityExceptionHandler.
     *
     * DECISION RULES:
     *   - Quick status returns → ResponseStatusException (no class needed).
     *   - Custom exceptions you own → @ResponseStatus on the class.
     *   - Uniform error responses for the whole API → @RestControllerAdvice
     *     with typed ErrorResponse body. This is the standard setup.
     *
     * Problem+JSON (RFC 7807) SINCE SPRING 6:
     *   Spring 6 ships ProblemDetail and ErrorResponse for standardized
     *   error bodies. Returning `ProblemDetail.forStatus(...)` from an
     *   advice is the modern recommended pattern.
     *
     * COMMON PITFALLS:
     *   - Catching `Exception` globally and swallowing → 500 errors with no
     *     stack trace logged. Always log before returning.
     *   - Returning the exception message directly → may leak internals.
     *     Sanitize for API clients.
     *
     * ONE-LINER TAKEAWAY:
     *   Use @RestControllerAdvice for a unified error response layer, and
     *   ResponseStatusException/ProblemDetail for the quick cases.
     */

    /* ============================================================
     * Q4: @Valid vs @Validated — group validation, method-level
     * ============================================================
     *
     * @Valid (jakarta.validation.Valid):
     *   - Standard Bean Validation API annotation.
     *   - Triggers cascading validation on a nested object or parameter.
     *   - NO support for validation groups.
     *
     * @Validated (org.springframework.validation.annotation.Validated):
     *   - Spring-specific extension.
     *   - Supports VALIDATION GROUPS (run a subset of constraints).
     *   - Enables method-level validation when placed on the CLASS.
     *
     * REQUEST BODY VALIDATION:
     *   @PostMapping("/users")
     *   User create(@RequestBody @Valid UserDto dto) { ... }
     *   // fails with MethodArgumentNotValidException → 400
     *
     * METHOD PARAMETER VALIDATION (needs @Validated on class):
     *   @RestController
     *   @Validated
     *   class UserController {
     *       @GetMapping("/user/{id}")
     *       User get(@PathVariable @Min(1) long id) { ... }
     *       // fails with ConstraintViolationException → 500 unless handled
     *   }
     *
     * VALIDATION GROUPS:
     *   interface Create {}
     *   interface Update {}
     *
     *   class UserDto {
     *       @Null(groups = Create.class)
     *       @NotNull(groups = Update.class)
     *       Long id;
     *
     *       @NotBlank(groups = {Create.class, Update.class})
     *       String name;
     *   }
     *
     *   User create(@RequestBody @Validated(Create.class) UserDto dto) { ... }
     *   User update(@RequestBody @Validated(Update.class) UserDto dto) { ... }
     *
     *   @Valid has no way to say "only run the Create constraints".
     *
     * COMMON PITFALLS:
     *   - Method-level validation without @Validated on the class → silently
     *     does nothing.
     *   - ConstraintViolationException vs MethodArgumentNotValidException —
     *     these are DIFFERENT exceptions. Handle both in your advice.
     *   - Cascading: you must annotate the NESTED field with @Valid too:
     *       class Order { @Valid Customer customer; }
     *     Otherwise Customer's constraints are skipped.
     *
     * ONE-LINER TAKEAWAY:
     *   @Valid is standard and covers most cases. Reach for @Validated when
     *   you need validation groups or method-level parameter validation.
     */

    /* ============================================================
     * Q5: ResponseEntity vs @ResponseBody vs HttpEntity
     * ============================================================
     *
     * @ResponseBody:
     *   - Method-level marker. "Serialize the return value into the body."
     *   - You get default status (200 OK) and no custom headers.
     *   - Fine for simple success cases.
     *
     * ResponseEntity<T>:
     *   - A full response: status code, headers, AND body.
     *   - Use when you need to return non-200 status or custom headers.
     *   - Builder API is clean:
     *       return ResponseEntity.created(uri).header("X-Req", id).body(dto);
     *       return ResponseEntity.notFound().build();
     *       return ResponseEntity.status(HttpStatus.ACCEPTED).body(...);
     *
     * HttpEntity<T>:
     *   - Parent of ResponseEntity (and RequestEntity). Just headers + body.
     *   - Rarely used directly; ResponseEntity is the usual return type.
     *
     * DECISION RULES:
     *   - Always 200 OK, just a body → return the object, rely on @RestController.
     *   - Need status or headers control → ResponseEntity.
     *   - Mixed (some endpoints need headers, others don't) → ResponseEntity
     *     everywhere for consistency.
     *
     * COMMON PITFALLS:
     *   - Returning `ResponseEntity<?>` with ? instead of a specific type →
     *     breaks OpenAPI/Swagger generation.
     *   - Returning `null` — Spring turns it into a 200 with empty body;
     *     use `ResponseEntity.noContent().build()` for explicit 204.
     *   - Forgetting to set `Location` header on 201 Created — REST convention
     *     expects it.
     *
     * ONE-LINER TAKEAWAY:
     *   Return a plain object for the 200-OK case. Use ResponseEntity when
     *   you need status or headers — and be explicit about both.
     */

    /* ============================================================
     * Q6: HttpMessageConverter — how JSON (de)serialization works
     * ============================================================
     *
     * THE FLOW:
     *   1. Request comes in with Content-Type: application/json.
     *   2. Spring scans registered HttpMessageConverters.
     *   3. First converter whose canRead(TargetType, MediaType) returns true
     *      reads the body. Default for JSON: MappingJackson2HttpMessageConverter.
     *   4. Controller method runs.
     *   5. Return value + Accept header → canWrite() match → write body.
     *
     * DEFAULT CONVERTERS (Spring Boot + spring-boot-starter-web):
     *   - MappingJackson2HttpMessageConverter  (JSON, via Jackson)
     *   - StringHttpMessageConverter            (text/plain)
     *   - ByteArrayHttpMessageConverter         (application/octet-stream)
     *   - FormHttpMessageConverter              (form-url-encoded)
     *   - ResourceHttpMessageConverter          (file downloads)
     *   - MappingJackson2XmlHttpMessageConverter if jackson-dataformat-xml present
     *
     * CONFIGURING JSON BEHAVIOR:
     *   spring.jackson.serialization.indent-output=true
     *   spring.jackson.default-property-inclusion=non_null
     *   spring.jackson.date-format=yyyy-MM-dd'T'HH:mm:ss
     *
     *   Or register a custom ObjectMapper bean:
     *     @Bean ObjectMapper objectMapper() { return ...; }
     *
     * CUSTOM CONVERTER:
     *   @Configuration
     *   class WebConfig implements WebMvcConfigurer {
     *       public void configureMessageConverters(List<HttpMessageConverter<?>> c) {
     *           c.add(0, new MyCsvConverter());
     *       }
     *   }
     *
     * DECISION RULES:
     *   - Tweak JSON output (snake_case, date format) → spring.jackson.*
     *     properties or a custom ObjectMapper.
     *   - Add support for a new media type (CSV, Protobuf, MsgPack) →
     *     custom HttpMessageConverter.
     *   - One endpoint needs a different format → produces= / consumes=
     *     attributes on the mapping.
     *
     * COMMON PITFALLS:
     *   - `@RestController` + missing Jackson on classpath → HTTP 406 Not Acceptable.
     *   - Default ObjectMapper is replaced by your @Bean → lose Spring Boot's
     *     sensible defaults. Prefer a Jackson2ObjectMapperBuilderCustomizer.
     *   - Returning a JPA entity with lazy relations → converter tries to
     *     serialize a lazy proxy → LazyInitializationException. Return a DTO.
     *
     * ONE-LINER TAKEAWAY:
     *   Spring picks a converter by (type, media type). For JSON tweaks, use
     *   spring.jackson.* properties; for new formats, register a converter.
     */

    /* ============================================================
     * Q7: CORS configuration in Spring
     * ============================================================
     *
     * WHAT IS CORS AGAIN?
     *   Browsers block cross-origin AJAX calls unless the server
     *   explicitly allows them via Access-Control-Allow-Origin headers.
     *   For "non-simple" requests, browsers send a PREFLIGHT OPTIONS
     *   request first. Your server must respond with the right headers.
     *
     * THREE WAYS TO CONFIGURE CORS IN SPRING (from narrow to broad):
     *
     *   1. PER-METHOD or PER-CONTROLLER
     *      @CrossOrigin(origins = "https://app.example.com")
     *      @GetMapping("/api/users") List<User> list() { ... }
     *
     *      @CrossOrigin(origins = "*")
     *      @RestController
     *      class PublicController { ... }
     *
     *   2. GLOBAL via WebMvcConfigurer
     *      @Configuration
     *      class WebConfig implements WebMvcConfigurer {
     *          public void addCorsMappings(CorsRegistry r) {
     *              r.addMapping("/api/**")
     *               .allowedOrigins("https://app.example.com")
     *               .allowedMethods("GET", "POST", "PUT", "DELETE")
     *               .allowedHeaders("*")
     *               .allowCredentials(true)
     *               .maxAge(3600);
     *          }
     *      }
     *
     *   3. VIA A FILTER
     *      Register a CorsFilter bean. Required when using Spring Security
     *      so CORS headers are applied BEFORE security filters kick in.
     *
     *      @Bean
     *      CorsFilter corsFilter() {
     *          CorsConfiguration c = new CorsConfiguration();
     *          c.setAllowedOrigins(List.of("https://app.example.com"));
     *          c.setAllowedMethods(List.of("*"));
     *          UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
     *          src.registerCorsConfiguration("/**", c);
     *          return new CorsFilter(src);
     *      }
     *
     * THE SPRING SECURITY GOTCHA:
     *   If you use Spring Security, CORS must be enabled through it:
     *     http.cors(Customizer.withDefaults())...
     *   Otherwise the Security filter runs BEFORE MVC's CORS handling
     *   and rejects the preflight with 401/403.
     *
     * COMMON PITFALLS:
     *   - allowedOrigins("*") + allowCredentials(true) is NOT ALLOWED by spec.
     *     Use allowedOriginPatterns("*") instead (Spring-specific extension).
     *   - Only configuring CORS for GET/POST and forgetting OPTIONS (preflight).
     *     Use allowedMethods("*") or explicitly include OPTIONS.
     *   - The browser doesn't care what status code you return for the
     *     preflight — only that Access-Control-Allow-Origin is correct.
     *
     * ONE-LINER TAKEAWAY:
     *   Global config via WebMvcConfigurer is the usual pattern. If Spring
     *   Security is in play, wire CORS through the security chain too, or
     *   preflight requests get rejected before they reach MVC.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: Spring Web & REST");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1. @Controller vs @RestController vs @ResponseBody
            Q2. Filter vs Interceptor vs AOP @Aspect
            Q3. @ExceptionHandler vs @ControllerAdvice vs ResponseStatusException
            Q4. @Valid vs @Validated (groups, method-level)
            Q5. ResponseEntity vs @ResponseBody vs HttpEntity
            Q6. HttpMessageConverter — how JSON (de)serialization works
            Q7. CORS configuration (and the Spring Security gotcha)
        """);
    }
}
