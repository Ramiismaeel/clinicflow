import { Suspense } from "react"
import { ChevronLeft, UserRound } from "lucide-react"
import { Await, Link, useAsyncError, useLoaderData } from "react-router"
import { EmptyState } from "@/components/empty-state"
import { LoadError } from "@/components/load-error"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { AdminPage } from "@/layouts/AdminPage"
import type { workingHoursLoader } from "@/lib/loaders"
import { problemOf } from "@/lib/problem"
import { DAYS } from "@/lib/working-hours"
import { WeekEditor } from "@/pages/app/WeekEditor"

/** A staff member's weekly working hours (`/app/staff/:staffId/hours`). */
export function WorkingHoursPage() {
  const { data } = useLoaderData<typeof workingHoursLoader>()

  return (
    <AdminPage
      title="Working hours"
      description={
        <Suspense fallback={<Skeleton className="mt-1 h-3 w-32" />}>
          <Await resolve={data} errorElement={<></>}>
            {([member]) => (member.title ? `${member.name} · ${member.title}` : member.name)}
          </Await>
        </Suspense>
      }
    >
      <Link
        to="/app/staff"
        className="mb-4 inline-flex items-center gap-1 rounded-md text-sm font-medium text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/30"
      >
        <ChevronLeft aria-hidden className="size-4" />
        All staff
      </Link>

      <Suspense fallback={<WeekSkeleton />}>
        <Await resolve={data} errorElement={<WorkingHoursLoadError />}>
          {/* The key starts a fresh form when moving to another staff member's hours. */}
          {([member, windows]) => <WeekEditor key={member.id} member={member} windows={windows} />}
        </Await>
      </Suspense>
    </AdminPage>
  )
}

/** An unknown or malformed staff id is a dead link, not a failure to retry. */
function WorkingHoursLoadError() {
  const status = problemOf(useAsyncError())?.status
  if (status === 404 || status === 400) {
    return (
      <Card className="py-0">
        <EmptyState
          icon={UserRound}
          title="Staff member not found"
          description="They may have been removed, or the link is wrong."
          action={
            <Button asChild>
              <Link to="/app/staff">Back to staff</Link>
            </Button>
          }
        />
      </Card>
    )
  }
  return <LoadError title="We couldn't load the working hours" />
}

function WeekSkeleton() {
  return (
    <Card role="status" className="gap-0 divide-y py-0">
      <span className="sr-only">Loading working hours…</span>
      {DAYS.map((day) => (
        <div key={day} className="flex items-center gap-3 px-5 py-4">
          <Skeleton className="h-5.5 w-9.5 rounded-full" />
          <Skeleton className="h-4 w-24" />
          <Skeleton className="ml-auto h-10 w-60 max-w-1/2 sm:ml-12" />
        </div>
      ))}
    </Card>
  )
}
