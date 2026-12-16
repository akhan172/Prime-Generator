# Prime Number Generator (Engine, CLI & REST Server)

A Java 17 / Spring Boot 4.2.0 application that generates prime numbers over an inclusive `long` range `[start, end]` using multiple selectable algorithms, exposes a bounded-concurrency REST API with best-effort PostgreSQL execution logging, and includes a standalone CLI runner.

---

## Table of Contents
1. [Architecture & Request Lifecycle](#architecture--request-lifecycle)
2. [Prime Generation Strategies](#prime-generation-strategies)
3. [Concurrency & Resilience Design](#concurrency--resilience-design)
4. [Build, Run & Configuration](#build-run--configuration)
5. [API Reference & Examples](#api-reference--examples)
6. [Current Limitations & Known Gaps](#current-limitations--known-gaps)

---

## Architecture & Request Lifecycle

The codebase is organized into three logical layers inside a single Maven artifact (`com.prime:generator`):

- **Engine (`com.prime.generator.engine`)** — Plain Java with zero Spring dependencies (`PrimeGenerator`, `PrimeStrategy`, `PrimeGeneratorRegistry`, `PrimeRunner`, `PrimeResult`, `RangeValidator`, `PrimeBuffer`, and strategy implementations).
- **CLI (`com.prime.generator.cli.PrimeCli`)** — Plain Java command-line interface backed directly by `PrimeRunner` and `PrimeGeneratorRegistry`.
- **Server (`com.prime.generator.api`)** — Spring Boot WebMVC + Spring Data JPA REST service (`PrimeController` → `PrimeServiceImpl` → `LaneClassifier` + `PrimeRunner` + `PrimeRepo`), Micrometer counters, Actuator probes, and `@RestControllerAdvice` (`GlobalExceptionHandler`).

### `POST /api/primes` Lifecycle

```text
HTTP POST /api/primes
  │
  ▼
PrimeController.generatePrimes(@Valid @RequestBody PrimeRequest)
  │  └─ Bean Validation (@NotNull on start, end; JSON enum binding) ──▶ 400 Bad Request
  ▼
PrimeServiceImpl.generateAndRecord(request)
  │  ├─ Captures executedAt = Instant.now() (before permit wait)
  │  ├─ LaneClassifier.isLightWeight(request) ──▶ selects Fast Lane or Heavy Lane Semaphore
  │  ├─ Semaphore.tryAcquire(timeout)
  │  │     └─ Timeout / InterruptedException ──▶ increments prime.bulkhead.rejected ──▶ 503 + Retry-After
  │  ├─ try { PrimeRunner.run(strategy, start, end) }
  │  │     ├─ RangeValidator.validate(...) ──▶ InvalidRangeException ──▶ 400 Bad Request
  │  │     └─ Times only generator.generatePrimes(start, end) via System.nanoTime()
  │  └─ finally { if (acquired) bulkhead.release(); }  (permit released BEFORE DB I/O)
  ▼
PrimeServiceImpl.persistBestEffort(executedAt, result)
  │  ├─ PrimeRepo.save(PrimeExecution)
  │  └─ On DataAccessException | TransactionException:
  │        logs all 5 audit fields at ERROR + increments prime.db.persistence.failures (no throw)
  ▼
200 OK (PrimeResponse JSON)
```

### `GET /api/primes/history` Lifecycle

`PrimeController.getExecutionHistory(@Min(0) int page)` fixes `PAGE_SIZE = 20` and delegates to `PrimeServiceImpl.getExecutionHistory(Pageable)` (`@Transactional(readOnly = true)`), which queries `PrimeRepo.findAllByOrderByExecutedAtDescIdDesc(pageable)` and maps JPA `PrimeExecution` entities to `PagedResponse<PrimeExecutionDto>`.

---

## Prime Generation Strategies

Every strategy enforces inclusive bounds `[start, end]`, clamps `start` to `2L` (returning `long[0]` when `end < 2`), and calls `RangeValidator.validate(...)` at entry so direct callers cannot bypass safety caps.

| `PrimeStrategy` | Implementation Class | Internal Data Structure & Algorithm | Time Complexity | Space Complexity | Max `end` (`RangeValidator`) | Max Span (`end - max(start,2) + 1`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `TRIAL_DIVISION` | `TrialDivisionStrategy` | Odd-candidate loop (`i += 2L`) + `isPrime` using `6k±1` wheel up to `num / i`; dynamic `PrimeBuffer` (`long[]`) | $O(\text{span} \cdot \sqrt{\text{end}})$ | $O(\pi(\text{end}) - \pi(\text{start}))$ output buffer | `10,000,000` (`10^7`) | `1,000,000` (`10^6`) |
| `SIMPLE_SIEVE` | `SimpleSieve` | Full-range Eratosthenes sieve over `boolean[end + 1]` (marks evens, then odd multiples from `i * i`) | $O(\text{end} \log \log \text{end})$ | $O(\text{end})$ (~95.4 MiB at `10^8` + output `long[]`) | `100,000,000` (`10^8`) | `100,000,000` (`10^8`) |
| `BITSET_SIEVE` | `BitSetSieveOdd` | Odd-only bit-packed `long[(oddCount + 63) >>> 6]`; odd $n \ge 3 \leftrightarrow \text{bit } (n - 3) \ggg 1$; marks from `(p*p - 3) >>> 1` with stride `bit += p` | $O(\text{end} \log \log \text{end})$ | $O(\text{end} / 16)$ (~29.8 MiB bitset at `5 * 10^8` + output `long[]`) | `500,000,000` (`5 * 10^8`) | `500,000,000` (`5 * 10^8`) |
| `SEGMENT_SIEVE` *(default)* | `SegmentSieve` | Uses `BitSetSieveOdd` for base primes up to `isqrt(end)`, then sieves `SEG_SIZE = 1,000,000` windows in `boolean[1_000_000]` + `PrimeBuffer` | $O((\sqrt{\text{end}} + \text{span}) \log \log \sqrt{\text{end}})$ | $O(\sqrt{\text{end}}/16 + 10^6 + \text{output})$ | `100,000,000,000,000` (`10^14`) | `10,000,000` (`10^7`) |

> **Note:** When `strategy` is omitted or `null` in `PrimeRequest`, `effectiveStrategy()` defaults to `PrimeStrategy.SEGMENT_SIEVE`.

---

## Concurrency & Resilience Design

### Two-Tier Semaphore Bulkhead (`PrimeServiceImpl` + `LaneClassifier`)
To prevent concurrent heavy sieves from exhausting the JVM heap under `-Xmx1g`, compute access is gated by two fair `java.util.concurrent.Semaphore` bulkheads configured in `application.yml` (`PrimeResilienceProperties`):

| Lane | `max-concurrent` | `acquire-timeout` | `LaneClassifier.isLightWeight` Routing Condition |
| :--- | :--- | :--- | :--- |
| **Fast Lane** | `32` | `10ms` | `end < start` (fast rejection); `SIMPLE_SIEVE` with `end <= 1_000_000`; `BITSET_SIEVE` with `end <= 16_000_000` (`lightweightMaxEnd * 16L`); `TRIAL_DIVISION` with `span <= 100_000 && end <= 1_000_000`; `SEGMENT_SIEVE` with `span <= 100_000 && end / 1_000_000 <= 1_000_000` (`end ≲ 10^12`). |
| **Heavy Lane** | `4` | `50ms` | All requests exceeding fast-lane thresholds (e.g., `SEGMENT_SIEVE` near `10^14`, `BITSET_SIEVE > 1.6e7`, `SIMPLE_SIEVE > 10^6`, wide `TRIAL_DIVISION`). |

- **Load shedding:** If `tryAcquire` times out (or is interrupted), `PrimeServiceImpl` increments `prime.bulkhead.rejected{lane="fast"|"heavy"}` and throws `ServerBusyException`, mapped by `GlobalExceptionHandler` to `503 Service Unavailable` with `Retry-After: 5`.
- **No connection held during compute:** Permits are released in `finally` before `persistBestEffort` touches HikariCP/PostgreSQL, and `spring.jpa.open-in-view` is `false`.

### Best-Effort Persistence & Observability
- `persistBestEffort` wraps `executionRepository.save(execution)` in `try / catch (DataAccessException | TransactionException)`.
- On DB failure, it increments `prime.db.persistence.failures`, logs `executedAt`, `range`, `strategy`, and `primesCount` at `ERROR` for manual recovery, and **still returns `200 OK`** with the computed primes.
- `GET /api/primes/history` cannot fall back when the DB is down, so `DataAccessException` is mapped by `GlobalExceptionHandler` to `503 Service Unavailable` (`Retry-After: 5`).
- Actuator exposes `health`, `info`, and `metrics` (see note on `application.properties` below), with Kubernetes `liveness` and `readiness` probe groups enabled. Readiness includes `readinessState,diskSpace` and excludes `db` so compute traffic stays routable during a database outage.

---

## Build, Run & Configuration

### Prerequisites
- **Java 17** (`java.version=17` in `pom.xml`)
- **Maven 3.9+** (or `./mvnw` / `mvnw.cmd`)
- **PostgreSQL** (for running the server with default `application.yml` settings)

### 1. Build & Run Unit Tests
```bash
mvn clean test
```
To run only the assertion-backed engine test suite (`PrimeEngineTest` in `src/test/java/com/prime/generator/engine/PrimeEngineTests.java`):
```bash
mvn -Dtest=PrimeEngineTest test
```
> **Test Caveat:**
> - `GeneratorApplicationTests.contextLoads()` boots the full Spring context against `application.yml` (`jdbc:postgresql://localhost:5432/primedb`), so it requires a reachable PostgreSQL instance at `localhost:5432` with database `primedb` unless overridden.
> - `PrimeGeneratorTests.java` is a legacy print-only scratch test with `end = 40000000`, which throws `InvalidRangeException` for `TRIAL_DIVISION` (`TD_MAX_VALUE = 10^7`).

To package the executable JAR (skipping tests if Postgres is not running locally):
```bash
mvn clean package -DskipTests
```

### 2. Local PostgreSQL Setup
No `docker-compose.yml` or `schema.sql` is checked into the repository; `application.yml` currently uses `spring.jpa.hibernate.ddl-auto: update` to create/update the `prime_executions` table (and composite index `idx_exec_executed_at` on `(executed_at, id)`).

Start a local PostgreSQL instance matching `application.yml`:
```bash
docker run --name prime-postgres \
  -e POSTGRES_DB=primedb \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=root \
  -p 5432:5432 -d postgres:16
```

### 3. Run the REST Server
```bash
java -Xmx1g -XX:+ExitOnOutOfMemoryError -jar target/generator-0.0.1-SNAPSHOT.jar
```
Override database credentials externally via environment variables or Spring properties:
```bash
java -Xmx1g -XX:+ExitOnOutOfMemoryError -jar target/generator-0.0.1-SNAPSHOT.jar \
  --spring.datasource.url=jdbc:postgresql://localhost:5432/primedb \
  --spring.datasource.username=postgres \
  --spring.datasource.password=YOUR_PASSWORD
```

### 4. Run the CLI (`PrimeCli`)
Because `spring-boot-maven-plugin` sets `GeneratorApplication` as the JAR `Main-Class`, launch `PrimeCli` using Spring Boot's `PropertiesLauncher` or the compiled classes:
```bash
# Using compiled classes (after `mvn compile`)
java -cp target/classes com.prime.generator.cli.PrimeCli TRIAL_DIVISION 1 10 --list

# Or via the packaged Spring Boot fat JAR using PropertiesLauncher
java -cp target/generator-0.0.1-SNAPSHOT.jar -Dloader.main=com.prime.generator.cli.PrimeCli \
  org.springframework.boot.loader.launch.PropertiesLauncher BITSET_SIEVE 1 100 --list
```
CLI usage (`PrimeCli.java`):
```text
Usage: prime-cli <strategy> <start> <end> [--list]

  strategy   TRIAL_DIVISION | SIMPLE_SIEVE | BITSET_SIEVE | SEGMENT_SIEVE
  start      inclusive lower bound (long)
  end        inclusive upper bound (long)
  --list     also print the primes
```
Exit codes: `0` (success / `-h` / `--help`), `1` (`InvalidRangeException` or runtime failure), `2` (argument count, unknown option/strategy, or non-integer bound).

### 5. Configuration Reference (`src/main/resources/application.yml`)

| Property Key | Value in `application.yml` | Purpose |
| :--- | :--- | :--- |
| `spring.application.name` | `prime-generator-api` | Application name *(note: `application.properties` currently overrides this to `generator`)* |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/primedb` | PostgreSQL JDBC URL |
| `spring.datasource.username` / `password` | `postgres` / `root` | Local DB credentials (override in non-local environments) |
| `spring.datasource.hikari.maximum-pool-size` | `10` | Max HikariCP connections |
| `spring.datasource.hikari.minimum-idle` | `2` | Min idle connections |
| `spring.datasource.hikari.connection-timeout` | `1500` | Pool borrow timeout in ms (1.5s fail-fast) |
| `spring.datasource.hikari.validation-timeout` | `1000` | Connection validation timeout in ms |
| `spring.datasource.hikari.idle-timeout` | `300000` | Idle connection eviction (5 min) |
| `spring.datasource.hikari.max-lifetime` | `1800000` | Max connection lifetime (30 min) |
| `spring.datasource.hikari.data-source-properties.socketTimeout` | `3` | PostgreSQL socket read timeout (seconds) |
| `spring.datasource.hikari.data-source-properties.connectTimeout` | `2` | PostgreSQL TCP connect timeout (seconds) |
| `spring.jpa.open-in-view` | `false` | Disables Open Session in View so no DB session spans HTTP requests |
| `spring.jpa.hibernate.ddl-auto` | `update` | Hibernate schema auto-update |
| `spring.jpa.properties.hibernate.jdbc.time_zone` | `UTC` | Forces UTC JDBC timestamp binding |
| `spring.flyway.enabled` / `locations` | `true` / `classpath:db/migration` | Configured in YAML, though `flyway-core` is not in `pom.xml` |
| `spring.h2.console.enabled` | `false` | Disables H2 web console |
| `server.port` | `8080` | HTTP port |
| `server.shutdown` | `graceful` | Drains in-flight requests on SIGTERM |
| `spring.lifecycle.timeout-per-shutdown-phase` | `20s` | Graceful shutdown drain timeout |
| `server.compression.enabled` | `true` | Gzip compression for JSON payloads `>= 1024` bytes |
| `management.endpoints.web.exposure.include` | `health,info,metrics` | Actuator endpoints *(overridden by `application.properties` to `health,metrics`)* |
| `management.endpoint.health.probes.enabled` | `true` | Enables `/actuator/health/liveness` and `/actuator/health/readiness` |
| `management.endpoint.health.group.readiness.include` | `readinessState,diskSpace` | Keeps DB outages from failing readiness |
| `prime.bulkhead.lightweight-max-range` | `100000` | Max clamped span for fast lane (`TRIAL_DIVISION`, `SEGMENT_SIEVE`) |
| `prime.bulkhead.lightweight-max-end` | `1000000` | Max `end` (or `sqrt(end)` for `SEGMENT_SIEVE`, `end / 16` for `BITSET_SIEVE`) for fast lane |
| `prime.bulkhead.retry-after-seconds` | `5` | `Retry-After` header seconds on `503` |
| `prime.bulkhead.fast-lane.max-concurrent` / `acquire-timeout` | `32` / `10ms` | Fast-lane semaphore permits and wait timeout |
| `prime.bulkhead.heavy-lane.max-concurrent` / `acquire-timeout` | `4` / `50ms` | Heavy-lane semaphore permits and wait timeout |

---

## API Reference & Examples

### `POST /api/primes`
Generates primes in `[start, end]` (inclusive) using `strategy` (optional; defaults to `SEGMENT_SIEVE`) and records the execution best-effort.

```bash
curl -s -X POST http://localhost:8080/api/primes \
  -H "Content-Type: application/json" \
  -d '{"start": 1, "end": 10, "strategy": "BITSET_SIEVE"}'
```

**`200 OK` Response (`PrimeResponse`):**
```json
{
  "timestamp": "2026-12-16T13:11:46.058678800Z",
  "start": 1,
  "end": 10,
  "algorithm": "BITSET_SIEVE",
  "count": 4,
  "elapsedMs": 0.412,
  "primes": [2, 3, 5, 7]
}
```

**`400 Bad Request` Response (`ErrorResponse` — e.g., `start > end` or cap exceeded):**
```json
{
  "timeStamp": "2026-12-16T13:11:46.381055500Z",
  "status": 400,
  "error": "Invalid Range",
  "message": "Start must be less than or equal to end",
  "path": "/api/primes",
  "fieldErrors": null
}
```

**`503 Service Unavailable` Response (Bulkhead Saturated — includes `Retry-After: 5` header):**
```json
{
  "timeStamp": "2026-12-16T13:15:01.102000Z",
  "status": 503,
  "error": "Service Unavailable",
  "message": "Server is currently at maximum prime computation capacity. Please retry later.",
  "path": "/api/primes",
  "fieldErrors": null
}
```

### `GET /api/primes/history?page={page}`
Returns paginated execution records (fixed `size = 20`), sorted newest-first by `executedAt DESC, id DESC`. `page` must be `>= 0`.

```bash
curl -s "http://localhost:8080/api/primes/history?page=0"
```

**`200 OK` Response (`PagedResponse<PrimeExecutionDto>`):**
```json
{
  "items": [
    {
      "id": 1,
      "executedAt": "2026-12-16T13:11:46.058679Z",
      "rangeStart": 1,
      "rangeEnd": 10,
      "strategy": "BITSET_SIEVE",
      "primesCount": 4,
      "elapsedMillis": 0.412
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "hasNext": false,
  "hasPrevious": false
}
```

### Health & Metrics Checks
```bash
curl -s http://localhost:8080/actuator/health/readiness
curl -s http://localhost:8080/actuator/metrics/prime.bulkhead.rejected
curl -s http://localhost:8080/actuator/metrics/prime.db.persistence.failures
```

---

## Current Limitations & Known Gaps
- **Properties file precedence:** `src/main/resources/application.properties` still exists alongside `application.yml` and overrides `spring.application.name` (`generator`) and `management.endpoints.web.exposure.include` (`health,metrics`, hiding `info`).
- **Validation vs. Bulkhead ordering:** `RangeValidator.validate(...)` currently runs inside `PrimeRunner.run(...)` *after* acquiring a semaphore permit rather than before `tryAcquire`.
- **Legacy / incomplete spots:**
    - `PrimeGeneratorTests.java` (print-only, `end = 40_000_000`) is still present alongside `PrimeEngineTests.java`.
    - `PrimeGeneratorRegistry()` no-arg constructor does not yet register `BitSetSieveOdd`; `GlobalExceptionHandler.handleUnreadableMessage` and `PrimeCli` error text still list the original 3 strategies instead of including `BITSET_SIEVE`.
    - `spring.flyway.*` is configured in `application.yml` without a Flyway dependency or `db/migration` scripts in `pom.xml`/`src/main/resources`.
    - `PrimeEngineTests.segmentSieveEndCap()` still tests `10^16` rather than the updated `10^14` boundary (`10^14` allowed / `10^14 + 1` rejected).