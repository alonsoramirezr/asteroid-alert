# ADR-012 — Resilience for the NASA Gateway (Timeout, Retry, Circuit Breaker)

## Status
Accepted

## Context
Every read path ultimately depends on an outbound HTTP call to NASA's NeoWs API through
`NasaGatewayAdapter`. That dependency is the least reliable part of the system: it can be
slow, return `5xx`, or be briefly unavailable. The original adapter had none of the usual
protections:

- **No timeout** — the `RestClient` used the default (effectively unbounded) client, so a
  hung NASA connection would block the calling thread indefinitely.
- **No retry** — a single transient `5xx` or connection blip surfaced straight to the caller.
- **No circuit breaker** — when NASA was down, every request still tried (and waited) instead
  of failing fast, amplifying load against a struggling dependency.

We want all three, applied to `fetchById` and `fetchByDateRange`, without leaking Resilience
concerns into the domain (the port still returns `Result<T>`).

## Decision

Add **timeout + retry-with-backoff + circuit breaker** around the NASA calls, using
**Resilience4j** (`resilience4j-spring-boot3:2.2.0`) for retry/circuit breaker and the
`RestClient`'s request factory for the timeout. All tuning lives in `application.yaml` under
the `nasaApi` instance; the code carries only annotations plus a small exception→`Result`
mapper.

> Spring Boot 4 renamed the AOP starter: the required dependency is
> **`spring-boot-starter-aspectj`** (not `spring-boot-starter-aop`). Without it the
> Resilience4j aspects are never proxied and the annotations silently do nothing.

### 1. Timeout — on the `RestClient` request factory
`BeanConfig.restClient()` builds a `SimpleClientHttpRequestFactory` with explicit connect and
read timeouts, sourced from `timeout-config.*`:

```java
SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
factory.setConnectTimeout(Duration.ofSeconds(connectionTimeout));
factory.setReadTimeout(Duration.ofSeconds(readTimeout));
```

A read timeout surfaces as `ResourceAccessException`, which feeds into the retry/circuit-breaker
policy below.

### 2. Retry with exponential backoff + jitter
```yaml
resilience4j.retry.instances.nasaApi:
  max-attempts: 3                       # 1 initial call + 2 retries
  wait-duration: 500ms
  enable-exponential-backoff: true
  exponential-backoff-multiplier: 2     # 500ms → 1s → 2s …
  exponential-max-wait-duration: 5s     # cap
  enable-randomized-wait: true          # jitter (±randomized-wait-factor)
  randomized-wait-factor: 0.5
  retry-exceptions:                     # allowlist: only transient failures
    - org.springframework.web.client.HttpServerErrorException
    - org.springframework.web.client.ResourceAccessException
  ignore-exceptions:
    - org.springframework.web.client.HttpClientErrorException   # 4xx is permanent
```

**Jitter is not implied by exponential backoff** in Resilience4j — it is a separate
`enable-randomized-wait` flag (internally it switches the interval function to
`ofExponentialRandomBackoff`). Without it, all clients would retry in lockstep (500ms, 1s, 2s …)
and hammer NASA in a synchronized wave on recovery (*thundering herd*).

### 3. Circuit breaker
```yaml
resilience4j.circuitbreaker.instances.nasaApi:
  sliding-window-type: COUNT_BASED
  sliding-window-size: 10
  minimum-number-of-calls: 5            # REQUIRED: default is 100 (see below)
  failure-rate-threshold: 50            # open when ≥50% of the window fails
  wait-duration-in-open-state: 30s
  permitted-number-of-calls-in-half-open-state: 3
  record-exceptions:
    - org.springframework.web.client.HttpServerErrorException
    - org.springframework.web.client.ResourceAccessException
```

`minimum-number-of-calls` **must** be set. Its Resilience4j default is **100**, so with a
window of only 10 the breaker would never evaluate its failure rate under realistic traffic —
it would require 100 recorded calls that the 10-slot window cannot hold. We set it to 5.

### 4. The critical wiring: let transient exceptions propagate
Resilience4j only reacts to **thrown exceptions** (we do not configure a result predicate).
The original adapter caught everything and returned `Result.fail(...)`, so from Resilience4j's
point of view every call *succeeded* — retries never fired and the breaker never recorded a
failure. The fix inverts the error handling:

