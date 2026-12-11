import { apiClient } from "@/lib/api"

export interface RegisterRequest {
  businessName: string
  slug: string
  timezone: string
  email: string
  password: string
}

/** Register already logs the owner in: its response carries the access token. */
export interface RegisterResponse {
  tenant: { id: string; name: string; slug: string; timezone: string }
  owner: { id: string; email: string; role: "OWNER" }
  accessToken: string
  expiresIn: number
}

export interface AccessTokenResponse {
  accessToken: string
  expiresIn: number
}

/**
 * The two 409 messages of `POST /api/auth/register` (backend `RegistrationService.EMAIL_TAKEN`
 * and `TenantService.SLUG_NOT_AVAILABLE`). A 409 has no field, so the form matches the message
 * to show it at the right field; an unknown message falls back to the form-level alert.
 */
export const EMAIL_TAKEN = "An account with this email already exists."
export const SLUG_NOT_AVAILABLE = "This address is not available. Please choose another one."

export async function registerBusiness(request: RegisterRequest): Promise<RegisterResponse> {
  const { data } = await apiClient.post<RegisterResponse>("/auth/register", request)
  return data
}

export async function login(email: string, password: string): Promise<AccessTokenResponse> {
  const { data } = await apiClient.post<AccessTokenResponse>("/auth/login", { email, password })
  return data
}

/** `false` for taken and reserved slugs. Call only with a valid slug (`isValidSlug`), else 400. */
export async function isSlugAvailable(slug: string, signal?: AbortSignal): Promise<boolean> {
  const { data } = await apiClient.get<{ available: boolean }>("/slugs/availability", { params: { slug }, signal })
  return data.available
}
