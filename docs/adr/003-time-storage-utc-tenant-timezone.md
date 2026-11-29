# ADR-003: Store bookings in UTC, interpret working hours in the tenant's timezone

- Status: Accepted
- Date: 2026-11-29

## Context

Each business has its own timezone. Opening hours are naturally local ("Mondays 09:00–17:00")
and must stay at 09:00 local time when daylight saving time starts or ends. Bookings, on the
other hand, are fixed points in time: overlap checks and the exclusion constraint (ADR-002)
need unambiguous instants. The server, the database and the customer's browser may all be in
different timezones.

## Decision

- `tenant.timezone` holds an IANA zone id, e.g. `Europe/Stockholm`.
- `working_hours` stores a weekday plus local start and end times (`LocalTime`), interpreted
  in the tenant's timezone.
- `booking.start_at` and `booking.end_at` are `timestamptz`, mapped to `Instant` in Java.
  Hibernate's JDBC timezone is set to UTC.
- Converting between local working hours and instants happens in one place: slot generation.
- The API exchanges ISO-8601 timestamps with an offset. The frontend displays them in the
  **business** timezone, not the browser's.

## Consequences

- Overlap checks, sorting and the database constraint work on plain instants.
- Opening hours behave correctly across DST changes without rewriting data.
- Slot generation must handle DST edge cases: a local time that does not exist (spring
  forward) or occurs twice (fall back). This needs explicit tests.
- Server and JVM timezones do not matter.
- The frontend must format with an explicit timezone (e.g. `Intl.DateTimeFormat` with
  `timeZone`), otherwise customers abroad would see the wrong times.

## Alternatives considered

- **`timestamp` without timezone** — the meaning of a value depends on context that the
  column does not carry; easy to misinterpret.
- **Store bookings as local time plus zone** — overlap checks and the constraint become harder
  and DST transitions ambiguous.
- **Rely on the server or database timezone** — breaks as soon as environments differ (local
  machine vs. Render vs. Neon).
