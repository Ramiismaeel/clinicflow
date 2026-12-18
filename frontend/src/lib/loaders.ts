import { getMe } from "@/lib/me-api"
import { listServices } from "@/lib/services-api"
import { getStaffMember, listStaff } from "@/lib/staff-api"
import { getWorkingHours } from "@/lib/working-hours-api"
import type { LoaderFunctionArgs } from "react-router"

// The loaders return promises without awaiting them: navigation is instant, and the page shows
// skeletons (<Suspense> + <Await>) until the data is there. After a change, pages call
// `revalidate()`, which keeps the old list on screen until the new one has loaded.

export function appLoader() {
  return { me: deferred(getMe()) }
}

export function servicesLoader() {
  return { services: deferred(listServices()) }
}

/** The staff list only has service ids, so the page needs the services for their names too. */
export function staffLoader() {
  return { data: deferred(Promise.all([listStaff(), listServices()])) }
}

export function workingHoursLoader({ params }: LoaderFunctionArgs) {
  const staffId = params.staffId!
  return { data: deferred(Promise.all([getStaffMember(staffId), getWorkingHours(staffId)])) }
}

/**
 * `<Await>` shows a failure, but only subscribes once it renders. If the request fails before
 * that, or the user has already left the page, the browser would report an unhandled rejection.
 */
function deferred<T>(promise: Promise<T>): Promise<T> {
  promise.catch(() => {})
  return promise
}
