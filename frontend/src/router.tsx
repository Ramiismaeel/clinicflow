import { createBrowserRouter, Navigate } from "react-router"
import { NotFoundPage } from "@/pages/NotFoundPage"
import { RouteErrorPage } from "@/pages/RouteErrorPage"
import { AppLayout } from "@/layouts/AppLayout"
import { HomePage } from "@/pages/HomePage"
import { BookingsPage } from "@/pages/app/BookingsPage"
import { ServicesPage } from "@/pages/app/ServicesPage"
import { SettingsPage } from "@/pages/app/SettingsPage"
import { StaffPage } from "@/pages/app/StaffPage"
import { WorkingHoursPage } from "@/pages/app/WorkingHoursPage"
import { LoginPage } from "@/pages/LoginPage"
import { RegisterPage } from "@/pages/RegisterPage"
import { BookingPage } from "@/pages/booking/BookingPage"
import {
  appLoader,
  appShouldRevalidate,
  bookingLoader,
  bookingShouldRevalidate,
  bookingsLoader,
  bookingsShouldRevalidate,
  servicesLoader,
  staffLoader,
  workingHoursLoader,
} from "@/lib/loaders"
import { requireSession } from "@/lib/session"

export const router = createBrowserRouter([
  {
    errorElement: <RouteErrorPage />,
    children: [
      { path: "/", element: <HomePage /> },
      { path: "login", element: <LoginPage /> },
      { path: "register", element: <RegisterPage /> },
      { path: "b/:slug", loader: bookingLoader, shouldRevalidate: bookingShouldRevalidate, element: <BookingPage /> },
      {
        path: "app",
        // Pages below read the business (e.g. its time zone) with useRouteLoaderData("app").
        id: "app",
        // Without an access token: redirect to /login before any /app loader runs.
        middleware: [requireSession],
        loader: appLoader,
        shouldRevalidate: appShouldRevalidate,
        element: <AppLayout />,
        children: [
          { index: true, element: <Navigate to="/app/bookings" replace /> },
          { path: "bookings", loader: bookingsLoader, shouldRevalidate: bookingsShouldRevalidate, element: <BookingsPage /> },
          { path: "services", loader: servicesLoader, element: <ServicesPage /> },
          { path: "staff", loader: staffLoader, element: <StaffPage /> },
          { path: "staff/:staffId/hours", loader: workingHoursLoader, element: <WorkingHoursPage /> },
          { path: "settings", element: <SettingsPage /> },
        ],
      },
      { path: "*", element: <NotFoundPage /> },
    ],
  },
])
