import type { ReactNode } from "react"
import { Check, Clock, Sparkles } from "lucide-react"
import { cn } from "cn"
import { Initials } from "@/components/initials"

// Selectable cards of the booking flow. A selected card gets a 2px ring, not a thicker border
// (docs/design.md); interactive cards lift 1px on hover.
const cardClass =
  "flex w-full items-center rounded-xl border bg-card text-left shadow-xs transition-[translate,box-shadow,border-color] duration-140 ease-flow outline-none hover:-translate-y-px hover:shadow-md focus-visible:ring-3 focus-visible:ring-ring/30 aria-pressed:border-primary aria-pressed:ring-2 aria-pressed:ring-primary motion-reduce:hover:translate-y-0"

interface ServiceCardProps {
  name: string
  description: string | null
  /** e.g. "45 min" */
  duration: string
  /** e.g. "€45.50"; left out when the business shows no price. */
  price: string | null
  selected: boolean
  onSelect: () => void
}

/** Step 1 of booking: one service (design: booking/ServiceCard). */
export function ServiceCard({ name, description, duration, price, selected, onSelect }: ServiceCardProps) {
  return (
    <button type="button" aria-pressed={selected} onClick={onSelect} className={cn(cardClass, "gap-4 p-4")}>
      <span className="grid size-11 shrink-0 place-items-center rounded-lg bg-accent text-primary">
        <Sparkles aria-hidden className="size-5" />
      </span>
      <span className="grid min-w-0 flex-1 gap-0.5">
        <span className="text-base leading-snug font-semibold wrap-anywhere">{name}</span>
        {description ? <span className="text-xs text-muted-foreground wrap-anywhere">{description}</span> : null}
        <span className="mt-1 flex items-center gap-1 text-xs font-medium text-muted-foreground tabular-nums">
          <Clock aria-hidden className="size-3.25" />
          {duration}
        </span>
      </span>
      {price ? (
        <span className="font-display text-base font-semibold whitespace-nowrap tabular-nums">{price}</span>
      ) : null}
      <CheckCircle selected={selected} />
    </button>
  )
}

interface StaffOptionProps {
  name: string
  title: string | null
  selected: boolean
  onSelect: () => void
}

/** Step 2 of booking: one specialist (design: booking/StaffOption). */
export function StaffOption({ name, title, selected, onSelect }: StaffOptionProps) {
  return (
    <button type="button" aria-pressed={selected} onClick={onSelect} className={cn(cardClass, "gap-3 px-4 py-3")}>
      <Initials name={name} className="size-10 text-sm" />
      <span className="grid min-w-0 flex-1 gap-0.5">
        <span className="text-sm leading-snug font-semibold wrap-anywhere">{name}</span>
        {title ? <span className="text-xs text-muted-foreground wrap-anywhere">{title}</span> : null}
      </span>
      <CheckCircle selected={selected} />
    </button>
  )
}

function CheckCircle({ selected }: { selected: boolean }): ReactNode {
  return (
    <span
      aria-hidden
      className={cn(
        "grid size-5.5 shrink-0 place-items-center rounded-full border-[1.5px] transition-colors duration-200 ease-flow",
        selected ? "border-primary bg-primary text-primary-foreground motion-safe:animate-select" : "border-input text-transparent",
      )}
    >
      <Check className="size-3.25" strokeWidth={3} />
    </span>
  )
}
