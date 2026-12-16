# Prime Number Generator

A Java 17 and Spring Boot application that finds all prime numbers within an inclusive range `[start, end]`. You can use it either from the command line or through an HTTP REST API that logs each run to PostgreSQL.

## Overview

The project is split into three parts inside one Maven build:

1. **Engine**: Pure Java prime-generation strategies (`TRIAL_DIVISION`, `SIMPLE_SIEVE`, `BITSET_SIEVE`, and `SEGMENT_SIEVE`) with input validation and timing.
2. **CLI**: A plain Java command-line runner (`PrimeCli`) for running strategies directly from a terminal.
3. **REST Server**: A Spring Boot service with a two-lane semaphore bulkhead to protect memory under load, best-effort PostgreSQL execution logging, paginated history, and Actuator health/metrics endpoints.

## Project Structure

```text
src/main/java/com/prime/generator/
  GeneratorApplication.java          # Spring Boot entry point
  cli/
    PrimeCli.java                    # Command-line runner (no Spring required)
  engine/
    PrimeGenerator.java              # Strategy interface returning long[]
    PrimeStrategy.java               # Enum: TRIAL_DIVISION, SIMPLE_SIEVE, BITSET_SIEVE, SEGMENT_SIEVE
    PrimeGeneratorRegistry.java      # Maps each PrimeStrategy to its implementation
    PrimeRunner.java                 # Runs a strategy and records elapsed time
    PrimeResult.java                 # Result record (start, end, strategy, primes, elapsed)
    RangeValidator.java              # Enforces range order and per-strategy limits
    exceptions/
      InvalidRangeException.java     # Thrown when start > end or limits are exceeded
    strategies/
      TrialDivisionStrategy.java     # 6k +/- 1 trial division
      SimpleSieve.java               # Standard boolean[] Sieve of Eratosthenes
      BitSetSieveOdd.java            # Odd-only bit-packed long[] sieve
      SegmentSieve.java              # Segmented sieve (10^6 window) backed by BitSetSieveOdd
      PrimeBuffer.java               # Dynamic long[] buffer sizing and growth helper
  api/
    config/
      EngineConfig.java              # Registers PrimeGeneratorRegistry and PrimeRunner beans
      PrimeResilienceProperties.java # Binds prime.bulkhead.* settings from application.yml
    controller/
      PrimeController.java           # REST endpoints: POST /api/primes and GET /api/primes/history
    dto/
      PrimeRequest.java              # Request body (start, end, optional strategy)
      PrimeResponse.java             # Response body with primes, count, and elapsedMs
      PrimeExecutionDto.java         # History item DTO
      PagedResponse.java             # Paginated wrapper DTO
      ErrorResponse.java             # Consistent error payload
    entity/
      PrimeExecution.java            # JPA entity for table prime_executions
    repository/
      PrimeRepo.java                 # Paginated query sorted by executed_at DESC, id DESC
    service/
      PrimeService.java              # Service interface
      LaneClassifier.java            # Routes requests to fast or heavy semaphore lane
      impl/PrimeServiceImpl.java     # Bulkhead acquisition, engine call, best-effort DB save
    exception/
      GlobalExceptionHandler.java    # Maps domain, validation, 404, 405, and 503 errors
      ServerBusyException.java       # Thrown when a bulkhead lane times out

src/main/resources/
  application.yml                    # Main datasource, Hikari, Tomcat, Actuator, and bulkhead config
  application.properties             # Legacy properties file (see Known Notes)

src/test/java/com/prime/generator/
  GeneratorApplicationTests.java     # Spring context load test
  engine/PrimeEngineTests.java       # 30+ JUnit 5 correctness, boundary, and oracle tests
  engine/PrimeGeneratorTests.java    # Legacy print-only scratch test (see Known Notes)
```

## User Manual

### Prerequisites

- Java 17
- Maven 3.9+ (or the included `./mvnw` / `mvnw.cmd` wrapper)
- PostgreSQL 16 (needed to run the REST server or full Spring context tests with the default config)

### 1. Start PostgreSQL

By default, `application.yml` connects to `jdbc:postgresql://localhost:5432/primedb` using username `postgres` and password `root`, and Hibernate creates or updates the `prime_executions` table automatically (`ddl-auto: update`).

If you have Docker, you can start a matching local database with:

```bash
docker run --name prime-postgres -e POSTGRES_DB=primedb -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=root -p 5432:5432 -d postgres:16
```

### 2. Build and Run Tests

Run the assertion-backed engine test suite (does not require PostgreSQL):

