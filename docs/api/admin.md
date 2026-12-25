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

## Drivers (desktop admin app, Drivers screen)

Checks are done in person at the office (NIN, next of kin, licence, vehicle papers, the vehicle). HQ records the vehicle
seen there (any time; again when a driver changes vehicle), then approves, which gives the driver a Tin Ride ID
(`TR-JOS-00001`, on the card and its QR). The phone app doesn't collect vehicle details.

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| GET | `/admin/drivers` | `status` = `pending` \| `approved` \| `rejected` \| `suspended` \| `flagged`, `page`, `size` (≤ 100) | `{ items: [AdminDriver], page, size, total }`, newest sign-ups first |
| GET | `/admin/drivers/{id}` | | `AdminDriver` |
| PUT | `/admin/drivers/{id}/vehicle` | `{ vehicleType: CAR \| KEKE \| MOTORCYCLE, vehicleModel, vehicleColor, plateNumber }` | `AdminDriver`. Any status. The plate is stored in capitals with single spaces; one already on another driver is a 409 naming them |
| POST | `/admin/drivers/{id}/approve` | none (uses the saved vehicle), or the same vehicle body to save it at once | `AdminDriver` (also reinstates a rejected or suspended driver); 400 "Add the vehicle checked at the office before approving." without one |
| POST | `/admin/drivers/{id}/reject` | `{ reason }` (shown to the driver) | `AdminDriver`; not for approved drivers (suspend instead) |
| POST | `/admin/drivers/{id}/suspend` | `{ reason }` | `AdminDriver`; the driver goes offline and is logged out; refused while they're on a trip |

```jsonc
// AdminDriver
{ "id": "…", "name": "Ibrahim Yakubu", "phoneNumber": "+2348031234567", "status": "PENDING", "statusReason": null,
  "signedUpAt": "2026-12-23T09:00:00Z", "dateOfBirth": "1990-05-14", "gender": "MALE", "idNumber": null,
  "approvedAt": null, "vehicleType": null, "vehicleModel": null, "vehicleColor": null, "plateNumber": null,
  "online": false, "completedTrips": 0, "profileImage": null, "commissionOwed": 0, "flagged": false, "flagReason": null, "deleted": false,
  "rating": 4.6, "ratingCount": 37, "lowRating": false }
```

`GET /admin/overview` (backend) returns `driversWaitingForApproval`, `driversOnline`, `ridesToday`, `ridesSearching`,
`ridesUnderWay`, `passengers`, `paymentsToCheck`, `driversFlagged`, `driversLowRating`.

### Ratings
- `rating` is the average of the driver's last 100 passenger ratings (one decimal, null under 3); `ratingCount` all of
  them. `lowRating`: under 4.0 with 10 or more ratings; shown as a "Low rating" badge. `driversLowRating` on the
  overview counts them ("Drivers below 4.0").
- `GET /admin/drivers/{id}/ratings` → the last 20, newest first: `[{ rideId, rideTitle ("Terminus → Jos Main Market"),
  stars, tags, note, at }]`.
- For now nothing happens automatically on a low rating: HQ reads them and follows up.

## Commission payments (desktop admin app, Payments screen and the driver's page)

Every payment is approved by Tin HQ; each approval issues a receipt (`TR-PAY-000123`, PDF) that is never changed or
deleted. Flagging is automatic (docs/api/driver.md, Commission and the flag); Tin HQ can also flag or clear by hand.

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| GET | `/admin/payments` | `status` = `pending` \| `approved` \| `rejected` \| `all`, `page`, `size` | `{ items: [AdminPayment], … }`, newest first |
| POST | `/admin/payments/{id}/approve` | `{ amount }` received (left out: what the driver entered) | `AdminPayment` with `receiptNumber`; 409 if already checked |
| POST | `/admin/payments/{id}/reject` | `{ reason }` (shown to the driver) | `AdminPayment` |
| POST | `/admin/payments/{id}/reverse` | `{ reason }` | the reversal `AdminPayment` (negative amount, own receipt); 409 if already reversed |
| GET | `/admin/drivers/{id}/commission` | | `{ owed, credit, limit, flagged, flaggedManually, flagReason, flaggedAt, payments: [AdminPayment], flagHistory: [{ flagged, reason, by, owed, at }] }` |
| POST | `/admin/drivers/{id}/payments` | `{ amount, note }`: cash at the office | `AdminPayment`, approved and receipted at once |
| POST | `/admin/drivers/{id}/flag` \| `unflag` | `{ reason }` | the driver's commission, as above |

```jsonc
// AdminPayment: method BANK_TRANSFER | CASH | REVERSAL; status PENDING | APPROVED | REJECTED.
// proofUrl (the driver's bank receipt) and receiptUrl (the Tin Ride PDF) open without a login for a day.
{ "id": "…", "driverId": "…", "driverName": "Ibrahim Yakubu", "driverPhone": "+234…", "driverIdNumber": "TR-JOS-00012",
  "method": "BANK_TRANSFER", "status": "PENDING", "claimedAmount": 5200, "amount": null, "driverOwes": 5200,
  "proofUrl": "…/files/proofs/…?e=…&s=…", "proofType": "image/jpeg", "createdAt": "…", "reviewedAt": null,
  "reviewedBy": null, "rejectReason": null, "note": null, "receiptNumber": null, "receiptUrl": null, "reversed": false }
```

## Fares (desktop admin app, Fares screen)

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/admin/fares` | | `{ rules: FareRules, updatedAt, updatedBy, exampleKm: 5, exampleMinutes: 15, exampleFares: { CAR, KEKE, MOTORCYCLE } }` |
| PUT | `/admin/fares` | `FareRules` | the same; 400 naming the setting when one is out of range |

```jsonc
// FareRules: naira, multipliers (×) and percentages. These are the spec's starting values.
{ "baseFare": 350, "perKm": 100, "perMinute": 15, "minimumFare": 600, "highDemandMultiplier": 1.3,
  "carFactor": 1.0, "kekeFactor": 0.7, "motorcycleFactor": 0.55, "goAndComeMultiplier": 2.0,
  "bookingFeePercent": 2.0, "waitingFeePerMinute": 25, "commissionPercent": 13.0, "commissionLimit": 5000 }
```

New quotes use saved rules at once. A ride already booked keeps its fare and the waiting fee it was booked with;
commission is taken at the rate in force when the trip ends. Allowed ranges: amounts ₦0–100,000 (per km ₦0–10,000,
per minute and waiting ₦0–1,000), high demand and Go & Come × 1–5, vehicle factors × 0.1–5, booking fee 0–30%,
commission 0–50%, commission limit ₦0–1,000,000.

