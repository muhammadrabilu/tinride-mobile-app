# QA: Preview mode (no backend)

## What's new
Debug builds run in preview mode (`Constance.PREVIEW_MODE`) while there is no backend: login takes any code, and a
"Screens" tab on the right edge opens a menu of every screen with a role switcher (Passenger, Driver, Park, Admin).
Release builds are unaffected. Set `OFFLINE_PREVIEW = false` in `Constance.kt` to test the real login against staging.

## What it touches
`Constance` (flag), `AuthRepository` (send code, sign up and verify succeed locally), `App` (ignores server sign-outs,
shows the Screens tab), `ScreenBrowser` (new), `AppNavigation` (route).

## Setup
Debug build on a phone or emulator, fresh install (or clear app data).

## Steps
1. Open the app. **Expected:** Welcome, with a "Screens" tab on the right edge.
2. Swipe Get started, pick Driver on Login, enter any number, continue. Send code, enter any 4–6 digits, tick the
   check, Verify. **Expected:** driver Home with the driver bottom bar (Home, Trips, Earnings, Chat, Help).
3. Tap Screens, pick Park. **Expected:** park Home with the park bar.
4. Tap Screens, pick Admin. **Expected:** admin overview with the admin bar.
5. Tap Screens, open each screen in the list. **Expected:** each opens; screens that need data show their empty or
   error message, none crash. Back returns to the menu.
6. Passenger, Driver and Park sign up: fill the form and submit. **Expected:** the code screen, then that role's Home.
7. Profile → Log out. **Expected:** back to Welcome/Login; Screens still works.
8. Release build. **Expected:** no Screens tab; login needs the server.

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
