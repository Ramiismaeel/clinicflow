import { useState } from "react"
import { CircleAlert, LoaderCircle } from "lucide-react"
import { useAsyncError, useRevalidator } from "react-router"
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { errorMessage } from "@/lib/problem"

/** `errorElement` of an `<Await>`: says what failed and loads the page's data again on request. */
export function LoadError({ title }: { title: string }) {
  const error = useAsyncError()
  const { revalidate } = useRevalidator()
  // Loading again either replaces this component or brings a new error, so the retry is still
  // running as long as the error is the one that was there on click.
  const [retriedError, setRetriedError] = useState<unknown>(null)
  const retrying = retriedError === error

  function retry() {
    setRetriedError(error)
    void revalidate()
  }

  return (
    <Alert variant="destructive">
      <CircleAlert aria-hidden />
      <AlertTitle>{title}</AlertTitle>
      <AlertDescription className="text-foreground">
        <p>{errorMessage(error)}</p>
        <Button variant="outline" size="sm" onClick={retry} disabled={retrying} aria-busy={retrying}>
          {retrying ? <LoaderCircle aria-hidden className="animate-spin" /> : null}
          Try again
        </Button>
      </AlertDescription>
    </Alert>
  )
}
