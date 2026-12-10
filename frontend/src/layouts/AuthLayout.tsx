import type { ReactNode } from "react"
import { Link } from "react-router"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"

interface AuthLayoutProps {
  title: string
  description: string
  /** Card width: login is narrow, register has more fields. */
  width?: "sm" | "md"
  /** Under the card, e.g. the link to the other auth page. */
  footer: ReactNode
  children: ReactNode
}

/** Centered card on the app background for login and register (docs/design.md, "Auth pages"). */
export function AuthLayout({ title, description, width = "sm", footer, children }: AuthLayoutProps) {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center gap-6 bg-background px-4 py-10">
      <Link to="/" className="font-display text-xl font-semibold">
        ClinicFlow
      </Link>

      <Card className={`w-full motion-safe:animate-fade-up ${width === "sm" ? "max-w-100" : "max-w-110"}`}>
        <CardHeader>
          <CardTitle>
            <h1 className="text-xl">{title}</h1>
          </CardTitle>
          <CardDescription>{description}</CardDescription>
        </CardHeader>
        <CardContent>{children}</CardContent>
      </Card>

      <p className="text-sm text-muted-foreground">{footer}</p>
    </main>
  )
}
