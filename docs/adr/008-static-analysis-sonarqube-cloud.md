# ADR-008: Static analysis with SonarQube Cloud in CI

- Status: Accepted
- Date: 2026-12-11

## Context

CI checks that the code builds, passes its tests and passes ESLint, but nothing measures test
coverage or flags bugs, code smells and security hotspots on each PR. The booking engine (slot
search, timezone conversion, double booking) is the most complex code still to come, and
release PRs to `main` need an objective quality signal for review. Constraints: no Docker
locally (ADR-005), so no self-hosted analysis server. Backend tests need the Postgres service
container that only the `backend` CI job has. The frontend has no tests yet.

## Decision

- Use **SonarQube Cloud** (SonarCloud) on the **Free plan**. Organization `ramiismaeel`, set up
  as a monorepo with two projects: `ramiismaeel_clinicflow-backend` and
  `ramiismaeel_clinicflow-frontend`.
- The Free plan analyses **only the main branch and PRs into it**, so the SonarCloud main branch
  is **`develop`**. Pushes to `develop` and feature PRs into `develop` are analysed. Release PRs
  into `main` skip the scan, because they would fail it.
- **Backend coverage** comes from the JaCoCo Maven plugin (`prepare-agent` plus `report` in
  `verify`), which writes `target/site/jacoco/jacoco.xml`. All tests, including the integration
  tests, run under Surefire, so the report covers them.
- **The backend scan runs inside the existing `backend` job** in `ci.yml`, as a step after
  `verify`: `sonar-maven-plugin:sonar`. It reuses the compiled classes, the JaCoCo report and the
  job's Postgres service, so the tests run once per PR.
- **The frontend scan** is a separate `sonar-frontend.yml` workflow using
  `SonarSource/sonarqube-scan-action`, triggered by changes under `frontend/`. It is static
  analysis only: `sonar.coverage.exclusions=**/*` stays until the frontend has tests.
- **Quality gate:** the default "Sonar way" gate on new code, which includes at least 80% coverage
  on new code. New code means changes since the previous version.
- **Auth:** a `SONAR_TOKEN` repository secret. The workflows only have `contents: read`;
  SonarCloud's GitHub App posts the PR comments.
- **Not a required check yet.** It becomes one on `develop` once a few PRs show the gate is
  reliable.

## Consequences

- Each PR shows a quality gate and backend coverage. Because the gate applies to new code only,
  older findings don't block work.
- New backend code needs tests that keep coverage on new code at 80% or more. That fits the
  rule that every backend feature comes with tests. At adoption, backend line coverage was
  about 96%.
- Release PRs into `main` show no Sonar check. Their code was already analysed when each feature
  PR went into `develop`, and `main` itself is never analysed.
- If the Sonar main branch is ever changed back to `main`, or the plan changes, update the `if:`
  on the scan step in `ci.yml` and the `pull_request` branches in `sonar-frontend.yml`.
- A third-party service now sees the source code. That is acceptable because the repo is
  already public.
- `SONAR_TOKEN` is a long-lived secret. If it leaks, revoke it in SonarCloud and replace the
  secret.
- The frontend coverage exclusion must be removed when Vitest coverage is added. Otherwise the
  gate will ignore frontend coverage.
- A SonarCloud outage turns the backend job red even when the tests pass. If it happens often,
  mark the scan step `continue-on-error` until SonarCloud recovers.
- JaCoCo must support the Java version in use. Upgrade the plugin when moving past Java 25.

## Alternatives considered

- **Self-hosted SonarQube** — needs Docker or an always-on server; ruled out by ADR-005 and the
  project's size.
- **Separate backend Sonar workflow** — it would need its own Postgres service and would run the
  whole test suite a second time on every PR.
- **SonarCloud Automatic Analysis** — can't import JaCoCo coverage and isn't available for
  monorepo projects.
- **Secretless (OIDC) analysis** — removes the long-lived token, but it's unclear whether it
  works with the Maven scanner. Worth revisiting later.
- **Coverage threshold with JaCoCo's `check` goal only** — fails the build on overall coverage,
  not new code, and gives no bug or smell analysis.
