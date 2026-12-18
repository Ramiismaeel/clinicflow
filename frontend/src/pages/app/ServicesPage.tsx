import { Suspense } from "react"
import { Clock, Sparkles } from "lucide-react"
import { Await, useLoaderData } from "react-router"
import { EmptyState } from "@/components/empty-state"
import { LoadError } from "@/components/load-error"
import { Badge } from "@/components/ui/badge"
import { Card } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table"
import { AdminPage } from "@/layouts/AdminPage"
import { formatDuration, formatPrice } from "@/lib/format"
import type { servicesLoader } from "@/lib/loaders"
import type { Service } from "@/lib/services-api"
import { AddServiceDialog } from "@/pages/app/AddServiceDialog"

export function ServicesPage() {
  const { services } = useLoaderData<typeof servicesLoader>()

  return (
    <AdminPage
      title="Services"
      description="What customers can book."
      actions={
        // An empty list has its own button, so the page always points to one next step.
        <Suspense>
          <Await resolve={services} errorElement={<></>}>
            {(list) => (list.length > 0 ? <AddServiceDialog /> : null)}
          </Await>
        </Suspense>
      }
    >
      <Suspense fallback={<ServicesSkeleton />}>
        <Await resolve={services} errorElement={<LoadError title="We couldn't load your services" />}>
          {(list) => (
            <Card className="py-0">
              {list.length > 0 ? (
                <ServicesTable services={list} />
              ) : (
                <EmptyState
                  icon={Sparkles}
                  title="No services yet"
                  description="Add what you offer, so customers can book it."
                  action={<AddServiceDialog />}
                />
              )}
            </Card>
          )}
        </Await>
      </Suspense>
    </AdminPage>
  )
}

function ServicesTable({ services }: { services: Service[] }) {
  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead className="w-full">Service</TableHead>
          <TableHead className="hidden sm:table-cell">Duration</TableHead>
          <TableHead className="text-right">Price</TableHead>
          <TableHead>Status</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {services.map((service) => (
          <TableRow key={service.id}>
            <TableCell>
              <p className="font-semibold wrap-anywhere">{service.name}</p>
              {service.description ? (
                <p className="mt-0.5 text-xs wrap-anywhere text-muted-foreground">{service.description}</p>
              ) : null}
              {/* On a phone the duration moves here, so all columns fit without scrolling. */}
              <p className="mt-0.5 text-xs text-muted-foreground tabular-nums sm:hidden">
                {formatDuration(service.durationMinutes)}
              </p>
            </TableCell>
            <TableCell className="hidden whitespace-nowrap tabular-nums sm:table-cell">
              <span className="flex items-center gap-1.5">
                <Clock aria-hidden className="size-3.5 text-muted-foreground" />
                {formatDuration(service.durationMinutes)}
              </span>
            </TableCell>
            <TableCell className="text-right font-semibold whitespace-nowrap tabular-nums">
              {service.priceCents === null ? (
                <span className="font-normal text-muted-foreground">No price</span>
              ) : (
                formatPrice(service.priceCents)
              )}
            </TableCell>
            <TableCell>
              {service.active ? (
                <Badge variant="success" dot>Active</Badge>
              ) : (
                <Badge dot>Inactive</Badge>
              )}
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  )
}

function ServicesSkeleton() {
  return (
    <Card role="status" className="gap-0 divide-y py-0">
      <span className="sr-only">Loading services…</span>
      {[0, 1, 2].map((row) => (
        <div key={row} className="flex items-center gap-6 px-5 py-4">
          <div className="grid flex-1 gap-1.5">
            <Skeleton className="h-4 w-40" />
            <Skeleton className="h-3 w-full max-w-64" />
          </div>
          <Skeleton className="h-4 w-16" />
          <Skeleton className="h-5.5 w-16 rounded-full" />
        </div>
      ))}
    </Card>
  )
}
