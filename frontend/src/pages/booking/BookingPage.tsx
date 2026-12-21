import { Suspense, useEffect, useMemo, useState, type ReactNode } from "react"
import { CalendarDays, ChevronLeft, Clock, Sparkles, Store, UserRound } from "lucide-react"
import { AnimatePresence, MotionConfig, motion } from "motion/react"
import { Await, useAsyncError, useLoaderData, useLocation, useNavigate, useSearchParams } from "react-router"
import { BookingSummary } from "@/components/booking/booking-summary"
import { Stepper } from "@/components/booking/stepper"
import { EmptyState } from "@/components/empty-state"
import { Initials } from "@/components/initials"
import { LoadError } from "@/components/load-error"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { bookableDays, formatShortDay, formatTimeRange, slotDay, slotEnd, zoneLabel } from "@/lib/booking-dates"
import { formatDuration, formatPrice } from "@/lib/format"
import { EMPTY_DRAFT, type CustomerDraft } from "@/lib/customer-details"
import { latestRequest } from "@/lib/latest-request"
import type { bookingLoader } from "@/lib/loaders"
import { stepSlide } from "@/lib/motion"
import { problemOf } from "@/lib/problem"
import {
  listStaffFor,
  type BookingConfirmation,
  type PublicBusiness,
  type PublicService,
  type PublicStaff,
} from "@/lib/public-api"
import { BookingConfirmed } from "@/pages/booking/BookingConfirmed"
import { ServiceStep, StaffStep, TimeStep } from "@/pages/booking/BookingSteps"
import { DetailsStep } from "@/pages/booking/DetailsStep"

/** Step names in the URL (`?step=time`) and their labels. */
const STEPS = [
  { key: "service", label: "Service" },
  { key: "specialist", label: "Specialist" },
  { key: "time", label: "Date & time" },
  { key: "details", label: "Details" },
] as const
const LABELS = STEPS.map((step) => step.label)

/** The public booking page `/b/:slug`: choose a service, a specialist and a free time, then book it. */
export function BookingPage() {
  const { data } = useLoaderData<typeof bookingLoader>()

  return (
    <Suspense fallback={<PageSkeleton />}>
      <Await resolve={data} errorElement={<BusinessLoadError />}>
        {([business, services]) => <BookingFlow business={business} services={services} />}
      </Await>
    </Suspense>
  )
}

/**
 * The flow's state lives in the URL: `?step=time&service=…&staff=…&date=…&slot=…`. Choosing
 * replaces the current history entry; "Continue" adds one. So the browser's Back button goes back
 * a step with the earlier choices still selected, and a reload keeps them. Only ids and a date go
 * into the URL, never personal details: those stay in memory (`draft`).
 *
 * After a booking the URL goes back to `/b/:slug` (replacing the details step), so neither Back
 * nor a reload can send it again; the confirmation shows while the URL has no choices.
 */
