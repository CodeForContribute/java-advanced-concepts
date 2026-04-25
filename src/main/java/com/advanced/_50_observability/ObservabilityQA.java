package com.advanced._50_observability;

/**
 * ============================================================
 * INTERVIEW Q&A: Observability — Logs, Metrics, Traces, SLOs
 * ============================================================
 */
public class ObservabilityQA {

    /* ============================================================
     * Q1: The three pillars — logs, metrics, traces
     * ============================================================
     *
     *   LOGS    — discrete events, high cardinality, flexible text/JSON.
     *             "something happened at time T with these details".
     *             Use for: debugging, audit trail, rare error context.
     *             Cost: storage explodes with cardinality/volume.
     *
     *   METRICS — aggregated numeric time-series, low cardinality.
     *             "rate of HTTP 5xx per endpoint per minute".
     *             Use for: dashboards, alerts, capacity planning.
     *             Cost: cheap to store; explodes if labels are high-cardinality
     *                   (user_id is a classic cardinality disaster).
     *
     *   TRACES  — causal tree of spans across services for one request.
     *             "request took 3s; 2.8s was in downstream DB query".
     *             Use for: latency breakdown, debugging distributed flows.
     *             Cost: sampled (head / tail sampling) to keep volume sane.
     *
     * THE FOURTH (increasingly): PROFILES — continuous CPU/alloc profiling
     *   (async-profiler, Parca, pprof) lets you zoom from "why is p99 CPU
     *   high" to "which function burned the cycles".
     *
     * OPENTELEMETRY (OTel):
     *   Vendor-neutral standard for EMITTING all three. SDK + collector +
     *   export to Prom / Jaeger / Datadog / Grafana Cloud / etc. The default
     *   instrumentation choice in 2026.
     *
     * ONE-LINER TAKEAWAY:
     *   Metrics tell you WHAT is broken. Traces tell you WHERE. Logs tell you
     *   WHY. You need all three.
     */

    /* ============================================================
     * Q2: Structured logging — do's and don'ts
     * ============================================================
     *
     * DO:
     *   - Emit JSON or key=value. Grepping text logs at scale doesn't scale.
     *   - Include: timestamp (ISO-8601 UTC), level, service, trace_id, span_id,
     *              request_id, user_id (hashed if PII).
     *   - USE CONTEXT: MDC (SLF4J) / ThreadContext (Log4j). Set request_id
     *     at the edge; it propagates through every log line.
     *   - Log ONCE at the boundary you handle an error; rethrow without re-logging.
     *
     * DON'T:
     *   - Don't log passwords, tokens, PII, full request bodies (secrets leak).
     *   - Don't log at INFO in a hot loop — disk & cost explode.
     *   - Don't use String concatenation; use parameterized logs:
     *       log.info("user {} logged in", userId);   // lazy eval, cheap
     *   - Don't log-and-throw (double logs, lost stack trace).
     *
     * LEVELS:
     *   ERROR — operator must act (or page).
     *   WARN  — unusual but handled; investigate if frequent.
     *   INFO  — business events (order placed, user signed up).
     *   DEBUG — dev-only, off in prod (or on-demand per-request).
     *
     * SAMPLING LOGS:
     *   If a single user's buggy retry produces 100k errors in a minute,
     *   sample (log 1 per 100 with a count). Keep the first and last exemplars.
     *
     * ONE-LINER TAKEAWAY:
     *   Structured + correlated (trace_id everywhere) + leveled + sampled.
     *   Logs should tell a story, not flood a drain.
     */

