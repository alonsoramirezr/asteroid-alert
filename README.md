# 🌍 Asteroid Alert System

> A production-grade REST API that monitors near-Earth asteroids in real time using **NASA's NeoWs API**,
> enriched with a custom threat classification engine built with **Java 21**, **Spring Boot 4**, and **Hexagonal Architecture**.

---

## 📌 Why This Project?

NASA's API tells you whether an asteroid is *potentially hazardous* — a binary flag.
This API goes further: it calculates a **four-level alert system** (LOW / MEDIUM / HIGH / CRITICAL)
based on lunar distance, estimated diameter, and approach velocity.

Beyond the domain logic, this project showcases **senior-level backend engineering**:
clean architecture boundaries, stateless JWT security, parallel I/O with Virtual Threads,
JPA with N+1 resolution, transactional boundaries, rate limiting, and security headers.

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 21 |
| Framework | Spring Boot 4.0.6 |
| Security | Spring Security + JWT (jjwt 0.12.6) |
| HTTP Client | Spring `RestClient` |
| Architecture | Hexagonal (Ports & Adapters) |
| Concurrency | Virtual Threads (Project Loom) |
| Messaging | Spring `ApplicationEvents` (in-process pub/sub) |
| Resilience | Resilience4j (retry + circuit breaker) + `RestClient` timeouts |
| Persistence | Spring Data JPA + PostgreSQL 16 |
| Migrations | Flyway |
| Rate Limiting | Bucket4j |
| API Docs | SpringDoc OpenAPI / Swagger UI |
| Containerization | Docker + Docker Compose |
| Build | Gradle |

---

## 🏗️ Architecture

The project follows **Hexagonal Architecture** (Ports & Adapters).
The domain has zero dependencies on Spring, NASA, JPA, or any external framework.

```
src/main/java/com/asteroidalert/
│
├── domain/                              # Pure Java — no framework dependencies
│   ├── model/                           # Entities and value objects
│   │   ├── Asteroid.java                # Core domain entity
│   │   ├── AlertLevel.java              # Sealed interface — threat classification
│   │   ├── DiameterRange.java           # Value object (Record)
│   │   ├── CloseApproach.java           # Value object (Record)
│   │   ├── OrbitalData.java             # Value object (Record) — NASA orbital params
│   │   ├── AsteroidFoundEvent.java      # Domain event — carries an idempotency key
│   │   ├── SearchHistory.java           # Search history entity
│   │   ├── Result.java                  # Sealed interface — explicit error handling
│   │   └── exception/                   # Domain exceptions
│   ├── ports/
│   │   ├── in/                          # Driving ports (use case interfaces)
│   │   │   ├── AsteroidUseCase.java
│   │   │   └── UserUseCase.java
│   │   └── out/                         # Driven ports (what the domain needs)
│   │       ├── NasaGatewayPort.java
│   │       ├── SearchHistoryRepositoryPort.java
│   │       ├── AsteroidHistoryRepositoryPort.java
│   │       ├── EventPublisherPort.java  # Publish domain events (framework-agnostic)
│   │       └── UserRepositoryPort.java
│   ├── service/                         # Use case implementations (no @Service)
│   │   ├── AsteroidServiceImpl.java
│   │   └── UserServiceImpl.java
│   └── shared/
│       └── ResultUnwrapper.java         # Result<T> → exception bridge
│
└── infrastructure/                      # Everything external
    ├── application/
    │   └── AsteroidApplicationService.java  # @Transactional orchestration layer
    ├── nasa/                            # Outbound adapter — NASA API
    │   ├── NasaGatewayAdapter.java
    │   └── dto/                         # NASA response DTOs
    ├── messaging/                       # Pub/sub adapters (Spring ApplicationEvents)
    │   ├── pub/
    │   │   └── SpringEventPublisherAdapter.java   # EventPublisherPort → publisher
    │   └── sub/
    │       └── AsteroidHistoryEventListener.java  # @Async subscriber — saves history
    ├── persistence/                     # Outbound adapter — PostgreSQL
    │   ├── UserRepositoryAdapter.java
    │   ├── SearchHistoryRepositoryAdapter.java
    │   ├── AsteroidHistoryRepositoryAdapter.java
    │   ├── UserJpaRepository.java
    │   ├── SearchHistoryJpaRepository.java
    │   ├── AsteroidHistoryJpaRepository.java
    │   └── entities/                    # JPA entities (separate from domain)
    ├── security/
    │   ├── JwtService.java
    │   ├── UserDetailsServiceImpl.java
    │   └── filter/
    │       ├── JwtAuthFilter.java
    │       └── RateLimitFilter.java     # Bucket4j rate limiting
    ├── web/                             # Inbound adapters — HTTP controllers
    │   ├── AsteroidController.java
    │   ├── AuthController.java
    │   ├── GlobalExceptionHandler.java
    │   └── dto/
    └── config/
        ├── BeanConfig.java              # Connects domain to infrastructure
        ├── AsyncConfig.java             # @EnableAsync + virtual-thread executor
        ├── SecurityConfig.java
        ├── CorsConfig.java
        ├── OpenApiConfig.java
        └── DataInitializer.java
```

