import { useState, type FormEvent } from "react"
import { useRevalidator } from "react-router"
import { toast } from "sonner"
import { FormAlert, SubmitButton } from "@/components/form-field"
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
import { errorMessage } from "@/lib/problem"
import type { Service } from "@/lib/services-api"
import { setStaffServices, type StaffMember } from "@/lib/staff-api"
import { ServicePicker } from "@/pages/app/ServicePicker"

interface StaffServicesDialogProps {
  member: StaffMember
  services: Service[]
}

/** "Services" button of a staff row: choose which services this person offers. */
export function StaffServicesDialog({ member, services }: StaffServicesDialogProps) {
  const [open, setOpen] = useState(false)

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="outline" size="sm" aria-label={`Services of ${member.name}`}>
          Services
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader className="pr-8">
          <DialogTitle className="wrap-anywhere">{member.name}</DialogTitle>
          <DialogDescription>Choose the services customers can book with this person.</DialogDescription>
        </DialogHeader>
        {/* Closing unmounts the form, so unsaved choices are dropped. */}
        <StaffServicesForm member={member} services={services} onSaved={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  )
}

function StaffServicesForm({ member, services, onSaved }: StaffServicesDialogProps & { onSaved: () => void }) {
  const { revalidate } = useRevalidator()
  const [serviceIds, setServiceIds] = useState(member.serviceIds)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<string>()

  async function save() {
    setPending(true)
    setError(undefined)
    try {
      await setStaffServices(member.id, serviceIds)
    } catch (cause) {
      setError(errorMessage(cause))
      setPending(false)
      return
    }
    toast.success("Services saved", { description: member.name })
    onSaved()
    void revalidate()
  }

  function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    void save()
  }

  return (
    <form onSubmit={onSubmit} className="grid gap-6">
      <FormAlert message={error} />
      <ServicePicker services={services} value={serviceIds} onChange={setServiceIds} />
      <DialogFooter>
        <DialogClose asChild>
          <Button type="button" variant="outline">
            {services.length > 0 ? "Cancel" : "Close"}
          </Button>
        </DialogClose>
        {services.length > 0 ? (
          <SubmitButton pending={pending} className="sm:w-auto">Save services</SubmitButton>
        ) : null}
      </DialogFooter>
    </form>
  )
}
