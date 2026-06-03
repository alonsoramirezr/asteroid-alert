# ADR-002 — Result\<T\> Pattern at the Gateway Boundary

## Status
Accepted

## Context
NASA API calls can fail in expected ways: rate limits, not found, server errors.
Using exceptions for expected failures mixes control flow with error handling
and makes the failure modes invisible in method signatures.

## Decision
`NasaGatewayPort` returns `Result<T>` — a sealed interface with `Success` and `Failure` variants.
The domain service unwraps it explicitly via `ResultUnwrapper`.

`Result<T>` is **not** used throughout all layers — only at the gateway boundary
where external failures are expected. The application service and controllers
work with direct types and exceptions handled by `GlobalExceptionHandler`.

## Consequences

**Positive:**
- Failure modes are visible in the port signature
- Pattern matching on `Result` is exhaustive at compile time
- Adding a new variant forces updates everywhere it's handled

**Negative:**
- Requires `ResultUnwrapper` to bridge between Result and exceptions
- Can feel unfamiliar to developers used to exception-only style

## Example

```java
// Gateway port — explicit about potential failure
public interface NasaGatewayPort {
    Result<List<Asteroid>> fetchByDateRange(LocalDate start, LocalDate end);
}

// Service — handles both cases explicitly
Result<List<Asteroid>> result = nasaGateway.fetchByDateRange(start, end);
List<Asteroid> asteroids = ResultUnwrapper.unwrapOrThrow(result);
```
