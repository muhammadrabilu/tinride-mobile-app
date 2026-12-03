# Aika errands (Errand → Choose your Aika → Tracking)

## What's new
- **Errand (design 23):** from Home's Aika Errand or Delivery tile. Aika Errand / Package; Buy for me, Home service,
  Inspection or Delivery; for Buy for me the kind of shopping, the list (type or tap a common item) and where to
  buy; the delivery address; budget; size; distance and weight; urgent and photo proof; the fare from the server;
  then "Choose your Aika · ₦…".
- **Choose your Aika (design 24):** the errand and its cash fare, filters, and each Aika with rating, jobs, what they
  do and whether they're free. Tapping a free Aika sends the errand.
- **Tracking (design 25):** map with the Aika on the route, status pill, progress steps, the errand, and once
  completed: pay in cash and rate, Order another errand, View in Activity. Refreshes every 10 seconds.
- **Places:** opened from "Deliver to", it asks only for the address and comes straight back.

## What it touches
- Screens: `errand/ErrandScreen`, `AikaPickScreen`, `ErrandTrackScreen`; `PassengerHome` tiles; `PlacesScreen`
  (errand mode); `MapPlaceholder` (errand map)
- Data: `ErrandRepository`, shared `Errand.kt` models, `RideRepository` draft (`forErrand`)
- Server: `docs/api/errands.md`

## Setup
- Staging server with `docs/api/errands.md` in place and some Aikas, at least one unavailable
- A passenger account with a saved place
- A way to move an errand through its statuses on the server (or an Aika app)

## Errand
| # | Steps | Expected |
|---|-------|----------|
| 1 | Home → Aika Errand | Yellow header "SEND SOMETHING / Aika: we run it for you", Aika Errand selected, Buy for me selected |
| 2 | Look at the button | Grey "Add at least one item" |
| 3 | Tap "+ Rice" | "Rice" appears under Add item; "1 item"; button says "Choose the delivery address" |
| 4 | Type "Eggs", qty "1 crate", tap Add item | "Eggs · 1 crate" added; the fields clear |
| 5 | Tap × on an item | It's removed |
| 6 | Tap "I choose the place" | A field for the shop's name appears |
| 7 | Tap "Choose delivery address" | Places on the destination field; picking a place returns to the errand with the address shown |
| 8 | Look at Distance and the fare | Distance in km; fare lines and "Pay Aika in cash"; the button shows "Choose your Aika · ₦…" |
| 9 | Drag the weight slider past 15 kg; tap Large; turn on Urgent | The fare updates after a moment each time |
| 10 | Tap Package | Package selected; Delivery selected; a box to describe what to pick up and from where |
| 11 | Tap Home service | Back on Aika Errand with Home service; "What should Aika do?" box |
| 12 | Server down | Red message in the fare card |

## Choose your Aika
| # | Steps | Expected |
|---|-------|----------|
| 1 | Tap "Choose your Aika · ₦…" | The ink errand card with what, size, km, kg, from → to, and the cash fare; filters; the Aikas |
| 2 | Tap Available now / Top rated / Speaks Hausa | The list reloads for that filter |
| 3 | Tap an unavailable Aika (faded, "Back in ~…") | Nothing happens |
| 4 | Tap an available Aika | A spinner on that card, then Tracking |
| 5 | Server says the Aika was taken (409) | The server's message in red; still on the list |

## Tracking
| # | Steps | Expected |
|---|-------|----------|
| 1 | Right after sending | "Request sent" pill; first step yellow, the rest outlined; the Aika at the start of the route |
| 2 | Move the errand on (server) | Within 10 s the pill, steps and the map marker move on |
| 3 | Complete it | All steps ticked; green tick, "Pay Ibrahim ₦… cash", five stars, Order another errand, View in Activity |
| 4 | Tap the fourth star | Four yellow stars; "Thanks for rating"; stars can't be changed |
| 5 | Tap Order another errand | A fresh errand form; the last delivery address is kept |
| 6 | Tap Back on tracking | Home |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
