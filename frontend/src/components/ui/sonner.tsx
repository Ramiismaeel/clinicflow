import * as React from "react"
import { CircleAlert, CircleCheck, X } from "lucide-react"
import { Toaster as Sonner } from "sonner"

/**
 * Where toasts appear. Render it once per layout and call `toast.success(...)` or
 * `toast.error(...)` from "sonner". Unstyled, so it uses the theme instead of sonner's look.
 */
function Toaster() {
  return (
    <Sonner
      position="bottom-right"
      offset={24}
      mobileOffset={16}
      closeButton
      style={{ "--width": "380px" } as React.CSSProperties}
      icons={{
        success: <CircleCheck aria-hidden className="size-4.5 text-success" />,
        error: <CircleAlert aria-hidden className="size-4.5 text-destructive" />,
        close: <X aria-hidden className="size-4" />,
      }}
      toastOptions={{
        unstyled: true,
        classNames: {
          toast:
            "flex w-(--width) items-start gap-3 rounded-xl border bg-popover px-4 py-3 font-sans text-popover-foreground shadow-lg focus-visible:ring-3 focus-visible:ring-ring/30",
          icon: "mt-px shrink-0",
          content: "min-w-0 flex-1",
          title: "text-sm leading-snug font-semibold",
          description: "mt-0.5 text-xs text-muted-foreground",
          // Sonner renders the button first; the design has it on the right.
          closeButton:
            "order-last -mr-1 grid size-6 shrink-0 place-items-center rounded-md text-muted-foreground transition-colors outline-none hover:bg-muted hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/30",
        },
      }}
    />
  )
}

export { Toaster }