```bash
mvn -Dtest=PrimeEngineTest test
```

Build the runnable JAR (skip tests if PostgreSQL is not running locally):

```bash
mvn clean package -DskipTests
```

If PostgreSQL is running locally on port 5432, you can run the full `mvn clean verify` build (note the caveat about `PrimeGeneratorTests.java` in Known Notes below).

### 3. Use the REST Server

Start the server with a 1 GB heap limit and exit-on-OOM enabled:

```bash
java -Xmx1g -XX:+ExitOnOutOfMemoryError -jar target/generator-0.0.1-SNAPSHOT.jar
```

To override database credentials at runtime:

```bash
java -Xmx1g -XX:+ExitOnOutOfMemoryError -jar target/generator-0.0.1-SNAPSHOT.jar \
  --spring.datasource.url=jdbc:postgresql://localhost:5432/primedb \
  --spring.datasource.username=postgres \
  --spring.datasource.password=your_password
```

#### Generate primes (`POST /api/primes`)

`strategy` is optional. If omitted or `null`, the server defaults to `SEGMENT_SIEVE`.

```bash
curl -s -X POST http://localhost:8080/api/primes \
  -H "Content-Type: application/json" \
  -d '{"start": 1, "end": 10, "strategy": "BITSET_SIEVE"}'
```

Example `200 OK` response:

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

If the range is invalid (for example `start > end` or above a strategy cap), the API returns `400 Bad Request`:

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

If all compute permits in the selected lane are busy past the timeout, the API returns `503 Service Unavailable` with a `Retry-After: 5` header:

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

#### View execution history (`GET /api/primes/history`)

Returns paginated runs (20 items per page, newest first by `executedAt DESC, id DESC`). `page` defaults to `0` and must be `>= 0`.

```bash
curl -s "http://localhost:8080/api/primes/history?page=0"
```

Example `200 OK` response:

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

#### Health and metrics

```bash
curl -s http://localhost:8080/actuator/health
curl -s http://localhost:8080/actuator/health/readiness
curl -s http://localhost:8080/actuator/metrics/prime.bulkhead.rejected
curl -s http://localhost:8080/actuator/metrics/prime.db.persistence.failures
```

### 4. Use the Command-Line Tool (`PrimeCli`)

Because the Spring Boot JAR uses `GeneratorApplication` as its default main class, run `PrimeCli` either from compiled classes or through `PropertiesLauncher`:

```bash
# Option A: From compiled classes (after `mvn compile`)
java -cp target/classes com.prime.generator.cli.PrimeCli TRIAL_DIVISION 1 10 --list

# Option B: From the packaged fat JAR
java -cp target/generator-0.0.1-SNAPSHOT.jar -Dloader.main=com.prime.generator.cli.PrimeCli \
  org.springframework.boot.loader.launch.PropertiesLauncher BITSET_SIEVE 1 100 --list
```

CLI syntax and options:

```text
Usage: prime-cli <strategy> <start> <end> [--list]

  strategy   TRIAL_DIVISION | SIMPLE_SIEVE | BITSET_SIEVE | SEGMENT_SIEVE
  start      inclusive lower bound (long)
  end        inclusive upper bound (long)
  --list     also print the primes
```

Exit codes:
- `0`: Success, or `-h` / `--help`
- `1`: Invalid range or runtime error
- `2`: Wrong number of arguments, unknown flag/strategy, or non-integer bound

## Technical Details

### Prime Generation Strategies

All four strategies accept inclusive `long` bounds `[start, end]`, clamp `start` up to `2`, return an empty array if `end < 2`, and validate limits via `RangeValidator` on every call.

| Strategy | Class | How It Works | Max `end` | Max Span (`end - max(start,2) + 1`) |
| :--- | :--- | :--- | :--- | :--- |
| `TRIAL_DIVISION` | `TrialDivisionStrategy` | Steps odd candidates (`i += 2`) and checks divisors with a `6k +/- 1` loop | `10,000,000` (`10^7`) | `1,000,000` (`10^6`) |
| `SIMPLE_SIEVE` | `SimpleSieve` | Full `boolean[end + 1]` sieve marking evens and odd multiples from `i * i` | `100,000,000` (`10^8`) | `100,000,000` (`10^8`) |
| `BITSET_SIEVE` | `BitSetSieveOdd` | Odd-only bit-packed `long[]` (`(n - 3) >>> 1` index, stride `bit += p`) | `500,000,000` (`5 * 10^8`) | `500,000,000` (`5 * 10^8`) |
| `SEGMENT_SIEVE` | `SegmentSieve` | Uses `BitSetSieveOdd` up to `isqrt(end)`, then sieves `1,000,000`-sized windows | `100,000,000,000,000` (`10^14`) | `10,000,000` (`10^7`) |

