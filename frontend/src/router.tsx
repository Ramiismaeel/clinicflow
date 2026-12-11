import { createBrowserRouter } from "react-router"
import { NotFoundPage } from "@/pages/NotFoundPage"
import { RouteErrorPage } from "@/pages/RouteErrorPage"
import { AppLayout } from "@/layouts/AppLayout"
import { HomePage } from "@/pages/HomePage"
import { DashboardPage } from "@/pages/app/DashboardPage"
import { LoginPage } from "@/pages/LoginPage"
import { RegisterPage } from "@/pages/RegisterPage"
import { PublicBookingPage } from "@/pages/PublicBookingPage"
import { requireSession } from "@/lib/session"

export const router = createBrowserRouter([
  {
    errorElement: <RouteErrorPage />,
    children: [
      { path: "/", element: <HomePage /> },
      { path: "login", element: <LoginPage /> },
      { path: "register", element: <RegisterPage /> },
      { path: "b/:slug", element: <PublicBookingPage /> },
      {
        path: "app",
        // Without an access token: redirect to /login before any /app loader runs.
        middleware: [requireSession],
        element: <AppLayout />,
        children: [
          { index: true, element: <DashboardPage /> },
        ],
      },
      { path: "*", element: <NotFoundPage /> },
    ],
  },
])
