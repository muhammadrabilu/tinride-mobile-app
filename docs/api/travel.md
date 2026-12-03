# Travel API (designs 07 Travel, 08 Park detail, 09 Confirm details, 10 My bookings)

Envelope `{status, message, data}`; bearer token (passengers). Seats are paid for at the park: these endpoints never
take money. Dates are ISO (`2026-12-02`); times and day labels come from the server as display text.

| Method | Path | Query / body | Returns |
|--------|------|--------------|---------|
| GET | `/travel/routes` | `from` | `[TravelRoute]`, popular routes from that city |
| GET | `/travel/parks` | `from`, `to`, `date`, `seats` | `[ParkResult]`, parks on the route that day with at least `seats` free |
| GET | `/travel/parks/{id}` | `from`, `to`, `date` | `ParkTrip`: the park, the route and that day's departures |
| POST | `/travel/bookings` | `BookSeatsRequest` | `TravelBooking` (status `CONFIRMED`); 409 with a message if a seat was taken meanwhile |
| GET | `/travel/bookings` | | `[TravelBooking]`, newest first. The app shows My bookings instead of the search once this isn't empty |

```jsonc
// TravelRoute
{ "from": "Jos", "to": "Abuja", "distanceKm": 230, "duration": "~4.5 h", "parks": 5, "fromPrice": 10500 }

// ParkResult
{ "park": { /* TravelPark */ }, "price": 11500, "nextDeparture": "6:30 AM", "seatsLeft": 13 }

// TravelPark
{ "id": "pe", "name": "Plateau Express Park", "address": "Terminus Road, Jos North", "phone": "0803 555 0142",
  "badge": "Gold verified", "rating": 4.8, "onTimePercent": 97, "trips": 2140, "yearsOnTinRide": 12,
  "amenities": ["Air conditioning", "Free WiFi", "Phone charging", "Luggage space", "Luxury 18-seater"],
  "reviews": [ { "name": "Musa Ibrahim", "stars": 5, "text": "Left on time, clean bus…" } ],
  "goodToKnow": ["Arrive 30 minutes before departure with your booking code.", "…"] }

// ParkTrip
{ "park": { /* TravelPark */ }, "from": "Jos", "to": "Abuja", "day": "Wed 2 Dec", "duration": "~4.5 h", "distanceKm": 230,
  "departures": [ { "id": "d1", "time": "6:30 AM", "leavesAt": 1764653400000, "seats": 18, "taken": [2, 3, 4, 5, 16],
                    "price": 11500, "frontRowExtra": 1000 } ] }
// Seats 1 and 2 are the front row (beside the driver) and cost frontRowExtra more; the rest are rows of 2 + 2.

// BookSeatsRequest
{ "parkId": "pe", "departureId": "d1", "seats": [7, 8], "name": "Ahmed Danladi", "phone": "08031234567" }

// TravelBooking
{ "id": "b1", "code": "TR-48K2P9", "park": { /* TravelPark */ }, "from": "Jos", "to": "Abuja",
  "departs": "Thu 3 Dec · 8:00 AM", "leavesAt": 1764745200000, "seats": [7, 8], "total": 23000,
  "status": "CONFIRMED",            // CONFIRMED | LIVE (on the road) | COMPLETED | CANCELLED
  "vehicle": "Coaster 22-seater",
  "live": { "progress": 0.62, "arrivesInMin": 103, "coveredKm": 155, "shareUrl": "https://tinride.app/t/48K2P9" } }  // LIVE only
```
