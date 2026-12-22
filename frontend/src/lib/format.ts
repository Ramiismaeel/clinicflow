// The backend stores only an amount in cents, no currency: ClinicFlow shows euros everywhere.
// A currency per business would need its own column and ticket.
export const CURRENCY_SYMBOL = "€"

const priceFormat = new Intl.NumberFormat("en-IE", { style: "currency", currency: "EUR" })

/** `4550` → `€45.50` */
export function formatPrice(cents: number): string {
  return priceFormat.format(cents / 100)
}

/**
 * A typed price as cents: `45`, `45.5` and `45,50` are accepted. `undefined` if it isn't a price.
 * Works on the digits instead of multiplying, because `1.1 * 100` is not exactly 110.
 */
export function parsePrice(text: string): number | undefined {
  const match = /^(\d+)(?:[.,](\d{1,2}))?$/.exec(text.trim())
  if (match === null) {
    return undefined
  }
  const [, euros, decimals = ""] = match
  return Number(euros + decimals.padEnd(2, "0"))
}

/** `45` → `45 min`, `60` → `1 h`, `90` → `1 h 30 min` */
export function formatDuration(minutes: number): string {
  const hours = Math.floor(minutes / 60)
  const rest = minutes % 60
  return [hours > 0 && `${hours} h`, rest > 0 && `${rest} min`].filter(Boolean).join(" ")
}
