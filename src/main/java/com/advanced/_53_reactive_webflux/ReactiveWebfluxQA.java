package com.advanced._53_reactive_webflux;

/**
 * ============================================================
 * INTERVIEW Q&A: Reactive Programming — Project Reactor + Spring WebFlux
 * ============================================================
 *
 * Reactive is less dominant since virtual threads (JDK 21), but you WILL be
 * asked about it in Spring shops, and the backpressure/operators vocabulary
 * transfers to RxJava, Akka Streams, and Kafka Streams.
 * ============================================================
 */
public class ReactiveWebfluxQA {

    /* ============================================================
     * Q1: Why reactive — and why you may not need it anymore
     * ============================================================
     *
     * THE ORIGINAL PROBLEM:
     *   Classic servlet = thread per request. 10k concurrent requests each
     *   blocked on slow downstream → 10k OS threads → ~10 GB of stacks, heavy
     *   context switching. A Node-like event-loop could handle this with one
     *   thread. That's why Reactor / WebFlux / Netty exist.
     *
     * REACTIVE PROMISE:
     *   Non-blocking I/O + small thread pool (one per core) + async pipeline
     *   = thousands of concurrent requests with modest resources.
     *
     * VIRTUAL THREADS (JDK 21) CHANGED THINGS:
     *   You can now write plain blocking code on virtual threads and the
     *   runtime scales similarly. Simpler mental model, full stack traces,
     *   works with JDBC, no "reactive DB driver" mandate.
     *
     * WHEN REACTIVE STILL WINS:
     *   - Heavy streaming (SSE, websockets, long-poll fans) with backpressure.
     *   - Composing many async calls with rich operator algebra (zip, merge,
     *     switchMap with cancellation).
     *   - Upstream services / libraries are already reactive end-to-end.
     *   - High fan-out with flow control needs (publisher slower than subscriber).
     *
     * WHEN TO PREFER IMPERATIVE + VIRTUAL THREADS:
     *   - CRUD services, typical request/response traffic.
     *   - Team doesn't deeply know reactive. Debugging reactive in prod is hard.
     *   - You need to use JDBC / JPA / any blocking library.
     *
     * ONE-LINER TAKEAWAY:
     *   Reactive = flow control + async composition over an event loop. In
     *   2026, reach for it only when streaming/backpressure are real needs.
     */

    /* ============================================================
     * Q2: Mono, Flux, and the reactive-streams contract
     * ============================================================
     *
     * MONO<T>  — 0 or 1 value (like a lazy CompletableFuture).
     * FLUX<T>  — 0..N values (a stream).
     *
     * COLD vs HOT:
     *   COLD — each subscriber triggers a fresh producer run (default).
     *     Mono.fromCallable(this::loadUser) re-loads for every subscribe.
     *   HOT  — producer runs independently; subscribers see live values.
     *     Sinks, share(), publish().refCount().
     *
     * REACTIVE-STREAMS (JVM standard, java.util.concurrent.Flow):
     *   Publisher, Subscriber, Subscription, Processor.
     *   Subscriber.onSubscribe(s) → s.request(n) → publisher emits up to n.
     *   This back-pressure is the WHOLE POINT — subscriber controls rate.
     *
     * LAZY, NOT EAGER:
     *   A chain of .map().filter() does NOTHING until .subscribe() is called.
     *   "Nothing happens until you subscribe" — the first lesson.
     *
     * OPERATORS YOU MUST KNOW:
     *   map(f)             — 1:1 transform
     *   flatMap(f)         — 1:N async, flattens, ORDER NOT GUARANTEED, parallel
     *   concatMap(f)       — 1:N async, preserves order (sequential)
     *   switchMap(f)       — cancel previous inner when new value arrives
     *                        (classic "search as you type" pattern)
     *   zip(a, b)          — wait for both, combine
     *   merge(a, b)        — interleave
     *   filter / distinct / take / skip / buffer / window
     *   timeout / retry / retryWhen / onErrorResume
     *
     * ONE-LINER TAKEAWAY:
     *   Flux/Mono are lazy async pipelines with built-in backpressure;
     *   flatMap/concatMap/switchMap are the three you'll reach for most.
     */

