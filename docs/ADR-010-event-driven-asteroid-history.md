# ADR-010 — Event-Driven Asteroid History via Pub/Sub

## Status
Accepted

## Context
When a client looks up a single asteroid (`GET /api/asteroids/{id}`), we want to
persist a snapshot of that asteroid into an `asteroid_history` table for auditing
and later analysis. The lookup itself must stay fast and must not be coupled to the
persistence concern — the caller does not care whether the history write succeeds,
and a failure to store history should never break the read.

A naive approach would inject a repository into `AsteroidServiceImpl.findById` and
call `save(...)` inline. That couples the domain read path to a write side effect,
mixes two responsibilities in one method, and makes the history store a hard
dependency of the lookup.

## Decision

Use a **publish/subscribe** flow built on Spring's `ApplicationEventPublisher`,
keeping the domain framework-agnostic through a port.

### A domain port for publishing
The domain defines `EventPublisherPort` (a single `publish(Object event)` method).
`AsteroidServiceImpl.findById` publishes an `AsteroidFoundEvent` **only on success**;
on failure or a blank id nothing is published. The domain never imports Spring.

```java
return switch (result) {
    case Result.Success<Asteroid> s -> {
        eventPublisherPort.publish(new AsteroidFoundEvent(s.value()));
        yield result;
    }
    case Result.Failure<Asteroid> f -> f;
};
```

### The adapter wraps Spring
`SpringEventPublisherAdapter` (infrastructure) implements the port over
`ApplicationEventPublisher`. `publish(Object)` is deliberately generic so the same
port serves future events without a new method per type.

### Asynchronous subscriber on virtual threads
`AsteroidHistoryEventListener` consumes `AsteroidFoundEvent` with
`@Async("asteroidEventExecutor")` + `@EventListener`, so the history write runs off
the request thread. The executor is a `SimpleAsyncTaskExecutor` with
`setVirtualThreads(true)` (see [ADR-004](ADR-004-virtual-threads-toggle.md) for the
project's virtual-thread stance), defined in `AsyncConfig` — not a bounded platform
thread pool, since the work is short and I/O-bound.

### Idempotency key on the event
`AsteroidFoundEvent` carries an `eventId` (a UUID generated at publish time), used
as the **primary key** of `asteroid_history`. The adapter guards with `existsById`
before inserting, so a redelivered or retried event does not create a duplicate row.
The real NASA id is stored separately in `id_asteroid` (many history rows may share
one asteroid id — this is an event log, one row per lookup, not a snapshot table).

```
findById (success)
   └─► publish(AsteroidFoundEvent{eventId, asteroid})
          └─► @Async listener ─► AsteroidHistoryRepositoryPort.save(eventId, asteroid)
                                    └─► existsById(eventId) ? skip : insert
```

## Consequences

**Positive:**
- The read path is decoupled from the history write — the lookup returns even if
  persistence is slow or fails.
- The domain stays free of Spring; publishing is expressed through a port.
- `eventId`-as-PK gives at-least-once-safe idempotency for retries/redeliveries.
- The generic `publish(Object)` port lets new subscribers (e.g. an external-service
  publisher) attach to the same event without touching the domain.

**Negative:**
- The `@Async` listener runs **outside** the request transaction, so a history-write
  failure is silent to the caller — acceptable here (history is non-critical), but it
  needs its own logging/retry to be observable.
- `existsById` + insert has a check-then-act race if the same event is ever processed
  concurrently; harmless while delivery is single-threaded, but a concurrent broker
  would need `INSERT ... ON CONFLICT DO NOTHING` or a `REQUIRES_NEW` catch instead.
- Spring `ApplicationEvent` is in-process only. Moving to a real broker
  (Kafka/RabbitMQ/SQS) later means a new adapter behind the same `EventPublisherPort`.
