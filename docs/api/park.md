# Park API (designs 12 Park dashboard, 16 Park account)

Envelope `{status, message, data}`; bearer token (park accounts). Every field is optional; the app shows "—" or an
empty section for what's missing.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/park/dashboard` | | `ParkDashboard` |
| POST | `/park/accepting` | `{ accepting: Boolean }` | none; the app updates at once and reverts on failure |
| GET | `/park/account` | | `ParkAccount` |

```jsonc
// ParkDashboard
{ "park": { "name": "Plateau Express Park", "address": "Terminus Road, Jos North", "since": 2014, "badge": "Gold verified" },
  "acceptingBookings": true, "unreadNotifications": 1,
  "bookingsToday": 19, "bookingsThisHour": 4, "seatsFilledPercent": 74, "seatsTotal": 94,
  "toCollect": 237500, "boarded": 31, "boardingTotal": 69, "departuresLeft": 2,
  "nextDeparture": { "route": "Jos → Abuja", "time": "8:00 AM", "vehicle": "Luxury 18-seater", "bay": "Bay 2",
                     "plate": "JOS-482-XA", "leavesAt": 1764673200000, "seatsBooked": 15, "seats": 18, "waitlist": 3 },
  "demand": { "searches": 47, "route": "Jos → Abuja", "day": "Friday", "seatsLeft": 6, "potential": 188000 },
  "liveBookings": [ { "passengerName": "Ahmed Danladi", "seats": 2, "trip": "Jos → Abuja · Thu 3 Dec 8:00 AM", "bookedAt": 1764670000000 } ],
  "alert": { "title": "Union licence expires in 12 days", "detail": "Renew to keep your Gold badge" } }

// ParkAccount
{ "park": { ... as above },
  "verification": { "title": "Gold verified", "detail": "Top placement in passenger search", "level": 3, "levels": 3,
                    "checks": ["On-site visit", "50+ trips", "4.5★ rating"] },
  "plaque": { "installedOn": "12 Oct 2026", "qr": "<text in the gate QR>" },
  "ledger": { "ticketsSold": 412, "collected": 4856000, "cash": 3112000, "transfer": 1744000 },
  "team": [ { "name": "Danladi Pam", "role": "Dispatcher", "active": true } ],
  "plan": { "name": "Launch period — free", "detail": "No fees until 17 Feb 2027", "active": true } }
```

`leavesAt` and `bookedAt` are epoch ms; the app counts down and shows "just now" / "2 min ago" itself.

## Park tabs (designs 13 Departures, 14 Demand radar, 15 Routes & fares)

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| GET | `/park/departures` | `date` (ISO) | `[ParkDeparture]` for that day |
| POST | `/park/departures` | `NewDeparture` | the new `ParkDeparture` |
| GET | `/park/demand` | | `ParkDemand` |
| POST | `/park/demand/actions` | `{ id, action }` (`ADD_BUS`, `ADD_TRIP`, `NEW_ROUTE`, or `EARLY_SALES` for the peak alert) | none; Tin Ride follows up |
| POST | `/park/fares/apply` | `{ route, day, fare }` | none; the fare shows to passengers on that day |
| GET | `/park/routes` | | `[ParkRoute]` |
| POST | `/park/routes` | `{ name, fare }` | the new `ParkRoute` |
| PUT | `/park/routes/{id}` | `ParkRoute` (`active`, `fare`, `times`) | the saved `ParkRoute`; the app shows the change at once and puts it back on failure |

```jsonc
// ParkDeparture: status DEPARTED | BOARDING | SCHEDULED; expected is naira from seats booked
{ "id": "p1", "time": "6:30", "period": "AM", "route": "Jos → Abuja", "plate": "JOS-482-XA", "driver": "Danladi Pam",
  "status": "DEPARTED", "seatsBooked": 11, "seats": 18, "expected": 126500, "boarded": 0 }

// NewDeparture
{ "routeId": "r1", "date": "2026-12-03", "time": "8:00 AM", "plate": "JOS-118-KD", "driver": "Yakubu Dung", "seats": 18 }

// ParkDemand (the busiest day's bar is yellow)
{ "route": "Jos → Abuja", "growthPercent": 34, "days": [ { "label": "Mon", "searches": 22 }, … ],
  "missing": [ { "id": "m1", "title": "Jos → Abuja · Fri", "detail": "47 searches · 6 seats left", "potential": 188000,
                 "action": "ADD_BUS", "actionLabel": "Add a bus" } ],
  "pricing": { "day": "Friday", "route": "Jos → Abuja", "suggested": 12500, "min": 9500, "max": 16000,
               "expectedFullPercent": 82, "revenue": 369000, "revenueNote": "2 buses", "why": "…" },
  "compare": { "cheapest": 10500, "average": 12000, "yours": 11500, "highest": 14500,
               "rankTitle": "#1 rated", "rankDetail": "2nd cheapest of 5 parks · 62% of searches open your page" },
  "alert": { "title": "Christmas travel · 18–24 Dec", "detail": "…", "action": "Open December sales early" } }

// ParkRoute: the fare moves in ₦500 steps in the app; times like "6:30 AM"
{ "id": "r1", "name": "Jos → Abuja", "distanceKm": 230, "duration": "~4.5 h", "active": true, "fare": 11500,
  "times": ["6:30 AM", "8:00 AM", "10:30 AM", "2:00 PM"] }
```

## Park sign up (design 11)

`POST /auth/register` (no token), like driver sign up (docs/api/auth.md):

```jsonc
{ "parkName": "Plateau Express Park", "ownerName": "…", "phoneNumber": "+2348035550142", "city": "Jos, Plateau",
  "address": "Terminus Road, Jos North", "vehicles": 8, "routes": ["Abuja", "Kaduna"], "channel": "SMS", "role": "park" }
```

Sends the first code by SMS; the app opens the code screen. Documents, the on-site visit and approval are done with
Tin Ride after that (the other three steps on design 11).
