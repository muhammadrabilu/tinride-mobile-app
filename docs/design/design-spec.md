# Tin Ride design spec: summary and code map

Sources:
- **`docs/design/screens/NN Name.svg`**: one 390 × 844 frame per screen, with exact positions, sizes, colours and
  text. **Build each screen from its SVG.** Where the SVG and the PDF's general stylesheet differ (some screens use
  their own button heights, radii or muted colour), the SVG wins.
- `docs/details/Tin-Ride-Design-Spec.pdf`: the overview (tokens, components, business rules, screen flow).

This file is the working summary and the map to the code; update it when either source changes.

Reading an SVG: the text and shapes are plain elements (`<text x y font-size font-weight fill>`, `<rect rx>`), so
the values can be read straight from the file. The embedded PNGs (logo, vehicle art) are already in
`shared/src/commonMain/composeResources/drawable/`.

## Roles
| Role | App | Bottom bar |
|------|-----|-----------|
| Passenger | phone | Home · Activity · **Travel** (raised yellow) · Help · Profile |
| Driver | phone | Home · Trips · Earnings · Chat · Help (Profile from the avatar) |
| Park (motor-park operator) | phone | Home · Departures · Demand · Routes · Account |
| Admin | desktop (`adminDesktop`) | the spec's only admin screen is 41 Aika dispatch |
| Aika | none | Tin Ride staff who run errands; admins dispatch them |

Code: `UserRole` (shared `User.kt`), `TopLevelDestination.forRole` (`ui/AppNavigation.kt`), `BottomBar`.

## Tokens (`shared/.../ui/theme/Colors.kt`)
| Name | Hex | Use |
|------|-----|-----|
| `Yellow` | #FFC400 | main buttons, active states, highlights (text on it is Ink) |
| `Ink` | #111111 | text, dark buttons, bottom nav, dark headers |
| `Muted` | #6B6A68 | secondary text |
| `MutedStrong` | #5E5E58 | secondary text on sheets over the map and on card fill (Book, Live Trip, Scan) |
| `Placeholder` | #757575 | input placeholders where the design uses it (Places) |
| `MapFill` / `MapLabel` | #EFEDE3 / #55554F | map stand-in |
| `Line` | #E7E5DE | borders, dividers |
| `CardFill` | #F6F5F0 | cards, inputs, chip groups |
| `White` | #FFFFFF | screen background |
| `Success` | #1FB66B | toggles on, online |
| `Danger` | #E5484D | errors, alerts |
| `Warning` | #F59E0B | warnings |
| `DisabledFill` / `DisabledText` | #EFEDE6 / #A7A7A0 | disabled buttons, inactive nav |
| `BrownAccent` | #8A6200 | accent text, vehicle outlines |
| Badges | fills #DDF5E8 / #FFF1CC / #FDE1E1, text #12794A / #8A5A00 / #B3262B | success / warning / danger |

Type: Plus Jakarta Sans only (Regular, SemiBold, Bold, ExtraBold in `shared/composeResources/font`, OFL licence in
`docs/licenses`). Most text is 10–16 px Bold/ExtraBold; the Material roles are mapped in `Typography.kt`.

## Sizes and components (`shared/.../ui/component/`)
| Spec | Value | Component |
|------|-------|-----------|
| Screen side padding | 20 | `ScreenPadding` |
| Page header | padding 22/20/14, title 22 ExtraBold | `PageHeader` |
| Coloured hero header | yellow or ink, rounded bottom, eyebrow + title | `HeroHeader` |
| Primary button | h 54, r 16, 15 ExtraBold, yellow glow 0 8 20 @35% | `AppButton` (`ButtonStyle.Primary/Dark/Outline`) |
| Small button | h 40, r 12, 13 px | `SmallButton` |
| Back button | 42 × 42, r 14 | `BackButton` (`BackButtonOn.Light/Yellow/Dark`) |
| Text input | h 50, r 14, border 1.5, 15 Bold | `AppTextField`, `PhoneField` (+234) |
| Segmented control | card-fill track, yellow pill | `SegmentedTabs` |
| Card | r 18, padding 14, 1 px border | `AppCard` |
| Chip | pill, 8 × 13, border 1.5, 12 ExtraBold | `AppChip` |
| Badge | pill, 3 × 9, 10.5 ExtraBold | `Badge` (`BadgeKind`) |
| Toggle | 46 × 28, knob 22 | `AppToggle` |
| Progress | yellow on disabled fill | `ProgressBar` |
| Bottom sheet | top r 26, max 88% height | (passenger home sheet; a component when Book needs it) |
| Bottom nav | h 70, 5 items, 10 px labels | `BottomBar` (composeApp) |
| Icons | 24 grid, 2.2 stroke, rounded | `TinIcons` / `TinArt`, generated from the SVGs (`tools/design/icons.sh`) |
| Vehicle art | 64 × 37 (Book), 60 × 35 (KYC) | `VehicleImage` (black and yellow car and keke, one motorcycle) |
| Logo | pin mark + "Tin" and "Ride" tag | `TinLogo` (`Res.drawable.tinride_logo`) |
| Welcome illustration | 360 × 322 | `Res.drawable.welcome_illustration` (rendered from 01 Loading.svg) |
| Toggle (yellow) | 50 × 30, ink knob 24 | `AppToggle(style = ToggleStyle.Yellow)` (Profile) |
| Map back button | 44 white circle with shadow | `MapBackButton` |
| Logo | "Tin" + yellow "Ride" tag | `TinLogo` |

