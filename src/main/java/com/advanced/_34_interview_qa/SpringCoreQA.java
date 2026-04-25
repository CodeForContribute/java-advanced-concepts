package com.advanced._34_interview_qa;

/**
 * ============================================================
 * INTERVIEW Q&A: Spring Boot — Core (DI, Beans, Configuration)
 * ============================================================
 *
 * Note: these files use pseudo-code snippets in comments — the
 * project does NOT depend on Spring. Read the comments, run main()
 * to see the index.
 * ============================================================
 */
public class SpringCoreQA {

    /* ============================================================
     * Q1: @Component vs @Bean vs @Service vs @Repository
     * ============================================================
     *
     * CORE DISTINCTION:
     *   @Component — generic stereotype. "This is a Spring-managed bean,
     *                auto-detect it via classpath scanning."
     *   @Service   — @Component, semantically a business-logic bean.
     *   @Repository — @Component + JDBC/JPA exception translation
     *                (SQLException → DataAccessException).
     *   @Controller / @RestController — @Component + web MVC handling.
     *
     *   @Bean      — method-level. Declared inside @Configuration class,
     *                "here's how to construct this bean manually."
     *
     * WHEN TO USE WHICH:
     *   - Your own class, you write it from scratch → @Component (or
     *     a more specific stereotype like @Service).
     *   - Third-party class (you can't add annotations) → @Bean method.
     *   - Bean requires non-trivial construction logic → @Bean method.
     *   - Want conditional creation → @Bean + @ConditionalOn...
     *
     * EXAMPLE:
     *   @Configuration
     *   class AppConfig {
     *       @Bean                              // third-party lib, can't annotate
     *       RestTemplate restTemplate() {
     *           return new RestTemplateBuilder()
     *               .setConnectTimeout(Duration.ofSeconds(5))
     *               .build();
     *       }
     *   }
     *
     *   @Service                               // your own class
     *   class UserService { ... }
     *
     * WHY @Repository FOR DAOs?
     *   Spring adds a BeanPostProcessor that wraps @Repository beans with
     *   PersistenceExceptionTranslationPostProcessor — translating checked
     *   SQLException/JPA exceptions into Spring's unchecked DataAccessException
     *   hierarchy. You get this only with @Repository, not plain @Component.
     *
     * COMMON PITFALLS:
     *   - Annotating a class with @Component AND declaring it as a @Bean in
     *     config → two instances (unless names collide → one wins).
     *   - Stereotypes missed by component scan because the package isn't
     *     under @SpringBootApplication's base package.
     *
     * ONE-LINER TAKEAWAY:
     *   @Component (and its specializations @Service/@Repository/@Controller)
     *   auto-register your own classes; @Bean manually registers classes
     *   you can't annotate or that need construction logic.
     */

    /* ============================================================
     * Q2: Field vs Setter vs Constructor injection — why constructor wins
     * ============================================================
     *
     * THE THREE STYLES:
     *
     *   FIELD:
     *     @Autowired private UserRepo repo;
     *     // concise but bad — see below
     *
     *   SETTER:
     *     @Autowired public void setRepo(UserRepo repo) { this.repo = repo; }
     *     // was popular pre-Spring-4, now rare
     *
     *   CONSTRUCTOR (RECOMMENDED):
     *     private final UserRepo repo;
     *     public UserService(UserRepo repo) { this.repo = repo; }
     *     // @Autowired on the constructor is optional since Spring 4.3
     *
     * WHY CONSTRUCTOR INJECTION WINS:
     *   1. IMMUTABILITY — fields can be `final`, so once constructed, the
     *      dependency can't be accidentally reassigned.
     *   2. MANDATORY DEPENDENCIES — you CAN'T create the object without
     *      its required collaborators. No half-initialized beans.
     *   3. UNIT TESTING WITHOUT SPRING — plain `new UserService(mock)` works.
     *      Field injection forces you to use reflection or a Spring test runner.
     *   4. CIRCULAR DEPENDENCY DETECTION — Spring can't "half-construct"
     *      a circular graph, so it fails loudly at startup instead of
     *      silently giving you proxies that might NPE later.
     *   5. NO @Autowired NOISE — a constructor with final fields reads
     *      like plain Java.
     *
     * SPRING'S CURRENT GUIDANCE (Spring docs):
     *   "The Spring team generally advocates constructor injection."
     *
     * COMPARISON TABLE:
     *                     | Field    | Setter  | Constructor
     *   Immutable (final)  | no       | no      | yes
     *   Testable w/o Spring| no       | yes     | yes
     *   Required deps      | unclear  | unclear | enforced
     *   Circular deps      | hidden   | hidden  | fails fast
     *   Code noise         | low      | high    | low (with Lombok @RequiredArgsConstructor)
     *
     * COMMON PITFALLS:
     *   - Too many constructor args → signal that the class has too many
     *     responsibilities. Split it. Don't switch back to field injection
     *     to hide the smell.
     *   - Self-referencing circular deps inside one bean → indicates a
     *     design problem, not a Spring problem.
     *
     * ONE-LINER TAKEAWAY:
     *   Use constructor injection with final fields. It makes your beans
     *   immutable, testable without Spring, and fails fast on missing
     *   or circular dependencies.
     */

