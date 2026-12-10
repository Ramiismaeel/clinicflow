import { useMemo, useState, type ChangeEvent, type ReactNode } from "react"
import { useForm, useWatch } from "react-hook-form"
import { zodResolver } from "@hookform/resolvers/zod"
import { z } from "zod"
import { Link, useNavigate } from "react-router"
import { CircleCheck, LoaderCircle } from "lucide-react"
import { Field, FormAlert, SubmitButton, TextField } from "@/components/form-field"
import { NativeSelect } from "@/components/ui/native-select"
import { PrefixInput } from "@/components/ui/prefix-input"
import { useSlugAvailability, type SlugAvailability } from "@/hooks/use-slug-availability"
import { AuthLayout } from "@/layouts/AuthLayout"
import { EMAIL_TAKEN, registerBusiness, SLUG_NOT_AVAILABLE } from "@/lib/auth-api"
import { problemOf, showServerErrors } from "@/lib/problem"
import { setAccessToken } from "@/lib/session"
import { isValidSlug, SLUG_RULES_MESSAGE, suggestSlug } from "@/lib/slug"
import { browserTimeZone, timeZoneLabel, timeZoneOptions } from "@/lib/timezone"

// Mirrors the backend's RegisterRequest so most mistakes show before a round trip; the server
// still decides (its errors are shown at the same fields).
const registerSchema = z.object({
  businessName: z.string().trim().min(1, "Enter your business name.").max(100, "Use at most 100 characters."),
  slug: z.string().refine(isValidSlug, SLUG_RULES_MESSAGE),
  timezone: z.string().min(1, "Choose a time zone."),
  email: z
    .string()
    .trim()
    .min(1, "Enter your email address.")
    .max(254, "Use at most 254 characters.")
    .pipe(z.email("Enter a valid email address.")),
  password: z
    .string()
    // Counted like the backend: characters (code points), and at most 72 bytes for BCrypt.
    .refine((value) => [...value].length >= 8, "Use at least 8 characters.")
    .refine((value) => new TextEncoder().encode(value).length <= 72, "This password is too long."),
})

type RegisterValues = z.output<typeof registerSchema>

const FIELDS = ["businessName", "slug", "timezone", "email", "password"] as const

/** Shown for a taken or reserved slug, from the live check or a 409 (backend: SLUG_NOT_AVAILABLE). */
const SLUG_TAKEN = "This link isn't available. Choose another one."

export function RegisterPage() {
  const navigate = useNavigate()
  const timeZones = useMemo(() => timeZoneOptions(), [])
  // The slug follows the business name until the owner edits it; clearing it resumes suggestions.
  const [slugEdited, setSlugEdited] = useState(false)

  const {
    register,
    control,
    handleSubmit,
    setError,
    setFocus,
    setValue,
    formState: { errors, isSubmitting, isSubmitted },
  } = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: { businessName: "", slug: "", timezone: browserTimeZone(), email: "", password: "" },
  })

  const slug = useWatch({ control, name: "slug" })
  const availability = useSlugAvailability(slug)
  const slugError = errors.slug?.message ?? (availability === "taken" ? SLUG_TAKEN : undefined)

  async function onSubmit(values: RegisterValues) {
    if (availability === "taken") {
      setFocus("slug")
      return
    }
    try {
      const { accessToken } = await registerBusiness(values)
      setAccessToken(accessToken)
    } catch (error) {
      const problem = problemOf(error)
      if (problem?.status === 409 && problem.detail === EMAIL_TAKEN) {
        setError("email", { type: "server", message: EMAIL_TAKEN }, { shouldFocus: true })
      } else if (problem?.status === 409 && problem.detail === SLUG_NOT_AVAILABLE) {
        setError("slug", { type: "server", message: SLUG_TAKEN }, { shouldFocus: true })
      } else {
        showServerErrors(error, setError, FIELDS)
      }
      return
    }
    await navigate("/app", { replace: true })
  }

  return (
    <AuthLayout
      title="Register your business"
      description="Create your business and its online booking page."
      width="md"
      footer={
        <>
          Already have an account?{" "}
          <Link to="/login" className="font-medium text-primary hover:underline">
            Log in
          </Link>
        </>
      }
    >
      <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-6">
        <FormAlert message={errors.root?.server?.message} />

        <FormSection legend="Your business">
          {/* No autoComplete="organization": Chrome then treats the form as a postal address form. */}
          <TextField
            label="Business name"
            autoComplete="off"
            autoFocus
            error={errors.businessName?.message}
            {...register("businessName", {
              onChange: (event: ChangeEvent<HTMLInputElement>) => {
                if (!slugEdited) {
                  setValue("slug", suggestSlug(event.target.value), { shouldValidate: isSubmitted })
                }
              },
            })}
          />
          {/* "Link", not "address": Chrome autofills fields labelled "address" with a street address. */}
          <Field label="Booking page link" error={slugError} hint={<SlugStatus availability={availability} />}>
            {(controlProps) => (
              <PrefixInput
                prefix={`${window.location.host}/b/`}
                placeholder="your-business"
                autoComplete="off"
                autoCapitalize="none"
                spellCheck={false}
                {...controlProps}
                {...register("slug", {
                  onChange: (event: ChangeEvent<HTMLInputElement>) => setSlugEdited(event.target.value !== ""),
                })}
              />
            )}
          </Field>
          <Field
            label="Time zone"
            hint="Opening hours and bookings use this time zone."
            error={errors.timezone?.message}
          >
            {(controlProps) => (
              <NativeSelect {...controlProps} {...register("timezone")}>
                {timeZones.map((zone) => (
                  <option key={zone} value={zone}>
                    {timeZoneLabel(zone)}
                  </option>
                ))}
              </NativeSelect>
            )}
          </Field>
        </FormSection>

        <FormSection legend="Your account">
          <TextField
            label="Email"
            type="email"
            autoComplete="email"
            error={errors.email?.message}
            {...register("email")}
          />
          <TextField
            label="Password"
            type="password"
            autoComplete="new-password"
            hint="At least 8 characters."
            error={errors.password?.message}
            {...register("password")}
          />
        </FormSection>

        <SubmitButton pending={isSubmitting}>Create business</SubmitButton>
      </form>
    </AuthLayout>
  )
}

function FormSection({ legend, children }: { legend: string; children: ReactNode }) {
  return (
    <fieldset className="grid gap-4">
      <legend className="mb-3 font-display text-sm font-semibold">{legend}</legend>
      {children}
    </fieldset>
  )
}

/** Under the link field: whether the link is still free, otherwise what it may contain. */
function SlugStatus({ availability }: { availability: SlugAvailability }) {
  return (
    <span role="status" className="flex items-center gap-1">
      {availability === "checking" ? (
        <>
          <LoaderCircle aria-hidden className="size-3.5 shrink-0 animate-spin" />
          Checking availability…
        </>
      ) : availability === "available" ? (
        <>
          <CircleCheck aria-hidden className="size-3.5 shrink-0 text-success" />
          <span className="font-medium text-success">This link is available.</span>
        </>
      ) : (
        "Your customers book here. Lowercase letters, numbers and hyphens."
      )}
    </span>
  )
}
