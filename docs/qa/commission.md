# QA: driver earnings, commission flag and payments

## What's new
- The backend now serves the driver's Earnings (39) and Commission (40) screens.
- Drivers are flagged by the system when unpaid commission reaches the limit: no going online, no new rides; a trip in
  progress is finished first. An approved payment under the limit clears it.
- Tin HQ approves every payment in the admin app (Payments, and each driver's page): bank-transfer receipts drivers
  upload, and cash paid at the office. Each approval issues a numbered PDF receipt (TR-PAY-000123) that never changes;
  a mistake is reversed with a receipt of its own.
- Tin HQ can flag or clear a driver by hand, with a reason kept in the driver's flag history.

## What it touches
Driver Home (Go online, commission card), Earnings, Commission, push taps; admin Drivers (Flagged filter, commission
section), the new Payments screen, Overview (payments to check, drivers flagged), Fares (changing the limit). Backend:
`com.tinride.commission`, dispatch (go online, offers, trip completion), admin.

## Setup
- Backend in dev; set `TIN_BANK_NAME`, `TIN_BANK_ACCOUNT_NUMBER`, `TIN_BANK_ACCOUNT_NAME` in its `.env` and restart.
- Admin app logged in. A driver approved with a vehicle, on a phone; a passenger on another phone (or the emulator).
- In Fares, set **Commission limit** to ₦200 so two rides flag the driver (each ₦1,000-ish ride is about ₦140). Put it
  back to ₦5,000 at the end.

## Steps
1. Driver: go online, take and complete one ride. Open Earnings. **Expected:** Today and This week show the fare, 13%
   commission and what they kept; the week bar for today has it.
2. Open Commission. **Expected:** owed about ₦140 of ₦200, "You will be flagged when… ₦60 left", the ride under
   Recent commission, the bank account from `.env`.
3. Take a second ride and complete it. **Expected:** after completing, the driver is offline and gets "You can't take
   rides for now"; Home's card says "YOU CAN'T TAKE RIDES" with the amount and a Pay commission button; the
   commission bar is red.
4. Tap Go online (or the pill). **Expected:** the message, and the Commission screen opens; no going online.
5. Passenger books a car while the flagged driver is the only one. **Expected:** no driver found (the flagged driver
   gets no request).
6. Commission: Upload payment receipt, choose a photo of a receipt. **Expected:** "Receipt sent…"; the button turns
   into "Receipt sent" (disabled); owed doesn't change.
7. Admin → Overview. **Expected:** Payments to check 1, Drivers flagged 1. Payments: the receipt is under Pending;
   Open their bank receipt opens the photo in the browser.
8. Approve with a part amount (e.g. ₦50). **Expected:** a TR-PAY number; the driver gets "Payment received · ₦50";
   still flagged (still over ₦200).
9. Driver uploads again; admin Rejects with "The money hasn't arrived." **Expected:** the driver gets the push; the
   Commission screen shows the reason in red and the upload button is back.
10. Admin → Drivers → Flagged → the driver → Record cash payment, the rest of what's owed. **Expected:** a receipt at
    once; the driver gets "You can go online again" and can go online.
11. Driver's Commission → Your receipts → tap one. **Expected:** the PDF opens (number, amount, method, date, owed
    before and after, who approved); it can be shared from the viewer.
12. Admin: on the cash payment, Reverse with a reason. **Expected:** a reversal receipt (negative amount); the driver
    owes it again and is flagged; the original payment shows "Reversed".
13. Admin: Clear flag with a reason. **Expected:** the driver can go online; the flag history lists both, with who
    and why. Complete another ride. **Expected:** flagged again (still over the limit).
14. Admin: Flag a clear driver by hand with a reason, then record a payment for them. **Expected:** flagged at once
    (offline, or after the trip in progress); the payment doesn't clear it; Commission says Tin HQ flagged the
    account with the reason; only Clear flag does.
15. Fares: raise the limit back to ₦5,000. **Expected:** drivers the system flagged who are now under it are cleared;
    a driver flagged by hand stays flagged.
16. Open a receipt link the next day (or after 24 h). **Expected:** "This link has expired…"; opening it again from
    the app works.

## Sign-off
| Platform | Tester | Date | Result |
|---|---|---|---|
| Android | | | |
| iOS | | | |
| Admin (desktop) | | | |
