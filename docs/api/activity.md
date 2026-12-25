# Activity API (design 18 Activity)

Envelope `{status, message, data}`; bearer token.

| Method | Path | Query | Returns |
|--------|------|-------|---------|
| GET | `/activity` | `tab` = `trips` \| `aika` \| `scheduled` \| `receipts`, `page` (30 a page) | `[ActivityItem]`, newest first; a page under 30 is the last |
| GET | `/rides/{id}/details` | | `TripDetails`; 404 for someone else's ride |

The ride in progress at the top of Trips comes from `GET /rides/active` (`docs/api/rides.md`). The app groups items
by the day of `at` in the phone's time zone ("TODAY", "SUN 29 NOV").

```jsonc
// ActivityItem
{ "id": "a1", "title": "Bauchi Road, Jos North → Jos Main Market", "at": 1764663120000,
  "vehicle": "CAR",           // CAR | KEKE | MOTORCYCLE
  "distanceKm": 5.2,
  "amount": 1432,             // naira; null shows "—" (e.g. cancelled)
  "status": "COMPLETED" }     // COMPLETED | CANCELLED | SCHEDULED | IN_PROGRESS

// TripDetails (passenger: /rides/{id}/details; driver: /driver/trips/{id}). Times epoch ms.
// tripFare = booked fare, waitingFee = added by waiting, total = paid in cash (null when cancelled);
// commission and kept only for drivers. person: the driver (for passengers) or "Amina M." (for drivers);
// vehicleDetails: the driver's car, for passengers.
{ "id": "…", "status": "COMPLETED", "pickup": { "name": "Terminus", … }, "dropoff": { "name": "Jos Main Market", … },
  "vehicle": "CAR", "goAndCome": false, "requestedAt": …, "startedAt": …, "endedAt": …, "distanceKm": 5.2, "durationMin": 14,
  "tripFare": 1102, "waitingFee": 0, "total": 1102, "commission": 143, "kept": 959, "cancelReason": null,
  "person": "Amina M.", "vehicleDetails": null, "route": "<encoded polyline>" }
```

**Backend:** `trips` lists the passenger's completed and cancelled rides (the one under way comes from `/rides/active`);
`aika`, `scheduled` and `receipts` are empty lists until errands and scheduling have a backend.
