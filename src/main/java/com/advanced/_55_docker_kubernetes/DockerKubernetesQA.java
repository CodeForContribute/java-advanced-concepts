package com.advanced._55_docker_kubernetes;

/**
 * ============================================================
 * INTERVIEW Q&A: Docker + Kubernetes (for Java developers)
 * ============================================================
 */
public class DockerKubernetesQA {

    /* ============================================================
     * Q1: Container vs VM — what you MUST be able to say in one breath
     * ============================================================
     *
     *   VM: full guest OS + kernel + hypervisor. GBs of image, seconds to boot.
     *   CONTAINER: shares host kernel, isolated via Linux namespaces + cgroups.
     *              MBs of image, milliseconds to start.
     *
     * NAMESPACES (isolation):
     *   pid, net, mnt, uts, ipc, user, cgroup — per-process views of the system.
     *
     * CGROUPS (resource limits):
     *   CPU shares / quotas, memory limits, block I/O, PIDs count.
     *
     * IMAGE = LAYERED FILESYSTEM:
     *   Each Dockerfile instruction creates a layer. Layers are content-addressed
     *   (sha256) and shared across images → fast pulls when base layers are cached.
     *
     * OCI:
     *   Open Container Initiative standard — runtimes (runc, crun, containerd,
     *   CRI-O) and image format. Docker is one implementation.
     *
     * ONE-LINER TAKEAWAY:
     *   Containers = isolated processes on a shared kernel (namespaces + cgroups).
     *   Images = layered filesystems. VMs give heavier, stronger isolation.
     */

    /* ============================================================
     * Q2: Dockerfile best practices for Java apps
     * ============================================================
     *
     * MULTI-STAGE BUILD (critical):
     *   # syntax=docker/dockerfile:1.7
     *   FROM eclipse-temurin:21-jdk AS build
     *   WORKDIR /app
     *   COPY pom.xml .
     *   RUN mvn -B dependency:go-offline
     *   COPY src ./src
     *   RUN mvn -B package -DskipTests
     *
     *   FROM eclipse-temurin:21-jre-alpine
     *   WORKDIR /app
     *   COPY --from=build /app/target/*.jar app.jar
     *   EXPOSE 8080
     *   ENTRYPOINT ["java","-jar","/app/app.jar"]
     *
     *   Result: JDK + Maven not shipped to prod; final image a couple hundred MB.
     *
     * LAYER ORDER:
     *   Put LEAST-CHANGING things first. Copying pom.xml and running dependency
     *   resolution BEFORE copying src → source-code changes don't redownload deps.
     *
     * SMALL BASE IMAGES:
     *   temurin:21-jre-alpine — smaller but uses musl libc (issues with some natives).
     *   distroless (gcr.io/distroless/java21) — minimal, no shell, hardened.
     *   jlink custom JRE — ship ONLY the modules you use.
     *
     * DON'T:
     *   - Run as root (add a user: RUN adduser -D app; USER app).
     *   - COPY .env, secrets, .git. Use .dockerignore.
     *   - Use "latest" tags — pin by digest for reproducibility.
     *   - Put --enable-preview in image and forget to mention it in docs.
     *
     * JVM INSIDE CONTAINERS:
     *   JDK 10+ is container-aware; sees cgroup memory and CPU.
     *   -XX:MaxRAMPercentage=75 — use 75% of container limit for heap.
     *   Don't set -Xmx to the full container memory — leave room for metaspace,
     *   code cache, native, stacks.
     *
     * ONE-LINER TAKEAWAY:
     *   Multi-stage build + small base + non-root + cached dep layer + JVM
     *   container-aware flags = production-ready Docker image.
     */

