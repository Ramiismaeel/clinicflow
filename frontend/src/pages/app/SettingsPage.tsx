import { Settings } from "lucide-react"
import { EmptyState } from "@/components/empty-state"
import { Card } from "@/components/ui/card"
import { AdminPage } from "@/layouts/AdminPage"

/** Placeholder: no setting can be changed yet. */
export function SettingsPage() {
  return (
    <AdminPage title="Settings" description="Your business details.">
      <Card className="py-0">
        <EmptyState
          icon={Settings}
          title="Settings aren't ready yet"
          description="You'll be able to change your business details here."
        />
      </Card>
    </AdminPage>
  )
}
