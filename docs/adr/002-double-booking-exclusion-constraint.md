# ADR-002: Prevent double booking with an app check and an exclusion constraint

- Status: Accepted
- Date: 2026-11-29

## Context

A staff member must never have two confirmed bookings that overlap in time. Two customers can
try to book the same slot at the same moment. A "check, then insert" in the application is not
enough: under PostgreSQL's default isolation level (READ COMMITTED) both transactions can see
the slot as free and both insert.

Services can have different durations, so bookings do not all start and end on the same grid.

## Decision

Two layers:

1. **Application check.** Before inserting, the booking service checks for an overlapping
   confirmed booking and returns a clear error. This covers the normal case with a friendly
   message.
2. **Database constraint.** The `booking` table has an exclusion constraint:

   ```sql
   EXCLUDE USING gist (
     staff_id WITH =,
     tstzrange(start_at, end_at, '[)') WITH &&
   ) WHERE (status = 'CONFIRMED')
   ```

   The `btree_gist` extension (enabled in the first migration) allows the `=` comparison on
   `staff_id` inside a GiST index.

If two requests race, the database rejects the second insert with SQLState `23P01`
(exclusion violation). The application maps it to **409 Conflict** as a `ProblemDetail`.

**Amendment (CF-21):** the loser can also fail with `40P01` (deadlock detected). PostgreSQL
inserts the row first and checks the exclusion constraint after, so two simultaneous inserts can
each wait for the other until one is aborted. For the booking insert, `40P01` is therefore mapped
to the same 409.

## Consequences

- The database is the final authority; no code path can create an overlap.
- The half-open range `[)` lets bookings sit back to back (10:00–10:30 and 10:30–11:00).
- Cancelled bookings are outside the constraint, so cancelling frees the slot.
- A concurrency test with real commits is needed to prove the 409 path. Tests must not rely
  on `@Transactional` rollback for this.
- In the deadlock case the loser gets its 409 only after PostgreSQL's `deadlock_timeout` (1 second
  by default), and longer if many requests compete for the same slot.
- The constraint is PostgreSQL-specific, which is one reason tests run on real PostgreSQL
  (ADR-005).

## Alternatives considered

- **Application check only** — loses the race described above.
- **Unique constraint on `(staff_id, start_at)`** — only catches identical start times; misses
  overlaps between bookings of different lengths.
- **`SELECT … FOR UPDATE` on the staff row** — works, but every code path that writes bookings
  must remember to take the lock.
- **SERIALIZABLE isolation** — correct, but requires retry logic for serialization failures.
