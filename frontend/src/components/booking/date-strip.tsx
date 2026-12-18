import { useEffect, useRef } from "react"
import { ChevronLeft, ChevronRight } from "lucide-react"
import { cn } from "cn"
import { Button } from "@/components/ui/button"
import { formatLongDay, weekdayOf } from "@/lib/booking-dates"

interface DateStripProps {
  /** `YYYY-MM-DD`, the first one is today. */
  days: string[]
  value: string
  onChange: (day: string) => void
}

/**
 * Horizontally scrolling day picker (design: booking/DateStrip). Touch screens swipe; the arrow
 * buttons are for a mouse, which can't scroll sideways easily. No availability dots: they would
 * need one request per day (CF-27).
 */
export function DateStrip({ days, value, onChange }: DateStripProps) {
  const scroller = useRef<HTMLDivElement>(null)

  // Keeps the chosen day in view, e.g. a later day after a reload.
  useEffect(() => {
    const strip = scroller.current
    const day = strip?.querySelector<HTMLElement>("[aria-pressed=true]")
    if (strip && day && (day.offsetLeft < strip.scrollLeft || day.offsetLeft + day.offsetWidth > strip.scrollLeft + strip.clientWidth)) {
      strip.scrollTo({ left: day.offsetLeft - strip.clientWidth / 2 + day.offsetWidth / 2 })
    }
  }, [value])

  const scroll = (direction: 1 | -1) =>
    scroller.current?.scrollBy({ left: direction * scroller.current.clientWidth * 0.8, behavior: "smooth" })

  return (
    <div className="flex items-center gap-2">
      <Button type="button" variant="ghost" size="icon-sm" className="hidden md:inline-flex" onClick={() => scroll(-1)} aria-label="Earlier days">
        <ChevronLeft aria-hidden />
      </Button>
      <div
        ref={scroller}
        role="group"
        aria-label="Choose a day"
        className="relative flex w-0 flex-1 snap-x snap-mandatory gap-2 overflow-x-auto px-0.5 pt-0.5 pb-1.5 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
      >
        {days.map((day, index) => {
          const selected = day === value
          return (
            <button
              key={day}
              type="button"
              aria-pressed={selected}
              aria-label={index === 0 ? `Today, ${formatLongDay(day)}` : formatLongDay(day)}
              onClick={() => onChange(day)}
              className={cn(
                "grid w-14 shrink-0 snap-start justify-items-center gap-1 rounded-xl border py-2.5 transition-colors duration-200 ease-flow outline-none focus-visible:ring-3 focus-visible:ring-ring/30 active:scale-96",
                selected
                  ? "border-primary bg-primary text-primary-foreground motion-safe:animate-select"
                  : "bg-card hover:border-primary",
              )}
            >
              <span className={cn("text-[0.6875rem] font-medium tracking-wider uppercase", selected ? "opacity-80" : "text-muted-foreground")}>
                {index === 0 ? "Today" : weekdayOf(day)}
              </span>
              <span className="font-display text-xl leading-none font-semibold tabular-nums">{Number(day.slice(8))}</span>
            </button>
          )
        })}
      </div>
      <Button type="button" variant="ghost" size="icon-sm" className="hidden md:inline-flex" onClick={() => scroll(1)} aria-label="Later days">
        <ChevronRight aria-hidden />
      </Button>
    </div>
  )
}
