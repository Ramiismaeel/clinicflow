import { Suspense, useId, useState } from "react"
import { CalendarX2, ChevronLeft, ChevronRight, Globe } from "lucide-react"
import { Await, useLoaderData, useRouteLoaderData, useSearchParams } from "react-router"
import { AppointmentRow } from "@/components/booking/appointment-row"
import { EmptyState } from "@/components/empty-state"
import { LoadError } from "@/components/load-error"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Skeleton } from "@/components/ui/skeleton"
import { AdminPage } from "@/layouts/AdminPage"
import { formatShortDay, formatSlotTime, slotDay, zoneLabel } from "@/lib/booking-dates"
import {
  FIRST_DAY,
  isDay,
  LAST_DAY,
  periodOf,
  readFilters,
  toQuery,
  withFrom,
  withTo,
  writeFilters,
  type BookingFilters,
  type Period,
} from "@/lib/booking-filters"
import { listBookings, type Booking, type Paged } from "@/lib/bookings-api"
import { formatDuration } from "@/lib/format"
import { latestRequest } from "@/lib/latest-request"
import type { appLoader, bookingsLoader } from "@/lib/loaders"
import type { StaffMember } from "@/lib/staff-api"

/**
 * `/app/bookings`, the admin's landing page: the bookings of a period, optionally of one staff
 * member, a page at a time. All days and times are the business's (ADR-003).
 *
 * The filters live in the URL, so a reload or a shared link keeps them. A new filter replaces the
 * history entry; a new page adds one, so Back returns to the previous page.
 */
export function BookingsPage() {
  const { me } = useRouteLoaderData<typeof appLoader>("app")!
  const { staff, visit } = useLoaderData<typeof bookingsLoader>()
  const [params, setParams] = useSearchParams()
  const filters = readFilters(params)

  // Loaded here, not in the loader: a new filter must not reload the staff. Started before the
  // business has loaded, as the URL is all the request needs.
  const [attempt, setAttempt] = useState(0)
  const listKey = `${visit}?${params.toString()}`
  const bookings = latestRequest("bookings", `${listKey}#${attempt}`, () => listBookings(toQuery(filters)))

  function update(next: BookingFilters, { newEntry = false } = {}) {
    setParams(writeFilters(next), { replace: !newEntry })
  }

  function goToPage(page: number) {
    update({ ...filters, page }, { newEntry: true })
    window.scrollTo({ top: 0 })
  }

  return (
    <AdminPage title="Bookings" description="Appointments your customers made.">
      <Suspense fallback={<PageSkeleton />}>
        <Await resolve={me} errorElement={<LoadError title="We couldn't load your business" />}>
          {({ tenant }) => {
            const zone = tenant.timezone
            const period = periodOf(filters, zone)
            return (
              <div className="grid gap-4">
                <div className="flex flex-wrap items-end gap-3">
                  <DayField
                    label="From"
                    value={period.from}
                    onCommit={(day) => update({ ...filters, ...withFrom(period, day), page: 1 })}
                  />
                  <DayField
                    label="To"
                    value={period.to}
                    onCommit={(day) => update({ ...filters, ...withTo(period, day), page: 1 })}
                  />
                  <StaffFilter
                    staff={staff}
                    value={filters.staffId}
                    onChange={(staffId) => update({ ...filters, staffId, page: 1 })}
                  />
                  <p className="flex items-center gap-1.5 text-sm text-muted-foreground sm:ml-auto sm:pb-2.5">
                    <Globe aria-hidden className="size-4 shrink-0" />
                    Times in {zoneLabel(zone)}
                  </p>
                </div>
                {/* Keyed by the filters: a new period shows a skeleton, not the old period's list. */}
                <Suspense key={listKey} fallback={<ListSkeleton />}>
                  <Await
                    resolve={bookings}
                    errorElement={<LoadError title="We couldn't load your bookings" onRetry={() => setAttempt((n) => n + 1)} />}
                  >
                    {(result: Paged<Booking>) => (
                      <BookingList
                        result={result}
                        zone={zone}
                        period={period}
                        staffFiltered={filters.staffId !== null}
                        onPage={goToPage}
                        onShowAllStaff={() => update({ ...filters, staffId: null, page: 1 })}
                      />
                    )}
                  </Await>
                </Suspense>
              </div>
            )
          }}
        </Await>
      </Suspense>
    </AdminPage>
  )
}

