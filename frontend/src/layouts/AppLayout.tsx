import { Suspense, type ReactNode } from "react"
import { CalendarDays, Settings, Sparkles, UserRound, type LucideIcon } from "lucide-react"
import { Await, Link, NavLink, Outlet, useLoaderData } from "react-router"
import { Initials } from "@/components/initials"
import { Skeleton } from "@/components/ui/skeleton"
import { Toaster } from "@/components/ui/sonner"
import type { appLoader } from "@/lib/loaders"
import type { Me } from "@/lib/me-api"

/**
 * Admin shell: sidebar with the business, navigation and user. On small screens the sidebar
 * becomes a top bar with the navigation under it. Each page brings its own header (`AdminPage`).
 */
export function AppLayout() {
  const { me } = useLoaderData<typeof appLoader>()

  return (
    <div className="min-h-dvh bg-background md:flex">
      <aside className="flex flex-col gap-3 border-b bg-sidebar px-4.5 pt-3 pb-2 md:sticky md:top-0 md:h-dvh md:w-62 md:shrink-0 md:gap-4.5 md:overflow-y-auto md:border-r md:border-b-0 md:px-3 md:pt-4.5 md:pb-3.5">
        <div className="flex items-center justify-between gap-4 md:flex-col md:items-stretch md:gap-4.5">
          <Link
            to="/app"
            className="rounded-md font-display text-lg font-semibold outline-none focus-visible:ring-3 focus-visible:ring-ring/30 md:px-2"
          >
            ClinicFlow
          </Link>
          <Business me={me} />
        </div>

        <nav aria-label="Main" className="-mx-1 flex gap-0.5 md:mx-0 md:flex-1 md:flex-col">
          <NavItem to="/app/bookings" icon={CalendarDays}>Bookings</NavItem>
          <NavItem to="/app/services" icon={Sparkles}>Services</NavItem>
          <NavItem to="/app/staff" icon={UserRound}>Staff</NavItem>
          <NavItem to="/app/settings" icon={Settings} className="md:mt-auto">Settings</NavItem>
        </nav>

        <User me={me} />
      </aside>

      <main className="min-w-0 flex-1">
        <Outlet />
      </main>

      <Toaster />
    </div>
  )
}

interface NavItemProps {
  to: string
  icon: LucideIcon
  className?: string
  children: ReactNode
}

/** `NavLink` sets `aria-current="page"` on the active item; the styles below follow it. */
function NavItem({ to, icon: Icon, className = "", children }: NavItemProps) {
  return (
    <NavLink
      to={to}
      className={`group flex h-9.5 items-center gap-3 rounded-md px-3 text-sm font-medium text-sidebar-foreground transition-colors duration-140 outline-none hover:bg-muted focus-visible:ring-3 focus-visible:ring-ring/30 aria-[current=page]:bg-sidebar-accent aria-[current=page]:font-semibold aria-[current=page]:text-sidebar-accent-foreground ${className}`}
    >
      <Icon
        aria-hidden
        className="hidden size-4.5 shrink-0 text-muted-foreground group-aria-[current=page]:text-primary sm:block"
      />
      {children}
    </NavLink>
  )
}

function Business({ me }: { me: Promise<Me> }) {
  return (
    <div className="flex min-w-0 items-center gap-2.5 md:rounded-lg md:border md:bg-card md:p-2 md:shadow-xs">
      <Suspense fallback={<Skeleton className="h-8 w-36" />}>
        {/* The pages work without this, so a failure is only noted here. */}
        <Await resolve={me} errorElement={<p className="text-xs text-muted-foreground">Business name unavailable</p>}>
          {({ tenant }) => (
            <>
              <Initials name={tenant.name} className="rounded-md bg-teal-50 text-teal-800" />
              <div className="min-w-0">
                <p className="truncate text-[0.8125rem] leading-tight font-semibold">{tenant.name}</p>
                <p className="hidden truncate text-xs text-muted-foreground md:block">/b/{tenant.slug}</p>
              </div>
            </>
          )}
        </Await>
      </Suspense>
    </div>
  )
}

/** Only on wide screens: it has nothing to click until log out is added (CF-33). */
function User({ me }: { me: Promise<Me> }) {
  return (
    <div className="hidden min-h-11 items-center gap-2.5 border-t px-2 pt-3 md:flex">
      <Suspense fallback={<Skeleton className="h-8 w-40" />}>
        <Await resolve={me} errorElement={<></>}>
          {({ email }) => (
            <>
              <Initials name={email} />
              <div className="min-w-0">
                <p className="truncate text-[0.8125rem] leading-tight font-semibold" title={email}>
                  {email}
                </p>
                <p className="text-xs text-muted-foreground">Owner</p>
              </div>
            </>
          )}
        </Await>
      </Suspense>
    </div>
  )
}
