# QA: Booking a ride, the driver's request, and the trip to the end

## What's new
The backend now runs the whole city ride: place search and road routes from Google, fares by the spec's rules,
booking, offering the ride to the nearest free driver (20 s each, then the next), accepting, arriving, the PIN, the
trip, waiting fees, completion and commission. The apps show real Google maps (pickup, drop-off, route, the driver's
car, your position). Rides run 24/7: no ride hours.

## What it touches
Backend: `place/*`, `maps/*`, `ride/*` (RideService, DispatchService, controllers). App: `TinMap` and the screens
Home (17), Book (20), Live Trip (26), Driver Home (35), Driver trip (36), Aika tracking (25); `LocationSource`;
ride hours removed (Book, Home pills, Driver Home, Schedule).

## Setup
- Backend running with `GOOGLE_MAPS_API_KEY` set (docs/maps.md); app keys in `local.properties` / `Secrets.xcconfig`.
- Two phones on the same Wi-Fi as the backend: one passenger, one approved driver (docs/qa/driver-approval.md) with a
  car. Location on for both.
- Codes: `docker compose logs app | grep "Login code"` in the backend folder.

## Steps
1. Passenger: open the app. **Expected:** asked for location once; the map shows your area with your blue dot; the
   pill says "Open · 24 hours, every day".
2. Tap Where to?, search "market". **Expected:** Google suggestions around Jos within a second of stopping typing.
3. Pick one. **Expected:** Book shows the map with a yellow pickup dot, an ink drop-off square and the road route;
   car, keke and motorcycle prices; the car's pickup time when a driver is online.
4. Driver: go online. **Expected:** asked for location the first time; "You're online."
5. Passenger: book a car. **Expected:** Live Trip "finding a driver".
6. Driver: within 5 s a request card with the fare, commission and what you keep, counting down from 20.
7. Driver: let it run out. **Expected:** the card goes; with a second driver online, they get it next. Driver 1 isn't
   offered it again.
8. Driver: accept. **Expected:** the trip screen with the map, pickup and drop-off. Passenger: the driver's name, car
   and plate; the car moves on the map as the driver drives.
9. Passenger: scan the driver's ID card QR. **Expected:** "This is your driver…". Scan another driver's card:
   "This ID card isn't your driver's. Don't get in…".
10. Driver: I've arrived. **Expected:** passenger sees the driver has arrived and the waiting timer; after 3 minutes
    the fare goes up by ₦75.
11. Driver: Start trip with a wrong PIN. **Expected:** "That PIN isn't right. Ask the passenger for their 4-digit
    PIN." With the right one: the trip starts.
12. Passenger: try to cancel. **Expected:** "Your trip has started, so it can't be cancelled. Use SOS if you need help."
13. Driver: complete. **Expected:** "Trip complete. Collect the fare from the passenger."; Driver Home today shows 1
    trip and the amount kept (fare minus 13%); commission owed goes up.
14. Book with no driver online. **Expected:** within about 5 s "No driver found" and "No drivers are free near you
    right now. Try again."; a "Try again · ₦…" button and Back to Home. Bring a driver online, tap Try again.
    **Expected:** a new ride searching, same pickup and drop-off, without going back to Home; the driver gets it.
14a. The only driver skips the request. **Expected:** the passenger sees "No driver found" with Try again at once.
14b. Cancel a ride yourself. **Expected:** "This ride was cancelled", Back to Home only (no Try again).
15. Book, driver accepts, then the driver cancels. **Expected:** the passenger's ride goes back to finding a driver;
    another driver gets the request.
16. Book at night or on a Sunday. **Expected:** works; Schedule allows any day and time at least 30 minutes ahead.
17. Without map keys (a build without them). **Expected:** the drawn maps show; nothing crashes.

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
