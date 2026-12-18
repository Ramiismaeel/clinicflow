import { apiClient } from "@/lib/api"

/** The logged-in user and their business (`GET /api/me`). */
export interface Me {
  id: string
  email: string
  role: "OWNER"
  tenant: { id: string; name: string; slug: string; timezone: string }
}

export async function getMe(): Promise<Me> {
  const { data } = await apiClient.get<Me>("/me")
  return data
}