### The Dependency Rule

```
Infrastructure → Domain ✅
Domain → Infrastructure ❌
```

`AsteroidServiceImpl` and `UserServiceImpl` have **no Spring annotations**.
They are instantiated as beans in `BeanConfig`, keeping the domain fully portable.

---

## 🔐 Security

### Authentication Flow

```
POST /api/auth/login  { email, password }
         │
         ▼
AuthenticationManager verifies credentials via BCrypt
         │
         ▼
JwtService generates a signed access token (15 min expiry)
RefreshTokenService issues an opaque refresh token (7 days, hashed in DB)
         │
         ▼
Client includes the access token in every request:
Authorization: Bearer <accessToken>
         │
         ▼
RateLimitFilter → 20 requests/min per IP (Bucket4j)
         │
         ▼
JwtAuthFilter validates token → loads user → sets SecurityContext
         │
         ▼
AuthorizationFilter checks endpoint-level rules
```

### Refresh Token Rotation

Access tokens are short-lived (15 min) and stateless — they cannot be revoked.
A long-lived **refresh token** (7 days) bridges the gap so users don't re-login every 15 minutes.

```
POST /api/auth/login    → { accessToken, refreshToken }
POST /api/auth/refresh  { refreshToken } → new { accessToken, refreshToken }   (rotation)
POST /api/auth/logout   { refreshToken } → 204, token family revoked
```

Design decisions (see [ADR-009](docs/ADR-009-jwt-refresh-tokens.md)):

- **Opaque, not a JWT** — a 256-bit `SecureRandom` string, so it leaks no claims.
- **Hashed in the DB** — only the SHA-256 hash is stored (deterministic, so it can be looked up).
- **Rotated on every refresh** — the old token is revoked and a new one issued.
- **Reuse detection** — a second use of an already-rotated token revokes the whole user's token family.

### Security Measures

| Measure | Implementation |
|---------|---------------|
| Authentication | Stateless JWT access token (15 min) |
| Session continuity | Opaque refresh token (7 days), rotated, hashed in DB |
| Token theft response | Refresh token reuse detection → family revocation |
| Password storage | BCrypt hashing |
| Rate limiting | Bucket4j — 20 req/min per IP |
| Clickjacking | `X-Frame-Options: DENY` |
| MIME sniffing | `X-Content-Type-Options: nosniff` |
| Transport security | `Strict-Transport-Security` with subdomains |
| CORS | Explicit allowlist via `CorsConfig` |
| CSRF | Disabled — stateless JWT API, no cookies |

### Authorization Rules

| Endpoint | Required |
|----------|----------|
| `POST /api/auth/**` | Public |
| `GET /swagger-ui/**` | Public |
| `GET /api/asteroids/alert-level/critical` | `ROLE_ADMIN` |
| Everything else | Authenticated |

---

