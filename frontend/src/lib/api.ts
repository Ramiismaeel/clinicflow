import axios, { isAxiosError } from "axios"
import { clearSession, getAccessToken } from "@/lib/session"

export const apiClient = axios.create({
  baseURL: "/api",
  withCredentials: true,
})

apiClient.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token !== null) {
    config.headers.set("Authorization", `Bearer ${token}`)
  }
  return config
})

let onUnauthorized: () => void = () => {}

/** Called once from `main.tsx`; the handler sends the user to the login page. */
export function setUnauthorizedHandler(handler: () => void): void {
  onUnauthorized = handler
}

// A 401 outside /auth means the token expired or is invalid: drop it and go to the login page.
// A 401 from /auth/login is a wrong password and is handled by the login form.
apiClient.interceptors.response.use(undefined, (error: unknown) => {
  if (isAxiosError(error) && error.response?.status === 401 && !error.config?.url?.startsWith("/auth/")) {
    clearSession()
    onUnauthorized()
  }
  return Promise.reject(error)
})
