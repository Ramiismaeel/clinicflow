import { Moon, Sun, Sunrise, type LucideIcon } from "lucide-react"
import { cn } from "cn"
import type { DayPart } from "@/lib/booking-dates"

const PART_ICONS: Record<DayPart, LucideIcon> = { Morning: Sunrise, Afternoon: Sun, Evening: Moon }

interface TimeSlotGridProps {
  groups: { part: DayPart; slots: { value: string; label: string }[] }[]
  /** The chosen slot's `value`. */
  value: string | null
  onChange: (value: string) => void
}

/**
 * Free start times grouped by part of the day (design: booking/TimeSlotGrid). Slots cascade in;
 * give it a new `key` per day to replay that. Only free times exist here: the API doesn't send
 * taken ones, so there are no struck-through slots.
 */
export function TimeSlotGrid({ groups, value, onChange }: TimeSlotGridProps) {
  let order = 0
  return (
    <div className="grid gap-5">
      {groups.map(({ part, slots }) => {
        const Icon = PART_ICONS[part]
        return (
          <section key={part} aria-label={part} className="grid gap-2">
            <h3 className="flex items-center gap-2 font-sans text-xs font-semibold tracking-wider text-muted-foreground uppercase">
              <Icon aria-hidden className="size-3.25" />
              {part}
            </h3>
            <div className="grid grid-cols-[repeat(auto-fill,minmax(5.25rem,1fr))] gap-2">
              {slots.map((slot) => {
                const selected = slot.value === value
                const delay = Math.min(order++, 12) * 25
                return (
                  <button
                    key={slot.value}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => onChange(slot.value)}
                    style={{ animationDelay: `${delay}ms` }}
                    className={cn(
                      "h-10.5 rounded-full border text-sm font-semibold tabular-nums transition-colors duration-140 ease-flow outline-none focus-visible:ring-3 focus-visible:ring-ring/30 active:scale-95 motion-safe:animate-fade-up",
                      selected
                        ? "border-primary bg-primary text-primary-foreground motion-safe:animate-select"
                        : "border-input bg-card hover:border-primary hover:bg-accent hover:text-accent-foreground",
                    )}
                  >
                    {slot.label}
                  </button>
                )
              })}
            </div>
          </section>
        )
      })}
    </div>
  )
}
