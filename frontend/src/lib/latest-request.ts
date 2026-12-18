import { deferred } from "@/lib/loaders"

const latest = new Map<string, { key: string; promise: Promise<unknown> }>()

/**
 * A promise for `<Await>` that a component creates while rendering, the same one on every render
 * of the same request.
 *
 * React Router updates the page in a transition. When a render suspends on a new promise, React
 * throws that render away (with its `useMemo` values) and retries it once the promise settles. A
 * promise made in `useMemo` would then be a new one each time, which suspends again: an endless
 * stream of requests while the page shows the old choice. So this keeps the latest promise per
 * `name` and hands it out again while `key` stays the same. Only the latest key is kept, so going
 * back to an earlier choice loads it again. Put a retry counter into the key to load again.
 */
export function latestRequest<T>(name: string, key: string, load: () => Promise<T>): Promise<T> {
  const entry = latest.get(name)
  if (entry?.key === key) {
    return entry.promise as Promise<T>
  }
  const promise = deferred(load())
  latest.set(name, { key, promise })
  return promise
}
