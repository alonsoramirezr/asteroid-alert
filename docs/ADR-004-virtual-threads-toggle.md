# ADR-004 — Virtual Threads Toggle Endpoint

## Status
Accepted

## Context
Virtual Threads (Project Loom) improve throughput for I/O-bound operations
by allowing thousands of concurrent threads without the overhead of OS threads.
The `/asteroids-list` endpoint fetches multiple asteroids by ID — a naturally parallel I/O workload.

## Decision
Implement two versions of the batch fetch and expose a `withConcurrentThreads` flag
so both can be compared at runtime without redeploying:

```
GET /api/asteroids/asteroids-list
  ?asteroidsId=3152318,3337999,3351834
  &withConcurrentThreads=true   ← Virtual Threads (parallel)
  &withConcurrentThreads=false  ← Sequential
```

Virtual Threads are also enabled globally: `spring.threads.virtual.enabled=true`

## Consequences

**Positive:**
- Demonstrates the performance difference concretely
- Shows understanding of when Virtual Threads add value (I/O-bound, not CPU-bound)
- Global enablement means every HTTP request benefits automatically

**Negative:**
- Sequential version exists only for educational comparison — not production value

## When Virtual Threads add value

```
✅ I/O-bound: NASA API calls, DB queries, file reads
❌ CPU-bound: image processing, encryption, heavy computation
```

## Implementation

```java
// Parallel — N requests in ~1× NASA response time
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    return Arrays.stream(ids.split(","))
        .map(id -> CompletableFuture.supplyAsync(() -> nasaGateway.fetchById(id), executor))
        .toList().stream()
        .map(CompletableFuture::join)
        .filter(Result::isSuccess)
        .map(r -> ((Result.Success<Asteroid>) r).value())
        .toList();
}
```
