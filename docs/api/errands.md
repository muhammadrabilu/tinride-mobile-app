# Errands API (designs 23 Errand, 24 Choose your Aika, 25 Aika tracking)

Envelope `{status, message, data}`; bearer token (passengers). Errands are paid to the Aika in cash; these endpoints
never take money. The server sets every price; the app only shows the lines it gets back.

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| POST | `/errands/estimate` | `ErrandRequest` | `ErrandEstimate`; the app calls it 0.4 s after each change on the form |
| GET | `/errands/aikas` | `need`, `filter` = `all` \| `available` \| `top` \| `hausa` | `[Aika]` |
| POST | `/errands` | `ErrandRequest` with `aikaId` | `Errand` (status `REQUESTED`); 409 with a message if that Aika was just taken |
| GET | `/errands/{id}` | | `Errand`; the app polls every 10 s until `COMPLETED` or `CANCELLED` |
| POST | `/errands/{id}/rate` | `{ stars: 1..5 }` | `Errand` with `rating` |

```jsonc
// ErrandRequest
{ "need": "BUY_FOR_ME",               // BUY_FOR_ME | HOME_SERVICE | INSPECTION | DELIVERY (the "Package" tab)
  "shopping": "Market shopping",      // Buy for me only: Market shopping | Groceries | Pharmacy | Food pick-up
  "items": [ { "name": "Rice", "qty": "1 bag" } ],
  "shop": null,                       // null: the Aika picks the best shop; otherwise the shop the passenger named
  "deliverTo": { /* Place, docs/api/rides.md */ },
  "budget": 25000,                    // optional, naira the passenger gives the Aika for the items
  "size": "MEDIUM",                   // SMALL | MEDIUM | LARGE
  "weightKg": 8, "urgent": false, "photoProof": true,
  "note": "Buy rice, tomatoes and eggs at Terminus Market.",  // the passenger's words for other needs
  "aikaId": "k1" }                    // POST /errands only

// ErrandEstimate
{ "lines": [ { "label": "Medium errand base", "amount": 800 }, { "label": "Distance 3 km × ₦120", "amount": 360 },
             { "label": "Weight 8 kg (15 kg included)", "amount": 0 }, { "label": "Buy for me service fee", "amount": 200 },
             { "label": "Booking fee 2%", "amount": 27 } ],
  "total": 1390, "distanceKm": 3, "includedKg": 15, "maxKg": 30 }   // distanceKm null until there's an address

// Aika
{ "id": "k1", "name": "Ibrahim Yakubu", "age": 34, "photo": "https://…", "rating": 4.9, "jobs": 412, "years": 3,
  "aikaId": "TR-AK-207", "skills": ["BUY_FOR_ME", "DELIVERY", "INSPECTION"], "languages": ["Hausa", "English"],
  "available": true, "etaMin": 6, "backInMin": null }

// Errand
{ "id": "e1", "code": "#AK-2041",
  "status": "ON_THE_WAY",             // REQUESTED | ON_THE_WAY | ARRIVED | IN_PROGRESS | COMPLETED | CANCELLED
  "aika": { /* Aika */ }, "request": { /* ErrandRequest */ }, "distanceKm": 5, "total": 1630,
  "rating": null, "progress": 0.4 }   // progress 0..1 along the route for the map; optional
```
