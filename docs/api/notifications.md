# Notifications API

| Method | Path | Body | Returns |
|--------|------|------|---------|
| POST | `/devices` | `{ token, platform: "android" \| "ios", rideUpdates: Boolean }` | none. After login, at every app start, and when the token or the Profile "Ride notifications" switch changes |
| DELETE | `/devices/{token}` | | none. At logout |

`rideUpdates` false: no trip updates for this passenger (drivers' requests are always sent).

## What the backend pushes

Every push carries `data`: `type`, `rideId`, `title`, `body`, `channel` (`ride_requests` or `trip_updates`).

| type | To | Title / body |
|------|----|--------------|
| `ride_request` | the driver offered the ride (urgent) | "New ride request · ₦1,102" / "Terminus → Jos Main Market · answer within 20 s" |
| `trip_update` | the passenger | "Your driver is on the way" / "Ibrahim is coming in a silver Toyota Corolla (PLT 482 JS)." |
| `trip_update` | the passenger | "Your driver is here" / "Waiting is ₦25 a minute from now. Your PIN is 4719." |
| `trip_update` | the passenger | "You've arrived" / "Pay ₦1,177 in cash. Thanks for riding with Tin Ride." |
| `trip_update` | the passenger | "No driver found" / "No drivers are free right now. Tap to try again." |
| `trip_update` | the passenger | "Your driver cancelled" / "We're finding you another driver." |
| `trip_cancelled` | the driver | "The passenger cancelled" / "The trip to … was cancelled. You're free for the next request." |

Tapping opens: `ride_request` and `trip_cancelled` Driver Home; `trip_update` the ride's Live Trip.

Android gets data-only messages (high priority for requests, 20 s time to live); iOS gets an APNs alert with sound.
