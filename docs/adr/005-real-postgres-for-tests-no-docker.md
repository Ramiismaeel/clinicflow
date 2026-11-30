# ADR-005: Real PostgreSQL 18 for tests without Docker; Docker image built only in CI

- Status: Accepted
- Date: 2026-11-29

## Context

The development machine runs Windows 11 without Docker, and installing Docker is not wanted.
Testcontainers, the usual way to get a real database in tests, requires Docker.

The features that most need testing are PostgreSQL-specific: the exclusion constraint with
`tstzrange` and `btree_gist` (ADR-002), `timestamptz` behavior (ADR-003) and tenant isolation
queries (ADR-001). An in-memory database such as H2 cannot test these faithfully.

## Decision

- Integration tests run against a real PostgreSQL 18 database:
    - **Locally:** the native install with a dedicated database `clinicflow_test`.
    - **In CI:** a `postgres:18` service container in GitHub Actions.
- An abstract `IntegrationTest` base class starts the Spring context with the `test` profile.
  At startup the test profile runs Flyway `clean` and `migrate`, so every run starts from a
  fresh schema.
- A guard refuses to clean any database whose name does not end in `_test`. Cleaning is
  enabled only in the test profile.
- The Docker image is built only in CI, never on the development machine.

## Consequences

- Tests exercise the real constraints, types and SQL that production uses.
- The local PostgreSQL service must be running before tests are started.
- Local and CI versions must both stay on PostgreSQL 18 to avoid drift; production (Neon)
  uses 18 as well.
- Tests share one database, so state between tests must be cleaned explicitly (e.g. by
  truncating tenant tables). `@Transactional` rollback is not used because the concurrency
  test needs real commits.
- The Docker image is built only by the deploy workflow on `main`. A broken Dockerfile
  shows up at deploy time (first in CF-30), not on the pull request.

## Alternatives considered

- **Testcontainers** — the ideal choice with Docker available; rejected only because there is
  no Docker locally.
- **H2 or another in-memory database** — fast, but does not support the exclusion constraint,
  `tstzrange` or the same `timestamptz` semantics.
- **Embedded PostgreSQL libraries** — download and start PostgreSQL binaries from tests;
  another moving part and less control over the exact version.
- **Docker Desktop with WSL 2** — would make Testcontainers possible, but was not wanted on
  the development machine.
