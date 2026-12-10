import { StrictMode } from "react"
import { createRoot } from "react-dom/client"
import { RouterProvider } from "react-router/dom"
import { router } from "@/router"
import { setUnauthorizedHandler } from "@/lib/api"
import "./index.css"

// An API call answered 401 (token expired or invalid): back to the login page, then return here.
setUnauthorizedHandler(() => {
  const { pathname, search } = router.state.location
  void router.navigate(`/login?next=${encodeURIComponent(pathname + search)}`, { replace: true })
})

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
)
