# QA: ratings after a trip

## What's new
- When a trip ends, the passenger sees "How was your trip with Ibrahim?" and five stars on the Trip complete card;
  the driver sees "Rate Amina" on the Trip done step. Below 5 stars, tags say what could be better; "Other" opens a
  note. The passenger can Skip.
- A trip can be rated once by each side, within 24 hours, from the trip screen or Trip details. It can't be changed.
- The averages are real: the driver's rating on Live Trip, the passenger's on the driver's trip screen, Profile, and
  the Rating figure on the driver's Trips. They show once someone has 3 ratings; until then "—" or nothing.
- Admin desktop: each driver's average and count, a "Low rating" badge (under 4.0 with 10 or more), their last 20
  ratings with tags and notes, and "Drivers below 4.0" on the Overview. Nothing happens automatically.

## What it touches
Live Trip (26), driver trip (36), Trip details, driver Trips (37), Profile; admin Drivers and Overview.
Backend: `com.tinride.rating`, table `ride_ratings`, two new columns on `users` (`rating_average`, `rating_count`).

## Setup
- Backend in dev (code 123456) with this build. One approved driver; three or more passenger accounts.
- Admin desktop logged in.

## Steps
1. Passenger books, driver completes the trip. **Expected:** the passenger's card shows the stars under "Pay Ibrahim
   ₦… cash"; the driver's Trip done step shows "Rate <first name>" above Back to Home.
2. Passenger taps 3 stars. **Expected:** the tags Driving, Late, Car condition, Rude, Wrong route, Other, and Send
   rating. Tap Late and Other. **Expected:** a note box. Type a note, Send. **Expected:** "Thanks for rating", three
   stars filled, "Late · Other" under them; the stars can't be tapped.
3. Passenger taps 5 stars on another trip. **Expected:** no tags, just Send rating.
4. Driver taps 4 stars, Rude, Send. **Expected:** "Thanks for rating" with the stars; Back to Home still works.
5. On a new trip, passenger taps Skip. **Expected:** the stars go away. Open the trip from Activity → Trip details.
   **Expected:** a card with the stars; rating there works the same and then shows what was given.
6. Open Trip details of a trip rated in step 2. **Expected:** the stars given, not changeable.
7. Wait (or set the server clock) 24 hours past a trip's end without rating it. **Expected:** Trip details shows no
   rating card.
8. Rate the driver on 3 trips (5, 4, 3). **Expected:** driver Trips shows Rating "4.0 ★"; driver Profile shows
   "★ 4.0 driver rating"; a new passenger sees "★ 4.0" on Live Trip once the driver accepts. With 1 or 2 ratings these
   show "—" or nothing.
9. Admin → Drivers → that driver. **Expected:** "Rating 4.0 ★ from 3 ratings" and RECENT RATINGS listing each with
   stars, date, the route, tags and note, newest first.
10. Give a driver 10 ratings averaging under 4.0. **Expected:** "Low rating" badge in the list and on their page;
    Overview's "Drivers below 4.0" counts them. Nothing else happens to the driver.
11. Offline, tap Send rating. **Expected:** a message saying the rating couldn't be sent; the stars stay so you can
    try again.

## Sign-off
| Tester | Device / OS | Build | Date | Result |
|--------|-------------|-------|------|--------|
|        |             |       |      |        |
