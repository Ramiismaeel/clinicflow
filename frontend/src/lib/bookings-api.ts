import { apiClient } from "@/lib/api"

export type BookingStatus = "CONFIRMED" | "CANCELLED"

/** A booking as its owner sees it (`BookingResponse`); contains the customer's contact data. */
export interface Booking {
  id: string
  /** ISO date-time with the business's offset */
  startAt: string
  endAt: string
  status: BookingStatus
  serviceName: string
  staffName: string
  customerName: string
  customerEmail: string
  customerPhone: string | null
}

/** Spring's `PagedModel`; `page.number` counts from 0. */
export interface Paged<T> {
  content: T[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

export interface BookingQuery {
  /** Days in the business's time zone, both included. Left out: today and the 7 days after it. */
  from?: string
  to?: string
  staffId?: string
  /** Counts from 0. */
  page?: number
  size?: number
}

/** Earliest first. 400 for a reversed or too long period (at most 62 days). */
export async function listBookings(query: BookingQuery): Promise<Paged<Booking>> {
  const { data } = await apiClient.get<Paged<Booking>>("/bookings", { params: query })
  return data
}
