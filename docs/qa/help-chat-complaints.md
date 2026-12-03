# Help, ride chat and complaints

## What's new
- **Help (design 31):** the Help tab. The assistant greets you by name; frequent questions show their answer when
  tapped; anything typed goes to the assistant. The ? button opens a complaint.
- **Ride chat (design 28):** from Live Trip's Chat. Driver's name, car and plate, call button, the private-chat
  note, messages, three quick replies, share location, type a message. Refreshes every 5 seconds; read-only once
  the trip has ended.
- **Write a complaint (design 30):** topic, related trip (the latest is chosen), what happened, up to three photos or
  files, the call-back number, Send to Tin HQ. Also opens from the driver-ID check's "Report" link with Safety and
  that ride chosen.

## What it touches
- Screens: `support/HelpScreen`, `support/ChatScreen` (`RideChatScreen`), `support/ComplaintScreen`;
  `trip/TripScreen` (Chat), `trip/ScanDriverScreen` (Report)
- Data: `SupportRepository`, shared `Support.kt` models, `ActivityRepository` (trips for the complaint)
- Server: `docs/api/support.md`
- Pickers: FileKit photo and file pickers

## Setup
- Staging server with `docs/api/support.md` in place
- A passenger with a ride in progress and a driver account on that ride (to reply in the chat)

## Help
| # | Steps | Expected |
|---|-------|----------|
| 1 | Tap the Help tab | Yellow header "Tin Ride Help / Chatbot and FAQ"; "Hi <name>, I'm the Tin Ride assistant." then "What do you need help with?" on the next line |
| 2 | Tap "What is the waiting fee?" | The question as your yellow bubble, the answer as a grey one |
| 3 | Type "how do I pay" and send | "…" then the assistant's answer |
| 4 | Turn off the network and ask | A red line saying what went wrong |
| 5 | Tap the ? button | Write a complaint opens |
| 6 | Tap back | Home |

## Ride chat
| # | Steps | Expected |
|---|-------|----------|
| 1 | Live Trip → Chat | Ink header with the driver's initials, name, "Your driver · car plate", call button; the yellow note; messages with the time of the first |
| 2 | Tap "Where are you?" | Sent as your yellow bubble at once |
| 3 | Type a message, tap send | Sent; the field clears; the list scrolls to it |
| 4 | Tap the pin button | "Live location shared · 30 min" chip |
| 5 | Reply from the driver's phone | It appears within 5 seconds |
| 6 | Tap the call button | The dialer with the driver's number |
| 7 | End the trip, open the chat | Messages show; "This trip has ended, so the chat is closed." instead of the bar |

## Write a complaint
| # | Steps | Expected |
|---|-------|----------|
| 1 | Open it from Help's ? | Yellow header "TIN RIDE HQ / Write a complaint"; Driver behaviour selected; the latest trip in Related trip; your number in "Please call me back on …" |
| 2 | Tap Send with nothing typed | Toast: tell us what happened first |
| 3 | Pick Wrong fare; choose "No trip" from the list | Both change |
| 4 | Add photo, pick an image; Attach file, pick a PDF | Each listed with an × to remove it |
| 5 | Add a fourth | Toast: up to 3 |
| 6 | Type what happened, tap Send to Tin HQ | Spinner; toast "Sent to Tin HQ (#C-…)"; back where you came from |
| 7 | Driver-ID check → "Driver can’t show an ID? Report" | Safety selected and that ride chosen |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
