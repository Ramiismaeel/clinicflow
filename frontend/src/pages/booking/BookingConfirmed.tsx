import { useEffect, useRef } from "react"
import { CalendarDays, CalendarPlus, Check, Clock, Sparkles, UserRound } from "lucide-react"
import { BookingSummary } from "@/components/booking/booking-summary"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { formatLongDay, formatShortDay, formatSlotTime, formatTimeRange, slotDay, zoneLabel } from "@/lib/booking-dates"
import { formatDuration } from "@/lib/format"
import { downloadIcs } from "@/lib/ics"
import type { BookingConfirmation } from "@/lib/public-api"

interface BookingConfirmedProps {
  businessName: string
  booking: BookingConfirmation
  /** e.g. "€45.50"; null when the service shows no price. */
  price: string | null
  onBookAnother: () => void
}

/** After a 201: what was booked, in the business's time zone (design: ConfirmedStep). */
export function BookingConfirmed({ businessName, booking, price, onBookAnother }: BookingConfirmedProps) {
  // Keyboard and screen reader users land on the outcome, not on the button they pressed.
  const heading = useRef<HTMLHeadingElement>(null)
  useEffect(() => heading.current?.focus({ preventScroll: true }), [])

  const zone = booking.timezone
  const day = slotDay(booking.startAt, zone)
  const minutes = Math.round((new Date(booking.endAt).getTime() - new Date(booking.startAt).getTime()) / 60_000)

  function addToCalendar() {
    downloadIcs(
      {
        title: `${booking.serviceName} at ${businessName}`,
        description: `With ${booking.staffName}. Booked online with ${businessName}.`,
        start: booking.startAt,
        end: booking.endAt,
      },
      `booking-${day}.ics`,
    )
  }

  return (
    <div className="mx-auto grid w-full max-w-130 justify-items-center gap-4.5 py-7 text-center md:py-9">
      <span className="grid size-19 place-items-center rounded-full bg-primary text-primary-foreground ring-10 ring-accent motion-safe:animate-select">
        <Check aria-hidden className="size-9" strokeWidth={2.5} />
      </span>
      <div className="grid gap-1.5 motion-safe:animate-fade-up motion-safe:[animation-delay:120ms]">
        <h2 ref={heading} tabIndex={-1} className="text-3xl outline-none">
          You're booked
        </h2>
        <p className="text-muted-foreground">
          Thanks, {booking.customerName}. See you on {formatLongDay(day)} at {formatSlotTime(booking.startAt, zone)}.
        </p>
      </div>
      <Card className="w-full px-5 text-left motion-safe:animate-fade-up motion-safe:[animation-delay:200ms]">
        <h3 className="text-lg wrap-anywhere">{businessName}</h3>
        <BookingSummary
          items={[
            { icon: Sparkles, label: "Service", value: booking.serviceName },
            { icon: UserRound, label: "Specialist", value: booking.staffName },
            { icon: CalendarDays, label: "When", value: `${formatShortDay(day)}, ${formatTimeRange(booking.startAt, booking.endAt, zone)}` },
            { icon: Clock, label: "Duration", value: formatDuration(minutes) },
          ]}
          total={price}
          note={`Times in ${zoneLabel(zone)}.`}
        />
      </Card>
      <div className="flex w-full flex-col gap-2.5 motion-safe:animate-fade-up motion-safe:[animation-delay:260ms] sm:flex-row">
        <Button size="lg" className="sm:flex-1" onClick={addToCalendar}>
          <CalendarPlus aria-hidden />
          Add to calendar
        </Button>
        <Button size="lg" variant="outline" className="sm:flex-1" onClick={onBookAnother}>
          Book another
        </Button>
      </div>
    </div>
  )
}
