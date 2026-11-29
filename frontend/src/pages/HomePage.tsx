import { Link } from "react-router"

export function HomePage() {
  return (
    <main className="min-h-screen bg-background flex items-center justify-center p-4">
          <Link to="/register" className="text-primary font-medium hover:underline">
            Register your business
          </Link>
    </main>
  )
}
