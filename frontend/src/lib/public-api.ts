import { apiClient } from "@/lib/api"

// The public booking page's API (CF-22): no login, the slug in the path names the business.
// Unknown slugs and unknown or inactive ids answer 404.

export interface PublicBusiness {
  name: string
  slug: string
  /** IANA zone; all dates and times on the booking page are in this zone. */
  timezone: string
}

export interface PublicService {
  id: string
  name: string
  description: string | null
  durationMinutes: number
  /** In cents; `null` means no price is shown. */
  priceCents: number | null
}

export interface PublicStaff {
  id: string
  name: string
  title: string | null
}

const base = (slug: string) => `/public/${encodeURIComponent(slug)}`

export async function getBusiness(slug: string): Promise<PublicBusiness> {
  const { data } = await apiClient.get<PublicBusiness>(base(slug))
  return data
}

/** Active services, sorted by name. */
export async function listServices(slug: string): Promise<PublicService[]> {
  const { data } = await apiClient.get<PublicService[]>(`${base(slug)}/services`)
  return data
}

/** Active staff members who offer the service. */
export async function listStaffFor(slug: string, serviceId: string): Promise<PublicStaff[]> {
  const { data } = await apiClient.get<PublicStaff[]>(`${base(slug)}/services/${serviceId}/staff`)
  return data
}

/**
 * Free start times on `date` (`YYYY-MM-DD`, a day in the business's zone), ascending, as ISO
 * date-times. Empty when the day is fully booked, a day off, in the past or too far ahead.
 */
export async function getFreeSlots(slug: string, serviceId: string, staffId: string, date: string): Promise<string[]> {
  const { data } = await apiClient.get<{ slots: string[] }>(`${base(slug)}/availability`, {
    params: { serviceId, staffId, date },
  })
  return data.slots
}

export interface NewBooking {
  serviceId: string
  staffId: string
  /** A start time exactly as `getFreeSlots` sent it. */
  startAt: string
  customer: { name: string; email: string; phone: string }
}

/** The answer to a new booking: what the customer chose, nothing else (no id). */
export interface BookingConfirmation {
  serviceName: string
  staffName: string
  /** ISO date-time with the business's offset */
  startAt: string
  endAt: string
  /** The business's IANA zone */
  timezone: string
  customerName: string
}

/**
 * The backend's 422 for a start that is no longer bookable, e.g. the notice period ran out
 * (`BookingService.SLOT_NOT_BOOKABLE`). Like a 409, the customer has to pick another time.
 */
export const SLOT_NOT_BOOKABLE = "This time cannot be booked. Please pick one of the available times."

/**
 * Books a free time. 409 if someone else just booked it, 422 if it can't be booked (any more),
 * 400 with field errors (`customer.email`, …) for invalid details.
 */
export async function createBooking(slug: string, booking: NewBooking): Promise<BookingConfirmation> {
  const { data } = await apiClient.post<BookingConfirmation>(`${base(slug)}/bookings`, booking)
  return data
}
