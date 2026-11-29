# ADR-001: Shared schema with tenant_id and a Hibernate filter

- Status: Accepted
- Date: 2026-11-29

## Context

ClinicFlow serves many businesses (tenants) from one application. Each tenant must only ever
see its own staff, services, customers and bookings. The project is built by one developer in
about 40 days and runs on a single Neon PostgreSQL database. The expected number of tenants is
small and their data volume is modest.

## Decision

All tenants share one database and one schema.

- Every tenant-owned table (`staff_member`, `service`, `staff_service`, `working_hours`,
  `customer`, `booking`) has a non-null `tenant_id` column.
- A Hibernate filter adds `tenant_id = :tenantId` to entity queries. It is enabled for every
  request with the tenant id of the authenticated user, or of the tenant resolved from the slug
  on the public booking page. The tenant id is never taken from a request body or parameter.
- Foreign keys between tenant tables are composite, e.g.
  `booking(tenant_id, staff_id) → staff_member(tenant_id, id)`, so the database itself rejects
  a row that points at another tenant's data.
- `tenant`, `app_user` and `refresh_token` are global tables without the filter.

## Consequences

- One schema, one set of Flyway migrations, one connection pool: simple to build, test and run.
- Isolation depends on application discipline, so its limits must be known:
    - Hibernate filters do **not** apply to loading by id (`findById`, `EntityManager.find`) or
      to native SQL. Tenant-scoped lookups use queries such as `findByIdAndTenantId`.
    - A missing or wrong filter is a data leak (IDOR). Every feature therefore has tests proving
      that one tenant cannot read or change another tenant's data.
- Composite foreign keys add a little verbosity to the schema in exchange for a second,
  database-level safety net.
- Indexes on tenant tables should start with `tenant_id`.

## Alternatives considered

- **Schema per tenant** — stronger separation, but migrations run once per tenant and
  connections must switch schemas. Too much operational weight for this project.
- **Database per tenant** — strongest isolation, but costly and impractical on one hosted
  database.
- **PostgreSQL row-level security** — enforced by the database, but needs the tenant id set as
  a session variable in every transaction, which is easy to get wrong with connection pooling.
  Could be added later as defense in depth.
