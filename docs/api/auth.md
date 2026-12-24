# Login API

What the phone app expects for logging in: designs 05 Login and 04 Verify. The usual `{status, message, data}`
envelope; `message` is shown to the person as it is.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| POST | `/auth/login` | `{ phoneNumber: "+2348031234567", channel: "SMS" \| "WHATSAPP" }` | `{ resentCount: ms }`, the time before another code can be asked for. 429 with a message when asked too soon |
| POST | `/auth/validate-otp` | `{ phoneNumber, otp, deviceID }` | `{ token, refreshToken, user }`; `user.role` picks the home screen |
| POST | `/auth/refresh` | `{ token: refreshToken }` | `{ token }` |
| POST | `/auth/logout` | none (bearer) | none |

- **`channel`:** where to send the code. If WhatsApp isn't available yet, send by SMS anyway and say so in
  `message`.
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
- **Tokens:** access token 15 minutes, refresh token 30 days (doesn't rotate). A refused refresh is a 401.
- **One phone at a time:** `validate-otp` on another `deviceID` ends the other phone's session; its next request,
  refresh included, is a 401 with `x-session-replaced: 1`. The same `deviceID` again ends the old session quietly.
- **Logout** ends the session at once: its access token stops working too.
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
