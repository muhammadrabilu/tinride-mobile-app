# Login API

What the phone app expects for logging in: designs 05 Login and 04 Verify. The usual `{status, message, data}`
envelope; `message` is shown to the person as it is.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| POST | `/auth/login` | `{ phoneNumber: "+2348031234567", channel: "SMS" \| "WHATSAPP" }` | `{ resentCount: ms, sentBy: "SMS" \| "WHATSAPP" }`: the time before another code can be asked for, and how it went. 429 when asked too soon; 503 "We couldn't send your code. Try again in a minute."; 400 when the number was refused |
| POST | `/auth/validate-otp` | `{ phoneNumber, otp, deviceID }` | `{ token, refreshToken, user }`; `user.role` picks the home screen |
| POST | `/auth/refresh` | `{ token: refreshToken }` | `{ token }` |
| POST | `/auth/logout` | none (bearer) | none |

- **`channel`:** where to send the code; the app picks WhatsApp first. When WhatsApp can't deliver (no WhatsApp on
  the number, provider down), the server sends it by SMS: `sentBy` is `"SMS"` and `message` says so. `/auth/register`
  returns the same `{ resentCount, sentBy }`.
- **No `role` on login:** people only type their number. `user.role` in the `/auth/validate-otp` reply decides which
  home screen opens. The role is chosen once, at sign up (`/auth/register`).
- The app has no "I am not a robot" check (the design's box was left out), so the server's limits are the only
  protection: rate-limit `/auth/login` per number and per device.

## What the backend does (tinride-backend)

- **Phone numbers:** the same Nigerian mobile check as the app; stored and returned as `+2348031234567`. Anything else
  is a 400 "Enter a Nigerian mobile number…".
- **Login errors:** 404 "There's no Tin Ride account for this number. Sign up first." Any account can log in,
  whatever its role.
- **Code limits (429):** another code after 60 s: "We sent you a code a moment ago. Try again in a minute."; 5 codes
  an hour per number: "Too many codes requested. Try again in N minutes." (the wording `waitFromMessage` reads).
- **Codes:** 6 digits, 5 minutes, 5 tries ("That code isn't right. You have N tries left."), only the newest works.
- **Tokens (stateless JWTs, nothing stored on the server):**
  - Access token: 15 minutes, claims `sub` (user id), `role`, `ver`, `dev` (the `deviceID`), `typ: "access"`. Checked
    by signature and expiry only.
  - Refresh token: 30 days from entering the code, never extended or rotated, `typ: "refresh"`, signed with a
    different key: neither works in the other's place. Only `/auth/refresh` takes it.
  - `/auth/refresh` gives a new access token if the account still exists, its token version (`ver`) is unchanged and
    `dev` is still the account's phone; otherwise 401 "Your session has ended. Log in again to continue." After 30
    days the app goes to Login with that message.
- **One phone at a time:** `validate-otp` on another `deviceID` makes it the account's phone and bumps its token
  version. The old phone's refresh is then a 401 with `x-session-replaced: 1`, and the old phone gets a silent push
  `{type: "logged_in_elsewhere"}` at once. Its access token works until it expires (at most 15 minutes) unless the
  push gets there first. The same `deviceID` again changes nothing.
- **Logout** (`POST /auth/logout`, from the account's phone) stops the refresh token and removes the phone's push
  token; the access token runs out within 15 minutes. The app forgets both tokens straight away.
- **Suspended or rejected by Tin HQ:** the token version is bumped (refresh refused) and the phone gets a silent push
  `{type: "account_stopped"}`, so it goes to Login at once.
- **In the app** (`core/auth/TokenManager`, `TokenAuth`): the access token is refreshed before a request when it
  expires within 60 s; a 401 is refreshed once and the request retried, so screens never see it. One refresh at a
  time: concurrent requests wait for it. No connection during a refresh keeps the person logged in; a refused refresh
  logs out once.
- **Sign up again:** a number whose sign-up wasn't finished (code never entered) can sign up again, as any role;
  a finished one gets a 409 "This number already has a Tin Ride account. Log in instead."
- **Park sign up:** `POST /auth/register` with `{ parkName, ownerName, phoneNumber, city, address, vehicles, routes,
  channel, role: "park" }`; the account's name is the owner's.
- **Dev profile** (the backend run from the IDE, or `SPRING_PROFILES_ACTIVE=dev`): no code is sent; **123456**
  logs anyone in. Prod sends real codes and won't start with a fixed code.
- **No SMS provider yet:** in prod, codes are written to the backend's log (see its README).
- **Admins** can't sign up: `ADMIN_PHONE` in the backend's `.env` creates the admin account.

## Driver sign up (design 03)

`POST /auth/register` (no token)

```jsonc
{ "firstName": "Ibrahim", "lastName": "Yakubu", "dateOfBirth": "1990-05-14", "gender": "MALE",   // MALE | FEMALE | OTHER
  "phoneNumber": "+2348031234567", "channel": "SMS", "role": "driver" }                          // channel SMS | WHATSAPP
```

Creates the driver account (not yet approved) and sends the first code by `channel`. Returns `{ resentCount }` like
`/auth/login`; the app then goes to the code screen with the code already sent. 409 with a message when the number
already has an account.

## Passenger sign up (design 02)

`POST /auth/register` (no token)

```jsonc
{ "name": "Ahmed Danladi", "phoneNumber": "+2348031234567", "state": "Plateau", "localGovernment": "Jos North",
  "channel": "SMS", "role": "passenger" }
```

Creates the passenger and sends the first code by SMS, like driver sign up. `role` may be left out: a sign-up with no
role is a passenger, unless it carries `parkName` (park) or `firstName` (driver). The app always sends the role;
the fallback keeps older builds working, which left it out of driver and park sign-ups. The design's Password field isn't sent:
Tin Ride signs in by code only.
