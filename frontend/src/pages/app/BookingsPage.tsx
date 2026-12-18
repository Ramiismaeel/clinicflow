import { CalendarDays } from "lucide-react"
import { EmptyState } from "@/components/empty-state"
import { Card } from "@/components/ui/card"
import { AdminPage } from "@/layouts/AdminPage"

/** Placeholder until CF-29 adds the list. */
export function BookingsPage() {
  return (
    <AdminPage title="Bookings" description="Appointments your customers made.">
      <Card className="py-0">
        <EmptyState
          icon={CalendarDays}
          title="The booking list isn't ready yet"
          description="You'll see your bookings here soon. Until then, add your services and staff."
        />
      </Card>
    </AdminPage>
  )
}
