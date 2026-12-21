import { Suspense, useEffect, useEffectEvent, useState, type ReactNode } from "react"
import { CalendarX2, CircleAlert, Globe, UserRound } from "lucide-react"
import { Await } from "react-router"
import { ServiceCard, StaffOption } from "@/components/booking/choice-card"
import { DateStrip } from "@/components/booking/date-strip"
import { TimeSlotGrid } from "@/components/booking/time-slot-grid"
import { EmptyState } from "@/components/empty-state"
import { LoadError } from "@/components/load-error"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { formatLongDay, formatSlotTime, groupSlots, zoneLabel } from "@/lib/booking-dates"
import { formatDuration, formatPrice } from "@/lib/format"
import { latestRequest } from "@/lib/latest-request"
import { getFreeSlots, type PublicBusiness, type PublicService, type PublicStaff } from "@/lib/public-api"

function StepTitle({ title, description }: { title: string; description?: ReactNode }) {
  return (
    <div className="mb-4.5 grid gap-1">
      <h2 className="text-2xl">{title}</h2>
      {description ? <div className="text-[0.9375rem] text-muted-foreground">{description}</div> : null}
    </div>
  )
}

interface ServiceStepProps {
  services: PublicService[]
  value: string | null
  onChange: (serviceId: string) => void
}

export function ServiceStep({ services, value, onChange }: ServiceStepProps) {
  if (services.length === 0) {
    return (
      <Card className="py-0">
        <EmptyState
          icon={CalendarX2}
          title="No online booking yet"
          description="This business doesn't offer services online yet. Please contact them directly."
        />
      </Card>
    )
  }
  return (
    <div>
      <StepTitle title="Choose a service" />
      <div className="grid gap-2.5">
        {services.map((service) => (
          <ServiceCard
            key={service.id}
            name={service.name}
            description={service.description}
            duration={formatDuration(service.durationMinutes)}
            price={service.priceCents === null ? null : formatPrice(service.priceCents)}
            selected={service.id === value}
            onSelect={() => onChange(service.id)}
          />
        ))}
      </div>
    </div>
  )
}

interface StaffStepProps {
  staff: PublicStaff[]
  value: string | null
  onChange: (staffId: string) => void
}

export function StaffStep({ staff, value, onChange }: StaffStepProps) {
  if (staff.length === 0) {
    return (
      <Card className="py-0">
        <EmptyState
          icon={UserRound}
          title="No one offers this service online yet"
          description="Go back and choose another service."
        />
      </Card>
    )
  }
  return (
    <div>
      <StepTitle title="Who would you like to see?" />
      <div className="grid gap-2.5 sm:grid-cols-2">
        {staff.map((member) => (
          <StaffOption
            key={member.id}
            name={member.name}
            title={member.title}
            selected={member.id === value}
            onSelect={() => onChange(member.id)}
          />
        ))}
      </div>
    </div>
  )
}

interface TimeStepProps {
  business: PublicBusiness
  service: PublicService
  staff: PublicStaff
  /** The days that can be picked; the first one is today. */
  days: string[]
  date: string
  /** The chosen start time as the API sent it, or null. */
  slot: string | null
  /** Changes when the free times must be loaded again, e.g. after a time was just taken. */
  version: number
  /** Why the customer is back here, e.g. "This time was just taken…". */
  notice: string | null
  onDateChange: (day: string) => void
  /** `null` drops a chosen time that isn't free any more. */
  onSlotChange: (slot: string | null) => void
}

export function TimeStep({ business, service, staff, days, date, slot, version, notice, onDateChange, onSlotChange }: TimeStepProps) {
  const zone = business.timezone
  // Only the chosen day is loaded: dots for every day would take 31 requests (CF-27).
  const [attempt, setAttempt] = useState(0)
  const slots = latestRequest("slots", `${business.slug}/${service.id}/${staff.id}/${date}#${version}.${attempt}`, () =>
    getFreeSlots(business.slug, service.id, staff.id, date),
  )
  const nextDay = days[days.indexOf(date) + 1]

  return (
    <div>
      <StepTitle
        title="Pick a time"
        description={
          <p className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <span>{formatLongDay(date)}</span>
            {/* The business's time, whatever zone the customer's device is in (ADR-003). */}
            <span className="flex items-center gap-1.5 text-sm">
              <Globe aria-hidden className="size-3.5" />
              Times in {zoneLabel(zone)}
            </span>
          </p>
        }
      />
      <div className="grid gap-5.5">
        {notice ? (
          <Alert variant="destructive" className="motion-safe:animate-fade-up">
            <CircleAlert aria-hidden />
            <AlertDescription className="text-foreground">{notice}</AlertDescription>
          </Alert>
        ) : null}
        <DateStrip days={days} value={date} onChange={onDateChange} />
        {/* Keyed by day: a new day shows its own skeleton instead of the old day's times. */}
        <Suspense key={`${staff.id}/${date}#${version}`} fallback={<SlotsSkeleton />}>
          <Await
            resolve={slots}
            errorElement={<LoadError title="We couldn't load the free times" onRetry={() => setAttempt((n) => n + 1)} />}
          >
            {(free: string[]) => (
              <>
                <ForgetTakenSlot slot={slot} free={free} onForget={() => onSlotChange(null)} />
                {free.length > 0 ? (
                  <TimeSlotGrid
                    groups={groupSlots(free, zone).map(({ part, slots: partSlots }) => ({
                      part,
                      slots: partSlots.map((value) => ({ value, label: formatSlotTime(value, zone) })),
                    }))}
                    value={slot}
                    onChange={onSlotChange}
                  />
                ) : (
                  <Card className="py-0">
                    <EmptyState
                      icon={CalendarX2}
                      title="No free times on this day"
                      description={`${staff.name} has no free times on ${formatLongDay(date)}. Try another day.`}
                      action={
                        nextDay ? (
                          <Button variant="outline" onClick={() => onDateChange(nextDay)}>
                            Show {formatLongDay(nextDay)}
                          </Button>
                        ) : null
                      }
                    />
                  </Card>
                )}
              </>
            )}
          </Await>
        </Suspense>
      </div>
    </div>
  )
}

/**
 * A chosen time that the fresh list no longer has (just booked, or an old link) is dropped, so
 * Continue can't move on with it.
 */
function ForgetTakenSlot({ slot, free, onForget }: { slot: string | null; free: string[]; onForget: () => void }) {
  const taken = slot !== null && !free.includes(slot)
  const forget = useEffectEvent(onForget)
  useEffect(() => {
    if (taken) {
      forget()
    }
  }, [taken])
  return null
}

function SlotsSkeleton() {
  return (
    <div role="status" className="grid gap-2">
      <span className="sr-only">Loading free times…</span>
      <Skeleton className="h-3 w-20" />
      <div className="grid grid-cols-[repeat(auto-fill,minmax(5.25rem,1fr))] gap-2">
        {Array.from({ length: 8 }, (_, index) => (
          <Skeleton key={index} className="h-10.5 rounded-full" />
        ))}
      </div>
    </div>
  )
}
