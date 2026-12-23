# Start and home screens, rebuilt from their SVGs

## What's new
- **Welcome (01):** logo and "Plateau State", the illustration, "Ride anywhere in Jos", and "Get started" (swipe the
  yellow thumb right, or tap). First screen when signed out; opens Login.
- **Login (05):** back to Welcome, logo, "Welcome back", Continue with Google (coming soon), the phone number, Send
  code (opens Verify), Sign up (opens 02). No Passenger / Driver / Park tabs: the role comes from the server.
- **Verify (04):** SMS or WhatsApp cards, "Send code by …", then the code and "Verify and continue". The role and
  channel go to the server (`docs/api/auth.md`).
- **Passenger Home (17):** floating area / EN / dark-mode buttons, hours pill, destination box with "Now", vehicle art
  tiles, Go & Come / Schedule / Aika Errand tiles, Travel banner, recent places.
- **Driver Home (35), Park Home (12), Profile (29), Park account (16):** as their designs; numbers the API doesn't
  send yet show "—".
- **Bottom bars:** the raised Travel button now has the yellow ring, gradient and glow; its label is always yellow.

## What it touches
- Screens: `WelcomeScreen`, `LoginScreen`, `OtpScreen`, `AuthMediator`, `PassengerHome`, `DriverHome`, `ParkHome`,
  `ProfileScreen`, `ParkAccountScreen`, `BottomBar`
- Server: `/auth/login` gets `channel` and `role`; `PUT /users/me` (`docs/api/users.md`); `GET /places/recent` on Home;
  `docs/api/driver.md`; `docs/api/park.md`

## Setup
- Staging server; passenger, driver and park accounts; a fresh install (or log out) for the start screens

## Start
| # | Steps | Expected |
|---|-------|----------|
| 1 | Open the app signed out | Welcome: logo, "🇳🇬 Plateau State", taxi illustration, three dots (first yellow), title and text, "Get started ›››" with a yellow glow |
| 2 | Drag the yellow thumb halfway and let go | It springs back |
| 3 | Drag it past about two-thirds | Login opens |
| 4 | Back, then tap "Get started" | Login opens |
| 5 | On Login, tap Driver, then Park | The yellow pill moves |
| 6 | Tap Continue with Google / Sign up | Toast: coming soon |
| 7 | Type 9 digits / 10 digits | Send code disabled / enabled (yellow) |
| 8 | Tap Send code | Verify: yellow header "STEP 2 · VERIFY / Confirm it is you"; SMS selected (light yellow, ink edge) |
| 9 | Tap WhatsApp | It becomes selected; the button says "Send code by WhatsApp" |
| 10 | Tap Send code by … | The code section appears with focus; the button counts down "Send again in N s" |
| 11 | Enter the code, Verify and continue | Home for the account's role; no "I am not a robot" box; Verify stays disabled until a code of 4–6 digits is entered |
| 12 | Log in as a driver with Passenger selected | The server's message (e.g. registered as a driver) under the button |

## Homes and profile
| # | Steps | Expected |
|---|-------|----------|
| 1 | Passenger Home | Matches design 17: pills over the map, hours pill, "Where to, <name>?", yellow-edged destination box, Car tile yellow with the black car, Delivery ink, tiles, Travel banner, Recent |
| 2 | Tap a recent place | Book if a pickup is known from before, otherwise Places with the destination filled |
| 3 | Tap EN or the moon | Toast: coming soon |
| 4 | Driver Home | Ink header with today's earnings, trips and online time from the server; Online pill; commission card |
| 4a | Server offers a request | "NEW RIDE REQUEST" card with pickup/destination, fare, commission, what you keep, seconds left; Skip / Accept ride answer it |
| 5 | Park Home | Header with Gold verified badge and bell (red dot when unread); "Accepting bookings"; four numbers; next departure counting down; Demand Radar sentence; quick actions; live bookings ("just now", "2 min ago"); licence alert |
| 6 | Park → Account | Verification level, gate QR (scannable), ledger, team with Active badges, plan, support, Log out (confirm) → Welcome |
| 7 | Passenger → Profile | Ink header; buddy row (selected has an ink ring); pick another buddy → Save profile enables; Save → "Profile saved." and the header updates |
| 8 | Profile toggles | Location and Ride notifications switch (yellow with ink knob) and stay after reopening; Dark mode says coming soon |
| 9 | Profile → Sign-in & security → Log out | Confirm, then Welcome (Profile itself has no Log out row, as in the design) |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
