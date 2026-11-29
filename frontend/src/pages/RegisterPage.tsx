import { Link } from "react-router"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"

export function RegisterPage() {
  return (
    <main className="min-h-screen bg-background flex items-center justify-center p-4">
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>Register</CardTitle>
          <CardDescription>The Register form comes in CF-24.</CardDescription>
        </CardHeader>
        <CardContent className="text-sm text-muted-foreground">
          do you have an account{" "}
          <Link to="/login" className="text-primary font-medium hover:underline">
            Login your business
          </Link>
        </CardContent>
      </Card>
    </main>
  )
}
