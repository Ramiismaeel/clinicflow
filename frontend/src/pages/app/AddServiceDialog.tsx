import { useState } from "react"
import { zodResolver } from "@hookform/resolvers/zod"
import { Plus } from "lucide-react"
import { useForm } from "react-hook-form"
import { useRevalidator } from "react-router"
import { toast } from "sonner"
import { z } from "zod"
import { Field, FormAlert, SubmitButton, TextField } from "@/components/form-field"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog"
import { NativeSelect } from "@/components/ui/native-select"
import { PrefixInput } from "@/components/ui/prefix-input"
import { Textarea } from "@/components/ui/textarea"
import { CURRENCY_SYMBOL, formatDuration, parsePrice } from "@/lib/format"
import { problemOf, showServerErrors } from "@/lib/problem"
import { createService, SERVICE_NAME_TAKEN } from "@/lib/services-api"

const DURATION_STEP = 15
const DURATION_MAX = 480
const DURATIONS = Array.from({ length: DURATION_MAX / DURATION_STEP }, (_, index) => (index + 1) * DURATION_STEP)

/** The backend stores cents in a 32-bit integer. */
const PRICE_MAX_CENTS = 2 ** 31 - 1

// Mirrors the backend's CreateServiceRequest; the server still decides.
const serviceSchema = z.object({
  name: z.string().trim().min(1, "Enter a name.").max(100, "Use at most 100 characters."),
  description: z.string().trim().max(500, "Use at most 500 characters."),
  durationMinutes: z
    .number()
    .min(DURATION_STEP)
    .max(DURATION_MAX)
    .multipleOf(DURATION_STEP, "Use 15 to 480 minutes, in steps of 15."),
  // Typed as text ("45.50"), sent as cents. Named like the API field, so server errors find it.
  priceCents: z.string().transform((text, context) => {
    if (text.trim() === "") {
      return null
    }
    const cents = parsePrice(text)
    if (cents === undefined || cents > PRICE_MAX_CENTS) {
      context.addIssue({
        code: "custom",
        message: cents === undefined ? "Enter a price like 45 or 45.50." : "Enter a lower price.",
      })
      return z.NEVER
    }
    return cents
  }),
})

type ServiceValues = z.output<typeof serviceSchema>

const FIELDS = ["name", "description", "durationMinutes", "priceCents"] as const

/** "Add service" button with its dialog. Reloads the page's data after adding. */
export function AddServiceDialog() {
  const [open, setOpen] = useState(false)

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>
          <Plus aria-hidden />
          Add service
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Add service</DialogTitle>
          <DialogDescription>Customers choose it on your booking page.</DialogDescription>
        </DialogHeader>
        {/* Closing unmounts the form, so it is empty again next time. */}
        <AddServiceForm onAdded={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  )
}

function AddServiceForm({ onAdded }: { onAdded: () => void }) {
  const { revalidate } = useRevalidator()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(serviceSchema),
    defaultValues: { name: "", description: "", durationMinutes: 30, priceCents: "" },
  })

  async function onSubmit(values: ServiceValues) {
    try {
      const service = await createService(values)
      toast.success("Service added", {
        description: `${service.name} · ${formatDuration(service.durationMinutes)}`,
      })
    } catch (error) {
      const problem = problemOf(error)
      if (problem?.status === 409 && problem.detail === SERVICE_NAME_TAKEN) {
        setError("name", { type: "server", message: SERVICE_NAME_TAKEN }, { shouldFocus: true })
      } else {
        showServerErrors(error, setError, FIELDS)
      }
      return
    }
    onAdded()
    void revalidate()
  }

  return (
    <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-6">
      <FormAlert message={errors.root?.server?.message} />

      <div className="grid gap-4">
        <TextField label="Name" autoComplete="off" error={errors.name?.message} {...register("name")} />
        <Field label="Description (optional)" error={errors.description?.message}>
          {(controlProps) => <Textarea rows={3} {...controlProps} {...register("description")} />}
        </Field>
        <div className="grid items-start gap-4 sm:grid-cols-2">
          <Field label="Duration" error={errors.durationMinutes?.message}>
            {(controlProps) => (
              <NativeSelect {...controlProps} {...register("durationMinutes", { valueAsNumber: true })}>
                {DURATIONS.map((minutes) => (
                  <option key={minutes} value={minutes}>
                    {formatDuration(minutes)}
                  </option>
                ))}
              </NativeSelect>
            )}
          </Field>
          <Field
            label="Price in euros (optional)"
            hint="Leave empty to show no price."
            error={errors.priceCents?.message}
          >
            {(controlProps) => (
              <PrefixInput
                prefix={CURRENCY_SYMBOL}
                inputMode="decimal"
                autoComplete="off"
                className="[&>input]:pl-2"
                {...controlProps}
                {...register("priceCents")}
              />
            )}
          </Field>
        </div>
      </div>

      <DialogFooter>
        <DialogClose asChild>
          <Button type="button" variant="outline">Cancel</Button>
        </DialogClose>
        <SubmitButton pending={isSubmitting} className="sm:w-auto">Add service</SubmitButton>
      </DialogFooter>
    </form>
  )
}
