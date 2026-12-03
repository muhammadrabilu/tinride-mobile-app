# User roles (passenger / driver / park / admin)

## What's new
- The user has a `role` from the server: `PASSENGER`, `DRIVER`, `PARK` or `ADMIN` (any case). A missing or unknown
  role is treated as passenger.
- Each phone role has its own Home and bottom bar (spec page 2 and the role screens):
  - Passenger: Home · Activity · Travel (raised yellow button) · Help · Profile
  - Driver: Home · Trips · Earnings · Chat · Help; the avatar on Home opens Profile
  - Park: Home · Departures · Demand · Routes · Account
- An admin account on the phone sees a note pointing to the desktop admin app, with Home and Profile tabs.
- Tabs not built yet show a "Coming soon" card naming their spec screen.

## What it touches
- Screens: Home (`PassengerHome`, `DriverHome`, `ParkHome`), Profile, the placeholder tabs
- Navigation: `TopLevelDestination.forRole`, `BottomBar`
- Shared model: `User.role`, `User.state`, `User.localGovernment`, `UserRole`
- Server: `POST /auth/validate-otp` must return `data.user.role` (and ideally `state`, `localGovernment`)

## Setup
- Staging server, debug builds on Android and iOS
- Four accounts: passenger, driver, park, admin

## Passenger
| # | Steps | Expected |
|---|-------|----------|
| 1 | Log in with the passenger account | Home: map area, area pill (e.g. "Jos North, Plateau"), hours badge, "Where to, <first name>?" |
| 2 | Look at the bottom bar | Ink bar; Home yellow; Travel is a raised yellow circle in the middle |
| 3 | Tap Activity, Travel, Help | Each shows its page title and a "Coming soon" card; the tab turns yellow |
| 4 | Tap Profile | Ink header with buddy or initials, name, area; buddy picker; name and phone; settings card ending in Log out; no back button |
| 5 | Tap the Travel between cities banner on Home | Opens the Travel tab |
| 6 | Tap Car, Keke, Motorcycle or Enter destination; then Delivery, Schedule, Aika Errand | The first four open Places (booking flow); the last three say they're coming soon |

## Driver
| # | Steps | Expected |
|---|-------|----------|
| 1 | Log in with the driver account | Dark header with initials, greeting for the time of day, first name; status-bar icons are light |
| 2 | Look at the bottom bar | Home · Trips · Earnings · Chat · Help; no Profile tab |
| 3 | Turn the Online switch on | Pill turns yellow, says "Online"; the card says "Waiting for ride requests" |
| 4 | Tap the avatar | Profile opens with a yellow back button, no bottom bar; Back returns Home |
| 5 | Go back Home from Profile | Status-bar icons stay light on Home |
| 6 | Open Trips | Status-bar icons turn dark on the white page |

## Park
| # | Steps | Expected |
|---|-------|----------|
| 1 | Log in with the park account | Park card, Accepting bookings switch (on), four number cards showing "—", quick actions |
| 2 | Tap Pause sales | The switch turns off; the text says "Sales paused" |
| 3 | Tap Account | Park account: header, Verification, Plaque & gate QR, ledger ("—"), Your team, Support, Log out |

## Admin and fallback
| # | Steps | Expected |
|---|-------|----------|
| 1 | Log in with the admin account on the phone | Note about the desktop admin app; bottom bar has Home and Profile |
| 2 | Log in with the admin account in `adminDesktop` | Overview opens |
| 3 | Log in on desktop with a passenger account | Rejected (server answers 403) |
| 4 | Server sends no `role` | Passenger home |
| 5 | Log out, log in with a different role | Home and bottom bar match the new role |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
