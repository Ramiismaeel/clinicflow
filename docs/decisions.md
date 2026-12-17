# Key decisions

A one-page summary of the decisions settled in the planning phase. The reasoning behind the
bigger ones is in the [ADRs](adr/).

| ADR | Decision |
|---|---|
| [001](adr/001-shared-schema-tenant-filter.md) | Shared schema, `tenant_id` + Hibernate filter |
| [002](adr/002-double-booking-exclusion-constraint.md) | Double booking: app check + Postgres exclusion constraint |
| [003](adr/003-time-storage-utc-tenant-timezone.md) | Bookings as `timestamptz` (UTC), working hours in tenant timezone |
| [004](adr/004-jwt-in-memory-rotating-refresh-cookie.md) | JWT in memory + rotating hashed refresh token in httpOnly cookie |
| [005](adr/005-real-postgres-for-tests-no-docker.md) | Real Postgres 18 for tests, no Testcontainers, Docker only in CI |
| [006](adr/006-error-responses-and-status-codes.md) | Errors as `ProblemDetail`: 400 invalid input, 404 not found (incl. other tenant), 409 conflict, 422 business rule |
| [007](adr/007-jwt-validation-with-spring-resource-server.md) | Access JWT: HS256 via Spring Security resource server, secret from `JWT_SECRET` |
| [008](adr/008-static-analysis-sonarqube-cloud.md) | Static analysis and backend coverage (JaCoCo) with SonarQube Cloud in CI, "Sonar way" gate on new code |

## Data model

- UUID primary keys.
- Global tables (no tenant filter): `tenant`, `app_user`, `refresh_token`.
- Tenant tables (`tenant_id` + filter): `staff_member`, `service`, `staff_service`,
  `working_hours`, `customer`, `booking`.
- Composite tenant foreign keys, e.g. `booking(tenant_id, staff_id)` → `staff_member(tenant_id, id)`.
- `app_user`: email unique app-wide; one owner per tenant; role is a single enum (only `OWNER`
  in the MVP) and is never read from a request body.
- `customer`: guest without login, unique `(tenant_id, email)`, found or created on booking.
- Staff and services are soft-deactivated (`active = false`), never hard-deleted.
- `working_hours`: several windows per weekday, local time in `tenant.timezone`.

## Booking rules (MVP)

- 15-minute slot grid, at least 1 hour notice, at most 30 days ahead, no buffer between bookings.
- Customer gives name and email (required) and phone (optional).
- A returning customer (same email at the same business) keeps the stored name and phone; a
  public booking never overwrites them. The response repeats the name just entered, never the
  stored one, because the caller has not proved that the email is theirs.
- A start that is no valid slot (off the grid, outside working hours, notice or horizon) is a 422;
  a valid slot that is already taken is a 409 (ADR 006). Inactive staff and services are a 404 on
  public endpoints.
- Times are shown in the business timezone.
- Statuses: `CONFIRMED`, `CANCELLED`. Only the owner cancels.
- Overlapping confirmed bookings for the same staff member are impossible; a race returns 409.

## Auth

- Access JWT, about 15 minutes, kept in memory.
- Rotating refresh token in an `HttpOnly; Secure; SameSite=Strict` cookie (`Path=/api/auth`),
  stored hashed, with reuse detection.
- Registration creates the tenant and its owner in one transaction.
- Auth stays ready for post-MVP Google sign-in, without building any of it now:
  - Issuing a session (access JWT + refresh token + cookie) is one method, separate from
    checking credentials, so a future OAuth login can reuse it.
  - Creating the business (slug, timezone, tenant row) is separate from the password part of
    registration, so a future "set up your business" step can reuse it.
  - The JWT `sub` claim is the user's UUID, never the email.
  - Emails are trimmed and lowercased on register and login, and unique on that normalized
    value.
  - The SPA starts every session the same way: by calling `/api/auth/refresh` on app load.
  - The SPA fallback route forwards only frontend routes to `index.html`; it never catches
    `/api/**` or static files (and later not `/oauth2/**` or `/login/oauth2/**`).

## Slugs

- Chosen by the owner (suggested from the business name), `[a-z0-9-]`, unique.
- Reserved words are blocked: `app`, `api`, `admin`, `login`, `b`.

## API and workflow

- API under `/api` (no version), ISO-8601 dates, errors as `ProblemDetail` (see ADR 006), paginated booking list.
- Branches: `main` (deploy), `develop`, and one branch per Jira ticket:
  `feature/CF-<n>-short-name` (also `fix/`, `chore/`, `docs/`). Jira key `CF`.
- Feature PRs (one ticket) go to `develop` and are squash-merged by the developer after CI
  passes. Release PRs go from `develop` to `main` as a merge commit, reviewed and approved by
  the teacher, and list their tickets and feature PRs.
- No Docker on the development machine. PostgreSQL 18 is installed natively; tests use the real
  `clinicflow_test` database. CI runs the same tests against a `postgres:18` service container
  (ADR-005).
- Secrets only in environment variables (Render, GitHub secrets).
- CI on pull requests and `develop`; deploy only from `main`.

## Out of MVP

- Payments, email/SMS, staff logins, customer accounts, platform admin, group classes,
  recurring bookings, check-in/no-show, tenant brand color.
- Google sign-in: post-MVP. No `google_subject` column, nullable password or OAuth2 login/client
  dependency until that ticket starts (see the Google-readiness rules under Auth). The resource
  server starter used to validate our own JWTs is not OAuth2 login (ADR-007).
- First post-MVP ticket: a customer cancel link on the confirmation screen. Email delivery later.

**Design screens beyond MVP scope are intentionally not implemented.** The design files contain
screens for customer "my bookings", rescheduling, an "awaiting confirmation" status, staff views
and a platform admin. They show possible future directions; the MVP builds only what the
features above need.
