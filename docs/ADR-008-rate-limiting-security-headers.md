# ADR-008 — Rate Limiting and Security Headers

## Status
Accepted

## Context
The API is exposed directly to the internet without an API Gateway.
Without protection, it is vulnerable to:
- Brute force attacks on `/api/auth/login`
- NASA API quota exhaustion (1000 req/hour limit)
- Clickjacking, MIME sniffing, and other browser-based attacks

In enterprise environments (e.g. Azure APIM), these concerns are handled by the gateway.
For a standalone API, they must live in the application itself.

## Decision

### Rate Limiting — Bucket4j Token Bucket algorithm
20 requests per minute per IP address.
Implemented as a `OncePerRequestFilter` that runs before JWT validation.

```
RateLimitFilter → JwtAuthFilter → controller
```

If the bucket is empty: `429 Too Many Requests` immediately,
before any authentication or business logic runs.

### Security Headers — Spring Security
```java
.headers(headers -> headers
    .frameOptions(frame -> frame.deny())              // Clickjacking
    .contentTypeOptions(Customizer.withDefaults())    // MIME sniffing
    .httpStrictTransportSecurity(hsts -> hsts         // Force HTTPS
        .includeSubDomains(true)
        .maxAgeInSeconds(31536000))
)
```

### CORS — Explicit allowlist
Only `http://localhost:3000` is allowed by default.
Production origins should be configured via environment variables.

### CSRF — Disabled
Not applicable — stateless JWT API with no cookies.
CSRF attacks require cookies to be sent automatically by the browser.

## Consequences

**Positive:**
- Protects against brute force and quota exhaustion
- Mitigates OWASP Top 10 browser-based attacks
- Rate limit runs before JWT validation — minimal overhead for rejected requests

**Negative:**
- IP-based rate limiting can affect legitimate users behind NAT
- In-memory bucket storage resets on restart — not suitable for multi-instance deployments
  (Redis-backed Bucket4j would be needed for distributed rate limiting)