Other helpers: `Eyebrow` (small caps labels), `ListRow`, `LineDivider`, `InitialsAvatar`, `LightStatusBarIcons`
(composeApp, for screens with a dark header).

## Business rules (page 3)
- **Ride fare:** base ₦350 + ₦100/km + ₦15/min, minimum ₦600; high demand × 1.3; vehicle factor car × 1.0,
  keke × 0.7, motorcycle × 0.55; Go & Come × 2; booking fee 2%; waiting ₦25/min after the driver arrives.
  These are the starting values: Tin HQ changes each one (and commission and its limit) in the admin app's Fares screen.
- **Aika errand:** Small ₦500 (5 kg), Medium ₦800 (15 kg), Large ₦1,300 (40 kg); ₦120/km; extra weight ₦40/kg;
  service fee Buy for me ₦200 · Home service ₦500 · Inspection ₦700 · Delivery ₦0; urgent +₦300; booking fee 2%;
  total rounded to the nearest ₦10, minimum ₦700.
- **Ride hours:** none. Rides run 24/7; a driver gets requests whenever they're online. (The designs printed
  "Mon–Fri · 10:00 AM – 3:30 PM" on pills and notes; those now say rides run around the clock.)
- **Driver checks:** NIN, next of kin, licence and the vehicle are checked in person at the Tin Ride office; Tin HQ
  then approves the driver in the admin app. There's no identity form in the phone app.
- **Maps:** Google Maps (place search, routes, the maps on screen). Keys and setup: `docs/maps.md`.
- **Payment:** no in-app payment; passengers pay the driver, Aika or park directly. Commission 13% of fares; a
  driver is flagged when unpaid commission reaches ₦5,000.
- **Verification:** sign up collects State and Local Government; phone or Google login. Drivers: NIN and next of
  kin, then in-person registration at the Tin Ride office. Aikas: approved staff, passenger chooses one, admin
  confirms.

Fares are computed by the server; the app shows what the server returns.

## Screens and status
✅ matches its SVG (checked by overlay, `tools/design`) · 🟡 first cut · ⬜ not started (tab placeholders say "Coming soon")