    /* ============================================================
     * Q3: Bean scopes — singleton, prototype, request, session
     * ============================================================
     *
     * THE SCOPES:
     *
     *   singleton (DEFAULT):
     *     One instance per Spring container. Shared across threads.
     *     Must be thread-safe (usually stateless).
     *
     *   prototype:
     *     New instance every time the bean is requested from the context.
     *     Spring does NOT manage the full lifecycle after creation — no
     *     destruction callback.
     *
     *   request (web only):
     *     One instance per HTTP request. Needs @RequestScope or a proxy.
     *
     *   session (web only):
     *     One instance per HTTP session. Same proxy caveat.
     *
     *   application / websocket — rarely used.
     *
     * THE CLASSIC GOTCHA — prototype inside singleton:
     *   @Component
     *   class SingletonService {
     *       @Autowired private PrototypeBean pb;    // WRONG — injected ONCE,
     *                                                //         always same instance!
     *   }
     *
     *   Why: @Autowired fires at singleton construction time. The prototype
     *   is created ONCE and cached in the field — defeating the point.
     *
     *   FIXES:
     *     A. Inject ObjectProvider<PrototypeBean> provider;
     *        → call provider.getObject() each time → fresh instance.
     *     B. Inject Provider<PrototypeBean> (JSR-330).
     *     C. Scope the prototype with proxyMode = TARGET_CLASS:
     *          @Scope(value = "prototype", proxyMode = ScopedProxyMode.TARGET_CLASS)
     *        → Spring injects a proxy that creates a fresh instance on every method call.
     *     D. Lookup-method injection (rare).
     *
     * DECISION RULES:
     *   - Default to singleton. 99% of Spring beans are singletons.
     *   - Prototype ONLY when per-call state is unavoidable (e.g., a mutable
     *     builder, a per-invocation strategy).
     *   - request/session for per-request state, but prefer passing state
     *     through method parameters for testability.
     *
     * COMMON PITFALLS:
     *   - Storing mutable state in a singleton bean → race condition.
     *   - Forgetting the proxyMode for request-scoped bean injected into
     *     a singleton → BeanCreationException or stale data.
     *
     * ONE-LINER TAKEAWAY:
     *   Singleton by default. For prototypes inside singletons, use
     *   ObjectProvider or a scoped proxy — never a plain field.
     */

    /* ============================================================
     * Q4: Circular dependencies — how Spring handles them
     * ============================================================
     *
     * THE PROBLEM:
     *   @Service class A { @Autowired B b; }
     *   @Service class B { @Autowired A a; }
     *
     * WITH FIELD/SETTER INJECTION:
     *   Spring uses a three-level cache (singletonObjects, earlySingletonObjects,
     *   singletonFactories) to hand out a PARTIALLY-CONSTRUCTED A to B while A
     *   is still being built. It works, but it's fragile.
     *
     * WITH CONSTRUCTOR INJECTION:
     *   Spring CAN'T half-build A — the constructor needs B, and B's
     *   constructor needs A. Both are still under construction.
     *   → BeanCurrentlyInCreationException at startup. GOOD: fails fast.
     *
     * SPRING BOOT 2.6+ DEFAULT:
     *   Circular references are BY DEFAULT disallowed even with field injection.
     *   You must set `spring.main.allow-circular-references=true` to revive
     *   the old behavior — but you should fix the design instead.
     *
     * HOW TO FIX A REAL CIRCULAR DEPENDENCY:
     *   1. EXTRACT — pull the common logic into a third bean both depend on.
     *   2. INVERT — use an event (ApplicationEventPublisher) so A doesn't
     *      need B directly.
     *   3. INTERFACE SEGREGATION — A depends on an interface C implemented
     *      by B, breaking the compile-time cycle.
     *   4. @Lazy — inject a lazy proxy of B into A (quick band-aid, not a fix).
     *
     * COMMON PITFALLS:
     *   - Thinking @Lazy "fixes" the cycle — it only delays it. You still
     *     have a design smell.
     *   - Circular dependencies often indicate two classes that should be
     *     one, or a missing orchestrator.
     *
     * ONE-LINER TAKEAWAY:
     *   Spring can fudge circular deps with field injection (and did so
     *   historically), but since Boot 2.6 it fails fast. Fix the design
     *   rather than enabling the workaround.
     */

