// An iCalendar file (RFC 5545) for one booking, so a customer can add it to their calendar.
// Times are written in UTC (`…Z`); every calendar app shows them in the reader's own zone.

export interface CalendarEvent {
  title: string
  description: string
  /** ISO date-times */
  start: string
  end: string
}

/** `20261219T043000Z` */
function utcStamp(iso: string | Date): string {
  return new Date(iso).toISOString().replace(/[-:]/g, "").replace(/\.\d{3}/, "")
}

/** Text values escape backslash, semicolon, comma and line breaks. */
function escapeText(text: string): string {
  return text.replace(/\\/g, "\\\\").replace(/;/g, "\\;").replace(/,/g, "\\,").replace(/\r?\n/g, "\\n")
}

/** Lines longer than 75 bytes continue on the next line after a space; never inside a character. */
function fold(line: string): string {
  const encoder = new TextEncoder()
  const parts: string[] = []
  let current = ""
  let bytes = 0
  for (const char of line) {
    const size = encoder.encode(char).length
    if (bytes + size > (parts.length === 0 ? 75 : 74)) {
      parts.push(current)
      current = ""
      bytes = 0
    }
    current += char
    bytes += size
  }
  parts.push(current)
  return parts.join("\r\n ")
}

export function buildIcs(event: CalendarEvent, now: Date = new Date()): string {
  const lines = [
    "BEGIN:VCALENDAR",
    "VERSION:2.0",
    "PRODID:-//ClinicFlow//Booking page//EN",
    "CALSCALE:GREGORIAN",
    "METHOD:PUBLISH",
    "BEGIN:VEVENT",
    `UID:${crypto.randomUUID()}@clinicflow`,
    `DTSTAMP:${utcStamp(now)}`,
    `DTSTART:${utcStamp(event.start)}`,
    `DTEND:${utcStamp(event.end)}`,
    `SUMMARY:${escapeText(event.title)}`,
    `DESCRIPTION:${escapeText(event.description)}`,
    "END:VEVENT",
    "END:VCALENDAR",
  ]
  return lines.map(fold).join("\r\n") + "\r\n"
}

/** Saves the event as `filename`; phones offer to open it in their calendar. */
export function downloadIcs(event: CalendarEvent, filename: string): void {
  const url = URL.createObjectURL(new Blob([buildIcs(event)], { type: "text/calendar;charset=utf-8" }))
  const link = document.createElement("a")
  link.href = url
  link.download = filename
  link.click()
  // Some browsers start the download only after this task; free the file a little later.
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
