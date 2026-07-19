# ADR-011 — Deterministic NASA Gateway Tests

## Status
Accepted

## Context
`NasaGatewayAdapterTest` originally ran as a `@SpringBootTest` that made **real HTTP
calls** to NASA's NeoWs API using `DEMO_KEY`. This made the suite:

- **Flaky** — `DEMO_KEY` is rate-limited (~30 requests/hour), so repeated runs failed
  intermittently with no code change.
- **Network-dependent** — it could not run offline or in a hermetic CI environment.
- **Non-deterministic** — assertions depended on live NASA data for arbitrary dates.

## Decision

Rewrite the adapter test to stub the HTTP layer with Spring's
**`MockRestServiceServer`**, bound to the `RestClient.Builder` the adapter uses. No
network call is made; the `apiKey` field is set via `ReflectionTestUtils`.

```java
RestClient.Builder builder = RestClient.builder();
mockServer = MockRestServiceServer.bindTo(builder).build();
adapter = new NasaGatewayAdapter(builder.build());
ReflectionTestUtils.setField(adapter, "apiKey", "TEST_KEY");
```

Each test declares the expected request and a canned JSON response, covering:

- **Empty `near_earth_objects`** → `NASA_EMPTY_RESPONSE`.
- **5xx** → `NASA_SERVER_ERROR`; **4xx** → `NASA_CLIENT_ERROR`.
- **By-id with `orbital_data`** → full orbital mapping.

## Consequences

**Positive:**
- The suite is deterministic and offline — `./gradlew clean test` passes without a
  network or a NASA key.
- Error-path branches (`NASA_EMPTY_RESPONSE`, `NASA_SERVER_ERROR`,
  `NASA_CLIENT_ERROR`) are now covered, which a live test could not reliably force.
- The orbital-data regression is permanently guarded.

**Negative:**
- No longer a real end-to-end smoke test against NASA — contract drift (a changed
  NASA response shape) would not be caught here. A separate, opt-in integration test
  (tagged and excluded from the default run) would be the place for that if needed.
- JSON fixtures are inline in the test and must be kept in sync with the DTOs — e.g.
  the primitive `is_sentry_object` field must be present or Jackson fails to map.