    /* ============================================================
     * Q5: @Configuration CGLIB proxy — why @Bean methods aren't plain methods
     * ============================================================
     *
     * THE MAGIC:
     *   @Configuration
     *   class AppConfig {
     *       @Bean UserRepo userRepo()  { return new UserRepo(); }
     *       @Bean UserService userSvc() { return new UserService(userRepo()); }
     *       @Bean AuditService audit()  { return new AuditService(userRepo()); }
     *   }
     *
     *   How many UserRepo instances? ONE — not two.
     *
     * WHY:
     *   At startup, Spring subclasses AppConfig with CGLIB. Every @Bean
     *   method in the subclass intercepts the call: "does the container
     *   already have a bean named `userRepo`? If yes, return it. If no,
     *   invoke the real method and cache the result."
     *
     *   So `userRepo()` on line 4 returns the same singleton as `userRepo()`
     *   on line 5. This is INTER-BEAN METHOD REFERENCES.
     *
     * THE @Configuration(proxyBeanMethods = false) OPTIMIZATION:
     *   If you don't rely on inter-bean method references, setting
     *   proxyBeanMethods=false skips the CGLIB subclass → faster startup,
     *   smaller memory. Spring Boot auto-config classes use this.
     *   But then calling userRepo() twice gives you TWO instances!
     *
     * @Component-AS-CONFIG CAVEAT:
     *   You CAN declare @Bean methods in a @Component class, but those are
     *   NOT proxied. Calling one @Bean method from another inside a
     *   @Component creates a fresh instance each time — silent bug.
     *   Use @Configuration unless you know what you're doing.
     *
     * WHY CAN'T @Configuration BE final?
     *   CGLIB subclasses it. Final class → can't subclass → Spring fails.
     *
     * COMMON PITFALLS:
     *   - private @Bean methods aren't proxied (CGLIB can't override them).
     *   - final @Bean methods aren't proxied.
     *   - Calling one @Bean method from another across classes requires
     *     proper injection — not a static call.
     *
     * ONE-LINER TAKEAWAY:
     *   @Configuration classes are CGLIB-proxied so @Bean methods behave
     *   like singletons even when called directly. Flip proxyBeanMethods=false
     *   for startup speed when you don't need that magic.
     */

    /* ============================================================
     * Q6: @Autowired resolution order
     * ============================================================
     *
     * THE ORDER SPRING USES:
     *   1. Match by TYPE. If exactly one bean matches the declared type → done.
     *   2. If multiple match, look for @Primary on one of them → done.
     *   3. Else look for @Qualifier("name") on the injection point → match by name.
     *   4. Else match by FIELD/PARAMETER NAME against bean names.
     *   5. Still ambiguous → NoUniqueBeanDefinitionException.
     *   6. No candidate at all → NoSuchBeanDefinitionException.
     *      (Unless @Autowired(required=false) or Optional<T>.)
     *
     * EXAMPLE — resolving ambiguity:
     *   @Service class EmailNotifier implements Notifier {}
     *   @Service class SmsNotifier   implements Notifier {}
     *
     *   @Service
     *   class Alerts {
     *       Alerts(Notifier notifier) { ... }       // FAILS: two candidates
     *   }
     *
     *   FIXES:
     *     A. Mark one as @Primary.
     *     B. Use @Qualifier:
     *          Alerts(@Qualifier("emailNotifier") Notifier n) { ... }
     *     C. Inject the parameter name:
     *          Alerts(Notifier emailNotifier) { ... }   // matches bean name
     *     D. Inject both as List<Notifier> / Map<String, Notifier>.
     *
     * COLLECTIONS AUTOWIRING:
     *   List<Notifier>      → all beans of that type, in order of @Order.
     *   Map<String, Notifier> → bean name → bean (great for strategy lookup).
     *
     * COMMON PITFALLS:
     *   - Renaming a class breaks name-based injection silently.
     *   - Forgetting @Primary across test and main configs → prod loads one,
     *     test loads another, mysterious prod bug.
     *   - Constructor with one arg — @Autowired is optional since 4.3.
     *
     * ONE-LINER TAKEAWAY:
     *   Type → @Primary → @Qualifier → name. Use @Qualifier when you have
     *   multiple implementations of one interface.
     */

