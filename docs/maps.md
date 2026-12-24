# Google Maps: keys and setup

Tin Ride uses Google Maps Platform for place search, road routes (fares) and the maps on screen. There are three keys,
each restricted so a leaked one can't be used elsewhere. None of them is committed.

| Where | APIs to turn on | Restrict to | Put it in |
|-------|-----------------|-------------|-----------|
| Backend | Places API (New), Routes API, Geocoding API | the server's IP address | `GOOGLE_MAPS_API_KEY` in the backend's `.env` |
| Android app | Maps SDK for Android | Android apps: package `com.tinride` and its SHA-1 signing fingerprint (debug and release) | `MAPS_API_KEY=…` in `local.properties` |
| iOS app | Maps SDK for iOS | iOS apps: bundle ID `com.tinride` | `GMS_API_KEY=…` in `iosApp/Configuration/Secrets.xcconfig` |

Billing must be on in the Google Cloud project; Google charges per search, route and map load after the free monthly
credit. The backend asks only for the fields it uses and keeps chosen places for 30 days, to keep costs down.

**Without keys** everything still builds and runs: the apps show the drawn map (`MapPlaceholder`), and the backend
answers place search and fares with "Place search isn't available right now…".

## Getting the Android SHA-1

```sh
./gradlew :composeApp:signingReport   # "SHA1" under the debug and release variants
```

## How it fits together

- `TinMap` (`composeApp/.../ui/screens/component/TinMap.kt`): pins, route and "my location"; styled from `Colors.kt`.
  Android draws it with Maps Compose; iOS with the Google Maps SDK in Swift (`iosApp/iosApp/GoogleMapBridge.swift`),
  registered in `AppDelegate.swift` when `GMS_API_KEY` is set. The SDK is a Swift package (10.x, the last for iOS 16).
- Locations: `LocationSource` (fused location on Android, Core Location on iOS). Passenger Home asks once (unless
  Location is off in Profile); drivers are asked when they go online, and send their position every 5 s while online.
- The backend calls Google itself (`maps/GoogleMapsClient`), so the apps never hold the server key.
