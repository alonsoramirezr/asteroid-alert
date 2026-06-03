# ADR-001 — Hexagonal Architecture (Ports & Adapters)

## Status
Accepted

## Context
The project consumes NASA's external API and persists data in PostgreSQL.
Without a clear separation, domain logic becomes coupled to Spring, JPA, and HTTP concerns,
making it hard to test and change independently.

## Decision
Adopt Hexagonal Architecture. The domain defines interfaces (ports) for everything it needs.
Infrastructure implements those interfaces (adapters).

```
Domain defines:       NasaGatewayPort, UserRepositoryPort, SearchHistoryRepositoryPort
Infrastructure implements: NasaGatewayAdapter, UserRepositoryAdapter, SearchHistoryRepositoryAdapter
```

## Consequences

**Positive:**
- Domain tests run without Spring context — milliseconds, not seconds
- Swapping infrastructure (e.g. PostgreSQL → MongoDB) requires only a new adapter
- Domain logic is readable without framework noise

**Negative:**
- More classes than a traditional layered architecture
- Requires discipline to not leak infrastructure into the domain

## Example

```java
// Domain — defines what it needs, doesn't know how it's implemented
public interface NasaGatewayPort {
    Result<List<Asteroid>> fetchByDateRange(LocalDate start, LocalDate end);
}

// Infrastructure — knows how to call NASA
@Component
public class NasaGatewayAdapter implements NasaGatewayPort {
    // RestClient, DTOs, mapping — all hidden from domain
}
```
