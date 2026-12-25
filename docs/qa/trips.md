# QA: trips history and trip details

## What's new
- The driver's Trips tab (37) and the passenger's Activity → Trips (18) now come from the backend: real completed and
  cancelled trips, newest first, 30 at a time (more load as you scroll), pull down to refresh.
- Tapping a trip opens Trip details: the route on the map, when, the vehicle and the other person, the fare (with
  commission and what was kept for drivers), why it was cancelled, and "Get help with this trip".
- A ride a driver cancelled (it went to another driver) stays in that driver's Trips as Cancelled.

## What it touches
Driver Trips tab, passenger Activity tab, the new Trip details screen, the driver's cancel step (now recorded).
Backend: `TripHistoryService`, `ride_cancellations`.

## Setup
- Backend in dev (code 123456) with this build. A driver approved with a car on one phone, a passenger on another.

## Steps
1. Passenger books, driver accepts and completes the trip. Driver → Trips. **Expected:** the trip at the top under
   TODAY: "Pickup → Drop-off", time · passenger's first name and initial · km, what they kept, Completed. The week
   header shows kept, trips and km; Rating "—".
2. Tap it. **Expected:** Trip details with the route on the map, Passenger "Amina M.", distance and time, Trip fare,
   Fare collected, Tin Ride commission and You kept.
3. Passenger → Activity → Trips. **Expected:** the same trip with the fare paid and the vehicle; tapping it shows
   the driver's name and car, and You paid; no commission.
4. Passenger books and cancels. **Expected:** in Activity as Cancelled with "—"; details say "No charge" and why.
5. Passenger books; driver accepts then cancels (a second driver online takes it). **Expected:** the first driver's
   Trips → Cancelled lists it; its details say it went to another driver. The second driver's Completed lists it once
   finished.
6. Trips filters: All / Completed / Cancelled each show only theirs; an empty filter says so.
7. Pull down on either list. **Expected:** the spinner, then the list refreshed.
8. With over 30 trips (or many test trips), scroll to the end. **Expected:** "Loading more…" then older trips; no
   duplicates.
9. During a trip, go back to Activity. **Expected:** the ride is in IN PROGRESS at the top, not in the list; after
   it's completed and you come back, it's in the list.
10. Trip details → Get help with this trip. **Expected:** the complaint form opens with the trip attached.
11. Airplane mode, pull to refresh. **Expected:** the list stays, with a message that you're offline.

## Sign-off
| Platform | Tester | Date | Result |
|---|---|---|---|
| Android | | | |
| iOS | | | |
