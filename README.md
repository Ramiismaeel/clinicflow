# ClinicFlow

ClinicFlow is a multi-tenant appointment booking SaaS. Each business (a clinic, a salon) is a
**tenant** with its own staff, services, working hours, customers and bookings, and a public
booking page at `/b/{slug}` where customers book a free slot without creating an account.

This is an individual Java full-stack capstone project (about 40 days), built MVP-first.

- Jira: <https://rami-ismaeel.atlassian.net/jira/software/projects/CF/boards/2> (project key `CF`)
- Architecture decisions: [`docs/decisions.md`](docs/decisions.md) and [`docs/adr/`](docs/adr/)
- Design guidelines: [`docs/design.md`](docs/design.md)

## Tech stack

| Area | Technology |
|---|---|
| Backend | Java 25, Spring Boot 4, Maven, Spring Security (JWT + refresh cookie), Spring Data JPA, Flyway, Lombok |
| Database | PostgreSQL 18 (local: native install, production: Neon) |
| Tests | JUnit 5, Mockito, real PostgreSQL 18 (no H2, no Testcontainers, see [ADR-005](docs/adr/005-real-postgres-for-tests-no-docker.md)) |
| Frontend | React + Vite (TypeScript), React Router v8, Tailwind CSS, shadcn/ui (Radix), axios, Motion |
| Delivery | GitHub Actions, Docker (image built in CI only), Docker Hub, Render |

The frontend build is copied into the backend's static resources, so the whole app ships as
**one jar in one Docker image**.

## Repository layout

```
clinicflow/
├─ backend/          Spring Boot app (com.clinicflow)
│  ├─ .env.example   template for local secrets (copy to .env)
│  └─ src/
├─ frontend/         React + Vite app
├─ docs/
│  ├─ decisions.md   one-page summary of settled decisions
│  ├─ design.md      UI rules for the MVP (colors, type, layout, voice)
│  └─ adr/           architecture decision records
├─ CLAUDE.md         rules for Claude Code in this repo
└─ README.md
```

## Local setup (Windows 11, no Docker)

Development runs **without Docker**. PostgreSQL is installed natively; the Docker image is only
built in CI.

### 1. Prerequisites

- JDK 25 (Temurin) — IntelliJ can download it under *Project Structure → SDKs*
- Node.js 24
- PostgreSQL 18 (Windows installer from postgresql.org)
- Git

Maven is not required; the repo contains the Maven wrapper (`mvnw` / `mvnw.cmd`).

### 2. Create the database role and databases

Connect as the `postgres` superuser (for example in IntelliJ's Database tool window) and run:

```sql
CREATE ROLE clinicflow LOGIN PASSWORD 'change-me';
CREATE DATABASE clinicflow_dev  OWNER clinicflow;
CREATE DATABASE clinicflow_test OWNER clinicflow;
```

`clinicflow` does not need to be a superuser. The first Flyway migration enables the
`btree_gist` extension, which a database owner may create (it is a trusted extension).

### 3. Configure local secrets

```powershell
Copy-Item backend\.env.example backend\.env
```

Open `backend\.env` and set the password you chose above, plus a random JWT signing key:

```
DB_PASSWORD=your-local-password
JWT_SECRET=paste-a-generated-key-here
```

Generate the key in Git Bash with `openssl rand -base64 32`. Use a different key in every
environment. The app refuses to start without one.

`backend/.env` is gitignored. Never commit real passwords.

| Variable | Required | Default |
|---|---|---|
| `DB_PASSWORD` | yes | — |
| `JWT_SECRET` | yes | — (Base64, at least 32 bytes) |
| `DB_USERNAME` | no | `clinicflow` |
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/clinicflow_dev` |
| `TEST_DB_URL` | no | `jdbc:postgresql://localhost:5432/clinicflow_test` |

The `dev` profile is active by default. `.env` is read from the **working directory**, so the
app must run with `backend\` as its working directory. The Maven wrapper (run from `backend\`)
does this, and so does IntelliJ's run configuration, whose default working directory is the
module folder (`$MODULE_WORKING_DIR$`). If a run cannot find `DB_PASSWORD`, check the working
directory in *Run → Edit Configurations*.

## Running the app

### Backend (http://localhost:8080)

Either press the run button on `ClinicflowApplication` in IntelliJ, or:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Check that it is up (use `curl.exe`; in PowerShell `curl` is an alias for something else):

```powershell
curl.exe http://localhost:8080/actuator/health
# {"status":"UP"}
```

Flyway migrates `clinicflow_dev` on startup.

### Frontend (http://localhost:5173)

```powershell
cd frontend
npm ci
npm run dev
```

The Vite dev server proxies `/api` to `http://localhost:8080`, so start the backend first.

## Running tests

### Backend

```powershell
cd backend
.\mvnw.cmd verify
```

Integration tests run against the real `clinicflow_test` database. At startup the test profile
**wipes and re-migrates** that database. A guard refuses to clean any database whose name does
not end in `_test`, so `clinicflow_dev` can never be wiped by a wrong setting.

### Frontend

```powershell
cd frontend
npm run lint
npm run build
```

## Git workflow

- `main` — production. Protected; changes only through release PRs approved by the teacher.
- `develop` — integration branch. Every ticket is merged here first.
- One branch per Jira ticket, named after the key:
  `feature/CF-<n>-short-name` (also `fix/`, `chore/`, `docs/`).

Flow:

1. Branch from `develop`, implement one ticket (code + tests).
2. Open a PR into `develop` with: what, why, how to test, and the Jira link.
3. CI must pass; then squash-merge into `develop` and move the ticket to *Done*.
4. Every few tickets, a **release PR** `develop` → `main` lists the included tickets and feature
   PRs. The teacher reviews it; it is merged with a merge commit.

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/), with the
Jira key at the end, for example:

```
feat(booking): reject overlapping bookings with 409 (CF-21)
```

## Deployment

Pushes to `main` build the Docker image in GitHub Actions, push it to Docker Hub and trigger a
Render deploy hook. Production configuration comes only from Render environment variables; no
secrets live in the repo or the image. Details follow with the deployment ticket (CF-30).
