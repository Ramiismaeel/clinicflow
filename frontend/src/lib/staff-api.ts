import { apiClient } from "@/lib/api"

export interface StaffMember {
  id: string
  name: string
  title: string | null
  active: boolean
  serviceIds: string[]
}

export interface CreateStaffRequest {
  name: string
  title: string
}

export async function listStaff(): Promise<StaffMember[]> {
  const { data } = await apiClient.get<StaffMember[]>("/staff")
  return data
}

/** A new staff member offers no services yet; see `setStaffServices`. */
export async function createStaff(request: CreateStaffRequest): Promise<StaffMember> {
  const { data } = await apiClient.post<StaffMember>("/staff", request)
  return data
}

/** Replaces the whole set of services, so always send every service the person offers. */
export async function setStaffServices(staffId: string, serviceIds: string[]): Promise<StaffMember> {
  const { data } = await apiClient.put<StaffMember>(`/staff/${staffId}/services`, { serviceIds })
  return data
}

/** Also returns inactive staff members; 404 for an unknown id. */
export async function getStaffMember(staffId: string): Promise<StaffMember> {
  const { data } = await apiClient.get<StaffMember>(`/staff/${staffId}`)
  return data
}
