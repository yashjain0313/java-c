# ═══════════════════════════════════════════════════════════════════
# MULTI-STAGE DOCKERFILE — Production-Grade Build
# ═══════════════════════════════════════════════════════════════════
#
# WHY multi-stage build?
#   Stage 1 (builder): needs full JDK (~600MB) to compile
#   Stage 2 (runner):  only needs JRE (~200MB) to run
#   → Final image is small, minimal attack surface
#
# MERN equivalent:
#   FROM node:20-alpine AS builder
#   RUN npm ci && npm run build
#   FROM node:20-alpine AS runner
#   COPY --from=builder /app/dist .
#   CMD ["node", "server.js"]
#
# Build: docker build -t ecommerce-api:1.0.0 .
# Run:   docker run -p 8080:8080 --env-file .env ecommerce-api:1.0.0
# ═══════════════════════════════════════════════════════════════════

# ─── STAGE 1: BUILD ──────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder
# eclipse-temurin = Adoptium OpenJDK (most trusted open-source JDK distribution)
# 21-jdk = JDK 21 LTS (includes compiler javac)
# alpine = minimal Linux (~5MB vs full Ubuntu ~80MB)

WORKDIR /app

# Copy Maven wrapper first (enables offline build without Maven installed locally)
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# ── DOCKER LAYER CACHING TRICK ────────────────────────────────────
# Download dependencies BEFORE copying source code.
# Why? Docker caches each layer. If pom.xml doesn't change,
# this step uses cache → massive speedup on rebuilds.
# Only re-downloads when pom.xml changes (new dependencies).
#
# MERN equivalent:
#   COPY package.json package-lock.json ./
#   RUN npm ci  # ← cached if package files unchanged
#   COPY . .    # ← source code (changes more often)
RUN ./mvnw dependency:go-offline -B
# -B = batch mode (no interactive output, cleaner CI logs)

# Copy source code (changes most frequently — last layer)
COPY src ./src

# Build the application JAR
RUN ./mvnw package -DskipTests -B
# -DskipTests: skip tests during Docker build
# Run tests in CI/CD pipeline instead (faster builds)
# Output: target/ecommerce-api-1.0.0.jar (fat JAR with all deps)

# ─── STAGE 2: RUN ────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runner
# 21-jre = JRE only (no compiler, no javac) → smaller, fewer vulnerabilities
# Alpine = minimal Linux

WORKDIR /app

# ── SECURITY: Run as non-root user ───────────────────────────────
# Default Docker = runs as root (dangerous!)
# If container is compromised, attacker has root access to host
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser
# MERN equivalent: USER node (Node.js official images include a `node` user)

# Copy ONLY the JAR from builder stage (nothing else)
COPY --from=builder /app/target/ecommerce-api-*.jar app.jar

EXPOSE 8080

# ── JVM CONTAINER TUNING ──────────────────────────────────────────
# Without these, JVM ignores Docker memory limits and allocates
# based on the HOST machine RAM → container gets OOMKilled
ENV JAVA_OPTS="\
  -XX:+UseContainerSupport \
  -XX:MaxRAMPercentage=75.0 \
  -XX:InitialRAMPercentage=50.0 \
  -XX:+UseG1GC \
  -XX:+ExitOnOutOfMemoryError \
  -Djava.security.egd=file:/dev/./urandom \
  -Dspring.backgroundpreinitializer.ignore=true"

# -UseContainerSupport:      JVM reads cgroup limits (container memory/CPU)
# -MaxRAMPercentage=75.0:    Use max 75% of container RAM for JVM heap
# -InitialRAMPercentage=50:  Start with 50% of container RAM
# -UseG1GC:                  G1 garbage collector (best for low latency services)
# -ExitOnOutOfMemoryError:   Crash immediately on OOM (k8s will restart) vs hang
# -java.security.egd:        Faster startup (entropy source — avoids blocking)

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
# Like: CMD ["node", "server.js"]
