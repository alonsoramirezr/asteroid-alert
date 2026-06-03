# ADR-007 — @Transactional in Application Layer

## Status
Accepted

## Context
`@Transactional` is a Spring annotation. Placing it on domain services
(`AsteroidServiceImpl`) would couple the domain to Spring, violating ADR-001 and ADR-003.

However, transactional boundaries are necessary:
- `findByDateRange` both queries NASA and saves search history — these should be atomic
- Read-only operations benefit from `@Transactional(readOnly = true)` for Hibernate optimization
- NASA API calls should not hold a DB connection open while waiting for HTTP responses

## Decision
Create `AsteroidApplicationService` in the infrastructure layer as the transactional orchestrator.
It wraps calls to the domain use cases with appropriate `@Transactional` semantics.

```
Controller → AsteroidApplicationService (@Transactional) → AsteroidUseCase (pure domain)
```

## Transaction strategy per method

| Method | Transaction |
|--------|-------------|
| `findByDateRange` | `@Transactional` — writes search history |
| `findById` | `NOT_SUPPORTED` — NASA only, no DB |
| `findHazardous` | `NOT_SUPPORTED` — NASA only, no DB |
| `findSearchHistoryByUserId` | `readOnly = true` — DB read only |
| `findSearchHistoryAll` | `readOnly = true` — DB read only |

## Consequences

**Positive:**
- Domain remains free of Spring annotations
- Transaction strategy is explicit and centralized
- NASA calls don't hold DB connections unnecessarily

**Negative:**
- Extra layer between controller and domain
- `AsteroidApplicationService` partially mirrors `AsteroidUseCase` interface

## Pragmatic note
Placing `@Transactional` directly on domain services is a common pragmatic choice
in projects where framework portability is not a real concern.
This project adopts the stricter approach to demonstrate the pattern fully.
