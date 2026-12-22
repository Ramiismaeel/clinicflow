import type { TimeWindow } from "@/lib/working-hours-api"

/** Index 0 is Monday, matching ISO day 1. */
export const DAYS = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"] as const

/** A window as the editor holds it: the day is its position in the week. */
export interface EditorWindow {
  start: string
  end: string
}

export interface WeekValues {
  days: { windows: EditorWindow[] }[]
}

/** Every quarter hour of the day, `00:00` to `23:45`. */
const QUARTER_HOURS = Array.from({ length: 96 }, (_, index) => {
  const hours = String(Math.floor(index / 4)).padStart(2, "0")
  const minutes = String((index % 4) * 15).padStart(2, "0")
  return `${hours}:${minutes}`
})

// A window ends on the day it starts (the API rejects 24:00), so 23:45 is the latest end and
// 23:30 the latest start.
export const START_TIMES = QUARTER_HOURS.slice(0, -1)
export const END_TIMES = QUARTER_HOURS.slice(1)

export const DEFAULT_WINDOW: EditorWindow = { start: "09:00", end: "17:00" }

/**
 * The window "Add time" suggests: one hour from the end of the day's last window, or the default
 * on an empty day. `null` when the day is full up to 23:45.
 */
export function nextWindow(windows: EditorWindow[]): EditorWindow | null {
  if (windows.length === 0) {
    return DEFAULT_WINDOW
  }
  const lastEnd = windows.map((window) => window.end).sort().at(-1)!
  const start = START_TIMES.indexOf(lastEnd)
  if (start === -1) {
    return null
  }
  return { start: lastEnd, end: END_TIMES[Math.min(start + 3, END_TIMES.length - 1)] }
}

/** The API's flat, sorted list as seven days. */
export function toWeek(windows: TimeWindow[]): WeekValues {
  const days: WeekValues["days"] = DAYS.map(() => ({ windows: [] }))
  for (const { dayOfWeek, start, end } of windows) {
    days[dayOfWeek - 1].windows.push({ start, end })
  }
  return { days }
}

/**
 * Seven days as the API's flat list, plus where each entry came from: the server reports errors
 * by list index (`windows[3].end`), and the editor shows them at that window.
 */
export function toWindows(week: WeekValues): { windows: TimeWindow[]; origins: [day: number, index: number][] } {
  const windows: TimeWindow[] = []
  const origins: [number, number][] = []
  week.days.forEach((day, dayIndex) =>
    day.windows.forEach(({ start, end }, index) => {
      windows.push({ dayOfWeek: dayIndex + 1, start, end })
      origins.push([dayIndex, index])
    }),
  )
  return { windows, origins }
}

/**
 * Indexes of the windows that start inside an earlier one on the same day. Touching is fine
 * (09:00–12:00 and 12:00–17:00), like the API's check. Windows with start ≥ end are skipped;
 * they get their own error.
 */
export function overlappingWindows(windows: EditorWindow[]): number[] {
  const sorted = windows
    .map((window, index) => ({ ...window, index }))
    .filter(({ start, end }) => start < end)
    // "HH:mm" strings sort like the times they stand for.
    .sort((a, b) => a.start.localeCompare(b.start) || a.index - b.index)
  const overlapping: number[] = []
  let latestEnd = ""
  for (const { start, end, index } of sorted) {
    if (start < latestEnd) {
      overlapping.push(index)
    }
    if (end > latestEnd) {
      latestEnd = end
    }
  }
  return overlapping
}
