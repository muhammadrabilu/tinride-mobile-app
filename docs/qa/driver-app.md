# Driver app: sign up, registration, trips, earnings, commission, ID card, tools, the trip

## What's new
- **Sign up (03):** Login → Driver tab → "Sign up". Name, date of birth, gender, phone, SMS or WhatsApp; Register
  sends the code and opens the code screen with it already sent.
- **Registration (34) and identity (32):** until Tin Ride approves the driver, Driver Home shows "Finish your
  registration". It opens the six steps; step 2 opens NIN, next of kin, address and vehicle.
- **Trips (37)** and **Earnings (39)** tabs; **Commission (40)** from Earnings or Home's commission card, with
  receipt upload; **ID card (38)** from "My ID card"; **Driver tools (33)** from Home.
- **Driver trip (36):** after Accept ride. Next turn, SOS, directions, passenger (call, chat), I've arrived → Start
  trip (passenger's PIN) → End trip. Home shows "Head to the pickup" / "Trip in progress" to get back to it.
- **Chat tab:** the current trip's chat with the passenger.

## What it touches
- Screens: `driver/DriverMoneyScreens` (37, 38, 39, 40), `driver/DriverToolsScreen`, `driver/DriverTripScreen`
  (+ Chat tab), `driver/DriverOnboardingScreens` (03, 32, 34); `home/DriverHome`; `auth/LoginScreen`, `auth/OtpScreen`
- Data: `DriverWorkRepository`, `AuthRepository.register`, shared `Driver.kt` models; map: `MapScene.Drive`
- Server: `docs/api/driver.md`, `docs/api/auth.md` (register)

## Setup
- Staging server with the endpoints above; one approved driver with trips this week and unpaid commission; one new
  number for sign up
- A passenger account to request a ride to the approved driver

## Sign up and registration
| # | Steps | Expected |
|---|-------|----------|
| 1 | Login → Driver tab → Sign up | Yellow header "DRIVER SIGN UP / Make money with Tin Ride"; empty fields; SMS selected |
| 2 | Tap Register with nothing filled | Toast naming what's missing |
| 3 | Fill all, choose WhatsApp, Register | Code screen with WhatsApp chosen and the resend countdown running |
| 4 | Enter the code | Driver Home with "Finish your registration · 1 of 6 steps done" |
| 5 | Tap it | "1 of 6 steps done"; step 2 current; "Verify identity" button |
| 6 | Tap step 2 | Verify your identity; NIN shows as 1234 5678 901 while typing |
| 7 | Save with a 10-digit NIN | Toast: your NIN has 11 digits |
| 8 | Complete and Save & continue | Toast; back on progress with step 3 current, the office date and address, what to bring |
| 9 | Get directions | Maps at the office address |
| 10 | Preview driver app | Back to Driver Home |

## Work screens
| # | Steps | Expected |
|---|-------|----------|
| 1 | Trips tab | This week after 13 % fee, trips, distance, rating; All / Completed / Cancelled; trips by day |
| 2 | Tap "Earnings" pill | Earnings tab |
| 3 | Earnings: Today / This week / month | Sums change; the week shows kept per day with today yellow |
| 4 | Tap "Unpaid commission" | Commission: owed, bar to ₦5,000, warning, recent commission, how to pay |
| 5 | Upload payment receipt, pick an image | Toast; "Receipt sent · waiting for Tin HQ to check it" |
| 6 | Owed reaches the limit (server) | Red bar; "Your account is flagged…" |
| 7 | Home → My ID card | Yellow card with name, ID, QR, vehicle and plate, valid until |
| 8 | Scan that QR from a passenger's trip (driver-ID check) | "Driver confirmed" |
| 9 | Home → Driver tools; switch +1 hr | Heat map and zones change |
| 10 | Turn off Scheduled rides, leave and come back | Still off; "3 of 5 on…" |
| 11 | Tap a best zone | Maps directions to it |

## The trip
| # | Steps | Expected |
|---|-------|----------|
| 1 | Go online, Accept ride | Trip screen: map, "250 m · Turn right…", 3 min, fare, passenger, pickup, "I've arrived at pickup" |
| 2 | Tap × on the turn bar | It hides |
| 3 | Tap Call / Chat | Dialer / chat with the passenger (driver wording and quick replies) |
| 4 | I've arrived at pickup | "Waiting for Ahmed…"; button "Start trip" |
| 5 | Start trip, wrong PIN | The server's message in red |
| 6 | Start trip, right PIN | To drop-off; "End trip · collect ₦…" |
| 7 | Back to Home | "Trip in progress" banner; tapping it reopens the trip |
| 8 | End trip | "Trip done · collect the fare in cash"; Back to Home |
| 9 | SOS | Confirm, then the server is told and the dialer opens with 112 |
| 10 | Cancel ride (before starting) | Confirm; "Cancelled" |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