- **`4xx` (`HttpClientErrorException`)** — caught in-method, returned as
  `NASA_CLIENT_ERROR`. It is permanent, so it must **not** retry or trip the breaker.
- **`5xx` / timeouts** — left to **propagate** so retry and the breaker can act on them.

### 5. Fallback placement and the throwable-only signature
The `fallbackMethod` is declared on **`@Retry`** (the *outer* aspect by Resilience4j's default
order — `Retry(CircuitBreaker(call))`), so it runs only after retries are exhausted. Had it been
on `@CircuitBreaker` (inner), it would convert the exception to a `Result` before the retry
could ever see it, defeating the retry.

A single fallback serves **both** guarded methods by taking **only a `Throwable`** —
Resilience4j special-cases a throwable-only fallback to match any signature (a
`(String id, Throwable)` fallback would match `fetchById` but **not**
`fetchByDateRange(LocalDate, LocalDate)`, and the un-mapped exception would escape):

```java
@CircuitBreaker(name = "nasaApi")
@Retry(name = "nasaApi", fallbackMethod = "fetchNasaApiFallback")
public Result<Asteroid> fetchById(String id) { ... }

private <T> Result<T> fetchNasaApiFallback(Throwable t) {
    return switch (t) {
        case CallNotPermittedException e -> Result.fail("… (circuit open)", "NASA_CIRCUIT_OPEN");
        case HttpServerErrorException e  -> Result.fail("NASA API server error", "NASA_SERVER_ERROR");
        case ResourceAccessException e   -> Result.fail("NASA API timeout …", "NASA_TIMEOUT");
        default                          -> Result.fail("Unexpected error: " + t.getMessage(), "NASA_UNEXPECTED_ERROR");
    };
}
```

`CallNotPermittedException` (thrown by the breaker when open) is not in `retry-exceptions`, so an
open circuit fails fast into the fallback instead of being retried.

### 6. Testing
Because the annotations only apply through the Spring proxy, the resilience behaviour is verified
in a **minimal `@SpringBootTest`** (`NasaGatewayResilienceIntegrationTest`) that loads only AOP +
the two Resilience4j auto-configurations + the adapter — no database, security, or web layer. The
NASA endpoint is a controllable `FakeNasaServer` built on the JDK's `com.sun.net.httpserver`
(a real socket, unlike `MockRestServiceServer` — see [ADR-011](ADR-011-deterministic-gateway-tests.md)),
which can force `5xx`, delay responses, and **count how many requests actually reached it**. This
lets the tests assert the endpoint was hit exactly `max-attempts` times, that a recovered endpoint
succeeds, and that an open circuit short-circuits *without* touching the endpoint. The timeout is
covered separately (`NasaGatewayTimeoutTest`) by pointing the real `BeanConfig` `RestClient` at a
slow server.

## Consequences

**Positive:**
- A hung NASA connection can no longer block a request thread indefinitely.
- Transient `5xx`/connection failures are absorbed by retries with jittered backoff.
- A sustained NASA outage trips the breaker, so the app fails fast (`NASA_CIRCUIT_OPEN`) instead
  of queuing doomed calls against a struggling dependency.
- All tuning is declarative in `application.yaml`; the domain still only sees `Result<T>`.

**Negative:**
- Retry is the **outer** aspect, so each retry is a separate call the breaker records — one
  failing user call contributes `max-attempts` failures to the window. This fills the breaker
  faster; the thresholds (`sliding-window-size`, `minimum-number-of-calls`) are chosen with that
  in mind. Swapping to breaker-outer would change that trade-off (see the aspect-order note).
- The resilience behaviour is invisible to a plain unit test (`new NasaGatewayAdapter(...)`),
  because it lives in the AOP proxy — hence the dedicated integration test. Direct instantiation
  now lets `5xx` propagate rather than returning a `Result`.
- `wait-duration-in-open-state: 30s` means recovery is not instantaneous after NASA returns; the
  half-open probe (`permitted-number-of-calls-in-half-open-state: 3`) governs re-close.
- Adds an infrastructure dependency (Resilience4j + AspectJ starter) and AOP proxying to the
  gateway bean.
