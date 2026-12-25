# QA: stateless login tokens and quiet refresh

## What's new
- Login tokens are JWTs the backend doesn't store: a 15-minute access token and a 30-day refresh token.
- The app refreshes the access token before it runs out, and after a 401 refreshes once and retries, so screens never
  show a token error.
- One phone per account, logout and suspension work without sessions: checked at refresh, and the old phone is told
  at once by a silent push.
- After 30 days from entering the code the app goes back to Login.

## What it touches
Every request that needs a login (all repositories on the token client), login, logout, push registration, the
admin's suspend and reject. Backend: `auth/*`, `push/*`, `admin/AdminService`.

## Setup
- Backend in dev (code 123456). For quick expiry tests set `ACCESS_TOKEN_TTL=2m` (and `REFRESH_TOKEN_TTL=10m` for
  step 7) in the backend's `.env`, then restart it.
- Two phones (or a phone and an emulator) on a debug build. For steps 5 and 6, push set up (`docs/notifications.md`).

## Steps
1. Log in. **Expected:** home screen for the role; no change from before.
2. With `ACCESS_TOKEN_TTL=2m`, use the app for 5 minutes (open rides, profile, book). **Expected:** nothing fails and
   no error or toast about sessions; the backend log shows `/auth/refresh` about every 1–2 minutes.
3. Leave the app in the background for 5 minutes, then open a screen that loads data. **Expected:** it loads on the
   first try (refreshed before the request).
4. Turn on airplane mode after the access token has expired and open a screen. **Expected:** the usual offline
   message, still logged in. Turn the network back on and retry. **Expected:** it loads, no Login.
5. Log in with the same number on the second phone. **Expected:** the first phone goes to Login within seconds (push)
   saying the account is active on another phone; without push, at its next refresh (within 15 min, or 2 min with
   the short TTL).
6. In the admin app, suspend a driver who is logged in. **Expected:** the driver's phone goes to Login within
   seconds; logging in shows the suspension message when they try to go online.
7. With `REFRESH_TOKEN_TTL=10m`, wait 11 minutes after logging in and open a screen. **Expected:** Login, "You've
   been signed out. Log in again to continue."; one message, not one per request.
8. Log out. **Expected:** Login; no more ride or trip notifications on that phone.
9. Log in again on the same phone (without logging out first). **Expected:** nothing on any other phone changes.
10. Upgrade from the previous build while logged in. **Expected:** one Login (the old tokens aren't accepted), then
    normal use.

## Sign-off
| Platform | Tester | Date | Result |
|---|---|---|---|
| Android | | | |
| iOS | | | |