    /* ============================================================
     * Q3: Kubernetes objects — the vocabulary
     * ============================================================
     *
     * WORKLOAD OBJECTS:
     *   POD        — smallest unit. 1+ containers sharing net/IPC. Ephemeral.
     *   DEPLOYMENT — declarative rolling updates for stateless apps (manages ReplicaSets).
     *   STATEFULSET — stable identities + PVCs for DBs, brokers.
     *   DAEMONSET  — one pod per node (log shippers, CNI agents).
     *   JOB / CRONJOB — one-off / scheduled tasks.
     *
     * NETWORKING:
     *   SERVICE     — stable virtual IP for a set of pods (by label selector).
     *                 Types: ClusterIP (default, internal), NodePort, LoadBalancer, ExternalName.
     *   INGRESS     — L7 HTTP routing (paths, hosts) to services. Needs an ingress controller (NGINX, Traefik).
     *   GATEWAY API — newer replacement for Ingress.
     *
     * CONFIG:
     *   CONFIGMAP — non-sensitive config (env vars, files).
     *   SECRET    — base64-encoded (not encrypted by default; enable encryption at rest).
     *
     * STORAGE:
     *   PV (PersistentVolume) / PVC (PersistentVolumeClaim) — decouple storage
     *     request from underlying disk. StorageClass provisions dynamically.
     *
     * OTHER:
     *   NAMESPACE        — logical partitioning + RBAC scope.
     *   SERVICEACCOUNT   — identity for pods; bound to Roles via RoleBinding.
     *   HPA              — HorizontalPodAutoscaler scales by CPU/mem/custom metric.
     *   PDB              — PodDisruptionBudget: min available during voluntary evictions.
     *
     * ONE-LINER TAKEAWAY:
     *   Deployment for stateless, StatefulSet for stateful, Service for DNS,
     *   Ingress for L7. Config in ConfigMap/Secret, storage via PVC.
     */

    /* ============================================================
     * Q4: Pod lifecycle, probes, and graceful shutdown
     * ============================================================
     *
     * PHASES:
     *   Pending → Running → Succeeded/Failed. Unknown if node lost.
     *
     * PROBES:
     *   STARTUPPROBE   — allows slow starts; disables liveness until it passes.
     *                    Right solution for JVM apps that take 30+ seconds.
     *   LIVENESSPROBE  — fail → kubelet RESTARTS the container. DON'T make it
     *                    a deep health check (calls to downstream) — cascading
     *                    restarts. Use a cheap "am I alive" endpoint.
     *   READINESSPROBE — fail → pod removed from Service endpoints. Use for
     *                    "am I ready to serve traffic" (DB warm, caches loaded).
     *
     *   Spring Boot: /actuator/health/liveness, /actuator/health/readiness built-in.
     *
     * GRACEFUL SHUTDOWN (the classic interview question):
     *   When k8s wants to stop a pod, SIGTERM → wait terminationGracePeriodSeconds
     *   (default 30) → SIGKILL.
     *   Your app MUST:
     *     1. Stop accepting new requests (readiness probe fails, then Service
     *        removes you BEFORE SIGTERM in a well-timed setup).
     *     2. Finish in-flight requests.
     *     3. Drain consumers (Kafka commit, close connections).
     *     4. Exit.
     *
     *   Spring Boot: server.shutdown=graceful, spring.lifecycle.timeout-per-shutdown-phase=30s.
     *
     *   preStop hook can sleep N seconds — gives kube-proxy/endpoints time to
     *   drop the pod from service endpoints before SIGTERM fires, preventing
     *   brief 502s during rolling updates.
     *
     * ONE-LINER TAKEAWAY:
     *   Liveness = am I alive (cheap); Readiness = am I ready (drainable);
     *   Startup = give me time. Handle SIGTERM by draining, not snapping shut.
     */

    /* ============================================================
     * Q5: Resources — requests, limits, and QoS
     * ============================================================
     *
     * REQUESTS:
     *   What the scheduler reserves. If a node can't fit the request, pod is Pending.
     *
     * LIMITS:
     *   Maximum the container may use.
     *   CPU > limit → THROTTLED (not killed).
     *   Memory > limit → OOMKILLED (SIGKILL by the kernel).
     *
     * QoS CLASSES (derived from requests/limits):
     *   Guaranteed — requests==limits on CPU AND memory. Last to be evicted.
     *   Burstable  — requests < limits. Typical.
     *   BestEffort — no requests/limits. First to be evicted.
     *
     * JAVA PITFALL — CPU THROTTLING:
     *   JVM spawned N GC threads based on #available processors. In a container
     *   with CPU limit of 2, you may still see 64 GC threads if your node has
     *   64 cores and you didn't set cpu requests properly. Symptoms: GC pauses
     *   way worse than on bare metal.
     *   Fix: set requests/limits or -XX:ActiveProcessorCount=2.
     *
     * MEMORY:
     *   Always set memory LIMIT. An unbounded Java process on a shared node
     *   will happily chew the whole node.
     *   -XX:MaxRAMPercentage=75 with cgroup-aware JVM handles this well.
     *
     * OVERCOMMIT:
     *   Sum of limits > node capacity is fine if usage stays low. Sum of
     *   REQUESTS must fit. Monitor "real" usage vs requests to right-size.
     *
     * ONE-LINER TAKEAWAY:
     *   Requests = "reserved", limits = "cap". Guaranteed for critical pods.
     *   Always set memory limit; tune JVM to respect the cgroup.
     */

