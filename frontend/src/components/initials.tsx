import { cn } from "cn"

function initialsOf(name: string): string {
  const words = name.trim().split(/\s+/)
  const letters = words.length > 1 ? [words[0], words[words.length - 1]] : words
  // Spread, not [0]: a name can start with a character that takes two UTF-16 units.
  return letters.map((word) => [...word][0] ?? "").join("").toUpperCase()
}

/** Round avatar with the first letters of a name. Decorative: always show the name next to it. */
export function Initials({ name, className }: { name: string; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn(
        "grid size-8 shrink-0 place-items-center rounded-full bg-accent font-display text-xs font-semibold text-accent-foreground",
        className,
      )}
    >
      {initialsOf(name)}
    </span>
  )
}
