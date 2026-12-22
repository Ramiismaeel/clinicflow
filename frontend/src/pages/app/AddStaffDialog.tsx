import { useState } from "react"
import { zodResolver } from "@hookform/resolvers/zod"
import { Plus } from "lucide-react"
import { Controller, useForm } from "react-hook-form"
import { useRevalidator } from "react-router"
import { toast } from "sonner"
import { z } from "zod"
import { FormAlert, SubmitButton, TextField } from "@/components/form-field"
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
import { showServerErrors } from "@/lib/problem"
import type { Service } from "@/lib/services-api"
import { createStaff, setStaffServices, type StaffMember } from "@/lib/staff-api"
import { ServicePicker } from "@/pages/app/ServicePicker"

// Mirrors the backend's CreateStaffRequest; the server still decides.
const staffSchema = z.object({
  name: z.string().trim().min(1, "Enter a name.").max(100, "Use at most 100 characters."),
  title: z.string().trim().max(100, "Use at most 100 characters."),
  serviceIds: z.array(z.string()),
})

type StaffValues = z.output<typeof staffSchema>

const FIELDS = ["name", "title"] as const

/** "Add staff" button with its dialog. Reloads the page's data after adding. */
export function AddStaffDialog({ services }: { services: Service[] }) {
  const [open, setOpen] = useState(false)

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>
          <Plus aria-hidden />
          Add staff
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader className="pr-8">
          <DialogTitle>Add staff</DialogTitle>
          <DialogDescription>Customers can book this person for the services you choose.</DialogDescription>
        </DialogHeader>
        {/* Closing unmounts the form, so it is empty again next time. */}
        <AddStaffForm services={services} onAdded={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  )
}

function AddStaffForm({ services, onAdded }: { services: Service[]; onAdded: () => void }) {
  const { revalidate } = useRevalidator()
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(staffSchema),
    defaultValues: { name: "", title: "", serviceIds: [] as string[] },
  })

  async function onSubmit({ name, title, serviceIds }: StaffValues) {
    let member: StaffMember
    try {
      member = await createStaff({ name, title })
    } catch (error) {
      showServerErrors(error, setError, FIELDS)
      return
    }

    // The API assigns services in a second call. If it fails, the person exists already: keeping
    // the form open would invite adding them twice, so close it and say what is missing.
    try {
      if (serviceIds.length > 0) {
        await setStaffServices(member.id, serviceIds)
      }
      toast.success("Staff member added", { description: member.name })
    } catch {
      toast.error(`${member.name} was added without services`, {
        description: "Use the Services button in their row to choose them again.",
      })
    }
    onAdded()
    void revalidate()
  }

  return (
    <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-6">
      <FormAlert message={errors.root?.server?.message} />

      <div className="grid min-w-0 gap-4">
        <TextField label="Name" autoComplete="off" error={errors.name?.message} {...register("name")} />
        <TextField
          label="Title (optional)"
          autoComplete="off"
          hint="For example Physiotherapist."
          error={errors.title?.message}
          {...register("title")}
        />
        <Controller
          control={control}
          name="serviceIds"
          render={({ field }) => (
            <ServicePicker services={services} value={field.value} onChange={field.onChange} />
          )}
        />
      </div>

      <DialogFooter>
        <DialogClose asChild>
          <Button type="button" variant="outline">Cancel</Button>
        </DialogClose>
        <SubmitButton pending={isSubmitting} className="sm:w-auto">Add staff</SubmitButton>
      </DialogFooter>
    </form>
  )
}
