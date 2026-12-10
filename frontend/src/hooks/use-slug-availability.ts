import { useEffect, useState } from "react"
import { isSlugAvailable } from "@/lib/auth-api"
import { isValidSlug } from "@/lib/slug"

/**
 * - `idle`: nothing to check (slug empty or not in the valid format)
 * - `checking`: waiting for the debounce or the server
 * - `unknown`: the check failed (network); registering still reports a taken slug as a 409
 */
export type SlugAvailability = "idle" | "checking" | "available" | "taken" | "unknown"

const DEBOUNCE_MS = 400

/**
 * Live availability of `slug`, checked after the user stops typing for {@link DEBOUNCE_MS}.
 * A newer slug cancels the pending timer and request, so an old answer never shows for a new
 * slug. The status is derived from the last answer instead of being set in the effect.
 */
export function useSlugAvailability(slug: string): SlugAvailability {
  const [answer, setAnswer] = useState<{ slug: string; available: boolean | null } | null>(null)
  const checkable = isValidSlug(slug)

  useEffect(() => {
    if (!checkable) {
      return
    }
    const controller = new AbortController()
    const timer = setTimeout(() => {
      isSlugAvailable(slug, controller.signal)
        .then((available) => setAnswer({ slug, available }))
        .catch(() => {
          if (!controller.signal.aborted) {
            setAnswer({ slug, available: null })
          }
        })
    }, DEBOUNCE_MS)
    return () => {
      clearTimeout(timer)
      controller.abort()
    }
  }, [slug, checkable])

  if (!checkable) {
    return "idle"
  }
  if (answer?.slug !== slug) {
    return "checking"
  }
  if (answer.available === null) {
    return "unknown"
  }
  return answer.available ? "available" : "taken"
}
