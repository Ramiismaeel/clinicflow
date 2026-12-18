import { apiClient } from "@/lib/api"

export interface Service {
  id: string
  name: string
  description: string | null
  durationMinutes: number
  /** In cents; `null` means the business shows no price. */
  priceCents: number | null
  active: boolean
}

export interface CreateServiceRequest {
  name: string
  description: string
  durationMinutes: number
  priceCents: number | null
}

/** The 409 message of `POST /api/services` (backend `ServiceOfferingService.NAME_TAKEN`). */
export const SERVICE_NAME_TAKEN = "A service with this name already exists."

/** All services of the business, active and inactive, sorted by name. */
export async function listServices(): Promise<Service[]> {
  const { data } = await apiClient.get<Service[]>("/services")
  return data
}

export async function createService(request: CreateServiceRequest): Promise<Service> {
  const { data } = await apiClient.post<Service>("/services", request)
  return data
}
