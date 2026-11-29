import { Link } from "react-router"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"

export function LoginPage() {
  return (
    <main className="min-h-screen bg-background flex items-center justify-center p-4">
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>
            <h1>Log in</h1>
          </CardTitle>
          <CardDescription>The login form comes in CF-24.</CardDescription>
        </CardHeader>
        <CardContent className="text-sm text-muted-foreground">
          No account yet?{" "}
          <Link to="/register" className="text-primary font-medium hover:underline">
            Register your business
          </Link>
        </CardContent>
      </Card>
    </main>
  )
}
