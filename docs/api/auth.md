# Login API

What the phone app expects for logging in: designs 05 Login and 04 Verify. The usual `{status, message, data}`
envelope; `message` is shown to the person as it is.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| POST | `/auth/login` | `{ phoneNumber: "+2348031234567", channel: "SMS" \| "WHATSAPP", role: "passenger" \| "driver" \| "park" }` | `{ resentCount: ms }`, the time before another code can be asked for. 429 with a message when asked too soon |
| POST | `/auth/validate-otp` | `{ phoneNumber, otp, deviceID }` | `{ token, refreshToken, user }`; `user.role` picks the home screen |
| POST | `/auth/refresh` | `{ token: refreshToken }` | `{ token }` |
| POST | `/auth/logout` | none (bearer) | none |

- **`channel`:** where to send the code. If WhatsApp isn't available yet, send by SMS anyway and say so in
  `message`.
- **`role`:** what the person picked on Login. When the number belongs to another kind of account, answer with a
  4xx and a message such as "This number is registered as a driver. Choose Driver to log in." Leave the account
  as it is.
- The design's "I am not a robot" box is shown and must be ticked before "Verify and continue", but it checks
  nothing yet (no check service chosen). Rate-limit `/auth/login` per number and per device.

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

Creates the passenger and sends the first code by SMS, like driver sign up. The design's Password field isn't sent:
Tin Ride signs in by code only.
