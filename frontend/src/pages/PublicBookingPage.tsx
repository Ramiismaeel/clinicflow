import { useParams } from "react-router"

export function PublicBookingPage() {
  const { slug } = useParams()

  return (
    <main className="mx-auto min-h-screen max-w-260 bg-background px-4.5 py-7 md:px-10">
      <h1 className="font-display text-2xl font-semibold">Booking page: {slug}</h1>
      <p className="text-muted-foreground">The booking flow comes in a later ticket.</p>
    </main>
  )
}
