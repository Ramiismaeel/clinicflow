import { StatusBadge } from "@/components/booking/status-badge"
import { Initials } from "@/components/initials"
import type { BookingStatus } from "@/lib/bookings-api"

interface AppointmentRowProps {
  /** `10:30`, in the business's time zone */
  start: string
  /** `45 min` */
  duration: string
  customer: string
  service: string
  staff?: string
  status: BookingStatus
}

/**
 * One appointment in a list: time · customer · service · status (design: booking/AppointmentRow).
 * MVP: no service color swatch (services have no color) and no actions (cancel: CF-36).
 */
export function AppointmentRow({ start, duration, customer, service, staff, status }: AppointmentRowProps) {
  const what = staff ? `${service} · ${staff}` : service
  return (
    <div className="grid grid-cols-[4rem_minmax(0,1fr)_auto] items-center gap-4 px-3 py-2.5">
      <div className="grid gap-0.5 tabular-nums">
        <span className="text-sm leading-tight font-semibold">{start}</span>
        <span className="text-xs text-muted-foreground">{duration}</span>
      </div>
      <div className="flex min-w-0 items-center gap-3">
        <Initials name={customer} className="hidden size-9 sm:grid" />
        <div className="grid min-w-0 gap-0.5">
          <span className="truncate text-sm leading-snug font-semibold" title={customer}>
            {customer}
          </span>
          <span className="truncate text-xs text-muted-foreground" title={what}>
            {what}
          </span>
        </div>
      </div>
      <StatusBadge status={status} />
    </div>
  )
}
