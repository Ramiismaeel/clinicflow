import { useId } from "react"
import { Checkbox } from "@/components/ui/checkbox"
import { formatDuration } from "@/lib/format"
import type { Service } from "@/lib/services-api"

interface ServicePickerProps {
  services: Service[]
  /** Ids of the chosen services. */
  value: string[]
  onChange: (serviceIds: string[]) => void
}

/**
 * Checkbox list for the services a staff member offers. Inactive services are listed too: saving
 * replaces the whole set, so a hidden one would stay assigned without the owner seeing it.
 */
export function ServicePicker({ services, value, onChange }: ServicePickerProps) {
  const id = useId()

  function toggle(serviceId: string, checked: boolean) {
    onChange(checked ? [...value, serviceId] : value.filter((other) => other !== serviceId))
  }

  return (
    <fieldset className="min-w-0">
      <legend className="mb-1.5 text-sm leading-none font-medium">Services</legend>
      {services.length === 0 ? (
        <p className="text-sm text-muted-foreground">
          You have no services yet. Add them on the Services page, then choose them here.
        </p>
      ) : (
        <ul className="max-h-64 divide-y overflow-y-auto rounded-lg border">
          {services.map((service) => (
            <li key={service.id}>
              <label
                htmlFor={`${id}-${service.id}`}
                className="flex cursor-pointer items-start gap-2.5 px-3 py-2.5 text-sm transition-colors hover:bg-muted"
              >
                <Checkbox
                  id={`${id}-${service.id}`}
                  checked={value.includes(service.id)}
                  onCheckedChange={(checked) => toggle(service.id, checked === true)}
                />
                <span className="min-w-0 flex-1 wrap-anywhere">{service.name}</span>
                <span className="shrink-0 text-xs leading-5 text-muted-foreground tabular-nums">
                  {service.active ? formatDuration(service.durationMinutes) : "Inactive"}
                </span>
              </label>
            </li>
          ))}
        </ul>
      )}
    </fieldset>
  )
}
