import { useId, type ComponentProps, type ReactNode } from "react"
import { CircleAlert, LoaderCircle } from "lucide-react"
import { cn } from "cn"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"

/** Attributes that tie a control to its label and to the message under it. */
export interface FieldControlProps {
  id: string
  "aria-invalid": true | undefined
  "aria-describedby": string | undefined
}

interface FieldProps {
  label: string
  /** Shown under the control while there is no error. */
  hint?: ReactNode
  /** Replaces the hint and marks the control invalid. */
  error?: string
  /** Renders the control, spreading the given props into it. */
  children: (control: FieldControlProps) => ReactNode
}

/** Label above the control, then an error or a hint (design: forms/Input). */
export function Field({ label, hint, error, children }: FieldProps) {
  const id = useId()
  const messageId = `${id}-message`

  return (
    <div className="grid min-w-0 gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children({
        id,
        "aria-invalid": error ? true : undefined,
        "aria-describedby": error || hint ? messageId : undefined,
      })}
      {error ? (
        <p id={messageId} className="flex items-center gap-1 text-xs text-destructive motion-safe:animate-fade-up">
          <CircleAlert aria-hidden className="size-3.5 shrink-0" />
          {error}
        </p>
      ) : hint ? (
        <div id={messageId} className="text-xs text-muted-foreground">
          {hint}
        </div>
      ) : null}
    </div>
  )
}

type TextFieldProps = Omit<ComponentProps<typeof Input>, "id"> & Omit<FieldProps, "children">

/** `Input` inside a `Field`; spread `register("name")` into it. */
export function TextField({ label, hint, error, ...inputProps }: TextFieldProps) {
  return (
    <Field label={label} hint={hint} error={error}>
      {(control) => <Input {...control} {...inputProps} />}
    </Field>
  )
}

/** Form-level error above the fields, e.g. wrong credentials or a network problem. */
export function FormAlert({ message }: { message: string | undefined }) {
  if (!message) {
    return null
  }
  return (
    <Alert variant="destructive">
      <CircleAlert aria-hidden />
      <AlertDescription className="text-foreground">{message}</AlertDescription>
    </Alert>
  )
}

interface SubmitButtonProps {
  pending: boolean
  className?: string
  children: ReactNode
}

/** Full-width primary submit button; shows a spinner and is disabled while `pending`. */
export function SubmitButton({ pending, className, children }: SubmitButtonProps) {
  return (
    <Button type="submit" className={cn("w-full", className)} disabled={pending} aria-busy={pending}>
      {pending ? <LoaderCircle aria-hidden className="animate-spin" /> : null}
      {children}
    </Button>
  )
}
