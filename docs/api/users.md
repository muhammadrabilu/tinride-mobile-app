# Users API

Your own profile (design 29). Every request needs the access token.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/users/me` | | the signed-in `User` |
| PUT | `/users/me` | any of `{ name, avatar, email, state, localGovernment }` | the updated `User` |
| POST | `/users/me/photo` | multipart `file`: JPEG or PNG, up to 10 MB (from the gallery or the camera) | the updated `User` |
| DELETE | `/users/me/photo` | | the updated `User` |
| POST | `/users/me/delete/code` | `{ channel: "WHATSAPP" \| "SMS" }` | `{ resentCount, sentBy }` like `/auth/login`; 409 with the reason when it can't be deleted, 403 for admins |
| POST | `/users/me/delete` | `{ code }` | none; `message` "Your account was deleted." |

## Deleting an account

At once, no grace period. Only the basic personal data goes: name, phone number, email, photo (and state and area).
The number and email are then free to sign up again as a **new** account. The account stays, anonymised, so its rides,
driver or park profile and commission receipts are kept as they are; other people and HQ see it as "Deleted user". Its
logins end (refresh refused) and its phones get the silent `account_stopped` push.

Refused (409) while a ride is in progress, while a driver owes commission ("You owe ₦143 in commission. Pay it on the
Commission screen first…") or has a payment waiting for HQ's check; admins can't delete their own account (403).

Without the app: the web page **`/delete-account`** (for the Play Console's data-safety form) does the same by phone
number, through `POST /account/delete/code { phoneNumber, channel }` and `POST /account/delete { phoneNumber, code }`.

- **PUT changes only the fields sent.** `avatar` is `"bear" | "rabbit" | "fox" | "panda" | "cat"` or `null` (initials);
  `email` may be `null` to clear it. The app's Save profile sends `{ name, avatar }`.
- **A photo and a buddy are one choice.** Uploading a photo clears `avatar`; saving a buddy (a non-null `avatar`)
  removes the photo.
- **The photo** is turned upright (a camera photo's EXIF orientation is applied), cropped to the centre square and
  saved as a 512 × 512 JPEG, which drops location and camera data. `profileImage` is its full URL, which loads without a token; every upload gets a new URL, so a cached old
  photo never shows.
- **Errors** (400 unless noted): "Enter your name.", "Enter an email address like name@example.com.", "Choose one of
  the buddies.", "Choose your state.", "Enter your local government.", "Your phone number is your login, so it can't
  be changed here.", "Choose a JPEG or PNG photo.", 413 "This photo is too large. Choose one under 10 MB."

The `User` the app reads (in the login response and here):

```jsonc
{
  "id": "u1", "name": "Ahmed Danladi", "phoneNumber": "+2348031234567", "email": null,
  "role": "passenger",            // passenger | driver | park | admin
  "state": "Plateau", "localGovernment": "Jos North",
  "avatar": "bear",               // the buddy chosen on Profile (design 29); null shows the photo or initials
  "profileImage": null,           // the uploaded photo's URL, or null
  "rating": 4.8, "trips": 86      // shown in the Profile header when present
}
```

The phone number is the login, so it isn't changed through `/users/me`.
