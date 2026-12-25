# QA: account deletion

## What's new
- Settings → Privacy → Delete my account (passengers and drivers) and Park account → Delete my account open a new
  screen: what happens, a code by WhatsApp or SMS, then the red Delete my account button.
- Deletion is at once. Only the name, phone number, email and photo (and state and area) are erased; the number and
  email can sign up again as a new account. Trips, the driver or park profile and receipts are kept, shown as
  "Deleted user".
- Refused while a ride is in progress, while a driver owes commission (or a payment is waiting for HQ), and for admins.
- A web page, `<server>/delete-account`, does the same without the app (for Google Play).
- The desktop admin app shows deleted drivers greyed with a "Deleted" badge.

## What it touches
Settings, Park account, login/sign-up (the freed number), trip history, admin drivers and payments. Backend:
`AccountDeletionService`, `users.deleted_at`.

## Setup
- Backend with this build (dev: code 123456). A passenger with one completed trip, a driver who drove it, a park.

## Steps
1. Passenger: Profile → Privacy → Delete my account. **Expected:** the "What happens" card; Delete is disabled.
2. Send code (WhatsApp chosen). **Expected:** "We sent your code by WhatsApp."; the code field; the countdown.
3. Enter a wrong code, Delete. **Expected:** "That code isn't right. You have 4 tries left."
4. Enter the right code, Delete. **Expected:** Welcome opens with "Your account was deleted."
5. Log in with that number. **Expected:** "There's no Tin Ride account for this number. Sign up first."; signing up
   works and starts with no trips.
6. Driver → Trips. **Expected:** the trip shows "Deleted user".
7. Driver who owes commission: Delete my account → Send code. **Expected:** "You owe ₦… in commission…" and
   Open Commission; no code sent. After HQ records the payment, deletion works and the driver is offline.
8. A driver with a receipt waiting for HQ. **Expected:** "Tin HQ is still checking your commission payment…".
9. Passenger with a ride being searched or under way. **Expected:** "You have a ride in progress…".
10. Park → Park account → Delete my account. **Expected:** the same screen; deletion works.
11. A second phone logged in to an account deleted elsewhere (e.g. via the web page). **Expected:** it logs out
    within seconds (silent push) or at its next refresh.
12. Web: open `/delete-account` in a browser, enter the number, Send code, enter the code, Delete. **Expected:**
    "Your account was deleted."; an unknown number says there's no account.
13. Desktop admin → Drivers. **Expected:** the deleted driver greyed, "Deleted user", badge Deleted; no phone shown;
    their payments still listed as "Deleted user".

## Sign-off
| Platform | Tester | Date | Result |
|---|---|---|---|
| Android | | | |
| iOS | | | |
| Web page | | | |