## ☄️ Alert Classification Engine

```java
public sealed interface AlertLevel {
    static AlertLevel calculate(boolean hazardous, DiameterRange diameter, CloseApproach approach) {
        if (hazardous && approach.missDistanceLunar() < 10)  return new Critical(...);
        if (hazardous || approach.missDistanceLunar() < 30)  return new High(...);
        if (diameter.average() > 0.5 && approach.missDistanceLunar() < 100) return new Medium(...);
        return new Low(...);
    }
}
```

| Level | Condition |
|-------|-----------|
| 🔴 CRITICAL | NASA hazardous AND lunar distance < 10 |
| 🟠 HIGH | NASA hazardous OR lunar distance < 30 |
| 🟡 MEDIUM | Diameter > 0.5 km AND lunar distance < 100 |
| 🟢 LOW | Everything else |

---

## ⚡ Virtual Threads

The `/asteroids-list` endpoint exposes a `withConcurrentThreads` flag to compare
parallel vs sequential execution at runtime:

```
GET /api/asteroids/asteroids-list
  ?asteroidsId=3152318,3337999,3351834
  &withConcurrentThreads=true    ← Virtual Threads
  &withConcurrentThreads=false   ← Sequential
```

With 10 IDs: sequential takes ~10× NASA response time, parallel takes ~1×.
Virtual Threads are also enabled globally via `spring.threads.virtual.enabled=true`.

---

## 📨 Event-Driven Asteroid History (Pub/Sub)

A single-asteroid lookup (`GET /api/asteroids/{id}`) persists a snapshot into an
`asteroid_history` table **without coupling the read path to the write**. This is done
with a publish/subscribe flow over Spring's `ApplicationEventPublisher`, kept
framework-agnostic through a domain port.

```
findById (success)
   └─► EventPublisherPort.publish(AsteroidFoundEvent{eventId, asteroid})
          └─► SpringEventPublisherAdapter → ApplicationEventPublisher
                 └─► @Async AsteroidHistoryEventListener   (virtual thread)
                        └─► AsteroidHistoryRepositoryPort.save(eventId, asteroid)
                               └─► existsById(eventId) ? skip : insert
```

Design decisions (see [ADR-010](docs/ADR-010-event-driven-asteroid-history.md)):

- **Domain stays Spring-free** — the service publishes through `EventPublisherPort`;
  the Spring dependency lives only in `SpringEventPublisherAdapter`.
- **Published only on success** — a failed lookup or blank id emits nothing.
- **Asynchronous on virtual threads** — the listener runs off the request thread via
  `@Async("asteroidEventExecutor")`, an executor defined in `AsyncConfig`.
- **Idempotent** — `AsteroidFoundEvent` carries an `eventId` (UUID) used as the
  primary key of `asteroid_history`; a redelivered/retried event is a no-op
  (`existsById` guard). The real NASA id is stored separately as `id_asteroid`.

---

## 🛡️ Resilience (Timeout, Retry, Circuit Breaker)

Every read path depends on an outbound call to NASA's NeoWs API — the least reliable part of
the system. `NasaGatewayAdapter` is wrapped with three protections, tuned entirely in
`application.yaml` under the `nasaApi` instance:

```
        ┌─ @Retry (outer) ──────────────────────────────────────────┐
        │   ┌─ @CircuitBreaker (inner) ──────────────────────────┐   │
call ──►│   │   RestClient  ──(connect/read timeout)──► NASA API │   │
        │   └────────────────────────────────────────────────────┘   │
        └── exhausted / circuit open ──► fallback ──► Result.fail ────┘
```

| Concern | Config | Behaviour |
|---------|--------|-----------|
| **Timeout** | `timeout-config.{connection,read}-timeout` | `SimpleClientHttpRequestFactory` on the `RestClient`; a hung call aborts with `ResourceAccessException` instead of blocking the thread |
| **Retry** | `max-attempts: 3`, `wait-duration: 500ms`, `multiplier: 2`, `enable-randomized-wait: true` | Exponential backoff **with jitter** (500ms → 1s → 2s, ±50%), only on `5xx` / timeouts |
| **Circuit breaker** | window `10`, `minimum-number-of-calls: 5`, `failure-rate-threshold: 50` | Opens on sustained failures → fails fast (`NASA_CIRCUIT_OPEN`) for 30s without calling NASA |

