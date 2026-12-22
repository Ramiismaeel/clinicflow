import { Suspense, useEffect, useId } from "react"
import { zodResolver } from "@hookform/resolvers/zod"
import { CircleAlert, Globe, Plus, X } from "lucide-react"
import { useFieldArray, useForm, useWatch, type Control, type FieldErrors, type UseFormRegister } from "react-hook-form"
import { Await, useBlocker, useRouteLoaderData } from "react-router"
import { toast } from "sonner"
import { z } from "zod"
import { FormAlert, SubmitButton } from "@/components/form-field"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Switch } from "@/components/ui/switch"
import type { appLoader } from "@/lib/loaders"
import { errorMessage, problemOf } from "@/lib/problem"
import type { StaffMember } from "@/lib/staff-api"
import {
  DAYS,
  DEFAULT_WINDOW,
  END_TIMES,
  nextWindow,
  overlappingWindows,
  START_TIMES,
  toWeek,
  toWindows,
  type WeekValues,
} from "@/lib/working-hours"
import { setWorkingHours, type TimeWindow } from "@/lib/working-hours-api"

const END_BEFORE_START = "End must be after start."
const OVERLAP = "Overlaps another time on this day."

// Mirrors the backend's WorkingHoursRequest checks; the server still decides.
const weekSchema = z.object({
  days: z
    .array(
      z.object({
        windows: z
          .array(
            z
              .object({ start: z.string(), end: z.string() })
              .refine(({ start, end }) => start < end, { message: END_BEFORE_START, path: ["end"] }),
          )
          .superRefine((windows, context) => {
            for (const index of overlappingWindows(windows)) {
              context.addIssue({ code: "custom", message: OVERLAP, path: [index, "start"] })
            }
          }),
      }),
    )
    .length(DAYS.length),
})

interface WeekEditorProps {
  member: StaffMember
  windows: TimeWindow[]
}

/** Seven days with zero or more time windows each; "Save hours" sends the whole week. */
export function WeekEditor({ member, windows }: WeekEditorProps) {
  const {
    control,
    register,
    handleSubmit,
    reset,
    setError,
    trigger,
    formState: { errors, isDirty, isSubmitted, isSubmitting },
  } = useForm({ resolver: zodResolver(weekSchema), defaultValues: toWeek(windows) })

  async function onSubmit(values: WeekValues) {
    const { windows: request, origins } = toWindows(values)
    try {
      const saved = await setWorkingHours(member.id, request)
      // The saved week becomes the new starting point, so the form is no longer "unsaved".
      reset(toWeek(saved))
      toast.success("Working hours saved", { description: member.name })
    } catch (error) {
      showServerErrors(error, origins)
    }
  }

  /** The server names windows by their index in the flat list, e.g. `windows[3].end`. */
  function showServerErrors(error: unknown, origins: [number, number][]) {
    const fieldErrors = problemOf(error)?.errors ?? []
    let shownAtWindow = false
    for (const { field, message } of fieldErrors) {
      const match = /^windows\[(\d+)\](?:\.(start|end))?$/.exec(field ?? "")
      const origin = match ? origins[Number(match[1])] : undefined
      if (origin) {
        const [day, index] = origin
        const time = match![2] === "end" ? "end" : "start"
        setError(`days.${day}.windows.${index}.${time}`, { type: "server", message }, { shouldFocus: !shownAtWindow })
        shownAtWindow = true
      } else {
        setError("root.server", { type: "server", message })
      }
    }
    if (fieldErrors.length === 0) {
      setError("root.server", { type: "server", message: errorMessage(error) })
    }
  }

  return (
    <>
      <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-4">
        <TimeZoneNote />
        <FormAlert message={errors.root?.server?.message} />

        <Card className="gap-0 divide-y py-0">
          {DAYS.map((day, index) => (
            <DayRow
              key={day}
              day={index}
              control={control}
              register={register}
              errors={errors}
              // An overlap involves several windows; after the first save attempt, re-check the
              // whole day on every change, or fixing one window leaves a stale error on another.
              revalidate={isSubmitted ? () => void trigger(`days.${index}.windows`) : undefined}
            />
          ))}
        </Card>

        {/* Sticks to the bottom of the screen while the week is taller than the screen. */}
        <div className="sticky bottom-4 z-10 flex flex-col gap-2 rounded-xl border bg-card px-4 py-3 shadow-md sm:flex-row sm:items-center sm:justify-end sm:gap-4">
          {isDirty ? (
            <p className="text-center text-sm text-muted-foreground sm:text-left">You have unsaved changes.</p>
          ) : null}
          <SubmitButton pending={isSubmitting} className="sm:w-auto">Save hours</SubmitButton>
        </div>
      </form>

      <UnsavedChangesGuard dirty={isDirty && !isSubmitting} name={member.name} />
    </>
  )
}

interface DayRowProps {
  /** 0 = Monday */
  day: number
  control: Control<WeekValues>
  register: UseFormRegister<WeekValues>
  errors: FieldErrors<WeekValues>
  revalidate: (() => void) | undefined
}