    /* ============================================================
     * Q6: Rolling updates, canaries, and blue/green
     * ============================================================
     *
     * DEPLOYMENT ROLLING UPDATE (default):
     *   strategy.rollingUpdate.maxSurge=25%, maxUnavailable=25%.
     *   k8s brings up new pods, waits for Ready, kills old. Zero downtime IF
     *   your app shuts down gracefully and is stateless.
     *
     * BLUE/GREEN:
     *   Deploy v2 alongside v1, flip the Service selector. Full rollback in
     *   one label change. Doubles infra cost during cutover.
     *
     * CANARY:
     *   Route 1%/5%/20% of traffic to v2. Compare metrics. Ramp up if good.
     *   Needs traffic splitter: Ingress weight, Istio VirtualService, Argo Rollouts,
     *   Flagger. Gates on SLO metrics (latency, error rate).
     *
     * FEATURE FLAGS:
     *   Decouple DEPLOY from RELEASE. Ship code dark, toggle per-user or by
     *   percentage. LaunchDarkly, Unleash, OpenFeature.
     *
     * DATABASE MIGRATIONS + ROLLING DEPLOY:
     *   Breaking schema changes during rolling deploys cause chaos (some pods
     *   see old schema, some new). Rule: schema changes must be
     *   BACKWARDS-COMPATIBLE for one release (expand-contract pattern):
     *     1. Add column nullable, code optional.
     *     2. Deploy code that writes to it.
     *     3. Backfill.
     *     4. Make NOT NULL / drop old column in a later release.
     *
     * ONE-LINER TAKEAWAY:
     *   Rolling update for defaults, canary for confidence, blue/green for
     *   instant rollback. Expand-contract your DB migrations.
     */

    /* ============================================================
     * Q7: Observability & debugging in k8s
     * ============================================================
     *
     * LOGS:
     *   kubectl logs <pod> [-c container] [--previous] [-f]
     *   In production: Fluent Bit / Vector → Loki / Elasticsearch / S3.
     *   Stdout/stderr ONLY — don't write to files in container (ephemeral).
     *
     * METRICS:
     *   Prometheus scrapes /metrics or via ServiceMonitor (prom-operator).
     *   Grafana for dashboards. kube-state-metrics for k8s object state.
     *
     * TRACES:
     *   OpenTelemetry collector DaemonSet; apps export OTLP; Jaeger / Tempo for UI.
     *
     * DEBUG SHORTCUTS:
     *   kubectl describe pod <p>        # events, probe failures, why pending
     *   kubectl get events --sort-by=.metadata.creationTimestamp
     *   kubectl exec -it <p> -- sh      # won't work on distroless — use
     *   kubectl debug <p> --image=busybox --target=<container>   # ephemeral containers
     *   kubectl port-forward svc/... 8080:80  # poke services locally
     *
     * COMMON ROOT CAUSES:
     *   CrashLoopBackOff        — app fails to start; check logs, env, probes.
     *   ImagePullBackOff        — bad tag, no pull secret, rate-limited.
     *   Pending                 — unschedulable (resources, taints, affinity).
     *   OOMKilled               — memory limit too low / real leak.
     *   Restart loop from liveness — probe too strict; deep health check.
     *
     * ONE-LINER TAKEAWAY:
     *   kubectl describe + logs + events solves 90% of outages. Instrument
     *   with OTel + Prom + Loki from day one.
     */

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  DOCKER / K8S — Q&A (index)");
        System.out.println("====================================");
        System.out.println("""
          Q1. Container vs VM — namespaces, cgroups, OCI
          Q2. Dockerfile best practices for Java (multi-stage, JVM flags)
          Q3. K8s objects — Deployment / StatefulSet / Service / Ingress
          Q4. Lifecycle — probes, SIGTERM, graceful shutdown
          Q5. Resources — requests/limits, QoS, JVM CPU throttling
          Q6. Rolling / blue-green / canary + expand-contract migrations
          Q7. Observability and debugging with kubectl
          """);
    }
}
