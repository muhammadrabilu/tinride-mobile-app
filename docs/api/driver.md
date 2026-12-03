# Driver API (design 35 Driver Home)

Envelope `{status, message, data}`; bearer token. Missing fields show "—" in the app.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/driver/summary` | | `DriverSummary` |
| POST | `/driver/availability` | `{ online: Boolean }` | `DriverSummary` |
| GET | `/driver/requests/next` | | `RideRequest`, or `data: null` when nothing is offered. Polled every 5 s while online |
| POST | `/driver/requests/{id}/accept` | | none (the ride then belongs to the driver) |
| POST | `/driver/requests/{id}/skip` | | none |

```jsonc
// DriverSummary
{ "online": true, "todayEarnings": 18400, "todayTrips": 12, "onlineMinutes": 320,
  "commissionOwed": 3200, "commissionLimit": 5000 }

// RideRequest
{ "id": "rq1",
  "pickup": { "name": "Bauchi Road, Jos North" }, "pickupDistanceKm": 1.1, "pickupEtaMin": 3,
  "dropoff": { "name": "Jos Main Market" }, "tripDistanceKm": 5.2, "tripDurationMin": 14,
  "fare": 1432, "commission": 186, "driverKeeps": 1246,   // 13% commission, naira
  "expiresInSec": 18 }                                    // the ringed number on the card
```

Polling stands in for realtime; when a WebSocket exists, push the same `RideRequest`.

## Driver work screens (designs 33, 36–40)

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| GET | `/driver/trips` | `filter` = `all` \| `completed` \| `cancelled` | `DriverTrips` |
| GET | `/driver/earnings` | `period` = `today` \| `week` \| `month` | `DriverEarnings` |
| GET | `/driver/commission` | | `DriverCommission` |
| POST | `/driver/commission/receipt` | multipart `file` (image or PDF, ≤ 10 MB) | `DriverCommission` with `receiptPending: true` |
| GET | `/driver/id-card` | | `DriverIdCard` |
| GET | `/driver/tools` | `window` = `now` \| `1h` \| `2h` | `DriverTools` |
| PUT | `/driver/services` | `DriverServices` | `DriverServices` |
| GET | `/driver/trip` | | `DriverTrip`, or `data: null` with no trip; polled every 5 s on the trip screen |
| POST | `/driver/trip/{id}/arrived` \| `start` \| `complete` \| `cancel` \| `sos` | `start`: `{ pin }` | `DriverTrip`; `start` with the wrong PIN → 422 and a message |

Accepting a request (`/driver/requests/{id}/accept`) should create the `DriverTrip`; the app opens the trip screen.

```jsonc
// DriverTrips: items are ActivityItem (docs/api/activity.md) with "person": "Ahmed D."
{ "weekKept": 5857, "weekTrips": 5, "weekDistanceKm": 26.0, "rating": 4.9, "items": [ … ] }

// DriverEarnings ("days" only for the week, Monday first)
{ "label": "Mon to Sat, 9 to 14 Nov", "kept": 96300, "faresCollected": 110690, "commission": 14390, "jobs": 64,
  "days": [ { "label": "Mon", "kept": 13800, "today": false }, … ], "commissionOwed": 3200, "commissionLimit": 5000 }

// DriverCommission
{ "owed": 3200, "limit": 5000, "receiptPending": false, "bankName": "…", "accountNumber": "…",
  "recent": [ { "title": "Main Market ride", "fare": 1432, "commission": 186 } ] }

// DriverIdCard: "qr" is the opaque card code passengers scan (see docs/api/rides.md, Driver ID card QR)
{ "name": "Ibrahim Yakubu", "idNumber": "TR-JOS-20481", "vehicle": "Keke Napep", "vehicleType": "KEKE", "plate": "482 JS",
  "validUntil": "Dec 2026", "approved": true, "qr": "<code>" }

// DriverTools: x, y place a zone on the heat map (0..1); heat 0..1 sizes its spot; level VERY_BUSY | BUSY | QUIET
{ "zones": [ { "name": "Terminus Market", "short": "Terminus", "level": "VERY_BUSY", "multiplier": 1.6, "minutesAway": 6,
               "x": 0.34, "y": 0.42, "heat": 1.0 } ],
  "services": { "rides": true, "errands": true, "deliveries": true, "goAndCome": true, "scheduled": false } }

// DriverTrip: status TO_PICKUP → ARRIVED → IN_TRIP → COMPLETED (or CANCELLED)
{ "id": "t1", "status": "TO_PICKUP", "passenger": { "name": "Ahmed Danladi", "rating": 4.8, "trips": 86, "phone": "…" },
  "pickup": { "name": "Bauchi Road, Jos North" }, "dropoff": { "name": "Jos Main Market" }, "fare": 1432,
  "etaMin": 3, "distanceKm": 1.1, "instruction": { "distanceM": 250, "text": "Turn right onto Bauchi Road", "turn": "RIGHT" } }
```

`sos` should alert Tin Ride with the trip and the driver's last location; the app then dials 112.

## Registration (designs 03, 32, 34)

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/driver/onboarding` | | `DriverOnboarding` |
| POST | `/driver/onboarding/kyc` | `DriverKyc` | `DriverOnboarding` (step moves to 3) |

Sign up itself is `POST /auth/register` (docs/api/auth.md).

```jsonc
// DriverOnboarding: steps 1 Apply · 2 NIN and next of kin · 3 Office visit · 4 Document check · 5 Training · 6 Approved
{ "approved": false, "step": 3,
  "appointment": { "at": "Mon 16 Nov · 10:00 AM", "address": "<office address>, Jos" },
  "documents": [ { "name": "Driver's licence", "note": "Valid" }, … ] }

// DriverKyc
{ "nin": "12345678901", "nextOfKinName": "Mary Danladi", "nextOfKinRelationship": "Spouse", "nextOfKinPhone": "08059876543",
  "homeAddress": "12 Bauchi Road, Jos North", "vehicle": "KEKE" }
```

Until `approved`, Driver Home shows "Finish your registration" and the server should send no ride requests.
