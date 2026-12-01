# ADR-006: Error responses and status codes

- Status: Accepted
- Date: 2026-12-01

## Context

The API needs one predictable error format so the React frontend can handle
errors in one place, and so stack traces, SQL and class names never reach
clients. We also need a rule for when a request is invalid (400) and when it
is valid but not allowed by the business rules (CF-12).

## Decision

All errors are returned as RFC 9457 `ProblemDetail` (`application/problem+json`)
by one `@RestControllerAdvice` that extends Spring's
`ResponseEntityExceptionHandler`.

| Situation | Status | Example |
|---|---|---|
| Malformed JSON, wrong types, failed `@Valid` | 400 | empty name, invalid email |
| Resource does not exist (or belongs to another tenant) | 404 | unknown service id |
| State conflict | 409 | slug taken, slot already booked |
| Well-formed request that breaks a domain rule | 422 | less than 1h notice, outside working hours |
| Anything unexpected | 500 | bug, database down |

- Domain errors use a sealed `ApiException` hierarchy: `NotFoundException`,
  `ConflictException`, `BusinessRuleException`.
- `type` stays `about:blank`, `title` is the HTTP status phrase, and `detail`
  is a user-facing message.
- Validation errors add one property, `errors`: an array of `{field, message}`
  (`field` is `null` for object-level errors).
- 500 responses use a fixed generic `detail`. The real exception is logged at
  error level and never returned. 4xx domain errors are logged at debug level.

## Consequences

- The frontend can tell form errors (400 with `errors`) from rule errors
  (422 with one `detail`) by status code alone.
- Cross-tenant access returns 404, not 403, so it does not reveal that the
  resource exists. This also matches what the tenant filter does anyway.
- Exception messages are part of the API, so they must be written for end users.
- The catch-all handler also catches Spring Security's `AccessDeniedException`
  thrown from method security; the auth ticket must map it to 403 explicitly.
- No custom problem types or error codes in the MVP; they can be added later
  without breaking clients.

## Alternatives considered

- **400 for business-rule violations too** — simpler, but the frontend could
  not tell a form error from a rule error without inspecting the body.
- **Only Spring Boot's built-in ProblemDetail support
  (`spring.mvc.problemdetails.enabled`)** — covers Spring MVC exceptions, but
  not our domain exceptions, the `errors` array, or a safe generic 500.
- **`@ResponseStatus` on each exception** — ties domain exceptions to HTTP and
  gives no control over the response body.
- **A custom error JSON format** — more to design and document; RFC 9457 is a
  standard that Spring supports natively.
- **403 for another tenant's resources** — would confirm that the resource
  exists, which helps IDOR probing.
