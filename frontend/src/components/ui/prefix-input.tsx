import * as React from "react"
import { cn } from "cn"

/**
 * `Input` with fixed, non-editable text in front, e.g. the start of a URL. The border and focus
 * ring sit on the wrapper, so prefix and input look like one field. The prefix is visual only
 * (`aria-hidden`); describe the field in its label or hint.
 */
function PrefixInput({ prefix, className, ...props }: React.ComponentProps<"input"> & { prefix: string }) {
  return (
    <div
      data-slot="prefix-input"
      className={cn(
        "flex h-10 w-full min-w-0 items-center rounded-lg border border-input bg-card shadow-xs transition-[color,box-shadow] focus-within:border-ring focus-within:ring-3 focus-within:ring-ring/30 has-[[aria-invalid=true]]:border-destructive has-[[aria-invalid=true]]:ring-3 has-[[aria-invalid=true]]:ring-destructive/20",
        className
      )}
    >
      <span aria-hidden className="shrink-0 pl-3 text-base whitespace-nowrap text-muted-foreground select-none md:text-sm">
        {prefix}
      </span>
      <input
        className="h-full min-w-0 flex-1 bg-transparent pr-3 text-base outline-none placeholder:text-muted-foreground md:text-sm"
        {...props}
      />
    </div>
  )
}

export { PrefixInput }