Design decisions (see [ADR-012](docs/ADR-012-resilience-nasa-gateway.md)):

- **Transient exceptions must propagate.** Resilience4j only reacts to thrown exceptions, so
  `5xx` / timeouts are left to bubble up; only permanent `4xx` is caught in-method
  (`NASA_CLIENT_ERROR`). Swallowing them (as the original adapter did) makes retry and the
  breaker silently no-op.
- **Jitter is a separate flag.** `enable-exponential-backoff` alone is deterministic;
  `enable-randomized-wait` adds the randomization that avoids a *thundering herd* on recovery.
- **`minimum-number-of-calls` is set explicitly.** Its default is `100`, which with a 10-slot
  window would never let the breaker evaluate — it is pinned to `5`.
- **Fallback on `@Retry` (the outer aspect)**, taking only a `Throwable` — Resilience4j
  special-cases a throwable-only fallback to serve both `fetchById` and `fetchByDateRange`.
- **Requires `spring-boot-starter-aspectj`** (Spring Boot 4 renamed the old `-aop` starter);
  without it the aspects are never proxied and the annotations do nothing.

---

## 🗃️ Persistence

### JPA with Hexagonal Architecture

Domain entities (`User`, `SearchHistory`, `Asteroid`) are **separate from JPA entities**
(`UserEntity`, `SearchHistoryEntity`, `AsteroidHistoryEntity`).
Adapters handle the mapping between both worlds.

```
Domain          Infrastructure
──────          ──────────────
User       ←── UserEntity (@Entity)
               UserRepositoryAdapter (maps between both)
               UserJpaRepository (Spring Data)
               PostgreSQL
```

### N+1 Problem — Solved

`SearchHistory` has a `@ManyToOne` relationship to `User`.
Without `@EntityGraph`, loading a list of searches generates N+1 queries.

```java
// ❌ Without EntityGraph — N+1 queries
List<SearchHistoryEntity> findAll();

// ✅ With EntityGraph — single JOIN query
@EntityGraph(attributePaths = {"user"})
List<SearchHistoryEntity> findAllWithUsers();
```

Detected via `show-sql: true` logs — visible reduction from N+2 queries to 2.

### Transactions

`@Transactional` lives in `AsteroidApplicationService` (infrastructure), not in domain services.
Read-only operations use `@Transactional(readOnly = true)` for Hibernate optimization.
NASA API calls use `@Transactional(propagation = NOT_SUPPORTED)` to avoid holding DB connections during HTTP waits.

### Idempotent history writes

`asteroid_history` uses the event's `eventId` as its primary key, so replaying an
`AsteroidFoundEvent` cannot create duplicate rows. The adapter guards with
`existsById` before inserting. Because the `@Async` listener runs outside the request
transaction, this is an at-least-once-safe write rather than part of the read's
transactional boundary — see [ADR-010](docs/ADR-010-event-driven-asteroid-history.md).

---

## 🧩 Java 21 Features Used

| Feature | Where |
|---------|-------|
| **Sealed interfaces** | `AlertLevel`, `Result<T>` |
| **Records** | `DiameterRange`, `CloseApproach`, all DTOs |
| **Pattern matching (switch)** | `AlertLevel.calculate()`, `Result` unwrapping |
| **Virtual Threads** | `/asteroids-list` endpoint, global HTTP pool |
| **Text blocks** | Test data setup |

---

## 🧪 Testing Strategy

