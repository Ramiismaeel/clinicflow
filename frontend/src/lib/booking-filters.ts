import { addDays, todayIn } from "@/lib/booking-dates"
import type { BookingQuery } from "@/lib/bookings-api"

// The owner's booking list keeps its filters in the URL: `?from=2026-12-21&to=2026-12-28&staff=…&page=2`.
// A value that can't be valid is ignored, so a hand-edited link falls back to the default.

export const PAGE_SIZE = 20
/** The API's default period: today and the 7 days after it (`BookingQueryService`). */
const DEFAULT_RANGE_DAYS = 7
/** The API's longest period, counted between the first and the last day. */
const MAX_RANGE_DAYS = 62
/** The API takes only days in these years. */
export const FIRST_DAY = "2000-01-01"
export const LAST_DAY = "2999-12-31"
/** The API's highest page index. */
const MAX_PAGE_INDEX = 1_000_000

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

export interface BookingFilters {
  /** `YYYY-MM-DD`; null: the API's default */
  from: string | null
  to: string | null
  /** null: all staff */
  staffId: string | null
  /** Counts from 1, as shown. */
  page: number
}

/** A period the page shows, both days included. */
export interface Period {
  from: string
  to: string
}

/** A `YYYY-MM-DD` that exists (not 2026-02-30) and that the API takes. */
export function isDay(value: string): boolean {
  return /^\d{4}-\d{2}-\d{2}$/.test(value) && value >= FIRST_DAY && value <= LAST_DAY && addDays(value, 0) === value
}

export function readFilters(params: URLSearchParams): BookingFilters {
  const from = params.get("from")
  const to = params.get("to")
  const staff = params.get("staff")
  const page = Number(params.get("page") ?? 1)
  return {
    from: from !== null && isDay(from) ? from : null,
    to: to !== null && isDay(to) ? to : null,
    staffId: staff !== null && UUID.test(staff) ? staff : null,
    page: Number.isInteger(page) && page >= 1 && page <= MAX_PAGE_INDEX + 1 ? page : 1,
  }
}

/** Only what differs from the default, so the plain page stays `/app/bookings`. */
export function writeFilters({ from, to, staffId, page }: BookingFilters): URLSearchParams {
  const params = new URLSearchParams()
  if (from !== null) params.set("from", from)
  if (to !== null) params.set("to", to)
  if (staffId !== null) params.set("staff", staffId)
  if (page > 1) params.set("page", String(page))
  return params
}

export function toQuery({ from, to, staffId, page }: BookingFilters): BookingQuery {
  return {
    from: from ?? undefined,
    to: to ?? undefined,
    staffId: staffId ?? undefined,
    page: page - 1,
    size: PAGE_SIZE,
  }
}

/** The period the API answers for: it fills in what the URL leaves out the same way. */
export function periodOf({ from, to }: BookingFilters, zone: string, now: Date = new Date()): Period {
  const first = from ?? todayIn(zone, now)
  return { from: first, to: to ?? addDays(first, DEFAULT_RANGE_DAYS) }
}

// `YYYY-MM-DD` strings sort like the days they name.
const earlier = (a: string, b: string) => (a < b ? a : b)
const later = (a: string, b: string) => (a > b ? a : b)

/** A new first day. The last day moves along if it would be before it or too far away. */
export function withFrom(period: Period, from: string): Period {
  return { from, to: later(from, earlier(period.to, addDays(from, MAX_RANGE_DAYS))) }
}

/** A new last day. The first day moves along if it would be after it or too far away. */
export function withTo(period: Period, to: string): Period {
  return { from: earlier(to, later(period.from, addDays(to, -MAX_RANGE_DAYS))), to }
}
