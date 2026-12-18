import type { ReactNode } from "react"
import type { LucideIcon } from "lucide-react"

interface EmptyStateProps {
  icon: LucideIcon
  title: string
  description: string
  /** The one next step, usually a button. */
  action?: ReactNode
}

/** What a page shows when there is nothing yet (design: feedback/EmptyState). */
export function EmptyState({ icon: Icon, title, description, action }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center gap-2 px-6 py-10 text-center">
      <span className="mb-2 grid size-13 place-items-center rounded-full bg-teal-50 text-teal-800">
        <Icon aria-hidden className="size-6" />
      </span>
      <h2 className="text-lg">{title}</h2>
      <p className="max-w-[36ch] text-sm text-muted-foreground">{description}</p>
      {action ? <div className="mt-3">{action}</div> : null}
    </div>
  )
}