```
test/
├── domain/
│   ├── model/
│   │   ├── AlertLevelTest.java              # No Spring — pure logic
│   │   ├── DiameterRangeTest.java
│   │   ├── CloseApproachTest.java
│   │   └── AsteroidFoundEventTest.java      # Idempotency-key generation
│   └── service/
│       ├── AsteroidServiceImplTest.java     # InMemoryNasaGateway + InMemoryEventPublisher
│       └── UserServiceImplTest.java         # Mock PasswordEncoder
├── infrastructure/
│   ├── messaging/
│   │   ├── AsteroidHistoryEventListenerTest.java   # Subscriber → port (Mockito)
│   │   ├── SpringEventPublisherAdapterTest.java    # Adapter → ApplicationEventPublisher
│   │   └── InMemoryEventPublisher.java             # Test double for EventPublisherPort
│   ├── nasa/
│   │   ├── NasaGatewayAdapterTest.java      # MockRestServiceServer — no live API
│   │   ├── NasaGatewayResilienceIntegrationTest.java  # retry + circuit breaker via the proxy
│   │   ├── NasaGatewayTimeoutTest.java      # read-timeout fires on a slow endpoint
│   │   └── FakeNasaServer.java              # JDK HttpServer stub — real socket, counts hits
│   ├── persistence/
│   │   ├── UserRepositoryAdapterTest.java   # @DataJpaTest — real PostgreSQL
│   │   ├── SearchHistoryRepositoryAdapterTest.java
│   │   └── AsteroidHistoryRepositoryAdapterTest.java  # Mapping + idempotency
│   ├── security/
│   │   └── UserDetailsServiceImplTest.java
│   └── web/
│       ├── AsteroidControllerTest.java      # @WebMvcTest — HTTP layer only
│       ├── AuthControllerTest.java
│       └── dto/
│           └── AsteroidResponseTest.java    # Orbital-field mapping
```

Domain tests run in milliseconds — no Spring context needed. The NASA gateway test
stubs HTTP with `MockRestServiceServer`, so the suite is deterministic and offline
(no `DEMO_KEY` rate limit) — see [ADR-011](docs/ADR-011-deterministic-gateway-tests.md).
The resilience behaviour (retry, circuit breaker, timeout) is verified against a real-socket
`FakeNasaServer` through a minimal Spring/Resilience4j proxy — see
[ADR-012](docs/ADR-012-resilience-nasa-gateway.md).

---

## 📡 API Endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/api/auth/login` | No | Authenticate and receive an access + refresh token pair |
| `POST` | `/api/auth/refresh` | No | Exchange a refresh token for a new pair (rotation) |
| `POST` | `/api/auth/logout` | No | Revoke the refresh token (and its family) |
| `GET` | `/api/asteroids` | Yes | Asteroids by date range (max 7 days) — saves search history |
| `GET` | `/api/asteroids/{id}` | Yes | Single asteroid by NASA JPL ID (incl. orbital data) — records history via pub/sub |
| `GET` | `/api/asteroids/hazardous` | Yes | NASA-flagged hazardous asteroids |
| `GET` | `/api/asteroids/alert-level/{level}` | Yes | Filter by LOW/MEDIUM/HIGH/CRITICAL |
| `GET` | `/api/asteroids/asteroids-list` | Yes | Multiple IDs — toggle Virtual Threads |
| `GET` | `/api/asteroids/search-history-by-user-id` | Yes | Search history by user |
| `GET` | `/api/asteroids/search-history-find-all` | Yes | All search history with N+1 resolved |

Full interactive docs: `http://localhost:8080/swagger-ui.html`

---

## 🚀 Running the Project