| # | Screen | Status | Code |
|---|--------|--------|------|
| 01 | Loading / Welcome | ✅ matches the SVG; swipe or tap "Get started" → Login | `WelcomeScreen` |
| 02 | Auth (sign up) | ✅ matches the SVG except the Password field, left out (sign in is by code) | `SignUpScreen` |
| 03 | Driver sign up | ✅ matches the SVG; from the Driver tab on 02 Sign up | `DriverSignupScreen` |
| 04 | Verify code | ✅ matches the SVG, except the "I am not a robot" box, left out on purpose; then code entry (not drawn) | `OtpScreen` |
| 05 | Login | ✅ matches the SVG, except the Passenger / Driver / Park tabs, left out on purpose (the server's role picks the home); Google says coming soon; Sign up opens 02 | `LoginScreen` |
| 06 | Language | ✅ matches the SVG; saves the choice on the phone; app text stays English until translations land | `LanguageScreen` |
| 07 | Travel: find a park | ✅ matches the SVG (Travel tab until there are bookings; then "+" on My bookings); parks found are listed in the route-row style (not drawn) | `TravelScreen`, `TravelSearchScreen` |
| 08 | Park detail & seats | ✅ matches the SVG; footer stays at the bottom while the page scrolls | `ParkDetailScreen` |
| 09 | Reserve & ticket | ✅ matches the SVG | `TicketScreen` |
| 10 | My bookings | ✅ matches the SVG; the Travel tab once there are bookings | `BookingsContent` |
| 11 | Park registration | ✅ matches the SVG (Details step); from Login's "Sign up" on the Park tab | `ParkSignupScreen` |
| 12 | Park dashboard | ✅ matches the SVG with `/park/dashboard` data | `ParkHome` |
| 13 | Departures & manifest | ✅ matches the SVG; Departures tab; + adds a departure | `ParkDeparturesScreen` |
| 14 | Demand radar | ✅ matches the SVG; Demand tab | `ParkDemandScreen` |
| 15 | Routes & fares | ✅ matches the SVG; Routes tab; + adds a route | `ParkRoutesScreen` |
| 16 | Park account | ✅ matches the SVG with `/park/account` data; reports and invites not yet | `ParkAccountScreen` |
| 17 | Passenger home | ✅ matches the SVG; Google map centred on you (drawn map without a key); hours pill says 24 hours | `PassengerHome` |
| 18 | Activity | ✅ matches the SVG; Activity tab; Trips served by the backend, 30 a page, pull to refresh, tap for Trip details | `ActivityScreen` |
| 19 | Places | ✅ matches the SVG except the GPS "Current location" (no location yet) | `PlacesScreen` |
| 20 | Book a ride | ✅ matches the SVG; Google map with pickup, drop-off and the road route; Schedule → 22 not yet | `BookScreen` |
| 21 | Settings | ✅ matches the SVG; Delete my account opens the delete screen; calendar sync, data download and devices say coming soon | `SettingsScreen` |
| — | Delete my account | not in the designs: what happens, a code to confirm, the red button (`ButtonStyle.Danger`); from Settings and the park account | `DeleteAccountScreen` |
| 22 | Schedule | ✅ matches the SVG; any day and time at least 30 min ahead (the hours note says so) | `ScheduleScreen` |
| 23 | Aika errand | ✅ matches the SVG; Package selects the Delivery job; added items list below the field (not drawn) | `ErrandScreen` |
| 24 | Choose your Aika | ✅ matches the SVG; photos from the server (initials until then) | `AikaPickScreen` |
| 25 | Aika track | ✅ matches the SVG (completed); earlier steps show the current one in yellow; Google map of the area (errands have no positions yet) | `ErrandTrackScreen` |
| 26 | Live trip | ✅ matches the SVG (polling); Google map with the route and the driver's car; Chat and Share not yet. Not drawn: the "Trip complete" card's rating (five stars in 25's look, tags under 5, Skip) | `TripScreen`, `RateTripCard` |
| 27 | Scan driver ID | ✅ matches the SVG (no "Demo" link); Report not yet | `ScanDriverScreen` |
| 28 | Chat | ✅ matches the SVG; from Live Trip; quick replies may fit one line on Android | `RideChatScreen` |
| 29 | Profile | ✅ matches the SVG; photo upload works (the tile then shows the photo, tap to change or remove); Log out sits under Sign-in & security; calendar not linked | `ProfileScreen` |
| 30 | Complaint | ✅ matches the SVG except Add photo / Attach file and the call-back line: for now it opens WhatsApp to Tin HQ (0816 771 7499) with the complaint typed in; photos are added there. From Help, Trip details, the driver-ID check's Report and Profile | `ComplaintScreen`, `SupportWhatsApp` |
| 31 | Help: chatbot & FAQ | ✅ matches the SVG; the Help tab, so the bottom bar shows under it; until there's a support service the assistant and FAQ point to "Chat with us on WhatsApp" (card added below the FAQ) | `HelpScreen` |
| 32 | Driver KYC | ❌ removed on purpose: identity checks are done in person at the office | — |
| 33 | Driver tools | ✅ matches the SVG; heat map drawn until a map provider is chosen | `DriverToolsScreen` |
| 34 | Registration progress | ✅ matches the SVG; from "Finish your registration" on Driver Home; step 2 is the office visit (no in-app KYC); shows Tin HQ's reason when rejected or suspended | `DriverProgressScreen` |
| 35 | Driver home | ✅ matches the SVG with `/driver/*` data | `DriverHome` |
| 36 | Driver active trip | ✅ matches the SVG (to pickup); Google map with pickup, drop-off, route and your position; turn-by-turn and the speed limit not yet. Not drawn: "Rate Amina" on the Trip done step | `DriverTripScreen`, `RateTripCard` |
| 37 | Driver trips | ✅ matches the SVG; Trips tab; served by the backend, 30 a page, pull to refresh, tap for Trip details; Rating is the average of the last 100 ("—" under 3) | `DriverTripsScreen` |
| — | Trip details | not in the designs: built from the design system (map, route, fare breakdown, help; rate the trip for 24 hours) | `TripDetailsScreen` |
| 38 | Driver ID card | ✅ matches the SVG; from "My ID card" | `DriverIdScreen` |
| 39 | Driver earnings | ✅ matches the SVG; Earnings tab; served by the backend (`/driver/earnings`) | `DriverEarningsScreen` |
| 40 | Commission | ✅ matches the SVG; the design's "Preview: flagged state" control left out (the real flag shows instead); added below the design: rejected-receipt reason and "Your receipts" (PDFs) | `CommissionScreen` |
| 41 | Admin: Aika dispatch | ✅ matches the SVG on the phone (admin bar); Drivers, Alerts and Support point to the desktop app | `AdminAikaScreen` |

## Not in the spec yet
Dark mode (Profile has a switch, no dark palette), the real logo and illustrations, turn-by-turn directions.
