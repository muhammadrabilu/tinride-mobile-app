# Passenger booking (Places → Book → Live Trip → Scan driver ID)

## What's new
- **Places (design 19):** pickup and destination fields, swap, saved-place chips (with dashed "Set" chips for Home,
  Office, Church and Mosque when missing, and "Add"), "Set location on map", saved and recent places, and search.
  Picking both places opens Book.
- **Book (design 20):** the route with distance and time, Now / Schedule / Go & Come, a card per vehicle (art,
  pickup time, price), the fare card, and "Book Car · ₦1,432". The vehicle tapped on Home is preselected; the Go &
  Come chip on Home opens Book in Go & Come.
- **Live Trip (design 26):** status pill, then finding a driver; the driver, car, plate and trip PIN; Chat, Call and
  Share; the waiting timer once the driver arrives; fare so far; "Driver arrived · Scan ID card"; Cancel. Plus the
  completed and cancelled states.
- **Scan driver ID (design 27):** camera QR scan, checked by the server: "Driver confirmed" or "Don't get in".
- **Home:** "Enter destination" and the Car, Keke and Motorcycle tiles open Places; a "Ride in progress" banner
  returns to a ride that's still going.

## What it touches
- Screens: `booking/PlacesScreen`, `booking/BookScreen`, `trip/TripScreen`, `trip/ScanDriverScreen`, `PassengerHome`
- Data: `PlacesRepository`, `RideRepository`, shared `Ride.kt` models
- Server: everything in `docs/api/rides.md`
- Permissions: camera (Android `CAMERA`, iOS `NSCameraUsageDescription`)

## Setup
- Staging server with `docs/api/rides.md` in place, and a passenger account with two saved places and some
  recent rides
- A driver account that can accept the ride, and that driver's ID card QR (or the card code shown as a QR on
  another screen)
- Test Monday–Friday between 10:00 AM and 3:30 PM, unless the step says otherwise

## Places
| # | Steps | Expected |
|---|-------|----------|
| 1 | Home → tap "Enter destination" | "Your route"; the pickup field is focused if there's no pickup yet, otherwise the destination |
| 2 | Look at the saved places | Saved chips (e.g. Home, Office), then dashed "Church · Set", "Mosque · Set", "Add"; rows for "Set location on map" and each saved place; Recent list |
| 3 | Tap a dashed chip or "Edit" | Toast: editing saved places is coming soon |
| 4 | Tap "Home" for the pickup | The pickup shows the place; focus moves to the destination |
| 5 | Type "mark" | After a short pause, results matching "mark" |
| 6 | Type nonsense | "No places match …" |
| 7 | Tap a result | Book opens |
| 8 | Back, then tap swap | Pickup and destination swap; the bottom button says "See prices" |

## Book
| # | Steps | Expected |
|---|-------|----------|
| 1 | Open Book | Map with route, back button, dark hours pill; route rows with km and minutes; Now selected |
| 2 | Wait for prices | Three cards with vehicle art, "3 min · ₦1,432" etc.; the fare card shows the chosen vehicle's fare, arrival and trip |
| 3 | Tap Keke | The keke card turns yellow with an ink edge; the fare and the button change |
| 4 | Tap Schedule | Toast: scheduling is coming soon; Now stays selected |
| 5 | Tap Go & Come | Prices reload (twice the price); the note about the driver bringing you back appears |
| 6 | Server says high demand | "High demand" badge under the fare |
| 7 | Turn off the network, reopen Book | Error card with "Try again"; Book is disabled |
| 8 | Home → tap the Motorcycle tile → choose a route | Book opens with Motorcycle selected |
| 9 | Book outside ride hours (phone clock after 3:30 PM or at a weekend) | Pill says "Closed"; button disabled; note about ride hours |
| 10 | Tap "Book Car · ₦…" | Spinner, then Live Trip; Back goes Home, not Book |
| 11 | Change the price on the server between quote and book (409) | The server's message under the fare; still on Book |

## Live Trip
| # | Steps | Expected |
|---|-------|----------|
| 1 | Right after booking | "Finding a driver" pill, progress bar, route, fare, Cancel |
| 2 | Driver accepts | Within about 5 s: "Arriving in N min"; driver row (initials, rating, trips, Verified (NIN)), car and plate, Trip PIN in yellow |
| 3 | Tap Call | The phone app opens with the driver's number |
| 4 | Tap Chat or Share trip | Toast: coming soon |
| 5 | Driver marks arrived | "Driver has arrived"; yellow waiting timer counting up from the arrival time; "Driver arrived · Scan ID card" |
| 6 | Wait over a minute | "Fare so far" goes up as the server adds waiting fees |
| 7 | Back to Home | "Ride in progress" banner; tapping it reopens Live Trip |
| 8 | Close the app and reopen | Home shows the banner again |
| 9 | Tap Cancel ride → Keep ride | Nothing changes |
| 10 | Tap Cancel ride → Cancel ride | "Cancelled" pill, "This ride was cancelled", Back to Home; toast confirms |
| 11 | Complete a ride on the driver side | "Trip complete", "Pay Ibrahim ₦… cash", total, Back to Home |

## Scan driver ID
| # | Steps | Expected |
|---|-------|----------|
| 1 | Tap "Driver arrived · Scan ID card" | Yellow header "SAFETY CHECK / Scan driver’s ID card"; dark window with the dashed card outline |
| 2 | Tap "Scan ID card" (first time) | Camera permission prompt |
| 3 | Deny | Message to allow the camera, with Open Settings |
| 4 | Allow and scan the right driver's QR | "Driver confirmed"; "Back to my trip"; the trip shows "Driver ID checked" and no scan button |
| 5 | Scan another driver's QR | "Don't get in" in red; "Scan again" |
| 6 | Tap "Driver can’t show an ID? Report" | Toast: reporting is coming soon |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
