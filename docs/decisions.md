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
- Times are shown in the business timezone.
- Statuses: `CONFIRMED`, `CANCELLED`. Only the owner cancels.
- Overlapping confirmed bookings for the same staff member are impossible; a race returns 409.

## Auth

- Access JWT, about 15 minutes, kept in memory.
- Rotating refresh token in an `HttpOnly; Secure; SameSite=Strict` cookie (`Path=/api/auth`),
  stored hashed, with reuse detection.
- Registration creates the tenant and its owner in one transaction.

## Slugs

- Chosen by the owner (suggested from the business name), `[a-z0-9-]`, unique.
- Reserved words are blocked: `app`, `api`, `admin`, `login`, `b`.

## API and workflow

- API under `/api` (no version), ISO-8601 dates, errors as `ProblemDetail` (see ADR 006), paginated booking list.
- Branches: `main` (deploy), `develop`, `feature/CF-<n>-short-name`. Jira key `CF`.
- Local Postgres installed natively; tests use the real `clinicflow_test` database.
- Secrets only in environment variables (Render, GitHub secrets).
- CI on pull requests and `develop`; deploy only from `main`.

## Out of MVP

- Payments, email/SMS, staff logins, customer accounts, platform admin, group classes,
  recurring bookings, check-in/no-show, tenant brand color.
- First post-MVP ticket: a customer cancel link on the confirmation screen. Email delivery later.

**Design screens beyond MVP scope are intentionally not implemented.** The design files contain
screens for customer "my bookings", rescheduling, an "awaiting confirmation" status, staff views
and a platform admin. They show possible future directions; the MVP builds only what the
features above need.