function BookingFlow({ business, services }: { business: PublicBusiness; services: PublicService[] }) {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const location = useLocation()
  const days = useMemo(() => bookableDays(business.timezone), [business.timezone])

  const service = services.find(({ id }) => id === params.get("service")) ?? null
  const staffId = params.get("staff")
  const date = days.includes(params.get("date") ?? "") ? params.get("date")! : days[0]
  const slot = params.get("slot")

  // A step needs the choices before it; a link or an old URL may skip some.
  const requested = STEPS.findIndex(({ key }) => key === params.get("step"))
  const reachable = !service ? 0 : !staffId ? 1 : !slot ? 2 : 3
  const step = Math.min(Math.max(requested, 0), reachable)

  const [draft, setDraft] = useState<CustomerDraft>(EMPTY_DRAFT)
  // Bumped when a time was just taken or booked: the free times are loaded again.
  const [availabilityVersion, setAvailabilityVersion] = useState(0)
  const [slotNotice, setSlotNotice] = useState<string | null>(null)
  const [booked, setBooked] = useState<{ booking: BookingConfirmation; price: string | null } | null>(null)

  // Started as soon as a service is chosen, so the specialists are usually there on "Continue".
  const [staffAttempt, setStaffAttempt] = useState(0)
  const staffList = service
    ? latestRequest("staff", `${business.slug}/${service.id}#${staffAttempt}`, () => listStaffFor(business.slug, service.id))
    : null

  /** Changes the choices in place (no new history entry). */
  function choose(changes: Record<string, string | null>) {
    const next = new URLSearchParams(params)
    for (const [key, value] of Object.entries(changes)) {
      if (value === null) {
        next.delete(key)
      } else {
        next.set(key, value)
      }
    }
    setParams(next, { replace: true, preventScrollReset: true, state: location.state })
  }

  function goTo(index: number) {
    const next = new URLSearchParams(params)
    next.set("step", STEPS[index].key)
    void navigate({ search: next.toString() }, { state: { pushedStep: true } })
  }

  function back() {
    setSlotNotice(null)
    // Came here with "Continue": the previous history entry is the previous step, with its choices.
    if ((location.state as { pushedStep?: boolean } | null)?.pushedStep) {
      void navigate(-1)
    } else {
      const next = new URLSearchParams(params)
      next.set("step", STEPS[step - 1].key)
      setParams(next, { replace: true })
    }
  }

  function onBooked(booking: BookingConfirmation) {
    setBooked({ booking, price: service ? priceOf(service) : null })
    setAvailabilityVersion((version) => version + 1)
    void navigate({ search: "" }, { replace: true })
  }

  /** 409 or 422 on submit: back to the times, loaded again, with the reason. */
  function onSlotLost(message: string) {
    setSlotNotice(message)
    setAvailabilityVersion((version) => version + 1)
    if ((location.state as { pushedStep?: boolean } | null)?.pushedStep) {
      // The time step's entry still holds the taken time; the fresh list drops it (ForgetTakenSlot).
      void navigate(-1)
    } else {
      const next = new URLSearchParams(params)
      next.set("step", STEPS[2].key)
      next.delete("slot")
      setParams(next, { replace: true })
    }
  }

  const showConfirmation = booked !== null && params.toString() === ""
  const direction = useStepDirection(showConfirmation ? -1 : step)

  const canContinue =
    (step === 0 && service !== null) || (step === 1 && staffId !== null) || (step === 2 && slot !== null)

  const summary = (
    <Summary business={business} service={service} staffList={staffList} staffId={staffId} slot={step >= 2 ? slot : null} />
  )

  let content: ReactNode
  if (step === 0) {
    content = (
      <ServiceStep
        services={services}
        value={service?.id ?? null}
        onChange={(id) => choose(id === service?.id ? {} : { service: id, staff: null, date: null, slot: null })}
      />
    )
  } else {
    content = (
      <Suspense fallback={<StepSkeleton />}>
        <Await resolve={staffList!} errorElement={<LoadError title="We couldn't load the specialists" onRetry={() => setStaffAttempt((n) => n + 1)} />}>
          {(staff) => {
            const chosen = staff.find(({ id }) => id === staffId) ?? null
            if (step === 1 || !chosen) {
              return (
                <StaffStep
                  staff={staff}
                  value={chosen?.id ?? null}
                  onChange={(id) => choose(id === staffId ? {} : { staff: id, date: null, slot: null })}
                />
              )
            }
            if (step === 2 || !slot) {
              return (
                <TimeStep
                  business={business}
                  service={service!}
                  staff={chosen}
                  days={days}
                  date={date}
                  slot={slot}
                  version={availabilityVersion}
                  notice={slotNotice}
                  onDateChange={(day) => {
                    setSlotNotice(null)
                    choose({ date: day, slot: null })
                  }}
                  onSlotChange={(value) => {
                    if (value !== null) {
                      setSlotNotice(null)
                    }
                    choose({ slot: value })
                  }}
                />
              )
            }
            return (
              <DetailsStep
                business={business}
                service={service!}
                staff={chosen}
                slot={slot}
                draft={draft}
                onDraftChange={setDraft}
                summary={summary}
                onBooked={onBooked}
                onSlotLost={onSlotLost}
              />
            )
          }}
        </Await>
      </Suspense>
    )
  }

  const continueButton = canContinue ? (
    <Button size="lg" className="w-full" onClick={() => goTo(step + 1)}>
      Continue
    </Button>
  ) : null

  if (showConfirmation) {
    return (
      <MotionConfig reducedMotion="user">
        <BusinessHeader business={business} />
        <main className="mx-auto max-w-260 px-4.5 pb-10 text-base md:px-10">
          <BookingConfirmed
            businessName={business.name}
            booking={booked.booking}
            price={booked.price}
            onBookAnother={() => setBooked(null)}
          />
        </main>
        <footer className="pb-8 text-center text-xs text-muted-foreground">Booking by ClinicFlow</footer>
      </MotionConfig>
    )
  }

  return (
    <MotionConfig reducedMotion="user">
      <BusinessHeader business={business} />
      <main className="mx-auto grid max-w-260 grid-cols-1 gap-7 px-4.5 pt-6 pb-28 text-base md:px-10 md:pt-8 lg:grid-cols-[minmax(0,1fr)_21.25rem] lg:gap-10 lg:pb-10">
        <div className="grid min-w-0 grid-cols-1 content-start gap-6">
          <Stepper steps={LABELS} current={step} />
          {step > 0 ? (
            <Button variant="ghost" size="sm" className="-ml-2 justify-self-start text-muted-foreground" onClick={back}>
              <ChevronLeft aria-hidden />
              Back
            </Button>
          ) : null}
          {/* Steps slide 24px in the direction of travel (docs/design.md). */}
          <AnimatePresence mode="wait" custom={direction} initial={false}>
            <motion.div key={step} custom={direction} variants={stepSlide} initial="enter" animate="center" exit="exit">
              {content}
            </motion.div>
          </AnimatePresence>
        </div>

        <aside aria-label="Your booking" className="hidden lg:block">
          <Card className="sticky top-6 gap-5 px-5">
            <h2 className="text-lg">Your booking</h2>
            {summary}
            {continueButton}
          </Card>
        </aside>
      </main>

      {/* Phones: the next step stays in reach at the bottom of the screen. */}
      {continueButton ? (
        <div className="fixed inset-x-0 bottom-0 z-10 border-t bg-card/80 px-4.5 py-3 backdrop-blur-md lg:hidden">
          <div className="mx-auto max-w-260">{continueButton}</div>
        </div>
      ) : null}

      <footer className="pb-8 text-center text-xs text-muted-foreground">Booking by ClinicFlow</footer>
    </MotionConfig>
  )
}

