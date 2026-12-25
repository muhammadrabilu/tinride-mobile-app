# Rides API (passenger booking)

What the phone app expects for city rides: designs 19 Places, 20 Book, 26 Live Trip and 27 Scan
(`docs/design/screens/`). Every response uses the usual envelope `{ "status": Int, "message": String, "data": T }`, and
every request carries the bearer token. On failure, `message` is shown to the passenger as it is, so write it for
them ("No drivers are free near you right now. Try again in a few minutes.").

Enum-like fields (`vehicle`, `status`) are strings, matched without regard to case. The app tolerates values it
doesn't know yet, so new ones can be added without breaking older builds.

## Models

```jsonc
// Place
{ "id": "p1", "name": "Jos Main Market", "address": "Ahmadu Bello Way, Jos North", "lat": 9.92, "lng": 8.89 }

// SavedPlace
{ "label": "Home", "place": Place }

// RideEstimate
{
  "distanceKm": 5.2, "durationMin": 14,
  "highDemand": true,                 // the app shows "High demand · fares are higher right now"
  "options": [ { "vehicle": "CAR", "fare": 1432, "pickupEtaMin": 3 },
               { "vehicle": "KEKE", "fare": 1002, "pickupEtaMin": 2 },
               { "vehicle": "MOTORCYCLE", "fare": 788, "pickupEtaMin": 1 } ]
}

// Ride
{
  "id": "r_123",
  "status": "SEARCHING | ACCEPTED | ARRIVED | IN_PROGRESS | COMPLETED | CANCELLED",
  "pickup": Place, "dropoff": Place,
  "vehicle": "CAR", "goAndCome": false,
  "fare": 1432,            // quoted at booking, naira, booking fee included
  "fareSoFar": 1482,       // fare + waiting fees so far; what the passenger pays if it ended now
  "distanceKm": 5.2, "durationMin": 14,
  "pin": "4719",           // the passenger tells the driver this at pickup
  "driver": {              // from ACCEPTED on
    "id": "d1", "name": "Ibrahim Abubakar", "phoneNumber": "+2348031112222",
    "rating": 4.9, "trips": 1240, "ninVerified": true,
    "vehicleModel": "Toyota Corolla", "vehicleColor": "Silver", "plateNumber": "PLT 482 JS"
  },
  "driverEtaMin": 3,       // while ACCEPTED
  "arrivedAt": 1764673200000, // epoch ms, set at ARRIVED; the waiting timer counts from here
  "waitingFeePerMin": 25,
  "driverVerified": false, // true once the passenger has scanned this driver's ID card
  "cancelReason": null
}
```

Fares follow the rules on page 3 of the design spec (`docs/design/design-spec.md`). The server computes them; the
app only displays them.

## Places

| Method | Path | Returns |
|--------|------|---------|
| GET | `/places/saved` | `[SavedPlace]`. The app adds dashed "Set" chips for Home, Office, Church and Mosque when they're missing |
| GET | `/places/recent` | `[Place]`, newest first |
| GET | `/places/search?q=` | `[Place]` matching streets, markets and landmarks; called after a 350 ms pause in typing |

## Booking

| Method | Path | Body | Returns |
|--------|------|------|---------|
| POST | `/rides/estimate` | `{ pickup: Place, dropoff: Place, goAndCome: Boolean }` | `RideEstimate`. Empty `options` means no rides on this route |
| POST | `/rides` | `{ pickup, dropoff, vehicle, goAndCome, quotedFare }` | `Ride` (normally `SEARCHING`) |

- **`quotedFare`** is the price the passenger saw. If the price has changed since, answer **409** with a message
  like "The price has changed to ₦1,520. Check it and book again." The app shows it and keeps the passenger on Book.
- **No ride hours:** rides can be booked at any time.
- **One ride at a time:** a passenger with a ride under way gets 409 "You already have a ride on the way. Open it
  from Home."

## Following a ride

| Method | Path | Returns |
|--------|------|---------|
| GET | `/rides/active` | The passenger's ride that hasn't finished, or `data: null` (or 204) if there is none. Called when Home opens |
| GET | `/rides/{id}` | `Ride`. **Live Trip polls this every 5 s** until the ride is `COMPLETED` or `CANCELLED` |
| POST | `/rides/{id}/cancel` | The `Ride`, now `CANCELLED`. Allowed while `SEARCHING`, `ACCEPTED` or `ARRIVED` |
| POST | `/rides/{id}/verify-driver` | Body `{ code }`, the text read from the QR on the driver's ID card. Returns `{ valid: Boolean, message?: String }` and, when valid, sets `driverVerified` |

## Rating a trip (Live Trip's "Trip complete" card, Trip details)