interface DayFieldProps {
  label: string
  /** The day in the URL */
  value: string
  onCommit: (day: string) => void
}

/**
 * A native date input. While the customer types, the input reports half-typed dates (year `0002`);
 * only a complete, valid day goes into the URL, and the field shows what was typed in the
 * meantime. When the URL changes otherwise (the other field moved this one), it shows that day.
 */
function DayField({ label, value, onCommit }: DayFieldProps) {
  const id = useId()
  const [text, setText] = useState(value)
  const [shown, setShown] = useState(value)
  if (value !== shown) {
    setShown(value)
    setText(value)
  }

  return (
    <div className="grid gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      <Input
        id={id}
        type="date"
        required
        min={FIRST_DAY}
        max={LAST_DAY}
        className="w-40 tabular-nums"
        value={text}
        onChange={(event) => {
          setText(event.target.value)
          if (isDay(event.target.value)) {
            onCommit(event.target.value)
          }
        }}
        // A cleared or half-typed field shows the day the list is for again.
        onBlur={() => setText(value)}
      />
    </div>
  )
}

interface StaffFilterProps {
  staff: Promise<StaffMember[]>
  value: string | null
  onChange: (staffId: string | null) => void
}

function StaffFilter({ staff, value, onChange }: StaffFilterProps) {
  const id = useId()
  // Without the staff list, the bookings still load: the select only stays disabled.
  const unavailable = <StaffSelect id={id} staff={[]} value={null} disabled />

  return (
    <div className="grid w-52 gap-1.5">
      <Label htmlFor={id}>Staff</Label>
      <Suspense fallback={unavailable}>
        <Await resolve={staff} errorElement={unavailable}>
          {(members: StaffMember[]) => <StaffSelect id={id} staff={members} value={value} onChange={onChange} />}
        </Await>
      </Suspense>
    </div>
  )
}

interface StaffSelectProps {
  id: string
  staff: StaffMember[]
  value: string | null
  onChange?: (staffId: string | null) => void
  disabled?: boolean
}

function StaffSelect({ id, staff, value, onChange, disabled = false }: StaffSelectProps) {
  // A link may name someone who isn't in the list; the select must not claim "All staff" then.
  const unknown = value !== null && !staff.some((member) => member.id === value)
  return (
    <NativeSelect
      id={id}
      disabled={disabled}
      value={disabled ? "" : (value ?? "")}
      onChange={(event) => onChange?.(event.target.value === "" ? null : event.target.value)}
    >
      <option value="">All staff</option>
      {staff.map((member) => (
        <option key={member.id} value={member.id}>
          {member.active ? member.name : `${member.name} (inactive)`}
        </option>
      ))}
      {value !== null && unknown && !disabled ? <option value={value}>Unknown staff member</option> : null}
    </NativeSelect>
  )
}

interface BookingListProps {
  result: Paged<Booking>
  zone: string
  period: Period
  staffFiltered: boolean
  /** Counts from 1. */
  onPage: (page: number) => void
  onShowAllStaff: () => void
}

