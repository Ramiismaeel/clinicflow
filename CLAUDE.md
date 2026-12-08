# CLAUDE.md

Rules for Claude Code in the ClinicFlow repository. Settled decisions are in
`docs/decisions.md` and `docs/adr/`; UI rules in `docs/design.md`. Follow them; do not propose alternatives to settled decisions.

## Project

Multi-tenant appointment booking SaaS. Each business is a tenant with staff, services, working
hours, customers and bookings, plus a public booking page at `/b/{slug}`.
Individual capstone, about 40 days, MVP first. Out-of-MVP features are listed in `docs/decisions.md`.

## Stack and layout

- `backend/` — Java 25, Spring Boot 4, Maven wrapper, Spring Security, Spring Data JPA, Flyway,
  PostgreSQL 18, Lombok. Root package `com.clinicflow`, package-by-feature.
- `frontend/` — React + Vite (TypeScript), React Router v8 (`createBrowserRouter`), Tailwind,
  shadcn/ui (Radix), axios, Motion. Node 24.
- The frontend build is copied into the backend's static resources: one jar, one Docker image.
- `docs/` — `decisions.md`, `design.md` and ADRs.

## Local environment

- Windows 11, PowerShell, IntelliJ Ultimate, Node 24, native PostgreSQL 18.
- **No Docker locally.** Never suggest `docker compose`, Testcontainers or a local `docker run`.
  The Docker image is built only in GitHub Actions (deploy workflow on `main`).
- Tests run against the native `clinicflow_test` database locally and a `postgres:18` service
  container in CI (ADR-005). Never suggest H2 or Testcontainers as a fix for test setup.
- Use Windows commands (`.\mvnw.cmd`), but keep repo scripts cross-platform (LF endings via
  `.gitattributes`).
- Local secrets live in `backend/.env` (gitignored, template in `backend/.env.example`).

## Commands

```powershell
# backend (from backend\)
.\mvnw.cmd spring-boot:run     # run on :8080, dev profile
.\mvnw.cmd verify              # all tests against clinicflow_test

# frontend (from frontend\)
npm ci
npm run dev                    # :5173, proxies /api to :8080
npm run lint
npm run build
```

## Working style

- The developer writes most of the code. By default explain the approach and give hints,
  checklists or small snippets. Write full implementations only when asked.
- Before any code, outline the plan in a few steps and wait for an OK on structural decisions.
- One Jira ticket per change. Small diffs. No unrequested refactors or extra features.
- Explain the "why". Suggest an ADR for significant decisions.
- Code review order: bugs, then design, then style. Be direct.
- If unsure about a Spring Boot 4 or Java 25 API, say so instead of guessing.

## Backend rules

- **Tenant isolation is the top security concern.** Every tenant table has `tenant_id` and is
  filtered by a Hibernate filter (`TenantScopedEntity`), which also covers `findById` /
  `em.find` (`applyToLoadByKey`, ADR-001 amendment). It does not cover native SQL,
  `getReferenceById` / `em.getReference` or bulk `update`/`delete` queries: scope those by
  `tenant_id` explicitly. Flag any possible IDOR.
- The tenant id comes from the authenticated user (or the resolved slug on public endpoints),
  never from a request body or query parameter. The role is never read from a request body.
- Every backend feature comes with tests, including a test that another tenant cannot read or
  change the data.
- Tests use the `IntegrationTest` base and the real `clinicflow_test` database. No H2, no
  Testcontainers. Don't rely on `@Transactional` rollback in tests.
- Schema changes only through new Flyway migrations. Never edit a migration that is merged.
- Config files are `.properties`, never YAML. Secrets only in env vars.
- API under `/api` (no version), ISO-8601 dates, errors as `ProblemDetail`.
- Times: bookings as `timestamptz` / `Instant` (UTC); working hours as local time in
  `tenant.timezone`.
- Lombok: `@Data` is disallowed (see `lombok.config`). Prefer records for DTOs.
- Auth must stay ready for post-MVP Google sign-in (details in `docs/decisions.md`): session
  issuing is separate from credential checks, business creation is separate from the password
  part of registration, JWT `sub` = user UUID, emails trimmed + lowercased and unique on that
  value. Don't add OAuth2 login/client code, dependencies or columns in the MVP (the resource
  server starter that validates our own JWTs is allowed, ADR-007).

## Frontend rules

- Follow `docs/design.md`. The theme CSS variables in `frontend/` are the source of truth for
  colors, fonts, radii and shadows. Don't invent styles or hard-code colors.
- Detailed design reference (component specs, admin and booking layouts) is in the
  `clinicflow-design` skill (`.claude/skills/clinicflow-design/`). Port designs into TypeScript
  + shadcn/ui + Tailwind in `frontend/`. Never copy its prototype `.jsx`, its `cf-*` classes,
    `components.css` or its `components.json`.
- Build only MVP screens. No tenant brand color, check-in/no-show, staff views, customer
  "my bookings", rescheduling or platform admin, even though the design shows them.
- Ask before adding npm packages or running `npx shadcn add`; the developer installs packages.
- The access token stays in memory. Never store tokens in `localStorage` or `sessionStorage`.
- Every session starts the same way: on app load, call `/api/auth/refresh` once. No other
  session-restore mechanism.
- The backend's SPA fallback forwards only frontend routes to `index.html`, never `/api/**` or
  static files.

## Git

- Branches: `main` (deploy), `develop`, `feature/CF-<n>-short-name` (also `fix/`, `chore/`, `docs/`).
- Never push to `main` and never suggest bypassing review.
- Feature PRs (one ticket) go to `develop` and are squash-merged by the developer after CI
  passes.
- Release PRs go from `develop` to `main` as a merge commit, reviewed and approved by the
  teacher; each lists its tickets and feature PRs.
- When work must build on an unmerged branch, use a stacked branch (max two levels) and rebase
  after the base merges.
- Conventional Commits with the Jira key, e.g. `feat(booking): add slot search (CF-18)`.
- PR description: what, why, how to test, Jira link.