    /* ============================================================
     * Q7: @Value vs @ConfigurationProperties
     * ============================================================
     *
     * @Value("${property.key}")
     *   - Injects a SINGLE property directly into a field or parameter.
     *   - Supports SpEL: @Value("#{systemProperties['user.home']}")
     *   - No type-safety beyond the field type. No validation.
     *   - Painful when you have 10+ related properties.
     *
     * @ConfigurationProperties(prefix = "app.smtp")
     *   - Binds a GROUP of properties into a POJO (or record).
     *   - Type-safe — Spring converts types (String → Duration, etc.).
     *   - Supports JSR-303 validation via @Validated on the class.
     *   - Supports nested objects, lists, maps.
     *   - Generates IDE metadata if spring-boot-configuration-processor is on.
     *
     * EXAMPLE:
     *   # application.yml
     *   app:
     *     smtp:
     *       host: mail.example.com
     *       port: 587
     *       timeout: 30s
     *       retries: 3
     *
     *   @ConfigurationProperties(prefix = "app.smtp")
     *   @Validated
     *   record SmtpProps(
     *       @NotBlank String host,
     *       @Min(1) @Max(65535) int port,
     *       @NotNull Duration timeout,
     *       int retries) {}
     *
     *   @Service
     *   class Mailer {
     *       Mailer(SmtpProps props) { ... }
     *   }
     *
     * DECISION RULES:
     *   - One or two simple properties, mostly ad-hoc → @Value.
     *   - A cluster of related properties, a configuration "module" →
     *     @ConfigurationProperties with a dedicated record/class.
     *   - Need validation (required fields, ranges, patterns) →
     *     @ConfigurationProperties + @Validated.
     *
     * COMMON PITFALLS:
     *   - @Value with a default: `@Value("${foo:bar}")` — forgetting the colon
     *     makes Spring fail startup if `foo` isn't set.
     *   - @ConfigurationProperties requires either @EnableConfigurationProperties
     *     or @ConfigurationPropertiesScan (Boot 2.2+). Boot's starter usually
     *     covers this.
     *   - Type conversion is silent for wrong types → double-check the
     *     actual property names and types.
     *
     * ONE-LINER TAKEAWAY:
     *   @Value for one-off scalars, @ConfigurationProperties for clusters of
     *   related, type-safe, validated configuration.
     */

    /* ============================================================
     * Q8: Profiles and conditional beans
     * ============================================================
     *
     * PROFILES:
     *   Named groups of beans that are active together.
     *   Activate via:
     *     - `spring.profiles.active=dev,local` in application.properties
     *     - `-Dspring.profiles.active=prod` JVM arg
     *     - `SPRING_PROFILES_ACTIVE=prod` env var
     *
     *   @Profile("dev")
     *   @Service
     *   class InMemoryUserRepo implements UserRepo { ... }
     *
     *   @Profile("prod")
     *   @Service
     *   class JpaUserRepo implements UserRepo { ... }
     *
     * PROFILE-SPECIFIC CONFIG FILES:
     *   application.yml            — base
     *   application-dev.yml        — loaded when `dev` profile active
     *   application-prod.yml       — loaded when `prod` profile active
     *
     *   Later profile-specific values OVERRIDE base values. Multiple active
     *   profiles are applied in order.
     *
     * CONDITIONAL BEANS (more granular than profiles):
     *   @ConditionalOnProperty(name = "feature.x.enabled", havingValue = "true")
     *   @ConditionalOnClass(name = "com.example.Foo")     // only if on classpath
     *   @ConditionalOnMissingBean(MyCache.class)          // if no such bean exists
     *   @ConditionalOnBean(DataSource.class)              // only if bean exists
     *   @ConditionalOnExpression("${feature.x:false}")    // SpEL condition
     *
     *   These are how Spring Boot AUTO-CONFIGURATION decides which beans
     *   to create. Your own @Bean can use them too.
     *
     * DECISION RULES:
     *   - Coarse env switching (dev vs prod, in-memory vs real DB) → profiles.
     *   - Feature flags or opt-in behavior → @ConditionalOnProperty.
     *   - Optional integration ("if library X is on classpath") → @ConditionalOnClass.
     *
     * COMMON PITFALLS:
     *   - Forgetting to add a default profile — bean is missing in tests.
     *   - @Profile("!prod") becoming meaningless when no profile is active
     *     (treated as default → `!prod` matches).
     *   - Profile-specific application-*.yml files only load when the profile
     *     is active — silent misconfiguration if the profile name is wrong.
     *
     * ONE-LINER TAKEAWAY:
     *   Profiles group beans by environment; @ConditionalOn... gives you
     *   fine-grained toggles. Auto-config is built on the same primitives.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  INTERVIEW Q&A: Spring Core (DI)");
        System.out.println("====================================\n");
        System.out.println("""
          Questions covered (read the block comments in source):

            Q1. @Component vs @Bean vs @Service vs @Repository
            Q2. Field vs setter vs constructor injection
            Q3. Bean scopes (singleton, prototype, request, session)
            Q4. Circular dependencies in Spring
            Q5. @Configuration CGLIB proxy & proxyBeanMethods
            Q6. @Autowired resolution order
            Q7. @Value vs @ConfigurationProperties
            Q8. Profiles and @ConditionalOn...
        """);
    }
}
