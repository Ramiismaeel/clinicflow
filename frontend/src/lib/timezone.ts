/** The browser's IANA time zone, e.g. "Europe/Berlin"; the default for a new business. */
export function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone
}

/**
 * All IANA time zones the browser knows, sorted, always including the browser's own zone (some
 * browsers report a zone, e.g. an alias, that `supportedValuesOf` does not list).
 */
export function timeZoneOptions(): string[] {
  const zones = new Set(Intl.supportedValuesOf("timeZone"))
  zones.add(browserTimeZone())
  return [...zones].sort((a, b) => a.localeCompare(b))
}

/** "America/New_York" → "America / New York". */
export function timeZoneLabel(zone: string): string {
  return zone.replaceAll("_", " ").replaceAll("/", " / ")
}
