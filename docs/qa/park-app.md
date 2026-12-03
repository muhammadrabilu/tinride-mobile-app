# Motor park: departures, demand radar, routes & fares, sign up

## What's new
- **Departures (13):** the park's Departures tab. Days, then each departure with plate and driver, status
  (Departed / Boarding / Scheduled), seats bar, money expected and boarded. "+" adds a departure.
- **Demand radar (14):** the Demand tab. Searches per day, demand you're missing (add a bus, add a trip, open a
  route), smart pricing with a fare slider, how you compare, the peak-season alert.
- **Routes & fares (15):** the Routes tab. Each route on or off, its fare (± ₦500), its times ("+ Time" adds one,
  tapping a time removes it). "+" adds a route.
- **Park sign up (11):** Login → Park tab → "Sign up". Park details and routes; Continue sends the code.

## What it touches
- Screens: `park/ParkTabs` (13, 14, 15), `park/ParkSignupScreen` (11); `auth/LoginScreen`
- Data: `ParkWorkRepository`, `AuthRepository.registerPark`, shared `Park.kt`
- Server: `docs/api/park.md`

## Setup
- Staging server with the endpoints in `docs/api/park.md`; a park account with routes and today's departures

## Departures
| # | Steps | Expected |
|---|-------|----------|
| 1 | Tap Departures | Today selected; departures with time, route, plate · driver, status badge, seats bar and "11/18 seats", expected, boarded |
| 2 | Tap Tomorrow | That day's departures, or "No departures this day. Tap + to add one." |
| 3 | Tap +, pick a route and time, enter plate, driver, seats, Add | Toast "Departure added."; it appears as Scheduled |

## Demand radar
| # | Steps | Expected |
|---|-------|----------|
| 1 | Tap Demand | LIVE pill; searches per day with the busiest yellow; growth badge |
| 2 | Tap "Add a bus" | Toast: Tin Ride will help you set it up |
| 3 | Drag the fare slider | The price changes in ₦500 steps between the min and max |
| 4 | Tap Suggested | The price goes back to the suggestion |
| 5 | Tap "Apply ₦… to Friday" | Toast: that fare now shows on Friday |
| 6 | Tap "Open December sales early" | Toast |

## Routes & fares
| # | Steps | Expected |
|---|-------|----------|
| 1 | Tap Routes | Each route: switch, fare with − and +, time chips and "+ Time" |
| 2 | Tap + on a fare | Goes up ₦500 at once; still there after reopening |
| 3 | Turn a route off | Its fare and times fade; passengers no longer see it |
| 4 | "+ Time", choose 4:00 PM | Added in time order |
| 5 | Tap a time | It's removed |
| 6 | Server refuses (offline) | The change is undone; red message |
| 7 | Tap + (top), enter Lagos and a fare | Toast; the route appears with no times |

## Park sign up
| # | Steps | Expected |
|---|-------|----------|
| 1 | Login → Park tab → Sign up | "Put your park on Tin Ride"; Details step highlighted; City prefilled "Jos, Plateau" |
| 2 | Continue with fields missing | Toast naming the first missing one |
| 3 | Fill all, choose routes, Continue | Code screen with the code already sent by SMS |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
