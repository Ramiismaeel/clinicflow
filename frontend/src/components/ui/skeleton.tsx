import * as React from "react"
import { cn } from "cn"

/** Shimmering placeholder while data loads; give it the size of the content it stands for. */
function Skeleton({ className, ...props }: React.ComponentProps<"span">) {
  return (
    <span
      aria-hidden
      data-slot="skeleton"
      className={cn(
        "block rounded-md bg-linear-to-r from-muted via-slate-50 to-muted bg-size-[200%_100%] motion-safe:animate-shimmer",
        className
      )}
      {...props}
    />
  )
}

export { Skeleton }
