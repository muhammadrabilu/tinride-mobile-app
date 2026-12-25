# Support API (designs 28 Chat, 30 Write a complaint, 31 Tin Ride Help)

Envelope `{status, message, data}`; bearer token.

| Method | Path | Body | Returns |
|--------|------|------|---------|
| GET | `/rides/{id}/chat` | | `ChatThread`; the app polls every 5 s while the chat is open |
| POST | `/rides/{id}/chat` | `{ kind: "TEXT", text }` or `{ kind: "LOCATION", minutes: 30 }` | the updated `ChatThread` |
| GET | `/support/faq` | | `[Faq]` |
| POST | `/support/assistant` | `{ message }` | `{ reply }`; the server words the answer |
| POST | `/support/complaints` | **not used for now** (see below) | |

```jsonc
// ChatThread: both people read the same thread; "mine" is from the caller's side
{ "with": { "name": "Ibrahim Abubakar", "role": "Your driver", "detail": "Corolla PLT 482 JS", "phone": "08035550101" },
  "messages": [ { "id": "m1", "mine": false, "kind": "TEXT", "text": "Good morning Ahmed…", "at": 1764657720000 },
                { "id": "m3", "mine": true, "kind": "LOCATION", "text": "", "minutes": 30, "at": 1764657780000 } ],
  "open": true }   // false after the trip: the app shows the chat read-only

// Faq
{ "question": "How do I pay for a ride?", "answer": "You pay your driver in cash at the end of the ride." }
```

**Complaints go to Tin HQ on WhatsApp for now** (no support backend; a help-desk service may come later). The
complaint form opens `https://wa.me/2348167717499?text=…` (`Constance.supportWhatsApp`) with the message typed in:

```
Tin Ride complaint · Wrong fare

He charged me ₦2,000.

Trip: Terminus → Jos Main Market, Mon 22 Dec 9:14 AM, ride 3f2a1b2c
From: Amina Musa (passenger), 0803 123 4567
```

The user adds photos and sends it in WhatsApp; HQ replies there. `/support/faq` and `/support/assistant` aren't on the
backend either: the Help screen offers "Chat with us on WhatsApp" instead.

Complaint topics as the app sends them: `Driver behaviour`, `Wrong fare`, `Safety`, `Lost item`, `App problem`,
`Other`. The driver-ID check's "Report" link sends `Safety` with the ride.

The `with.phone` number is what the chat's call button dials; to hide numbers ("Hide my phone number" in Settings),
return a masked relay number here.