function BookingList({ result, zone, period, staffFiltered, onPage, onShowAllStaff }: BookingListProps) {
  const { content, page } = result

  if (content.length === 0) {
    const between = `between ${formatShortDay(period.from)} and ${formatShortDay(period.to)}`
    return (
      <Card className="py-0">
        {page.totalElements > 0 ? (
          // An old link to a page that no longer exists.
          <EmptyState
            icon={CalendarX2}
            title="This page is empty"
            description={`There are fewer bookings ${between} now.`}
            action={
              <Button variant="outline" onClick={() => onPage(1)}>
                Show the first page
              </Button>
            }
          />
        ) : (
          <EmptyState
            icon={CalendarX2}
            title="No bookings in this period"
            description={
              staffFiltered
                ? `This staff member has no bookings ${between}.`
                : `Nothing is booked ${between}. Bookings appear here as customers book on your booking page.`
            }
            action={
              staffFiltered ? (
                <Button variant="outline" onClick={onShowAllStaff}>
                  Show all staff
                </Button>
              ) : null
            }
          />
        )}
      </Card>
    )
  }

  const first = page.number * page.size + 1
  const last = first + content.length - 1

  return (
    <Card className="gap-0 divide-y py-0">
      {groupByDay(content, zone).map(({ day, bookings }) => (
        <section key={day} className="px-2 py-3">
          <h2 className="px-3 pb-1 font-sans text-xs font-semibold tracking-wider text-muted-foreground uppercase">
            {formatShortDay(day)}
          </h2>
          <ul>
            {bookings.map((booking) => (
              <li key={booking.id}>
                <AppointmentRow
                  start={formatSlotTime(booking.startAt, zone)}
                  duration={formatDuration(minutesOf(booking))}
                  customer={booking.customerName}
                  service={booking.serviceName}
                  staff={booking.staffName}
                  status={booking.status}
                />
              </li>
            ))}
          </ul>
        </section>
      ))}
      <nav aria-label="Pages" className="flex flex-wrap items-center justify-between gap-3 px-5 py-3">
        <p className="text-sm text-muted-foreground tabular-nums">
          {page.totalPages > 1
            ? `${first}–${last} of ${page.totalElements} bookings`
            : `${page.totalElements} ${page.totalElements === 1 ? "booking" : "bookings"}`}
        </p>
        {page.totalPages > 1 ? (
          <div className="flex gap-2">
            <Button variant="outline" size="sm" disabled={page.number === 0} onClick={() => onPage(page.number)}>
              <ChevronLeft aria-hidden />
              Previous
            </Button>
            <Button
              variant="outline"
              size="sm"
              disabled={page.number + 1 >= page.totalPages}
              onClick={() => onPage(page.number + 2)}
            >
              Next
              <ChevronRight aria-hidden />
            </Button>
          </div>
        ) : null}
      </nav>
    </Card>
  )
}

/** Consecutive bookings of the same business day; the list is sorted by start. */
function groupByDay(bookings: Booking[], zone: string): { day: string; bookings: Booking[] }[] {
  const groups: { day: string; bookings: Booking[] }[] = []
  for (const booking of bookings) {
    const day = slotDay(booking.startAt, zone)
    const group = groups.at(-1)
    if (group?.day === day) {
      group.bookings.push(booking)
    } else {
      groups.push({ day, bookings: [booking] })
    }
  }
  return groups
}

function minutesOf(booking: Booking): number {
  return Math.round((new Date(booking.endAt).getTime() - new Date(booking.startAt).getTime()) / 60_000)
}

function PageSkeleton() {
  return (
    <div className="grid gap-4">
      <div className="flex flex-wrap items-end gap-3">
        {["w-40", "w-40", "w-52"].map((width, index) => (
          <div key={index} className="grid gap-1.5">
            <Skeleton className="h-3.5 w-12" />
            <Skeleton className={`h-10 ${width}`} />
          </div>
        ))}
      </div>
      <ListSkeleton />
    </div>
  )
}

function ListSkeleton() {
  return (
    <Card role="status" className="gap-0 py-3">
      <span className="sr-only">Loading bookings…</span>
      <Skeleton className="mx-5 mb-2 h-3 w-20" />
      {[0, 1, 2, 3].map((row) => (
        <div key={row} className="grid grid-cols-[4rem_minmax(0,1fr)_auto] items-center gap-4 px-5 py-2.5">
          <div className="grid gap-1">
            <Skeleton className="h-4 w-11" />
            <Skeleton className="h-3 w-9" />
          </div>
          <div className="flex items-center gap-3">
            <Skeleton className="hidden size-9 rounded-full sm:block" />
            <div className="grid flex-1 gap-1.5">
              <Skeleton className="h-4 w-32" />
              <Skeleton className="h-3 w-44 max-w-full" />
            </div>
          </div>
          <Skeleton className="h-5.5 w-22 rounded-full" />
        </div>
      ))}
    </Card>
  )
}
