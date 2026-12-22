import type { ReactNode } from "react"

interface AdminPageProps {
  title: string
  /** One line under the title; may be a skeleton while it loads. */
  description: ReactNode
  /** Right side of the top bar, e.g. the "Add service" button. */
  actions?: ReactNode
  children: ReactNode
}

/** Sticky top bar with the page title, and the page content below it. */
export function AdminPage({ title, description, actions, children }: AdminPageProps) {
  return (
    <>
      <header className="sticky top-0 z-10 flex h-15 items-center gap-4 border-b bg-card/80 px-4.5 backdrop-blur-md md:px-7">
        <div className="min-w-0">
          <h1 className="truncate text-xl leading-tight">{title}</h1>
          <div className="truncate text-xs text-muted-foreground">{description}</div>
        </div>
        {actions ? <div className="ml-auto shrink-0">{actions}</div> : null}
      </header>
      <div className="max-w-7xl p-4.5 motion-safe:animate-fade-up md:p-7">{children}</div>
    </>
  )
}