function DayRow({ day, control, register, errors, revalidate }: DayRowProps) {
  const switchId = useId()
  const name = DAYS[day]
  const { fields, append, remove, replace } = useFieldArray({ control, name: `days.${day}.windows` })
  const windows = useWatch({ control, name: `days.${day}.windows` })
  const next = nextWindow(windows ?? [])

  return (
    <div className="grid gap-3 px-4 py-4 sm:grid-cols-[10rem_1fr] sm:items-start md:px-5">
      <div className="flex h-10 items-center gap-3">
        {/* Working = the day has at least one window, so the switch needs no field of its own. */}
        <Switch
          id={switchId}
          checked={fields.length > 0}
          onCheckedChange={(working) => {
            replace(working ? [DEFAULT_WINDOW] : [])
            revalidate?.()
          }}
        />
        <Label htmlFor={switchId} className="text-sm font-semibold">{name}</Label>
      </div>

      {fields.length === 0 ? (
        <p className="hidden h-10 items-center text-sm text-muted-foreground sm:flex">Not working</p>
      ) : (
        <div className="grid justify-items-start gap-2">
          {fields.map((field, index) => (
            <WindowRow
              key={field.id}
              day={day}
              index={index}
              register={register}
              error={errors.days?.[day]?.windows?.[index]}
              onRemove={() => {
                remove(index)
                revalidate?.()
              }}
              onChange={revalidate}
            />
          ))}
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={() => {
              if (next) {
                append(next)
                revalidate?.()
              }
            }}
            disabled={next === null}
            aria-label={`Add time on ${name}`}
          >
            <Plus aria-hidden />
            Add time
          </Button>
        </div>
      )}
    </div>
  )
}

interface WindowRowProps {
  day: number
  index: number
  register: UseFormRegister<WeekValues>
  error: { start?: { message?: string }; end?: { message?: string } } | undefined
  onRemove: () => void
  onChange: (() => void) | undefined
}

function WindowRow({ day, index, register, error, onRemove, onChange }: WindowRowProps) {
  const errorId = useId()
  const message = error?.start?.message ?? error?.end?.message
  const label = `${DAYS[day]}, time ${index + 1}`
  const invalid = (part: "start" | "end") => ({
    "aria-invalid": error?.[part] ? (true as const) : undefined,
    "aria-describedby": message ? errorId : undefined,
  })

  return (
    <div>
      <div className="flex items-center gap-2">
        <div className="w-28">
          <NativeSelect aria-label={`${label}, start`} {...invalid("start")} {...register(`days.${day}.windows.${index}.start`, { onChange })}>
            {START_TIMES.map((time) => (
              <option key={time} value={time}>{time}</option>
            ))}
          </NativeSelect>
        </div>
        <span aria-hidden className="text-muted-foreground">–</span>
        <div className="w-28">
          <NativeSelect aria-label={`${label}, end`} {...invalid("end")} {...register(`days.${day}.windows.${index}.end`, { onChange })}>
            {END_TIMES.map((time) => (
              <option key={time} value={time}>{time}</option>
            ))}
          </NativeSelect>
        </div>
        <Button type="button" variant="ghost" size="icon-sm" onClick={onRemove} aria-label={`Remove ${label}`}>
          <X aria-hidden />
        </Button>
      </div>
      {message ? (
        <p id={errorId} className="mt-1.5 flex items-center gap-1 text-xs text-destructive motion-safe:animate-fade-up">
          <CircleAlert aria-hidden className="size-3.5 shrink-0" />
          {message}
        </p>
      ) : null}
    </div>
  )
}

/** Working hours are local times of the business (ADR-003), so the page says which zone. */
function TimeZoneNote() {
  const { me } = useRouteLoaderData<typeof appLoader>("app")!

  return (
    <p className="flex items-center gap-1.5 text-sm text-muted-foreground">
      <Globe aria-hidden className="size-4 shrink-0" />
      <Suspense fallback="Times in your business's time zone">
        <Await resolve={me} errorElement="Times in your business's time zone">
          {({ tenant }) => `Times in ${tenant.timezone.replaceAll("_", " ")}`}
        </Await>
      </Suspense>
    </p>
  )
}

/**
 * Asks before leaving with unsaved changes: in-app links through the router, reloads and closing
 * the tab through the browser's own prompt. A redirect to /login is let through: the session has
 * ended, so the changes couldn't be saved anyway.
 */
function UnsavedChangesGuard({ dirty, name }: { dirty: boolean; name: string }) {
  const blocker = useBlocker(
    ({ currentLocation, nextLocation }) =>
      dirty && currentLocation.pathname !== nextLocation.pathname && nextLocation.pathname !== "/login",
  )

  useEffect(() => {
    if (!dirty) {
      return
    }
    const warn = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener("beforeunload", warn)
    return () => window.removeEventListener("beforeunload", warn)
  }, [dirty])

  return (
    <Dialog open={blocker.state === "blocked"} onOpenChange={(open) => !open && blocker.reset?.()}>
      <DialogContent showCloseButton={false}>
        <DialogHeader>
          <DialogTitle>Leave without saving?</DialogTitle>
          <DialogDescription>Your changes to {name}'s working hours will be lost.</DialogDescription>
        </DialogHeader>
        <DialogFooter>
          <Button type="button" variant="outline" onClick={() => blocker.reset?.()}>Keep editing</Button>
          <Button type="button" variant="destructive" onClick={() => blocker.proceed?.()}>Leave without saving</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
