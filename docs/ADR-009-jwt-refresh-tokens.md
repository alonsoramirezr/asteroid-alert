# ADR-009 — JWT Refresh Tokens with Rotation

## Status
Accepted

## Context
The API authenticates with a stateless JWT access token. A stateless JWT cannot be
revoked before it expires, which forces a trade-off:

- **Long-lived access token** (the previous 24h setting) — convenient, but a stolen
  token is valid for a full day with no way to revoke it.
- **Short-lived access token** — small theft window, but the user would have to
  re-authenticate constantly.

We want short-lived access tokens *and* a good user experience, plus the ability to
"really" log a user out — something a pure stateless JWT cannot offer.

## Decision

Introduce a **refresh token** alongside the 15-minute access token.

### Opaque token, not a JWT
The refresh token is a 256-bit `SecureRandom` string (Base64 URL-safe), not a JWT.
It carries no claims, so interception leaks no user information. It is exchanged only
at `/api/auth/refresh`, minimizing its exposure surface.

### Stored hashed, looked up by hash
Only a **SHA-256 hash** of the token is persisted (`refresh_tokens.token_hash`).
A deterministic hash is required so the token can be found on refresh
(`findByTokenHash`) — this is why BCrypt (random salt, not searchable) is *not* used.
A fast hash is safe here because the token is high-entropy and not brute-forceable,
unlike a password.

### Rotation on every refresh
Each `/refresh` revokes the presented token and issues a new one. Tokens are
soft-revoked (`revoked = true`) rather than deleted, preserving the audit trail.

### Reuse detection
Because a rotated token is revoked but kept, a second use of an already-rotated token
is a strong signal of theft. The response is to revoke the user's **entire token
family** (`revokeByUserId`), forcing a fresh login.

### Hexagonal placement
Generation, hashing and rotation logic live in the domain
(`RefreshTokenServiceImpl`, no Spring annotations — wired in `BeanConfig`).
The access token (JWT) is still minted by `JwtService` in the infrastructure layer;
the domain returns only the `userId`, keeping it free of any JWT dependency.

```
POST /api/auth/login    → { accessToken (15m), refreshToken (7d) }
POST /api/auth/refresh  { refreshToken } → new pair, old token revoked
POST /api/auth/logout   { refreshToken } → 204, family revoked
```

## Consequences

**Positive:**
- Access tokens can be short-lived without hurting UX.
- Refresh tokens are revocable — real logout and theft response are possible.
- Reuse detection limits the blast radius of a stolen refresh token.
- Storing only hashes means a DB leak does not expose usable tokens.

**Negative:**
- Adds persistence and a stateful component to an otherwise stateless design.
- Expired/revoked rows accumulate; `deleteExpired` exists but needs a scheduled job
  to run it (not yet wired).
- Returning the refresh token in the JSON body (rather than an `HttpOnly` cookie)
  puts storage responsibility on the client — acceptable for this non-browser API,
  but a cookie-based variant would be preferable for a web front-end.
