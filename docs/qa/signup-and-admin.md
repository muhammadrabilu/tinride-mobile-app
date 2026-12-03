# Passenger sign up and admin dispatch on the phone

## What's new
- **Sign up (02):** Login → Passenger tab → "Sign up". Passenger or Driver (Driver opens driver sign up), name,
  phone, state and local government; Continue sends the code. "Log in" goes back; "Own a motor park?" opens park
  registration. The design's Password field is left out: Tin Ride signs in by code.
- **Admin on the phone (41):** admin accounts get their own bar: Overview · Aika · Drivers · Alerts · Support.
  Overview shows the admin numbers and Log out; Aika is dispatch (requests to confirm, reassign or decline; active
  errands; the roster with who's free). Drivers, Alerts and Support point to the desktop admin app for now.
- **Scan (27):** the subtitle now wraps as on the design.

## What it touches
- Screens: `auth/SignUpScreen`, `auth/LoginScreen`; `admin/AdminScreens`; `home/HomeScreen` (admin);
  `AppNavigation` (admin bar); `trip/ScanDriverScreen`
- Data: `AuthRepository.registerPassenger`, `AdminRepository`, shared `Admin.kt`, `User.kt`
- Server: `docs/api/auth.md`, `docs/api/admin.md`

## Setup
- Staging server; a new phone number; an admin account; an errand waiting for approval

## Sign up
| # | Steps | Expected |
|---|-------|----------|
| 1 | Login → Passenger → Sign up | "Let's get you moving"; Passenger selected; Plateau and Jos North chosen |
| 2 | Tap Driver | Driver sign up (03) |
| 3 | Back; pick another state | Local government becomes a text field |
| 4 | Continue with name or phone missing | Toast naming it |
| 5 | Fill in, Continue | Code screen with the code already sent by SMS; after the code, passenger Home |
| 6 | Tap "Own a motor park? Register your park" | Park registration (11) |
| 7 | Tap EN | Language |

## Admin
| # | Steps | Expected |
|---|-------|----------|
| 1 | Log in with an admin number | Bar: Overview · Aika · Drivers · Alerts · Support; Overview cards |
| 2 | Tap Aika | Ink header with Waiting, On jobs, Aikas free; Requests (n) selected; red "n new Aika request…" |
| 3 | Tap "Confirm and mark Peter unavailable" | Toast; the request moves to Active; Aikas free goes down |
| 4 | On another request tap Reassign, pick an Aika | Toast; the card shows that Aika |
| 5 | Tap Decline | Toast; the request goes |
| 6 | Aika roster: turn someone off | They show as busy; Aikas free updates |
| 7 | Drivers / Alerts / Support | "…is in the desktop admin app for now" |
| 8 | Overview → Log out | Confirm, then Welcome |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
