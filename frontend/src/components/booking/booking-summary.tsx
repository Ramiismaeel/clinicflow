import type { ReactNode } from "react"
import type { LucideIcon } from "lucide-react"

interface BookingSummaryProps {
  items: { icon: LucideIcon; label: string; value: ReactNode }[]
  /** e.g. "€45.50"; left out when there is no price. */
  total?: string | null
  /** Fine print under the total, e.g. the time zone. */
  note?: ReactNode
  /** Under the list, e.g. the Continue button. */
  footer?: ReactNode
}

/** What has been chosen so far (design: booking/BookingSummary). */
export function BookingSummary({ items, total, note, footer }: BookingSummaryProps) {
  return (
    <div className="grid gap-4">
      <dl className="grid gap-3">
        {items.map(({ icon: Icon, label, value }) => (
          <div key={label} className="grid grid-cols-[2rem_minmax(0,1fr)] items-center gap-3 motion-safe:animate-fade-up">
            <dt className="grid size-8 place-items-center rounded-md bg-accent text-primary">
              <Icon aria-hidden className="size-4" />
              <span className="sr-only">{label}</span>
            </dt>
            <dd className="grid gap-px">
              <span aria-hidden className="text-xs text-muted-foreground">{label}</span>
              <span className="text-sm leading-snug font-semibold wrap-anywhere">{value}</span>
            </dd>
          </div>
        ))}
      </dl>
      {total ? (
        <div className="flex items-baseline justify-between border-t border-dashed border-input pt-4 font-semibold">
          <span>Total</span>
          <span className="font-display text-2xl tabular-nums">{total}</span>
        </div>
      ) : null}
      {note ? <p className="text-xs text-muted-foreground">{note}</p> : null}
      {footer}
    </div>
  )
}
