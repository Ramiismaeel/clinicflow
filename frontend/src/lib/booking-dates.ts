// Dates and times on the booking page are always those of the business's time zone (ADR-003),
// never the browser's: a customer abroad sees the clinic's opening hours.
//
// A day is a `YYYY-MM-DD` string. Day arithmetic runs on UTC midnights, where every day has
// 24 hours, so a DST change in either zone can't shift a date.

/** How many days the date strip shows: today and 30 more (the API's 30-day horizon). */
export const BOOKABLE_DAYS = 31

/** Today's date in `zone`. */
export function todayIn(zone: string, now: Date = new Date()): string {
  // en-CA formats as YYYY-MM-DD.
  return new Intl.DateTimeFormat("en-CA", { timeZone: zone, year: "numeric", month: "2-digit", day: "2-digit" }).format(now)
}

function toUtc(day: string): Date {
  const [year, month, date] = day.split("-").map(Number)
  return new Date(Date.UTC(year, month - 1, date))
}

export function addDays(day: string, days: number): string {
  const date = toUtc(day)
  date.setUTCDate(date.getUTCDate() + days)
  return date.toISOString().slice(0, 10)
}

/** The days a customer can pick: today in `zone` and the 30 after it. */
export function bookableDays(zone: string, now: Date = new Date()): string[] {
  const today = todayIn(zone, now)
  return Array.from({ length: BOOKABLE_DAYS }, (_, index) => addDays(today, index))
}

const dayParts = (options: Intl.DateTimeFormatOptions) =>
  new Intl.DateTimeFormat("en-GB", { ...options, timeZone: "UTC" })

const weekdayShort = dayParts({ weekday: "short" })
const shortDay = dayParts({ weekday: "short", day: "numeric", month: "short" })
const longDay = dayParts({ weekday: "long", day: "numeric", month: "long" })

/** `Fri` */
export function weekdayOf(day: string): string {
  return weekdayShort.format(toUtc(day))
}

/** `Fri 18 Dec` (design format; en-GB adds no comma here) */
export function formatShortDay(day: string): string {
  return shortDay.format(toUtc(day)).replace(",", "")
}

/** `Friday 18 December` */
export function formatLongDay(day: string): string {
  return longDay.format(toUtc(day)).replace(",", "")
}

/** `09:30` for a slot like `2026-12-18T09:30:00+01:00`, in the business's zone. */
export function formatSlotTime(slot: string, zone: string): string {
  return new Intl.DateTimeFormat("en-GB", { timeZone: zone, hour: "2-digit", minute: "2-digit", hourCycle: "h23" }).format(
    new Date(slot),
  )
}

/** `13:30 – 14:15` (en dash with spaces, docs/design.md), in the business's zone. */
export function formatTimeRange(start: string, end: string, zone: string): string {
  return `${formatSlotTime(start, zone)} – ${formatSlotTime(end, zone)}`
}

/** The end of a slot that lasts `minutes`, as an ISO instant. */
export function slotEnd(start: string, minutes: number): string {
  return new Date(new Date(start).getTime() + minutes * 60_000).toISOString()
}

/** The business's day of a slot, `YYYY-MM-DD`. */
export function slotDay(slot: string, zone: string): string {
  return todayIn(zone, new Date(slot))
}

/** "Europe/Berlin" → "Europe/Berlin", "America/New_York" → "America/New York" */
export function zoneLabel(zone: string): string {
  return zone.replaceAll("_", " ")
}

export type DayPart = "Morning" | "Afternoon" | "Evening"

/** Slots grouped by part of the day (design: TimeSlotGrid), empty groups left out. */
export function groupSlots(slots: string[], zone: string): { part: DayPart; slots: string[] }[] {
  const groups: Record<DayPart, string[]> = { Morning: [], Afternoon: [], Evening: [] }
  for (const slot of slots) {
    const hour = Number(formatSlotTime(slot, zone).slice(0, 2))
    groups[hour < 12 ? "Morning" : hour < 17 ? "Afternoon" : "Evening"].push(slot)
  }
  return (Object.keys(groups) as DayPart[]).filter((part) => groups[part].length > 0).map((part) => ({ part, slots: groups[part] }))
}
