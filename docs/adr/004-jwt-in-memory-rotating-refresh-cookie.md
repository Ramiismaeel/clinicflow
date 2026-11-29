# ADR-004: JWT access token in memory, rotating refresh token in an httpOnly cookie

- Status: Accepted
- Date: 2026-11-29

## Context

Business owners log in to a React single-page app that calls a Spring REST API. Tokens must
survive a page reload without being readable by injected JavaScript (XSS), and requests must
not be forgeable from other sites (CSRF). The frontend and the API are served from the same
origin, because the frontend build ships inside the backend jar.

## Decision

- **Access token:** a signed JWT, valid for about 15 minutes, sent as
  `Authorization: Bearer …`. The frontend keeps it in memory only, never in `localStorage` or
  `sessionStorage`.
- **Refresh token:** an opaque random value in a cookie with
  `HttpOnly; Secure; SameSite=Strict; Path=/api/auth`.
    - Stored in the database only as a SHA-256 hash. A fast hash is enough because the token is
      long and random, unlike a password.
    - **Rotated** on every use: `/api/auth/refresh` revokes the old token and issues a new one.
    - **Reuse detection:** if an already-used token is presented again, the whole token family is
      revoked and the user must log in again.
- Logout revokes the current refresh token and clears the cookie.

## Consequences

- Injected scripts cannot read the refresh token, and the access token is not in any storage.
- On page load, the app calls `/api/auth/refresh` once to obtain a new access token.
- The access token is not sent automatically by the browser, so API calls are not exposed to
  CSRF. The refresh cookie is limited by `SameSite=Strict` and its path.
- A stolen access token stays valid until it expires (at most about 15 minutes); access tokens
  are not revoked server-side.
- The refresh token table needs cleanup of expired rows eventually.
- In local development the Vite proxy keeps frontend and API on one origin, so the cookie
  works the same way.

## Alternatives considered

- **Server-side sessions (`JSESSIONID`)** — simpler and fine for one app, but the course
  focuses on stateless token authentication, and sessions need their own CSRF protection.
- **Both tokens in `localStorage`** — readable by any XSS payload.
- **A long-lived JWT without refresh** — cannot be revoked; a leak lasts for days.
- **Refresh token as a JWT** — no benefit, since it must be checked against the database anyway
  for rotation and revocation.
