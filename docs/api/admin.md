# Admin API on the phone (design 41 Aika dispatch)

Envelope `{status, message, data}`; bearer token of an admin account (403 otherwise). The desktop admin app uses the
same `/admin/overview`.

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| GET | `/admin/overview` | | flat object of numbers, e.g. `{ "ridesToday": 412, "openComplaints": 4 }`; shown as cards on the phone's Overview |
| GET | `/admin/dispatch/summary` | | `{ waiting, onJobs, aikasFree }` |
| GET | `/admin/errands` | `tab` = `requests` (waiting for approval) \| `active` (confirmed, under way) | `[AdminErrand]` |
| POST | `/admin/errands/{id}/confirm` | | `AdminErrand`; also marks its Aika unavailable |
| POST | `/admin/errands/{id}/decline` | | `AdminErrand`; the passenger is told |
| POST | `/admin/errands/{id}/reassign` | `{ aikaId }` | `AdminErrand` with the new Aika |
| GET | `/admin/aikas` | | `[Aika]` (docs/api/errands.md) |
| PUT | `/admin/aikas/{id}` | `{ available }` | `Aika` |

The phone refreshes dispatch every 15 seconds.

```jsonc
// AdminErrand: "request" is the passenger's ErrandRequest (docs/api/errands.md)
{ "id": "x1", "code": "#AK-2099", "at": 1764755280000, "status": "REQUESTED",
  "passengerName": "Amina Yusuf", "passengerPhone": "0802 555 0198", "payment": "Cash on completion",
  "title": "House cleaning", "distanceKm": 7, "total": 2180,
  "request": { "need": "HOME_SERVICE", "size": "MEDIUM", "weightKg": 10, "note": "…", "deliverTo": { "name": "21 Zaria Road, Jos North" } },
  "aika": { "id": "k4", "name": "Peter Gyang", "available": true, "rating": 4.8, "aikaId": "TR-AK-090" } }
```
