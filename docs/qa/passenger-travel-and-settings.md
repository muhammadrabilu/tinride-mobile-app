# Passenger: Activity, Language, Settings, Schedule and Travel by park

## What's new
- **Activity (design 18):** the Activity tab. "Book a park", Trips / Aika / Scheduled / Receipts, the ride in
  progress as an ink card, then each tab's items grouped by day with their status.
- **Language (design 06):** English, Hausa, Igbo and Yorùbá with a preview greeting. The choice is saved on the
  phone, but the app's text stays in English until translations are added.
- **Settings (design 21):** calendar, language, privacy, and sign-in & security switches, saved on the phone.
  Calendar sync, downloading your data, deleting the account and the device list aren't built yet and say so.
- **Schedule (design 22):** book a ride for later: date, time, route, vehicle, Once or Weekdays, and Go & Come.
  Any day and time at least 30 minutes ahead.
- **Travel by park (designs 07–10):** find a park for a route and day, see the park and pick seats, confirm your
  name and phone, then My bookings. Nothing is paid in the app; the passenger pays at the park.

## What it touches
- Screens: `passenger/ActivityScreen`, `LanguageScreen`, `SettingsScreen`, `ScheduleScreen`; `travel/TravelScreen`,
  `ParkDetailScreen`, `TicketScreen`, `BookingsContent`; entry points on `PassengerHome`, `ProfileScreen`, `BookScreen`
  and `PlacesScreen`
- Data: `ActivityRepository`, `TravelRepository`, `RideRepository.schedule`, `AppPreferences`
- Server: `docs/api/activity.md`, `docs/api/travel.md`, and "Scheduled rides" in `docs/api/rides.md`
- Bottom bar: the Travel tab stays selected on the search opened from My bookings

## Setup
- Staging server with the endpoints above, and a passenger account with some past rides
- For My bookings: one booking that is `LIVE` and one `CONFIRMED`; then a second account with no bookings
- Test Schedule on a weekday

## Activity
| # | Steps | Expected |
|---|-------|----------|
| 1 | Tap the Activity tab | "Activity", the yellow "Book a park" pill, the four tabs with Trips selected |
| 2 | With a ride in progress | Ink "IN PROGRESS" card with the route and the driver, vehicle and plate; tapping it opens Live Trip |
| 3 | Look at the list | Day labels ("TODAY", then "SUN 29 NOV" style); each card has the vehicle, time, distance, amount and a green "Completed" or red "Cancelled" badge; cancelled shows "—" |
| 4 | Tap Aika, Scheduled, Receipts | Each loads its own list, or a line saying what will show there |
| 5 | Tap "Book a park" | The Travel tab opens |
| 6 | Turn off the network, open a tab not loaded yet | The network message in red |

## Language
| # | Steps | Expected |
|---|-------|----------|
| 1 | Home → tap the EN pill | Ink header "LANGUAGE / Choose your language"; English selected (yellow, ink edge, filled dot) |
| 2 | Tap Hausa | Hausa is selected; the preview greets in Hausa with your first name |
| 3 | Tap Continue | Back on Home; toast that Hausa text is coming soon and the app stays in English |
| 4 | Profile → Language | Hausa is still selected |
| 5 | Choose English → Continue | Back without a toast |

## Settings
| # | Steps | Expected |
|---|-------|----------|
| 1 | Profile → Privacy | "Settings" with Calendar, Language, Privacy and Sign-in & security sections |
| 2 | Turn "Personalised offers" on, leave, come back | It stays on (green); off shows a grey track |
| 3 | Tap Phone calendar | It turns yellow; Google Calendar turns white |
| 4 | Tap App language | Language opens; the row shows the saved language |
| 5 | Tap Download my data, Delete my account, Signed-in devices | Each says it's coming soon |
| 6 | Tap Change password | Toast: you sign in with a code, so there's no password |
| 7 | Profile → Sign-in & security → Open Settings | Settings opens |

## Schedule
| # | Steps | Expected |
|---|-------|----------|
| 1 | Home → Schedule → choose a destination | Schedule opens (not Book) with tomorrow and 10:00 AM |
| 2 | Book → Schedule | Schedule opens for the same route |
| 3 | Tap the date | Calendar; past days can't be picked, weekends can |
| 4 | Pick today and a time 10 minutes from now | The time box and the note ("Pick a time at least 30 minutes from now") turn red; Confirm is disabled |
| 5 | Choose 11:30 AM, Keke, Weekdays, tap Go & Come | Summary reads "Keke · <day> · 11:30 AM · Weekdays"; the chip says "On" |
| 6 | Tap Confirm schedule | Toast "Ride scheduled…"; back on Home; it shows under Activity → Scheduled |
| 7 | Server rejects (422) | The server's message as a red toast; still on Schedule |

## Travel by park
| # | Steps | Expected |
|---|-------|----------|
| 1 | Account with no bookings: tap Travel | "Travel by park" search: From Jos, empty To, day chips with Today selected, Seats 1, grey "Find parks", popular routes |
| 2 | Tap "Jos → Abuja" | To fills with Abuja; the list becomes "PARKS · JOS → ABUJA" with each park, next departure, seats left, rating and price |
| 3 | Tap + to make 2 seats, Find parks | The list reloads for 2 seats |
| 4 | Tap the swap button | From and To swap |
| 5 | Tap Plateau Express Park | Ink header with the park, badges, stats and the on-site check; route card; departures; seat map |
| 6 | Tap Share (top right) | The system share sheet with the park and route |
| 7 | Tap a full departure | Nothing happens; it says "Full" |
| 8 | Tap seat 7 | It turns yellow; the footer says "Choose 1 more seat" |
| 9 | Tap seat 8, then seat 9 | 7 drops and 9 is chosen (only 2 can be held); the footer shows the total; Reserve is enabled |
| 10 | Tap a taken seat (×) | Nothing happens |
| 11 | Tap the phone and pin buttons | The dialer with the park's number; maps at the park |
| 12 | Tap "Reserve 2 seats · pay at park" | "Confirm your details": ticket with day, time and seats; your name and phone filled in; total to pay at the park |
| 13 | Clear the name | Confirm reservation is disabled |
| 14 | Tap Confirm reservation | Toast with the booking code; My bookings with the new booking |
| 15 | Someone else took a seat meanwhile (409) | The server's message as a red toast; still on Confirm |
| 16 | Account with bookings: tap Travel | My bookings: the LIVE trip as an ink card with progress, "Arrives in" and "Covered"; confirmed trips as tickets with the code |
| 17 | Tap "Share live link" / "Call park" | Share sheet with the link / the dialer |
| 18 | With a city ride going | "City ride in progress?" row opens Live Trip |
| 19 | Tap + | The search, with Travel still selected in the bottom bar; back returns to My bookings |
| 20 | Tap Past | Completed and cancelled trips, or "Trips you've taken will show here." |

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