/** 1 when moving forward, -1 when going back; for the slide direction. */
function useStepDirection(step: number): number {
  const [previous, setPrevious] = useState(step)
  const [direction, setDirection] = useState(1)
  if (previous !== step) {
    setPrevious(step)
    setDirection(step > previous ? 1 : -1)
  }
  // A new step starts at the top, also when the old one was scrolled down (phones).
  useEffect(() => {
    if (window.scrollY > 0) {
      window.scrollTo({ top: 0 })
    }
  }, [step])
  return direction
}

interface SummaryProps {
  business: PublicBusiness
  service: PublicService | null
  staffList: Promise<PublicStaff[]> | null
  staffId: string | null
  slot: string | null
}

function Summary({ business, service, staffList, staffId, slot }: SummaryProps) {
  if (!service) {
    return <p className="text-sm text-muted-foreground">Choose a service to start.</p>
  }
  const zone = business.timezone
  const items = [
    { icon: Sparkles, label: "Service", value: service.name },
    { icon: Clock, label: "Duration", value: formatDuration(service.durationMinutes) },
  ]
  // Without a specialist there's nothing to wait for: the new choice shows at once.
  if (!staffId || !staffList) {
    return <BookingSummary items={items} total={priceOf(service)} />
  }
  return (
    <Suspense fallback={<BookingSummary items={items} total={priceOf(service)} />}>
      <Await resolve={staffList} errorElement={<BookingSummary items={items} total={priceOf(service)} />}>
        {(staff) => {
          const chosen = staff.find(({ id }) => id === staffId)
          return (
            <BookingSummary
              items={[
                ...items,
                ...(chosen ? [{ icon: UserRound, label: "Specialist", value: chosen.name }] : []),
                ...(chosen && slot
                  ? [
                      {
                        icon: CalendarDays,
                        label: "When",
                        value: `${formatShortDay(slotDay(slot, zone))}, ${formatTimeRange(slot, slotEnd(slot, service.durationMinutes), zone)}`,
                      },
                    ]
                  : []),
              ]}
              total={priceOf(service)}
              note={chosen && slot ? `Times in ${zoneLabel(zone)}.` : null}
            />
          )
        }}
      </Await>
    </Suspense>
  )
}

const priceOf = (service: PublicService) => (service.priceCents === null ? null : formatPrice(service.priceCents))

/** A flat band with the business name (design: BookingHeader). No address or hours in the MVP. */
function BusinessHeader({ business }: { business: PublicBusiness }) {
  return (
    <header className="bg-accent">
      <div className="mx-auto flex max-w-260 items-center gap-3.5 px-4.5 py-5 md:gap-5 md:px-10 md:py-8">
        <Initials
          name={business.name}
          className="size-13 rounded-[14px] bg-primary text-lg text-primary-foreground shadow-md md:size-17 md:rounded-[18px] md:text-[1.375rem]"
        />
        <div className="grid min-w-0 gap-1">
          <h1 className="text-[1.375rem] leading-tight wrap-anywhere md:text-3xl">{business.name}</h1>
          <p className="text-sm text-secondary-foreground">Book an appointment online</p>
        </div>
      </div>
    </header>
  )
}

/** An unknown slug is a wrong link, not a failure to retry (full 404 page: CF-39). */
function BusinessLoadError() {
  const status = problemOf(useAsyncError())?.status
  return (
    <main className="mx-auto grid min-h-dvh max-w-130 content-center px-4.5 py-10">
      {status === 404 ? (
        <Card className="py-0">
          <EmptyState
            icon={Store}
            title="We couldn't find this business"
            description="Check the link, or ask the business for its booking page."
          />
        </Card>
      ) : (
        <LoadError title="We couldn't load this booking page" />
      )}
    </main>
  )
}

function PageSkeleton() {
  return (
    <div role="status">
      <span className="sr-only">Loading the booking page…</span>
      <div className="bg-accent">
        <div className="mx-auto flex max-w-260 items-center gap-4 px-4.5 py-5 md:px-10 md:py-8">
          <Skeleton className="size-13 rounded-[14px] md:size-17" />
          <Skeleton className="h-7 w-48" />
        </div>
      </div>
      <div className="mx-auto max-w-260 px-4.5 pt-6 md:px-10 md:pt-8">
        <StepSkeleton />
      </div>
    </div>
  )
}

function StepSkeleton() {
  return (
    <div className="grid gap-3">
      <Skeleton className="mb-2 h-7 w-56" />
      {[0, 1, 2].map((row) => (
        <Skeleton key={row} className="h-20 rounded-xl" />
      ))}
    </div>
  )
}
