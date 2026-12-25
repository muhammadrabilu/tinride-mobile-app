# Driver API (design 35 Driver Home)

Envelope `{status, message, data}`; bearer token. Missing fields show "—" in the app.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/driver/summary` | | `DriverSummary` |
| POST | `/driver/availability` | `{ online: Boolean }` | `DriverSummary`; 403 with a message until Tin HQ approves the driver, while suspended, or while flagged for commission ("You owe ₦5,200 in commission. Pay it and upload the receipt to keep driving.") |
| POST | `/driver/location` | `{ lat, lng }` | none. Sent with each poll while online and on the trip screen: the passenger's map and nearest-driver dispatch use it |
| GET | `/driver/requests/next` | | `RideRequest`, or `data: null` when nothing is offered. Polled every 5 s while online |
| POST | `/driver/requests/{id}/accept` | | none (the ride then belongs to the driver) |
| POST | `/driver/requests/{id}/skip` | | none |

```jsonc
// DriverSummary
{ "online": true, "todayEarnings": 18400, "todayTrips": 12, "onlineMinutes": 320,
  "commissionOwed": 3200, "commissionLimit": 5000, "flagged": false, "flagMessage": null }

// RideRequest
{ "id": "rq1",
  "pickup": { "name": "Bauchi Road, Jos North" }, "pickupDistanceKm": 1.1, "pickupEtaMin": 3,
  "dropoff": { "name": "Jos Main Market" }, "tripDistanceKm": 5.2, "tripDurationMin": 14,
  "fare": 1432, "commission": 186, "driverKeeps": 1246,   // 13% commission, naira
  "expiresInSec": 18 }                                    // the ringed number on the card
```

Polling stands in for realtime; when a WebSocket exists, push the same `RideRequest`.

**Dispatch (backend):** one waiting ride is offered to one driver at a time for 20 s (`expiresInSec`), the nearest
free driver of the ride's vehicle type first (by `POST /driver/location`), then whoever has waited longest. Skipping
or letting it run out passes it on; it isn't offered to that driver again. A ride is also offered the moment it
needs a driver (booking, a skip, a cancel), with a push (docs/api/notifications.md). Drivers who polled in the last 30 s
get offers, and so do drivers with notifications on who were in touch within the hour (app in the background). Accepting a ride no longer offered to you: 409 "This request is no longer
available."

## Driver work screens (designs 33, 36–40)

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| GET | `/driver/trips` | `filter` = `all` \| `completed` \| `cancelled`, `page` (30 a page) | `DriverTrips`, newest first |
| GET | `/driver/trips/{id}` | | `TripDetails` (docs/api/activity.md); 404 for a trip that isn't theirs |
| GET | `/driver/earnings` | `period` = `today` \| `week` \| `month` | `DriverEarnings` |
| GET | `/driver/commission` | | `DriverCommission` |
| POST | `/driver/commission/receipt` | multipart `file` (JPEG, PNG or PDF, ≤ 10 MB), optional `amount` | `DriverCommission` with `receiptPending: true`; 409 while one is still being checked |
| GET | `/driver/id-card` | | `DriverIdCard` |
| GET | `/driver/tools` | `window` = `now` \| `1h` \| `2h` | `DriverTools` |
| PUT | `/driver/services` | `DriverServices` | `DriverServices` |
| GET | `/driver/trip` | | `DriverTrip`, or `data: null` with no trip; polled every 5 s on the trip screen |
| POST | `/driver/trip/{id}/arrived` \| `start` \| `complete` \| `cancel` \| `sos` | `start`: `{ pin }` | `DriverTrip`; `start` with the wrong PIN → 422 and a message |

Accepting a request (`/driver/requests/{id}/accept`) should create the `DriverTrip`; the app opens the trip screen.
`DriverTrip.route` is the encoded road route for the map; `cancel` sends the ride back to other drivers; `complete`
returns the final fare (with waiting fees). The trip has no PIN: the passenger gives it at pickup.

```jsonc
// DriverTrips: items are ActivityItem (docs/api/activity.md) with "person": "Ahmed D." and "amount" = what the driver
// kept (fare − commission; null when cancelled). The week is Monday to now, completed trips only. "rating" is the
// driver's average of their last 100 ratings, null until they have 3 (the app shows "—"). A ride the driver cancelled (it went to another driver) stays in their list
// as CANCELLED.
{ "weekKept": 5857, "weekTrips": 5, "weekDistanceKm": 26.0, "rating": null, "items": [ … ], "page": 0, "hasMore": false }

