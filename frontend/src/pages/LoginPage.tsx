import { useForm } from "react-hook-form"
import { zodResolver } from "@hookform/resolvers/zod"
import { z } from "zod"
import { Link, useNavigate, useSearchParams } from "react-router"
import { FormAlert, SubmitButton, TextField } from "@/components/form-field"
import { AuthLayout } from "@/layouts/AuthLayout"
import { login } from "@/lib/auth-api"
import { problemOf, showServerErrors } from "@/lib/problem"
import { afterLoginPath, setAccessToken } from "@/lib/session"

// Presence only, like the backend: format rules here would hint at the password rules.
const loginSchema = z.object({
  email: z.string().trim().min(1, "Enter your email address."),
  password: z.string().min(1, "Enter your password."),
})

const FIELDS = ["email", "password"] as const

/** One message for unknown email and wrong password, so it doesn't reveal which accounts exist. */
const WRONG_CREDENTIALS = "Email or password is incorrect. Check them and try again."

export function LoginPage() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  })

  async function onSubmit(values: z.output<typeof loginSchema>) {
    try {
      const { accessToken } = await login(values.email, values.password)
      setAccessToken(accessToken)
    } catch (error) {
      if (problemOf(error)?.status === 401) {
        setError("root.server", { type: "server", message: WRONG_CREDENTIALS })
      } else {
        showServerErrors(error, setError, FIELDS)
      }
      return
    }
    await navigate(afterLoginPath(searchParams.get("next")), { replace: true })
  }

  return (
    <AuthLayout
      title="Log in"
      description="Log in to manage your business and its bookings."
      footer={
        <>
          No account yet?{" "}
          <Link to="/register" className="font-medium text-primary hover:underline">
            Register your business
          </Link>
        </>
      }
    >
      <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-4">
        <FormAlert message={errors.root?.server?.message} />
        <TextField
          label="Email"
          type="email"
          autoComplete="email"
          autoFocus
          error={errors.email?.message}
          {...register("email")}
        />
        <TextField
          label="Password"
          type="password"
          autoComplete="current-password"
          error={errors.password?.message}
          {...register("password")}
        />
        <SubmitButton pending={isSubmitting}>Log in</SubmitButton>
      </form>
    </AuthLayout>
  )
}