| Method | Path | Body | Returns |
|--------|------|------|---------|
| POST | `/rides/{id}/rating` | `{ stars: 1–5, tags: [String], note?: String (≤ 300) }` | `MyRating` `{ stars, tags }`: what was saved |

- Tags, offered below 5 stars: `Driving`, `Late`, `Car condition`, `Rude`, `Wrong route`, `Other` (the note goes with
  Other). Any other tag is a 400 "Choose from: …".
- Once per trip, can't be changed: a second rating is a 409 "You've already rated this trip."
- Only the ride's own passenger (404 otherwise), only once it's `COMPLETED` (409 "You can rate a trip once it's
  completed."), and only for 24 hours after it ends (409 "Trips can be rated for 24 hours after they end.").
- `Ride` (and `/rides/{id}/details`) carry `myRating` (left out until rated) and `canRate` (completed, within 24 hours,
  not yet rated). The driver never sees a single trip's rating, only their average.
- `rating` on the driver in `Ride` and on `/users/me` is the average of the last 100 ratings, one decimal, and null
  until someone has 3 (the app shows "—" or leaves it out).

Polling is a stand-in. When realtime updates exist (WebSocket/STOMP), the same `Ride` should be pushed on every
change, and the app will stop polling.

## Driver ID card QR

The QR on the card (design 38 Driver ID) should hold an opaque code the server can check, such as the card ID
`TR-JOS-20481` or a signed token, not the driver's personal details. `verify-driver` returns `valid: false` when the
code belongs to another driver, has expired or isn't recognised. The app then tells the passenger not to get in.

## Scheduled rides (design 22 Schedule)

| Method | Path | Body | Returns |
|--------|------|------|---------|
| POST | `/rides/scheduled` | `ScheduledRide` without `id` | the saved `ScheduledRide` with its `id` |

```jsonc
// ScheduledRide
{ "id": "s1", "pickup": { /* Place */ }, "dropoff": { /* Place */ }, "vehicle": "CAR",
  "at": 1764838800000,         // first pickup, epoch ms
  "repeat": "ONCE",            // ONCE | WEEKDAYS
  "goAndCome": false }
```

The app lets people pick any day and time at least 30 minutes ahead. The server should reject times in the past with a
422 and a message, which the app shows. (Not built in the backend yet.) Scheduled rides then appear in `GET /activity?tab=scheduled`.

## What the backend does (tinride-backend)

- **Places** come from Google (Places API, called by the backend; the key never reaches the app). `/places/search`
  returns Google place IDs **without coordinates**; send the place back as it came, and the backend looks up its
  position when it's used for a fare (kept 30 days). `GET /places/reverse?lat=&lng=` names a position (the pickup
  from the phone's location). `/places/recent` comes from the passenger's own rides; `/places/saved` is empty until
  saving places exists.
- **Fares** use the road distance and traffic time from Google's Routes API, rounded the way the passenger sees
  them (km to 0.1, whole minutes), with the spec's rules. `RideEstimate.route` and `Ride.route` are Google's encoded
  polyline, drawn on the maps. Without a Google key: 503 "Place search isn't available right now…".
- **High demand** (fares × 1.3) when at least 3 rides are waiting and more are waiting than drivers are free.
- **The PIN** is 4 digits, only in the passenger's ride (the driver asks for it to start the trip).
- **Dispatch:** a waiting ride is offered to one driver at a time for 20 s, nearest free driver of that vehicle first.
- **No driver:** as soon as no driver could take the ride (none online with that vehicle, all on trips, or all skipped
  it), or nobody accepted within 3 minutes, it's `CANCELLED` with `noDriverFound: true` and `cancelReason` "No drivers
  are free near you right now. Try again." The passenger hears on their next poll. Live Trip then shows today's price
  for the same trip and "Try again · ₦…", which books it again (a new ride) without choosing the places again.
- **Cancelling:** the passenger can cancel until the trip starts (then 409 "Your trip has started, so it can't be
  cancelled. Use SOS if you need help."). A driver who cancels sends the ride back to `SEARCHING`, and it isn't
  offered to them again.
- **`driverLocation`** `{lat, lng}`: the driver's last position (from `POST /driver/location`, under 2 minutes old)
  while they're on the ride; `driverEtaMin` comes from it while `ACCEPTED`.
- **Waiting fee:** ₦25 for each whole minute from `arrivedAt` until the trip starts; `fareSoFar` includes it, and it's
  the final fare at completion.
- **Driver ID card QR:** `TR-JOS-00001.<16 hex>`, the card number and a keyed hash of it; `verify-driver` checks it
  against this ride's driver.

