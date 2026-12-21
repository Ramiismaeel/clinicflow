# Design guidelines

ClinicFlow follows its own design system. This page summarizes the rules that matter while
building the MVP. The theme CSS variables in `frontend/` (set up in CF-8) are the source of
truth for exact values; this page explains how to use them.

Two surfaces:

- **Admin app** (owners) — desktop-first.
- **Public booking page** `/b/{slug}` (customers) — mobile-first.

## Color

- **Clinic Blue `#0D5BB7`** is the primary color: buttons, links, focus, selected navigation.
- **Flow Teal `#33BFC9`** is the accent: live indicators, the calendar's now-line, rare
  highlights. It is too light for text; use teal-700 `#136F80` when teal text is needed.
- Neutrals are cool, blue-tinted slate. App background `#F5F7FA`, cards white.
- Semantic colors: green success, amber warning, red destructive.
- Use the semantic tokens (`bg-primary`, `text-muted-foreground`, `border` …), never raw hex
  values in components.
- The logo gradients are for logo-scale moments only, never behind text or on buttons.

## Typography

- **Outfit** for headings, large times and prices; **Figtree** for UI and body text;
  **JetBrains Mono** only for booking references and IDs.
- Body text 14px in the admin app, 16px on the booking page (16px inputs on mobile prevent
  zoom).
- Tabular numerals for times, prices and counts.

## Spacing, radii, surfaces

- 4px spacing grid. Cards pad 20px; page gutter 28px (admin), 40px (booking desktop),
  18px (mobile).
- Radii: 8 navigation items, 10 buttons and inputs, 14 cards, 20 dialogs, full for time slots,
  avatars and badges. No square corners.
- Cards: white, 1px border, extra-small shadow. Interactive cards lift 1px on hover; a selected
  card gets a 2px ring, not a thicker border. No colored side stripes.
- Shadows are low and navy-tinted, never black.
- Blur only for the sticky top bar, the mobile bottom bar and the dialog overlay.

## States

- Hover: fills one shade darker, neutral surfaces go to `muted`.
- Press: scale 0.97 (buttons), 0.95 (time slots).
- Focus: a 3px soft ring in the `ring` color, never the browser default.
- Disabled: 45% opacity. Unavailable time slots are dashed and struck through.

## Motion

- Enter: long ease-out `cubic-bezier(.22,1,.36,1)`. Spring `cubic-bezier(.34,1.56,.64,1)` only
  for selection pops (slot, day, service, confirmation check).
- Durations: 140ms hover/press, 200ms menus/tooltips, 320ms dialogs and step changes,
  480ms page enter and success.
- Booking steps slide 24px in the direction of travel. Dialogs scale in from 0.96 and become
  bottom sheets on mobile.
- Respect `prefers-reduced-motion`.

## Icons

- Lucide (`lucide-react`), outline, 2px stroke. Sizes 14 (meta), 16 (default), 18 (navigation,
  alerts, toasts), 20–24 (feature tiles).
- No emoji, no unicode symbols as icons.

## Layout

- Admin: 248px sidebar, 60px sticky top bar, content max 1280px.
- Booking: content max 1040px with a 340px sticky summary; on mobile one column with a sticky
  call-to-action bar.

## Admin pages

Built in CF-25; new admin pages reuse these pieces:

- `AppLayout` is the shell: sidebar with business, navigation and user. Below 768px the sidebar
  becomes a top bar with the navigation under it.
- `AdminPage` gives each page its sticky top bar: title, one-line description, main action on
  the right.
- Lists are a `Table` inside a `Card`. They show a skeleton on the first load, an `EmptyState`
  when there is nothing yet (its button then replaces the one in the top bar) and `LoadError`
  with "Try again" when loading fails. After a change the old list stays until the new one is
  there.
- Adding and editing happens in a `Dialog`. Errors stay inside the dialog; success closes it and
  shows a toast (`toast` from `sonner`).
- Larger editors get their own page instead, like working hours (CF-26,
  `/app/staff/:id/hours`): a back link above the content, "Save" in a bar that sticks to the
  bottom of the screen, and "Leave without saving?" when leaving with unsaved changes.
- Working hours: one row per day with a "working" `Switch`, quarter-hour times in `NativeSelect`
  (a window ends by 23:45) and the business time zone above the week ("Times in Europe/Berlin").

## Auth pages

The design files have no login or register screen. They are built from existing pieces only
(CF-24):

- Centered card on the app background (`AuthLayout`): wordmark above, the link to the other
  auth page below. Width about 400px (login) and 440px (register).
- Labels above fields; a hint or an inline error under each field (`Field` / `TextField`).
  Server validation errors appear at the field they belong to; anything else (wrong password,
  network) in one destructive `Alert` above the fields.
- Register groups its fields in two sections, "Your business" and "Your account". The slug
  field ("Booking page link") shows the start of the URL inside the field and its live
  availability under it. Never put "address" in a label that is not a postal address: Chrome
  autofills such fields with a street address.
- Long option lists (time zones) use a native `<select>` styled like `Input`.
- One full-width primary button named for the outcome: "Log in", "Create business".

## Writing

- Calm, competent front-desk voice. Short, plain sentences: what happened and what's next.
- Sentence case everywhere ("New appointment", "Confirm booking").
- Buttons are verbs naming the outcome ("Confirm booking", "Cancel booking"), not
  "OK" / "Submit".
- Errors say how to fix the problem. Empty states point to one next action.
- Confirmations are brief: "You're booked". No exclamation marks, no emoji.
- The business speaks as "we" on its booking page; ClinicFlow stays in the background
  ("Booking by ClinicFlow").

## Formats

- Times in 24h `10:30`, ranges with an en dash `10:30 – 11:15`, durations `45 min`,
  from an hour `1 h 30 min`.
- Prices in euros, `€45.50`, everywhere: the database stores only an amount, no currency.
- Short dates `Tue 1 Dec`.
- All times are shown in the **business** timezone (ADR-003).

## Differences from the design files (MVP)

The design files show more than the MVP builds. For now:

- **No tenant brand color.** The booking page uses Clinic Blue; the design's "tenant" button
  variant maps to the default primary button.
- **Statuses are only `CONFIRMED` and `CANCELLED`.** No check-in, no-show or "awaiting
  confirmation".
- **Phone is optional** on the booking form, even where design copy asks for a mobile number.
- The public page lives at `/b/{slug}`, not at a subdomain.
- **Booking flow without "Any available" and without availability dots** on the date strip:
  the API answers per specialist and per day. Taken times are left out instead of struck
  through. The booking header shows only the business name (no address or opening hours).
  On mobile the summary is hidden; the sticky bar holds the next step's button, and the details
  step shows the summary as a card above the form.
- **Booking details and confirmation:** no notes field and no reminder checkbox. The
  confirmation has no booking reference and promises no email (none is sent in the MVP); "Add to
  calendar" downloads an `.ics` file.
- Not built: customer "my bookings", rescheduling, staff views, platform admin
  (see [decisions.md](decisions.md)).
