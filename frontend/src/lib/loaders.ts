import { getMe } from "@/lib/me-api"
import { listServices } from "@/lib/services-api"
import { getStaffMember, listStaff } from "@/lib/staff-api"
import { getWorkingHours } from "@/lib/working-hours-api"
import { getBusiness, listServices as listPublicServices } from "@/lib/public-api"
import type { LoaderFunctionArgs, ShouldRevalidateFunction } from "react-router"

// The loaders return promises without awaiting them: navigation is instant, and the page shows
// skeletons (<Suspense> + <Await>) until the data is there. After a change, pages call
// `revalidate()`, which keeps the old list on screen until the new one has loaded.

export function appLoader() {
  return { me: deferred(getMe()) }
}

/**
 * The business doesn't depend on a page's query string. By default React Router runs every loader
 * again when it changes, which would reload it on every filter of the bookings page.
 */
export const appShouldRevalidate: ShouldRevalidateFunction = ({ currentUrl, nextUrl, defaultShouldRevalidate }) =>
  currentUrl.search === nextUrl.search && defaultShouldRevalidate

let bookingsVisits = 0

/**
 * The staff for the filter. The bookings themselves load in the page, keyed by its filters in the
 * query string (see `bookingsShouldRevalidate`). `visit` changes each time this runs (the page is
 * opened, or "Try again"), so the page loads its bookings again instead of reusing older ones.
 */
export function bookingsLoader() {
  bookingsVisits += 1
  return { staff: deferred(listStaff()), visit: bookingsVisits }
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

/** The public booking page: the business and its services. */
export function bookingLoader({ params }: LoaderFunctionArgs) {
  const slug = params.slug!
  return { data: deferred(Promise.all([getBusiness(slug), listPublicServices(slug)])) }
}

/**
 * The booking flow keeps its choices in the query string; choosing must not reload the business.
 * Reload for another page, or for "Try again" (`revalidate()` keeps the same URL).
 */
export const bookingShouldRevalidate: ShouldRevalidateFunction = ({ currentUrl, nextUrl }) =>
  currentUrl.pathname !== nextUrl.pathname || currentUrl.search === nextUrl.search

/** Same rule for the owner's bookings page: a new filter must not reload the staff. */
export const bookingsShouldRevalidate: ShouldRevalidateFunction = bookingShouldRevalidate

/**
 * `<Await>` shows a failure, but only subscribes once it renders. If the request fails before
 * that, or the user has already left the page, the browser would report an unhandled rejection.
 */
export function deferred<T>(promise: Promise<T>): Promise<T> {
  promise.catch(() => {})
  return promise
}