### Prerequisites
- Docker and Docker Compose
- NASA API key (free at [api.nasa.gov](https://api.nasa.gov))

### With Docker Compose

```bash
git clone https://github.com/your-username/asteroid-alert.git
cd asteroid-alert
echo "NASA_API_KEY=your_key_here" > .env
docker compose up --build
```

### Without Docker

```bash
./gradlew bootRun
```

---

## 🧑‍💻 Test Users

| Email | Password | Role |
|-------|----------|------|
| `admin@asteroidalert.com` | `admin123` | ADMIN |
| `user@asteroidalert.com` | `user123` | USER |

```bash
# Login
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@asteroidalert.com","password":"admin123"}' | jq -r '.token')

# Get asteroids
curl "http://localhost:8080/api/asteroids?startDate=2026-05-01&endDate=2026-05-07" \
  -H "Authorization: Bearer $TOKEN"

# Parallel fetch by IDs
curl "http://localhost:8080/api/asteroids/asteroids-list?asteroidsId=3152318,3337999&withConcurrentThreads=true" \
  -H "Authorization: Bearer $TOKEN"
```

---

## 🗂️ Version History

| Version | Date | Highlights |
|---------|------|-----------|
| **v0.4.0** | 2026-07-18 | **Resilience** for the NASA gateway: `RestClient` connect/read **timeouts**, Resilience4j **retry** with jittered exponential backoff, and a **circuit breaker** — all tuned in `application.yaml`. Real-socket `FakeNasaServer` + minimal-proxy integration tests. ADR-012. |
| **v0.3.0** | 2026-07-18 | Event-driven asteroid history via pub/sub (`AsteroidFoundEvent`, `EventPublisherPort`, async virtual-thread listener, `eventId` idempotency). NASA **orbital data** added to the model, response, and `asteroid_history` (Flyway `V6`). NASA gateway tests moved to `MockRestServiceServer` (deterministic, offline). ADR-010, ADR-011. |
| **v0.2.0** | 2026-06-25 | JWT **refresh tokens** with rotation and reuse detection; access tokens shortened to 15 min; `refresh_tokens` table (Flyway `V4`/`V5`); `/api/auth/refresh` and `/logout`. ADR-009. |
| **v0.1.0** | 2026-06-03 | Initial release: Hexagonal architecture, four-level alert engine, NASA NeoWs integration, `Result<T>` error handling, stateless JWT auth, Virtual Threads toggle, JPA + PostgreSQL with N+1 resolution, Bucket4j rate limiting, security headers. ADR-001 → ADR-008. |

> Versions map to commits on the `ft-pubsub` / `main` history. The build version in
---

## 📐 Architecture Decision Records

See [`docs/`](docs/) for full decision records.

| ADR                                                        | Decision |
|------------------------------------------------------------|---------|
| [ADR-001](docs/ADR-001-hexagonal-architecture.md)          | Hexagonal Architecture |
| [ADR-002](docs/ADR-002-result-pattern.md)                  | Result\<T\> at gateway boundary |
| [ADR-003](docs/ADR-003-domain-services-without-spring.md)  | Domain services without @Service |
| [ADR-004](docs/ADR-004-virtual-threads-toggle.md)          | Virtual Threads toggle endpoint |
| [ADR-005](docs/ADR-005-alert-level-sealed-interface.md)    | AlertLevel as sealed interface |
| [ADR-006](docs/ADR-006-jpa-entity-separation.md)           | JPA entity separation from domain |
| [ADR-007](docs/ADR-007-transactional-application-layer.md) | @Transactional in application layer |
| [ADR-008](docs/ADR-008-rate-limiting-security-headers.md)  | Rate limiting and security headers |
| [ADR-009](docs/ADR-009-jwt-refresh-tokens.md)              | JWT refresh tokens with rotation |
| [ADR-010](docs/ADR-010-event-driven-asteroid-history.md)   | Event-driven asteroid history via pub/sub |
| [ADR-011](docs/ADR-011-deterministic-gateway-tests.md)     | Deterministic NASA gateway tests |
| [ADR-012](docs/ADR-012-resilience-nasa-gateway.md)         | Resilience for the NASA gateway (timeout, retry, circuit breaker) |

---

## 🔮 Planned Improvements

- [x] JWT refresh tokens — short-lived access tokens with rotation
- [x] Event-driven asteroid history — pub/sub persistence on lookup by id
- [x] Resilience for the NASA gateway — timeout, retry with backoff, circuit breaker
- [ ] External-service publisher — second subscriber on `AsteroidFoundEvent` (Kafka/SQS)
- [ ] Scheduled cleanup job for expired refresh tokens
