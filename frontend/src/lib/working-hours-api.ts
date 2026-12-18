import { apiClient } from "@/lib/api"

/**
 * One working window as the API sends and expects it. `dayOfWeek` is 1 (Monday) to 7 (Sunday);
 * times are `HH:mm`, local time in the business's time zone.
 */
export interface TimeWindow {
  dayOfWeek: number
  start: string
  end: string
}

/** The week, sorted by day and start time. */
export async function getWorkingHours(staffId: string): Promise<TimeWindow[]> {
  const { data } = await apiClient.get<{ windows: TimeWindow[] }>(`/staff/${staffId}/working-hours`)
  return data.windows
}

/** Replaces the whole week; an empty list means the person doesn't work at all. */
export async function setWorkingHours(staffId: string, windows: TimeWindow[]): Promise<TimeWindow[]> {
  const { data } = await apiClient.put<{ windows: TimeWindow[] }>(`/staff/${staffId}/working-hours`, { windows })
  return data.windows
}
