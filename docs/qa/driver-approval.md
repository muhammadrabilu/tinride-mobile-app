# QA: Driver approval (office visit, then the admin app)

## What's new
Driver identity checks are done in person at the Tin Ride office; the phone app has no identity form any more. Tin
HQ records the driver's vehicle (as checked at the office) and approves, rejects or suspends drivers in the desktop
admin app's new Drivers screen. The vehicle can be added or changed at any time; approval gives the driver a Tin Ride
ID (TR-JOS-00001) for their ID card. The phone app doesn't ask for vehicle details.

## What it touches
Backend: `admin/*` (drivers, overview), `DriverProfile` (status, vehicle, ID number). Admin app: Drivers screen.
Phone app: registration progress (34), Driver Home, ID card (38); the KYC screen (32) is gone.

## Setup
Backend running with `ADMIN_PHONE` set (that number is the admin). Admin app: `./gradlew :adminDesktop:run`
(`ADMIN_BASE_URL=http://<backend>:8080`). A phone for the driver.

## Steps
1. Phone: sign up as a driver. **Expected:** Driver Home with "Finish your registration"; tapping it shows step 2
   "Visit the Tin Ride office" and what to bring; no identity form.
2. Phone: try to go online. **Expected:** "Tin HQ hasn't approved your account yet. Visit the office to finish your
   registration."
3. Admin app: log in, open Drivers. **Expected:** the driver under Pending; Overview shows 1 driver waiting.
4. Pick the driver. **Expected:** name, phone, date of birth, gender, signed-up date; Vehicle "No vehicle yet" with
   Add vehicle; Approve and Reject; "Add the vehicle before approving."
5. Add vehicle with no plate. **Expected:** Save vehicle stays disabled until type, model, colour and plate are filled.
6. Save Keke, TVS King, Yellow, plt 101 jj. **Expected:** "Vehicle saved."; the driver is still Pending; Vehicle shows
   Keke, TVS King, Yellow, PLT 101 JJ; the button now says Edit vehicle.
6a. Approve. **Expected:** a confirmation showing the vehicle; then "Approved…"; the driver moves to Approved with
   TR-JOS-00001.
6b. Another driver: Add vehicle with plate PLT 101 JJ. **Expected:** "Another driver already has plate PLT 101 JJ: …
   Check the plate."
6c. Approved driver: Edit vehicle, change the colour. **Expected:** saved; the passenger sees the new colour on their
   next ride; the ID card shows it.
7. Phone: go online. **Expected:** "You're online."; My ID card shows the number, vehicle, plate, a valid-until date
   a year on, and a QR.
8. Admin: Suspend with reason "Commission unpaid". **Expected:** the phone goes back to Login (logged out); after
   logging in, going online says "Your account is suspended: Commission unpaid. Call Tin HQ to sort it out."
9. Admin: Approve again (Suspended tab). **Expected:** the same ID number; the driver can go online.
10. Sign up another driver; Admin: Reject with "Licence expired". **Expected:** the driver is logged out; their
    progress screen says "Not approved: Licence expired".
11. Admin: try to suspend a driver who's on a trip. **Expected:** "This driver is on a trip. Suspend them when it ends."
12. A passenger or driver account calling the admin API. **Expected:** 403 "This isn't available for your account."

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Admin (desktop) |  |  |  |
| Android  |        |      |        |
| iOS      |        |      |        |
