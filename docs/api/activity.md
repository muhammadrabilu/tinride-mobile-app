# Activity API (design 18 Activity)

Envelope `{status, message, data}`; bearer token.

| Method | Path | Query | Returns |
|--------|------|-------|---------|
| GET | `/activity` | `tab` = `trips` \| `aika` \| `scheduled` \| `receipts` | `[ActivityItem]`, newest first |

The ride in progress at the top of Trips comes from `GET /rides/active` (`docs/api/rides.md`). The app groups items
by the day of `at` in the phone's time zone ("TODAY", "SUN 29 NOV").

```jsonc
// ActivityItem
{ "id": "a1", "title": "Bauchi Road, Jos North → Jos Main Market", "at": 1764663120000,
  "vehicle": "CAR",           // CAR | KEKE | MOTORCYCLE
  "distanceKm": 5.2,
  "amount": 1432,             // naira; null shows "—" (e.g. cancelled)
  "status": "COMPLETED" }     // COMPLETED | CANCELLED | SCHEDULED | IN_PROGRESS
```