    /* ============================================================
     * Q3: Backpressure — what it actually means
     * ============================================================
     *
     * PROBLEM:
     *   Producer emits faster than consumer consumes. Without flow control:
     *   unbounded buffer → OOM, or drop → data loss.
     *
     * THE "REQUEST(n)" MODEL:
     *   Subscriber pulls: "I can take N more". Publisher emits at most N.
     *   This decouples speeds naturally.
     *
     * STRATEGIES WHEN PRODUCER > CONSUMER:
     *   onBackpressureBuffer    — buffer (possibly bounded); oldest/newest drop on overflow.
     *   onBackpressureDrop      — drop new items when consumer is slow.
     *   onBackpressureLatest    — keep only the most recent.
     *   onBackpressureError     — signal MissingBackpressureException.
     *
     * REAL-WORLD ANCHOR:
     *   Sensor stream at 10k/s → DB writer at 1k/s. Options:
     *     - buffer + batch insert (throughput fix, latency cost)
     *     - drop non-critical events
     *     - scale the consumer
     *   Reactive makes this EXPLICIT — in blocking code it's an implicit thread/queue mess.
     *
     * WHEN BACKPRESSURE DOESN'T APPLY:
     *   Many sources are PUSH-based (TCP, Kafka with auto-poll, GUI events).
     *   Reactive adapts: you must choose a strategy where flow control doesn't
     *   exist natively.
     *
     * ONE-LINER TAKEAWAY:
     *   Backpressure = subscriber-driven flow control. Pick buffer/drop/latest
     *   explicitly for push sources; stream operators pass request(n) upstream.
     */

    /* ============================================================
     * Q4: Schedulers — threading in reactive code
     * ============================================================
     *
     * SCHEDULERS IN REACTOR:
     *   Schedulers.immediate()     — no thread change; run here.
     *   Schedulers.single()        — one dedicated thread.
     *   Schedulers.parallel()      — fixed pool (#cores) for CPU-bound work.
     *   Schedulers.boundedElastic()— elastic (capped) pool for BLOCKING I/O.
     *   Schedulers.newParallel/newBoundedElastic — your own instance.
     *
     * PUBLISHON vs SUBSCRIBEON:
     *   subscribeOn(scheduler)    — where SOURCE runs. Affects everything ABOVE.
     *                               Only the FIRST subscribeOn in a chain wins.
     *   publishOn(scheduler)      — where DOWNSTREAM operators run. Affects
     *                               only what comes AFTER in the chain.
     *
     *   Mermaid of a typical chain:
     *     source
     *       .map(a)               // runs on subscribe scheduler
     *       .publishOn(parallel)  // switch
     *       .map(b)               // runs on parallel
     *       .publishOn(boundedElastic) // switch
     *       .map(c)               // runs on boundedElastic
     *
     * DON'T BLOCK ON THE EVENT LOOP:
     *   Blocking inside Schedulers.parallel() threads poisons the reactor.
     *   Wrap JDBC / file I/O in .publishOn(Schedulers.boundedElastic()).
     *   BlockHound (a library) detects accidental blocking and fails tests.
     *
     * ONE-LINER TAKEAWAY:
     *   subscribeOn = source; publishOn = downstream. Keep blocking on
     *   boundedElastic; CPU work on parallel; never block the event loop.
     */

    /* ============================================================
     * Q5: Error handling in reactive streams
     * ============================================================
     *
     * PROPAGATION:
     *   Errors flow downstream as onError signal and TERMINATE the stream.
     *   Unlike exceptions, they are values in the pipeline.
     *
     * OPERATORS:
     *   onErrorReturn(fallback)
     *   onErrorResume(e -> Mono.just(fallback))        // can switch to another Publisher
     *   onErrorMap(e -> new DomainException(e))        // translate types
     *   onErrorContinue((e, v) -> log(e,v))            // skip bad element (lossy, subtle)
     *   doOnError(e -> log.error(...))                 // side-effect only, doesn't swallow
     *
     * RETRY:
     *   .retry(3)
     *   .retryWhen(Retry.backoff(3, Duration.ofMillis(100))
     *                   .filter(e -> e instanceof IOException))
     *   Always FILTER what to retry; don't retry business exceptions.
     *
     * TIMEOUTS:
     *   mono.timeout(Duration.ofSeconds(1))
     *   .timeout(fallbackPublisher) — fall back without failing.
     *
     * STACK TRACES:
     *   Default traces are near-useless ("all in reactor.core.Flux..."). Use:
     *     Hooks.onOperatorDebug();                // dev-only; significant overhead
     *     ReactorDebugAgent.init();               // prod-safe byte-code instrumentation
     *   Prefer checkpoint() at key boundaries.
     *
     * ONE-LINER TAKEAWAY:
     *   Errors are signals; handle them with dedicated operators. Retry with
     *   filter + backoff, and enable ReactorDebugAgent in prod for usable traces.
     */

