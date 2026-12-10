import { redirect, type MiddlewareFunction } from "react-router"

/**
 * The access token, kept in memory only — never in localStorage or sessionStorage (ADR-004).
 * A page reload loses it; until CF-33 restores the session from the refresh cookie, a reload
 * means logging in again.
 *
 * A plain module instead of React state, because the axios interceptor and the route middleware
 * run outside React and both need it.
 */
let accessToken: string | null = null

export function getAccessToken(): string | null {
  return accessToken
}

export function setAccessToken(token: string): void {
  accessToken = token
}

export function clearSession(): void {
  accessToken = null
}

/**
 * Route middleware for `/app`: without a token, redirect to `/login?next=<current path>`.
 * Middleware runs before any loader of the route and its children, so no child loader can call
 * the API without a token.
 */
export const requireSession: MiddlewareFunction = ({ request }) => {
  if (accessToken === null) {
    const { pathname, search } = new URL(request.url)
    throw redirect(`/login?next=${encodeURIComponent(pathname + search)}`)
  }
}

/**
 * Where to go after logging in. Only paths inside the admin app are accepted, so a crafted
 * link like `/login?next=https://evil.example` cannot send the user to another site.
 */
export function afterLoginPath(next: string | null): string {
  return next !== null && /^\/app(?:[/?#]|$)/.test(next) ? next : "/app"
}
