# ADR-007: Access tokens with Spring Security's resource server support (HS256)

- Status: Accepted
- Date: 2026-12-05

## Context

ADR-004 settled *what* the access token is: a short-lived signed JWT in the `Authorization`
header. CF-14 has to decide *how* to sign and validate it. The backend both issues and checks the
tokens, so there is no external identity provider. Hand-written token checks are a common
source of security bugs, such as accepting `alg: none`, skipping the expiry check or comparing
signatures unsafely.

## Decision

- Use `spring-boot-starter-security-oauth2-resource-server`, which brings Spring Security's
  JWT support built on Nimbus JOSE + JWT. Configure it with `oauth2ResourceServer().jwt()`.
- Sign with **HS256** using one shared secret: `NimbusJwtEncoder.withSecretKey` and
  `NimbusJwtDecoder.withSecretKey(...).macAlgorithm(HS256)`. The decoder accepts only HS256.
- The secret comes from the `JWT_SECRET` env var (Base64, at least 256 bits). The app refuses to
  start without a valid one.
- Claims: `sub` = user UUID, `tenant_id`, `role`, `iat`, `exp` (15 minutes). No email.
- 401 and 403 from the filter chain go through MVC's exception resolver to
  `GlobalExceptionHandler`, so they are `ProblemDetail` like every other error (ADR-006).
- Public endpoints ignore the `Authorization` header, so a stale token never breaks login.

## Consequences

- No custom security filter to write or test. Signature, algorithm and expiry checks are
  Spring's well-tested code.
- This is resource-server support only. It adds no OAuth2 *login* or client code, so the
  "no OAuth2 until Google sign-in" rule still holds. Google sign-in will add the OAuth2 client
  and reuse `SessionIssuer`.
- One symmetric secret signs and verifies. That is fine while this one app does both. If another
  service ever needs to verify tokens, switch to RS256 so it gets only the public key.
- Rotating `JWT_SECRET` logs everyone out after at most 15 minutes, once CF-31's refresh tokens
  can issue new access tokens.
- Unknown `/api/**` paths return 401 without a token (404 only with one), which also hides which
  paths exist.

## Alternatives considered

- **jjwt plus our own `OncePerRequestFilter`** — more code to own and test, with the same result.
- **RS256 key pair** — no benefit while the same app issues and verifies tokens; more key
  handling.
