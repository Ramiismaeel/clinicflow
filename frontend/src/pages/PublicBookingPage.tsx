import { useParams } from "react-router"

export function PublicBookingPage() {
  const { slug } = useParams()

  return (
    <main className="min-h-screen bg-background p-7">
      <h1 className="font-display text-2xl font-semibold">Booking page: {slug}</h1>
      <p className="text-muted-foreground">The booking flow comes in a later ticket.</p>
    </main>
  )
}
