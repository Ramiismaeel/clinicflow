import { isRouteErrorResponse, Link, useRouteError } from "react-router"
import { Button } from "@/components/ui/button"

export function RouteErrorPage() {
  const error = useRouteError()

  let details = "Unknown error"
  if (isRouteErrorResponse(error)) {
    details = `${error.status} ${error.statusText}`
  } else if (error instanceof Error) {
    details = error.message
  }

  return (
    <main className="min-h-screen bg-background flex flex-col items-center justify-center gap-4 p-4 text-center">
      <h1 className="font-display text-2xl font-semibold">Something went wrong</h1>
      <p className="text-muted-foreground">Please try again or go back to the home page.</p>
      {import.meta.env.DEV && (
        <pre className="max-w-full overflow-x-auto rounded-lg bg-muted px-3 py-2 font-mono text-xs">
          {details}
        </pre>
      )}
      <Button asChild>
        <Link to="/">Back to home</Link>
      </Button>
    </main>
  )
}
