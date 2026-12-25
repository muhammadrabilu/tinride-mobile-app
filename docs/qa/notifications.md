# QA: Push notifications (ride requests and trip updates)

## What's new
Drivers get ride requests as notifications, also with the app closed or the phone locked, and stay available for up
to an hour in the background. Passengers get trip updates: driver on the way, arrived, trip ended, no driver found,
driver cancelled. Tapping a notification opens the right screen.

## What it touches
Backend: `push/*` (devices, Firebase sender, Notifier), offers made at once (`DispatchService.offerWaitingRides`).
App: `PushEvents`, `PushRepository`, Android `TinMessagingService` and channels, iOS `AppDelegate.swift`, App, Driver
Home, Book, logout.

## Setup
`docs/notifications.md`: both app config files, the APNs key in Firebase, `FIREBASE_CREDENTIALS` in the backend's
`.env`. Two real phones: an approved driver and a passenger. Backend in dev (code 123456; titles start with "[dev]").

## Steps
1. Driver: go online. **Expected:** asked for location, then notifications (first time). Refuse notifications on a
   second try: "Notifications are off: you'll only get ride requests while Tin Ride is open."
2. Driver: lock the phone. Passenger: book a car. **Expected:** within a few seconds the driver's phone rings: "New
   ride request · ₦…", pickup → drop-off. It goes away after 20 s.
3. Tap it within 20 s. **Expected:** Driver Home with the request card; accept works.
4. Passenger (app in the background). **Expected:** "Your driver is on the way · <name> is coming in a <colour>
   <model> (<plate>)." Tap: Live Trip.
5. Driver: I've arrived. **Expected:** passenger: "Your driver is here", with the PIN.
6. Start and complete. **Expected:** passenger: "You've arrived · Pay ₦… in cash."
7. Driver ignores a request (2 drivers online). **Expected:** after 20 s the second driver's phone rings.
8. Driver with Tin Ride open on Profile when a request comes. **Expected:** no notification; the app goes to Home and
   the card rings.
9. Passenger with Tin Ride open on Home when the driver accepts. **Expected:** a message in the app, not a
   notification.
10. Book with no driver online. **Expected:** passenger: "No driver found · … Tap to try again."; tap: Live Trip with
    Try again.
11. Passenger cancels after the driver accepted. **Expected:** driver: "The passenger cancelled".
12. Passenger: Profile → Ride notifications off, book again. **Expected:** no trip updates (the in-app screens still
    update).
13. Driver logs out, passenger books. **Expected:** nothing arrives on the logged-out phone.
14. Driver online, app in the background for 10 minutes, then a booking. **Expected:** the request still rings.

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