// DriverEarnings ("days" only for the week, Monday first)
{ "label": "Mon to Sat, 9 to 14 Nov", "kept": 96300, "faresCollected": 110690, "commission": 14390, "jobs": 64,
  "days": [ { "label": "Mon", "kept": 13800, "today": false }, … ], "commissionOwed": 3200, "commissionLimit": 5000,
  "flagged": false }

// DriverCommission: owed never below 0 ("credit" is what was paid ahead); receipts open by "url" (a PDF, signed, a day)
{ "owed": 3200, "credit": 0, "limit": 5000, "flagged": false, "flaggedManually": false, "flagReason": null,
  "receiptPending": false, "pendingAmount": null, "rejectedReason": null,
  "bankName": "…", "accountNumber": "…", "accountName": "…",
  "recent": [ { "title": "Main Market ride", "fare": 1432, "commission": 186 } ],
  "receipts": [ { "number": "TR-PAY-000123", "amount": 5200, "method": "Bank transfer", "issuedAt": "2027-01-04T09:30:00Z",
                  "url": "https://…/files/receipts/TR-PAY-000123.pdf?e=…&s=…" } ] }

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

## Rating the passenger (36's "Trip done" step, Trip details)

`POST /driver/trips/{id}/rating` with `{ stars: 1–5, tags, note? }` returns `MyRating` `{ stars, tags }`. Tags:
`Late at pickup`, `Rude`, `Didn't pay`, `Messy`, `Other`. The same rules as the passenger's (`rides.md`): once, never
changed, only the ride's own driver, only once completed and for 24 hours. `DriverTrip` (`/driver/trip`) and
`/driver/trips/{id}` carry `myRating` and `canRate`; the passenger's `rating` on `/driver/trip` is their average (null
under 3).

## Registration (designs 03, 32, 34)

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/driver/onboarding` | | `DriverOnboarding` |

Sign up itself is `POST /auth/register` (docs/api/auth.md).

```jsonc
// DriverOnboarding: steps 1 Apply · 2 Office visit (identity checks are done there, not in the app) · 3 Identity and
// documents · 4 Vehicle · 5 Training · 6 Approved. The backend sends 2 until Tin HQ approves, then 6.
// status PENDING | APPROVED | REJECTED | SUSPENDED; statusReason is Tin HQ's reason for the last two.
{ "approved": false, "step": 2, "status": "PENDING", "statusReason": null,
  "appointment": { "at": "Mon 16 Nov · 10:00 AM", "address": "<office address>, Jos" },
  "documents": [ { "name": "Driver's licence", "note": "Valid" }, … ] }

```

Until `approved`, Driver Home shows "Finish your registration" and the driver can't go online. Tin HQ approves in the
desktop admin app after the office visit (docs/api/admin.md, Drivers).

## Commission and the flag

- **Owed** = the commission of every completed ride (13% of its fare, at the time) minus the payments Tin HQ approved.
  A receipt waiting to be checked doesn't lower it.
- **Flagged automatically** when a completed ride brings what they owe to the limit (₦5,000, set in Fares), when a
  lower limit is saved, or when a payment is reversed. Flagged: can't go online, gets no new rides; a trip in progress
  is finished, then they go offline. A push says so (`type: "commission"`, opens the Commission screen).
- **Cleared** when an approved payment brings them under the limit (push "Payment received"), or a higher limit is
  saved. A flag Tin HQ set by hand (`flaggedManually`) is only cleared by Tin HQ; one Tin HQ cleared by hand lasts until
  the next completed ride brings them to the limit again.
- **Paying:** bank transfer to the account shown, then upload the receipt (one at a time); or cash at the office,
  which Tin HQ records. Every approved payment gets a numbered Tin Ride receipt (TR-PAY-000123) that is never changed;
  a mistake is undone by a reversal with its own receipt.
