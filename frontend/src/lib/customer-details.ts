import { z } from "zod"

// Mirrors the backend's CustomerDetails so most mistakes show before a round trip; the server
// still decides (its errors are shown at the same fields).
export const detailsSchema = z.object({
  customer: z.object({
    name: z.string().trim().min(1, "Enter your name.").max(100, "Use at most 100 characters."),
    email: z
      .string()
      .trim()
      .min(1, "Enter your email address.")
      .max(254, "Use at most 254 characters.")
      .pipe(z.email("Enter a valid email address, like name@example.com.")),
    phone: z.string().trim().max(30, "Use at most 30 characters."),
  }),
})

export type DetailsValues = z.output<typeof detailsSchema>

/** What the customer typed; kept by the page while they go back to change the time. */
export type CustomerDraft = z.input<typeof detailsSchema>["customer"]

export const EMPTY_DRAFT: CustomerDraft = { name: "", email: "", phone: "" }

/** Shown on step 3 after a 409 (CF-28). */
export const SLOT_TAKEN = "This time was just taken. Please pick another time."
