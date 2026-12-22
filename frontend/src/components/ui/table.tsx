import * as React from "react"
import { cn } from "cn"

/** Place it in a `Card` with `py-0`; it scrolls sideways when the screen is too narrow. */
function Table({ className, ...props }: React.ComponentProps<"table">) {
  return (
    <div data-slot="table-container" className="relative w-full overflow-x-auto">
      <table data-slot="table" className={cn("w-full text-left text-sm", className)} {...props} />
    </div>
  )
}

function TableHeader({ className, ...props }: React.ComponentProps<"thead">) {
  return <thead data-slot="table-header" className={cn("border-b bg-slate-25", className)} {...props} />
}

function TableBody({ className, ...props }: React.ComponentProps<"tbody">) {
  return <tbody data-slot="table-body" className={cn("divide-y", className)} {...props} />
}

function TableRow({ className, ...props }: React.ComponentProps<"tr">) {
  return <tr data-slot="table-row" className={className} {...props} />
}

function TableHead({ className, ...props }: React.ComponentProps<"th">) {
  return (
    <th
      scope="col"
      data-slot="table-head"
      className={cn(
        "px-2 py-2.5 text-xs font-semibold tracking-wider whitespace-nowrap text-muted-foreground uppercase first:pl-4 last:pr-4 md:px-4 md:first:pl-5 md:last:pr-5",
        className
      )}
      {...props}
    />
  )
}

function TableCell({ className, ...props }: React.ComponentProps<"td">) {
  return <td data-slot="table-cell" className={cn("px-2 py-3.5 first:pl-4 last:pr-4 md:px-4 md:first:pl-5 md:last:pr-5", className)} {...props} />
}

export { Table, TableBody, TableCell, TableHead, TableHeader, TableRow }
