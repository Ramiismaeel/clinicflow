import { useEffect, useEffectEvent, type ReactNode } from "react"
import { useForm } from "react-hook-form"
import { zodResolver } from "@hookform/resolvers/zod"
import { detailsSchema, EMPTY_DRAFT, SLOT_TAKEN, type CustomerDraft, type DetailsValues } from "@/lib/customer-details"
import { FormAlert, SubmitButton, TextField } from "@/components/form-field"
import { Card } from "@/components/ui/card"
import { problemOf, showServerErrors } from "@/lib/problem"
import {
  createBooking,
  SLOT_NOT_BOOKABLE,
  type BookingConfirmation,
  type PublicBusiness,
  type PublicService,
  type PublicStaff,
} from "@/lib/public-api"

interface DetailsStepProps {
  business: PublicBusiness
  service: PublicService
  staff: PublicStaff
  /** The chosen start time as the API sent it. */
  slot: string
  draft: CustomerDraft
  onDraftChange: (draft: CustomerDraft) => void
  /** Phones: the booking summary above the form (the side panel is desktop only). */
  summary: ReactNode
  onBooked: (booking: BookingConfirmation) => void
  /** The time can't be booked any more: back to the times, with this message. */
  onSlotLost: (message: string) => void
}

/** Step 4 of booking: who is coming, then send the booking. */
export function DetailsStep({ business, service, staff, slot, draft, onDraftChange, summary, onBooked, onSlotLost }: DetailsStepProps) {
  const {
    register,
    handleSubmit,
    setError,
    subscribe,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(detailsSchema), defaultValues: { customer: draft } })

  // Hands every change to the page, so going back to step 3 and forward again keeps the values.
  // Only in memory: personal details never go into the URL or browser storage.
  const saveDraft = useEffectEvent((customer: CustomerDraft) => onDraftChange(customer))
  useEffect(
    () =>
      subscribe({
        formState: { values: true },
        callback: ({ values }) => saveDraft({ ...EMPTY_DRAFT, ...values.customer }),
      }),
    [subscribe],
  )

  async function onSubmit({ customer }: DetailsValues) {
    try {
      onBooked(await createBooking(business.slug, { serviceId: service.id, staffId: staff.id, startAt: slot, customer }))
    } catch (error) {
      const problem = problemOf(error)
      if (problem?.status === 409) {
        onSlotLost(SLOT_TAKEN)
      } else if (problem?.status === 422 && problem.detail === SLOT_NOT_BOOKABLE) {
        onSlotLost(problem.detail)
      } else {
        // The form keeps its values; field errors (customer.email, …) show at their fields.
        showServerErrors(error, setError, ["customer"])
      }
    }
  }

  return (
    <div>
      <div className="mb-4.5 grid gap-1">
        <h2 className="text-2xl">Your details</h2>
        <p className="text-[0.9375rem] text-muted-foreground">So we know who's coming.</p>
      </div>
      <div className="grid gap-5">
        <Card className="gap-4 px-5 lg:hidden">
          <h3 className="text-base">Your booking</h3>
          {summary}
        </Card>
        <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-4">
          <FormAlert message={errors.root?.server?.message} />
          <TextField
            label="Full name"
            autoComplete="name"
            className="h-11"
            error={errors.customer?.name?.message}
            {...register("customer.name")}
          />
          <TextField
            label="Email"
            type="email"
            inputMode="email"
            autoComplete="email"
            autoCapitalize="none"
            spellCheck={false}
            className="h-11"
            error={errors.customer?.email?.message}
            {...register("customer.email")}
          />
          <TextField
            label="Phone (optional)"
            type="tel"
            autoComplete="tel"
            className="h-11"
            error={errors.customer?.phone?.message}
            {...register("customer.phone")}
          />
          <SubmitButton pending={isSubmitting} className="mt-2 h-11">
            {isSubmitting ? "Booking…" : "Confirm booking"}
          </SubmitButton>
        </form>
      </div>
    </div>
  )
}