    /* ============================================================
     * Q3: Metrics — types, RED/USE, cardinality
     * ============================================================
     *
     * METRIC TYPES (Prometheus / OTel):
     *   COUNTER    — monotonically increasing (request_count). Use rate() for /sec.
     *   GAUGE      — point-in-time value (cpu_percent, queue_depth).
     *   HISTOGRAM  — bucketed observations (latency). Gives percentiles.
     *   SUMMARY    — like histogram but client-computed quantiles (less aggregatable).
     *
     *   Prefer HISTOGRAMS for latency; summaries can't be aggregated across
     *   instances. Use native histograms (Prom 2.40+) when available.
     *
     * THE GOLDEN SIGNALS / RED / USE:
     *   Google SRE — 4 golden signals: LATENCY, TRAFFIC, ERRORS, SATURATION.
     *   RED (services): Rate, Errors, Duration — per endpoint.
     *   USE (resources): Utilization, Saturation, Errors — per resource (CPU, disk, pool).
     *
     * CARDINALITY EXPLOSION:
     *   Each unique combo of label values = separate time series.
     *   Label "user_id" with 10M users → 10M series → Prometheus OOMs.
     *   Rule: labels should be BOUNDED (service, endpoint, status_code).
     *         Put user_id in LOGS or TRACES, not metric labels.
     *
     * PERCENTILES:
     *   p50 (median), p90, p99, p99.9. Averages LIE (mix slow + fast hides both).
     *   For SLOs, use p99 latency, not average. For outlier hunting, p99.9.
     *
     * ONE-LINER TAKEAWAY:
     *   Histograms for latency, counters for rates, low-cardinality labels.
     *   RED for services, USE for resources, percentiles not averages.
     */

    /* ============================================================
     * Q4: Distributed tracing — spans, context propagation, sampling
     * ============================================================
     *
     * MODEL:
     *   TRACE = tree of SPANS. Each span has start/end time, name, attributes.
     *   Spans are linked by (trace_id, parent_span_id).
     *   Trace spans services (HTTP call to Service B becomes child span of A).
     *
     * CONTEXT PROPAGATION:
     *   W3C traceparent HEADER carries (version, trace_id, span_id, flags).
     *     traceparent: 00-{32hex}-{16hex}-{01}
     *   Client library extracts on ingress, injects on egress. Done by
     *   OTel instrumentation automatically for HTTP/gRPC/Kafka/JDBC.
     *
     * SAMPLING:
     *   HEAD-BASED: decide at trace start (random 1%). Cheap but may miss rare errors.
     *   TAIL-BASED: buffer all spans, decide after the trace finishes
     *               (e.g., "keep all traces with error OR >2s latency").
     *               Needs a collector with memory. Higher quality but more cost.
     *
     * EXEMPLARS:
     *   Link a latency histogram bucket to a specific trace_id sample.
     *   Dashboard shows p99 spike → click → jump straight to a slow trace.
     *
     * COMMON MISTAKES:
     *   - Re-entering context (parent_span_id forwarded as span_id) breaks trees.
     *   - Long-running background spans distort p99 of their parent.
     *   - Not instrumenting DB / cache / HTTP-client → black-hole spans show
     *     latency with no detail.
     *
     * ONE-LINER TAKEAWAY:
     *   OTel auto-instrumentation + tail-based sampling + exemplars is the
     *   modern stack. Instrument your own egress calls or you'll have blind spots.
     */

    /* ============================================================
     * Q5: SLI / SLO / SLA / Error Budgets
     * ============================================================
     *
     * DEFINITIONS:
     *   SLI — Service Level INDICATOR. A metric: "99.95% of requests in 28d
     *         had status < 500 and latency < 200ms."
     *   SLO — Service Level OBJECTIVE. An internal TARGET for the SLI: "99.9%".
     *   SLA — Service Level AGREEMENT. Contractual promise to customers,
     *         usually weaker than SLO (99.5% with refund policy).
     *
     * ERROR BUDGET:
     *   If SLO = 99.9%, budget = 0.1% of traffic may be "bad" per window.
     *   Budget EXHAUSTED → freeze risky changes, focus on reliability.
     *   Budget HEALTHY → ship faster, take more risks.
     *   This is the SRE "feature vs reliability" negotiation mechanism.
     *
     * GOOD vs BAD SLIs:
     *   GOOD: "fraction of HTTP requests returning <500 in under Xms".
     *   BAD:  "CPU < 80%". That's an internal detail, not a user-visible signal.
     *
     * BURN RATE ALERTS:
     *   Alert when burning budget at N× normal rate.
     *   Page on FAST burn (2% of 30-day budget in 1h) — real incident.
     *   Ticket on SLOW burn (drains the month over the month) — investigate.
     *
     * ONE-LINER TAKEAWAY:
     *   SLOs define "good enough"; error budgets turn reliability into a
     *   quantifiable tradeoff instead of a religious debate.
     */

