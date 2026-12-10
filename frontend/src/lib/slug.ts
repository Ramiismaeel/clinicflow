/** Same rules as the backend's `SlugPolicy`: 3–50 lowercase letters, digits and single hyphens. */
export const SLUG_PATTERN = /^[a-z0-9]+(-[a-z0-9]+)*$/
export const SLUG_MIN_LENGTH = 3
export const SLUG_MAX_LENGTH = 50
/** Same text as the backend's `@ValidSlug` message. */
export const SLUG_RULES_MESSAGE = "Use 3 to 50 lowercase letters, numbers and single hyphens."

export function isValidSlug(slug: string): boolean {
  return slug.length >= SLUG_MIN_LENGTH && slug.length <= SLUG_MAX_LENGTH && SLUG_PATTERN.test(slug)
}

/**
 * A slug suggestion for a business name: "Anna's Hair & Beauty" → "annas-hair-beauty",
 * "Café Zoë" → "cafe-zoe". Accents are dropped, spaces become hyphens, other characters are
 * removed. May be shorter than the minimum (or empty); the form then asks for a longer one.
 */
export function suggestSlug(businessName: string): string {
  return businessName
    .normalize("NFKD")
    .replace(/[̀-ͯ]/g, "")
    .toLowerCase()
    .replace(/\s+/g, "-")
    .replace(/[^a-z0-9-]/g, "")
    .replace(/-{2,}/g, "-")
    .replace(/^-|-$/g, "")
    .slice(0, SLUG_MAX_LENGTH)
    .replace(/-$/, "")
}
