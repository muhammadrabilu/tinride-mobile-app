# Users API

| Method | Path | Body | Returns |
|--------|------|------|---------|
| PUT | `/users/me` | `{ name: String, avatar: "bear" \| "rabbit" \| "fox" \| "panda" \| "cat" \| null }` | the updated `User` |

The `User` the app reads (in the login response and here):

```jsonc
{
  "id": "u1", "name": "Ahmed Danladi", "phoneNumber": "+2348031234567", "email": null,
  "role": "passenger",            // passenger | driver | park | admin
  "state": "Plateau", "localGovernment": "Jos North",
  "avatar": "bear",               // the buddy chosen on Profile (design 29); null shows initials
  "profileImage": null,           // an uploaded photo (upload not built yet)
  "rating": 4.8, "trips": 86      // shown in the Profile header when present
}
```

The phone number is the login, so it isn't changed through `/users/me`.