### Concurrency Bulkhead and Best-Effort Persistence

- **Two-lane semaphore bulkhead**: `PrimeServiceImpl` uses two fair `Semaphore` instances sized for `-Xmx1g` and 2 CPU cores:
  - **Fast lane** (`32` permits, `10ms` wait timeout): handles reversed ranges (`end < start`), `SIMPLE_SIEVE` with `end <= 1,000,000`, `BITSET_SIEVE` with `end <= 16,000,000`, `TRIAL_DIVISION` with `span <= 100,000` and `end <= 1,000,000`, and `SEGMENT_SIEVE` with `span <= 100,000` and `end / 1,000,000 <= 1,000,000`.
  - **Heavy lane** (`4` permits, `50ms` wait timeout): handles all larger or more memory-intensive requests.
- **Permit isolation**: Permits are always released in a `finally` block before database persistence starts, so slow database calls never block compute slots.
- **Best-effort DB recording**: `persistBestEffort` catches `DataAccessException` and `TransactionException`, logs all five audit fields (`executedAt`, `rangeStart`, `rangeEnd`, `strategy`, `primesCount`) at `ERROR`, increments `prime.db.persistence.failures`, and still returns `200 OK`.
- **Database readiness isolation**: Actuator readiness checks `readinessState` and `diskSpace` without `db`, keeping compute endpoints available even if PostgreSQL goes offline.

### Configuration Reference (`application.yml`)

| Property | Default Value | Description |
| :--- | :--- | :--- |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/primedb` | PostgreSQL JDBC connection URL |
| `spring.datasource.hikari.maximum-pool-size` | `10` | Max database connections |
| `spring.datasource.hikari.minimum-idle` | `2` | Minimum idle connections |
| `spring.datasource.hikari.connection-timeout` | `1500` | Pool borrow timeout in ms (1.5 seconds) |
| `spring.datasource.hikari.validation-timeout` | `1000` | Connection validation timeout in ms |
| `spring.datasource.hikari.data-source-properties.socketTimeout` | `3` | PostgreSQL socket read timeout in seconds |
| `spring.datasource.hikari.data-source-properties.connectTimeout` | `2` | PostgreSQL TCP connect timeout in seconds |
| `spring.jpa.open-in-view` | `false` | Prevents holding a Hibernate session across HTTP rendering |
| `spring.jpa.hibernate.ddl-auto` | `update` | Automatically creates/updates `prime_executions` |
| `spring.jpa.properties.hibernate.jdbc.time_zone` | `UTC` | Stores timestamps in UTC |
| `server.shutdown` | `graceful` | Waits up to `20s` for in-flight requests during shutdown |
| `server.compression.enabled` | `true` | Compresses JSON responses >= 1024 bytes |
| `prime.bulkhead.lightweight-max-range` | `100000` | Max span for fast-lane classification |
| `prime.bulkhead.lightweight-max-end` | `1000000` | Base max end threshold for fast-lane classification |
| `prime.bulkhead.retry-after-seconds` | `5` | `Retry-After` header seconds on `503` |
| `prime.bulkhead.fast-lane.max-concurrent` / `acquire-timeout` | `32` / `10ms` | Fast-lane permits and wait limit |
| `prime.bulkhead.heavy-lane.max-concurrent` / `acquire-timeout` | `4` / `50ms` | Heavy-lane permits and wait limit |

## Known Notes

- `src/main/resources/application.properties` is still present alongside `application.yml` and currently overrides `spring.application.name` to `generator` and `management.endpoints.web.exposure.include` to `health,metrics`.
- `spring.flyway.*` properties are present in `application.yml`, though `flyway-core` and `db/migration` scripts are not in the project yet (`ddl-auto: update` manages the table).
- `PrimeGeneratorTests.java` is a legacy print-only test class using `end = 40000000`, which throws `InvalidRangeException` for `TRIAL_DIVISION` (`TD_MAX_VALUE = 10^7`). Run `mvn -Dtest=PrimeEngineTest test` for the assertion-backed engine test suite.
- `RangeValidator.validate` runs inside `PrimeRunner.run` after bulkhead permit acquisition, and `PrimeGeneratorRegistry()` (no-arg constructor) currently registers 3 strategies (missing `BitSetSieveOdd`), whereas `EngineConfig`, `PrimeCli`, and `PrimeEngineTest` register all 4 explicitly.