    /* ============================================================
     * Q6: Spring WebFlux — how it differs from MVC
     * ============================================================
     *
     *   SPRING MVC                 SPRING WEBFLUX
     *   Servlet API                Reactive Streams + Netty (default) / Servlet 3.1+ NIO
     *   Thread per request         Event loop + reactive scheduler
     *   Return User                Return Mono<User> / Flux<User>
     *   @RequestMapping            @RequestMapping OR functional RouterFunction
     *   Blocking JDBC / JPA        R2DBC / reactive MongoDB / reactive Redis
     *   RestTemplate               WebClient
     *
     * KEY IDEAS:
     *   - Controllers return reactive types; framework subscribes.
     *   - The call chain is ASYNC from socket to DB driver. One blocking layer
     *     in the middle kills the benefit (and pins threads).
     *   - Backpressure flows from the HTTP client request all the way to the
     *     data source (Netty, R2DBC).
     *
     * WHEN WEBFLUX SHINES:
     *   Server-Sent Events, websockets, streaming JSON responses, heavy fan-out
     *   aggregators, API gateways.
     *
     * WHEN MVC + VIRTUAL THREADS WINS (2026 pragmatic answer):
     *   Regular request/response. Team can still use JPA, standard logging MDC,
     *   thread-local security contexts, easy testing and debugging.
     *
     * TESTING:
     *   StepVerifier — assert element-by-element (+error/complete) on Flux/Mono.
     *   WebTestClient — WebFlux equivalent of MockMvc.
     *
     * ONE-LINER TAKEAWAY:
     *   WebFlux = Reactor all the way through. Pick it when you NEED async
     *   composition + backpressure; MVC+virtual threads otherwise.
     */

    /* ============================================================
     * Q7: Common reactive pitfalls
     * ============================================================
     *
     *   1. FORGOT TO SUBSCRIBE
     *      .block() or return it from a controller. A chain with no terminal
     *      subscriber does NOTHING.
     *
     *   2. BLOCKING IN A REACTIVE THREAD
     *      .block() inside a flatMap on Schedulers.parallel → thread starvation.
     *      Use BlockHound to catch this in tests.
     *
     *   3. MIXING IMPERATIVE + REACTIVE IN TRANSACTIONS
     *      Spring @Transactional DOES work with ReactiveTransactionManager + R2DBC,
     *      but NOT across reactive/blocking boundaries.
     *
     *   4. CONTEXT PROPAGATION
     *      MDC / ThreadLocal / SecurityContext don't flow across scheduler hops
     *      automatically. Use Reactor Context or Project Reactor's context
     *      propagation SPI (Micrometer context-propagation).
     *
     *   5. MEMORY LEAK VIA NEVER-CANCELLED SUBSCRIPTION
     *      A Flux.interval subscribed without disposal keeps producing. Store
     *      Disposable and dispose on lifecycle end (@PreDestroy).
     *
     *   6. flatMap CONCURRENCY EXPLOSION
     *      flatMap defaults to CONCURRENCY=256. Unbounded downstream = DoS.
     *      Use flatMap(f, concurrency) or concatMap.
     *
     *   7. ORDER-SENSITIVE LOGIC IN flatMap
     *      Results arrive as inner publishers complete, NOT in source order.
     *      Use concatMap or flatMapSequential.
     *
     * ONE-LINER TAKEAWAY:
     *   Reactive requires discipline: subscribe, don't block, propagate context,
     *   bound concurrency, and pick the right flatMap variant.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  REACTIVE / WEBFLUX — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. Why reactive — and why virtual threads changed the calculus
          Q2. Mono / Flux, operators (map / flatMap / switchMap / zip)
          Q3. Backpressure strategies
          Q4. Schedulers — subscribeOn vs publishOn; no blocking on event loop
          Q5. Error handling, retry with backoff, debugging
          Q6. Spring WebFlux vs MVC; WebClient, R2DBC, testing
          Q7. Pitfalls — context propagation, concurrency, leaks, ordering
          """);
    }
}
