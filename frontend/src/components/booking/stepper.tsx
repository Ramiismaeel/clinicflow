import { Check } from "lucide-react"
import { cn } from "cn"

interface StepperProps {
  steps: readonly string[]
  /** 0-based index of the current step. */
  current: number
}

/**
 * Progress through the booking steps (design: navigation/Stepper). On small screens only the
 * current step shows its label. The bars between steps fill as steps are completed.
 */
export function Stepper({ steps, current }: StepperProps) {
  return (
    <ol aria-label="Booking progress" className="flex items-center gap-2">
      {steps.map((label, index) => {
        const state = index < current ? "done" : index === current ? "current" : "upcoming"
        const last = index === steps.length - 1
        return (
          <li
            key={label}
            aria-current={state === "current" ? "step" : undefined}
            className={cn("flex min-w-0 items-center gap-2", !last && "flex-auto")}
          >
            <span
              className={cn(
                "grid size-6 shrink-0 place-items-center rounded-full text-xs font-semibold tabular-nums transition-colors duration-320",
                state === "done" && "bg-accent text-accent-foreground",
                state === "current" && "bg-primary text-primary-foreground",
                state === "upcoming" && "bg-muted text-muted-foreground",
              )}
            >
              {state === "done" ? <Check aria-hidden className="size-3.5" strokeWidth={3} /> : index + 1}
            </span>
            <span
              className={cn(
                "text-sm font-medium whitespace-nowrap",
                state === "upcoming" ? "text-muted-foreground" : "text-foreground",
                state !== "current" && "sr-only sm:not-sr-only",
              )}
            >
              {label}
              {state === "done" ? <span className="sr-only"> (done)</span> : null}
            </span>
            {last ? null : (
              <span aria-hidden className="h-0.5 min-w-3 flex-1 overflow-hidden rounded-full bg-border">
                <span
                  className="block h-full origin-left bg-primary transition-transform duration-320 ease-flow"
                  style={{ transform: `scaleX(${index < current ? 1 : 0})` }}
                />
              </span>
            )}
          </li>
        )
      })}
    </ol>
  )
}
