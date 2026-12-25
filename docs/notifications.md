# Push notifications: Firebase setup

Drivers get ride requests and passengers get trip updates as push notifications, through Firebase Cloud Messaging
(FCM), sent by the backend. Without the setup below everything still works; there are just no pushes (drivers then
only get requests while the app is open).

## Files and keys (none are committed)

| What | From Firebase (project `tinride-9ae8f`) | Put it in |
|------|------------------------------------------|-----------|
| Android app config | Project settings → Your apps → Android (`com.tinride`) → `google-services.json` | `composeApp/google-services.json` |
| iOS app config | Project settings → Your apps → iOS (`com.tinride`) → `GoogleService-Info.plist` | `iosApp/iosApp/GoogleService-Info.plist` |
| Apple push key | Apple Developer → Keys → "+" with Apple Push Notifications service → the `.p8` file, key ID, team ID | Firebase: Project settings → Cloud Messaging → Apple app configuration → APNs authentication key |
| Backend key | Project settings → Service accounts → Generate new private key (a JSON file) | the backend's `.env`: `FIREBASE_CREDENTIALS=<base64>` (below); a file path or the JSON itself also work |

To turn the downloaded key into one base64 line and put it in `.env`:

```sh
echo "FIREBASE_CREDENTIALS=$(base64 -i ~/Downloads/tinride-9ae8f-firebase-adminsdk-*.json | tr -d '\n')" >> .env
```

Then delete the downloaded file (or keep it outside the repo): the key is in `.env`, which isn't committed.

## How it works

- The app gets a Firebase token at start and sends it with `POST /devices` while someone is logged in (again when it
  changes, or when the Profile switch "Ride notifications" changes); logout removes it. Tokens belong to the login
  session: a login on another phone, a suspension or a logout stops pushes to the old one.
- **Drivers:** a ride is offered the moment one needs a driver (booking, a skip, a driver cancelling) and every few
  seconds for offers that ran out, with a high-priority push "New ride request · ₦1,102". With notifications on, a
  driver stays available for up to an hour with the app in the background or the phone locked.
- **Passengers:** driver on the way, driver arrived (with the PIN), trip ended (fare), no driver found, driver
  cancelled. Off when "Ride notifications" is off in Profile.
- **Android:** two channels, "Ride requests" (rings like a call, high priority) and "Trip updates". The backend sends
  data-only messages so the app builds the notification itself. (A full-screen alert on the lock screen isn't used:
  Google Play keeps that for calling and alarm apps.)
- **iOS:** the system shows the alert; `AppDelegate.swift` hands the token and taps to the shared code. Push capability
  is in `iosApp/iosApp/iosApp.entitlements`, background mode `remote-notification` in `Info.plist`.
- **App open:** no system notification. A request takes the driver to Home, where the card rings; trip updates show
  as a message.
- **Dev profile:** pushes are still sent, with "[dev]" before the title.

## Testing on phones

Push needs real phones (Android emulators with Google Play work; iOS simulators can't receive FCM reliably). Log in
on two phones (a driver online, a passenger), book, and lock the driver's phone.
