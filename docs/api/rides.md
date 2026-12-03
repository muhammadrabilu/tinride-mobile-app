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
- **Outside ride hours** (Monday–Friday, 10:00 AM – 3:30 PM), answer with a 4xx whose `message` says so. The app
  also disables Book outside those hours, using the phone's clock.

## Following a ride

| Method | Path | Returns |
|--------|------|---------|
| GET | `/rides/active` | The passenger's ride that hasn't finished, or `data: null` (or 204) if there is none. Called when Home opens |
| GET | `/rides/{id}` | `Ride`. **Live Trip polls this every 5 s** until the ride is `COMPLETED` or `CANCELLED` |
| POST | `/rides/{id}/cancel` | The `Ride`, now `CANCELLED`. Allowed while `SEARCHING`, `ACCEPTED` or `ARRIVED` |
| POST | `/rides/{id}/verify-driver` | Body `{ code }`, the text read from the QR on the driver's ID card. Returns `{ valid: Boolean, message?: String }` and, when valid, sets `driverVerified` |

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

The app only lets people pick a weekday between 10:00 AM and 3:30 PM (ride hours). The server should still reject
other times with a 422 and a message, which the app shows. Scheduled rides then appear in `GET /activity?tab=scheduled`.
