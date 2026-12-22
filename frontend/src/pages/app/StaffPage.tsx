import { Suspense } from "react"
import { UserRound } from "lucide-react"
import { Await, Link, useLoaderData } from "react-router"
import { EmptyState } from "@/components/empty-state"
import { Initials } from "@/components/initials"
import { LoadError } from "@/components/load-error"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table"
import { AdminPage } from "@/layouts/AdminPage"
import type { staffLoader } from "@/lib/loaders"
import type { Service } from "@/lib/services-api"
import type { StaffMember } from "@/lib/staff-api"
import { AddStaffDialog } from "@/pages/app/AddStaffDialog"
import { StaffServicesDialog } from "@/pages/app/StaffServicesDialog"

export function StaffPage() {
  const { data } = useLoaderData<typeof staffLoader>()

  return (
    <AdminPage
      title="Staff"
      description="Who customers can book with."
      actions={
        // An empty list has its own button, so the page always points to one next step.
        <Suspense>
          <Await resolve={data} errorElement={<></>}>
            {([staff, services]) => (staff.length > 0 ? <AddStaffDialog services={services} /> : null)}
          </Await>
        </Suspense>
      }
    >
      <Suspense fallback={<StaffSkeleton />}>
        <Await resolve={data} errorElement={<LoadError title="We couldn't load your staff" />}>
          {([staff, services]) => (
            <Card className="py-0">
              {staff.length > 0 ? (
                <StaffTable staff={staff} services={services} />
              ) : (
                <EmptyState
                  icon={UserRound}
                  title="No staff yet"
                  description="Add the people your customers can book with."
                  action={<AddStaffDialog services={services} />}
                />
              )}
            </Card>
          )}
        </Await>
      </Suspense>
    </AdminPage>
  )
}

function StaffTable({ staff, services }: { staff: StaffMember[]; services: Service[] }) {
  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead className="w-2/5">Name</TableHead>
          <TableHead>Services</TableHead>
          <TableHead>
            <span className="sr-only">Actions</span>
          </TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {staff.map((member) => (
          <TableRow key={member.id}>
            <TableCell className="min-w-28">
              <div className="flex items-center gap-3">
                <Initials name={member.name} className="hidden size-9 sm:grid" />
                <div className="min-w-0">
                  <p className="font-semibold wrap-anywhere">{member.name}</p>
                  {member.title ? (
                    <p className="mt-0.5 text-xs wrap-anywhere text-muted-foreground">{member.title}</p>
                  ) : null}
                </div>
              </div>
            </TableCell>
            <TableCell>
              <OfferedServices services={services.filter(({ id }) => member.serviceIds.includes(id))} />
            </TableCell>
            <TableCell className="w-px">
              {/* Side by side when there is room, stacked on a phone. */}
              <div className="flex flex-col items-stretch gap-1.5 sm:flex-row sm:justify-end">
                <StaffServicesDialog member={member} services={services} />
                <Button asChild variant="outline" size="sm">
                  <Link to={`${member.id}/hours`} aria-label={`Working hours of ${member.name}`}>
                    Hours
                  </Link>
                </Button>
              </div>
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  )
}

function OfferedServices({ services }: { services: Service[] }) {
  if (services.length === 0) {
    return <span className="text-muted-foreground">No services yet</span>
  }
  return (
    <ul className="flex flex-wrap gap-1.5">
      {services.map((service) => (
        <li key={service.id}>
          <Badge className="max-w-24 sm:max-w-56">
            <span className="truncate" title={service.name}>
              {service.name}
            </span>
          </Badge>
        </li>
      ))}
    </ul>
  )
}

function StaffSkeleton() {
  return (
    <Card role="status" className="gap-0 divide-y py-0">
      <span className="sr-only">Loading staff…</span>
      {[0, 1, 2].map((row) => (
        <div key={row} className="flex items-center gap-3 px-5 py-4">
          <Skeleton className="size-9 rounded-full" />
          <div className="grid flex-1 gap-1.5">
            <Skeleton className="h-4 w-32" />
            <Skeleton className="h-3 w-24" />
          </div>
          <Skeleton className="h-5.5 w-24 rounded-full" />
        </div>
      ))}
    </Card>
  )
}
