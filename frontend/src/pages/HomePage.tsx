import { Link } from "react-router"
import { Button } from "@/components/ui/button"

export function HomePage() {
  return (
    <main className="min-h-screen bg-background flex flex-col items-center justify-center gap-6 p-4 text-center">
      <div className="flex flex-col gap-2">
        <h1 className="font-display text-3xl font-semibold">ClinicFlow</h1>
        <p className="text-muted-foreground">Online booking for clinics and salons.</p>
      </div>

      <div className="flex flex-wrap justify-center gap-3">
        <Button asChild>
          <Link to="/register">Register your business</Link>
        </Button>
        <Button asChild variant="outline">
          <Link to="/login">Log in</Link>
        </Button>
      </div>

      <nav className="flex flex-wrap justify-center gap-4 text-sm">
        <Link to="/app" className="text-primary font-medium hover:underline">
          Owner area
        </Link>
        <Link to="/b/demo-clinic" className="text-primary font-medium hover:underline">
          Demo booking page
        </Link>
      </nav>
    </main>
  )
}
