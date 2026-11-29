// src/layouts/AppLayout.tsx
import { Link, Outlet } from "react-router"

export function AppLayout() {
  return (
    <div className="min-h-screen bg-background">
      <header className="border-b bg-card">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between px-4">
          <Link to="/app" className="font-display text-lg font-semibold">
            ClinicFlow
          </Link>
          <span className="text-sm text-muted-foreground">Owner area</span>
        </div>
      </header>

      <main className="mx-auto max-w-6xl p-4 sm:p-6">
        <Outlet />
      </main>
    </div>
  )
}
