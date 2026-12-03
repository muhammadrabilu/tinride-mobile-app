# Design system (Tin Ride spec, pages 1–2)

## What's new
- Tin Ride colours (yellow #FFC400, ink #111111, card fill, line, badges) replace the template's green.
- Plus Jakarta Sans everywhere (phone and desktop admin).
- Shared components built to the spec's sizes: buttons (primary with yellow glow, dark, outline, disabled, small),
  back button, inputs with the label above, +234 phone field, chips, badges, toggle, cards, headers, list rows.
- Restyled: splash, Login, code entry, Update required, toasts, Profile; new role homes.
- Android launcher placeholder is now an ink circle on yellow.

## What it touches
- `shared/.../ui/theme/`, `shared/.../ui/component/`, every phone screen, the desktop admin app's colours and font
- No server changes. The phone number sent to `POST /auth/login` is now always `+234` + 10 digits

## Setup
- Debug builds on Android and iOS; desktop admin with `./gradlew :adminDesktop:run`

## Login and code
Covered by `docs/qa/start-and-home-screens.md` (Welcome, Login, Verify rebuilt from their SVGs).

## Look and feel
| # | Steps | Expected |
|---|-------|----------|
| 1 | Check any screen's text | Plus Jakarta Sans, mostly bold; no system font |
| 2 | Trigger a toast | Ink rounded toast with white text (red for errors) |
| 3 | Force update (server minBuild above this build) | Yellow circle with ink icon, "Update Tin Ride", yellow "Update now" |
| 4 | Open Profile, tap Log out | White dialog; "Log out" in red |
| 5 | Desktop admin | Yellow/ink colours and Plus Jakarta Sans; "Tin Ride Admin" on login |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
| Desktop  |        |      |        |