    /* ============================================================
     * Q6: Alerting — what to page on and what to ignore
     * ============================================================
     *
     * ALERT ON SYMPTOMS, NOT CAUSES:
     *   BAD:  "CPU > 80%". Wakes humans for a machine fact that users don't feel.
     *   GOOD: "p99 latency > 500ms for 10m" or "SLO burn rate > 14.4× (1h window)".
     *   If users aren't affected, it's a ticket, not a page.
     *
     * ALERT QUALITY RULES:
     *   - ACTIONABLE: the oncall must be able to DO something.
     *   - SPECIFIC: includes link to runbook, dashboard, top offending labels.
     *   - NON-NOISY: flapping alerts get ignored. Use "for 5m" windows, hysteresis.
     *
     * RUNBOOKS:
     *   Every alert has a runbook URL. First 3 steps diagnose, next 3 mitigate,
     *   last step escalate. Build them from past incidents.
     *
     * PAGE FATIGUE:
     *   Measure pages per oncall shift. >2 per night = unsustainable. Reduce
     *   noise or fix the underlying issue; don't just stop looking.
     *
     * COMMON ANTI-PATTERNS:
     *   - Alerting on every 500 — use ERROR RATE > X%.
     *   - Alerting on "service restarted" — that's an event, not an incident.
     *   - No grouping — 100 alerts firing for one root cause = 100 pages.
     *
     * ONE-LINER TAKEAWAY:
     *   Page on user-visible symptoms only. Every page must be actionable, rare,
     *   and linked to a runbook. The rest is dashboarded.
     */

    /* ============================================================
     * Q7: Debugging prod — the observability toolkit
     * ============================================================
     *
     * THE INVESTIGATION ORDER:
     *   1. Dashboards: which service / endpoint? What changed?
     *   2. Traces: which downstream call / DB query is slow?
     *   3. Logs: what error / user / input triggered it?
     *   4. Profiles (if perf issue): which function burns the CPU/memory?
     *
     * JVM-SPECIFIC DEBUGGING TOOLS:
     *   jps / jcmd                    — list + command Java processes
     *   jstack / jcmd Thread.print    — thread dump (find deadlock, stuck thread)
     *   jmap -histo / jcmd GC.heap_dump — heap histogram / full dump
     *   JFR (Java Flight Recorder)    — continuous low-overhead profiling + events
     *     jcmd <pid> JFR.start duration=60s filename=x.jfr
     *   async-profiler                — flamegraphs with no safepoint bias
     *   Micrometer + Prom             — JVM metrics (heap, GC, threads) auto-export
     *
     * POSTMORTEM HABIT:
     *   Blameless postmortem after incidents. Timeline, root cause, action
     *   items. "The human made a mistake" is never a root cause — "the tool
     *   allowed the mistake" is.
     *
     * ONE-LINER TAKEAWAY:
     *   Go dashboards → traces → logs → profiles. Use JFR + async-profiler
     *   for JVM perf; thread dumps for hangs. Do blameless postmortems.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  OBSERVABILITY — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. Three pillars (logs / metrics / traces) + OpenTelemetry
          Q2. Structured logging — MDC, levels, sampling
          Q3. Metrics — types, cardinality, RED/USE, percentiles
          Q4. Distributed tracing — W3C propagation, tail sampling
          Q5. SLI / SLO / SLA / error budgets
          Q6. Alerting — page on symptoms, runbooks, fatigue
          Q7. Prod debugging — dashboards → traces → logs → profiles
          """);
    }
}
