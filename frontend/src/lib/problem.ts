import { isAxiosError } from "axios"
import type { FieldValues, Path, UseFormSetError } from "react-hook-form"

/** One entry of a 400's `errors` array (backend `ValidationError`). */
export interface ProblemFieldError {
  field: string | null
  message: string
}

/** RFC 9457 error body the backend sends for every error (ADR-006). */
export interface ProblemDetail {
  status: number
  title?: string
  detail?: string
  errors?: ProblemFieldError[]
}

const NETWORK_ERROR = "We couldn't reach ClinicFlow. Check your connection and try again."
const UNEXPECTED_ERROR = "Something went wrong. Please try again."

/** The ProblemDetail body of a failed request, or `null` if there is none (e.g. network error). */
export function problemOf(error: unknown): ProblemDetail | null {
  if (isAxiosError(error) && error.response && typeof error.response.data === "object" && error.response.data) {
    return { status: error.response.status, ...error.response.data }
  }
  return null
}

/** Spring's property path `windows[2].end` as a react-hook-form path `windows.2.end`. */
export function toFormPath(field: string): string {
  return field.replace(/\[(\d+)\]/g, ".$1")
}

/**
 * Shows a failed request in a react-hook-form form: each server field error next to its field,
 * everything else (errors without a known field, 409s, 500s, network errors) as `root.server`.
 *
 * @param fields the form's top-level field names; errors for other fields go to `root.server`
 */
export function showServerErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: readonly string[],
): void {
  const problem = problemOf(error)
  const fieldErrors = problem?.errors ?? []
  let shownAtField = false

  for (const { field, message } of fieldErrors) {
    const path = field === null ? null : toFormPath(field)
    if (path !== null && fields.includes(path.split(".")[0])) {
      setError(path as Path<T>, { type: "server", message }, { shouldFocus: !shownAtField })
      shownAtField = true
    } else {
      setError("root.server", { type: "server", message })
    }
  }

  if (fieldErrors.length === 0) {
    setError("root.server", { type: "server", message: errorMessage(error) })
  }
}

/** One sentence for a failed request, for places without form fields (alerts, toasts). */
export function errorMessage(error: unknown): string {
  const problem = problemOf(error)
  if (problem?.detail) {
    return problem.detail
  }
  if (isAxiosError(error) && !error.response) {
    return NETWORK_ERROR
  }
  return UNEXPECTED_ERROR
}
