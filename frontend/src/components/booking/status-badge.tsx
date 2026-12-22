import { cn } from "cn"
import { Badge } from "@/components/ui/badge"
import type { BookingStatus } from "@/lib/bookings-api"

// MVP: only these two statuses (docs/design.md). Cancelled is neutral and struck through.
const STATUSES: Record<BookingStatus, { label: string; className: string }> = {
  CONFIRMED: { label: "Confirmed", className: "bg-status-confirmed/10 text-status-confirmed" },
  CANCELLED: { label: "Cancelled", className: "bg-muted text-status-cancelled line-through" },
}

/** Where a booking is in its lifecycle (design: core/StatusBadge). */
export function StatusBadge({ status, className }: { status: BookingStatus; className?: string }) {
  const { label, className: colors } = STATUSES[status]
  return (
    <Badge dot className={cn(colors, className)}>
      {label}
    </Badge>
  )
}
