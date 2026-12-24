# QA: Fare settings in the admin app

## What's new
Every fare rule is a setting Tin HQ changes in the desktop admin app's new Fares screen: base fare, price per km, per
minute, minimum fare, the high-demand, vehicle and Go & Come multipliers, booking fee, waiting fee per minute,
commission and the commission limit. New quotes use them at once; rides already booked keep their price.

## What it touches
Backend: `FareRules`, `FareSettings`, `FareService`, `/admin/fares`; booking, waiting fees, commission and the driver
summary read them. Admin app: Fares screen.

## Setup
Backend with a Google key (fares need routes) and an admin account; the admin app; a passenger phone.

## Steps
1. Admin app → Fares. **Expected:** the spec's values (₦350 base, ₦100 per km, ₦15 per minute, ₦600 minimum, × 1.3,
   car 1, keke 0.7, motorcycle 0.55, Go & Come 2, 2%, ₦25 waiting, 13%, ₦5,000); a 5 km, 15-minute example (car
   ₦1,097, keke ₦768, motorcycle ₦603); "nobody has changed them yet".
2. Passenger: get a price for a route; note the car fare.
3. Admin: price per km 120, Save fares. **Expected:** a confirmation; then "Fares saved…", the example car fare goes
   up, "Last changed … by <you>".
4. Passenger: get the price again. **Expected:** the car fare is higher.
5. Admin: type "abc" in a setting, Save. **Expected:** "<setting>: enter a number." Commission 80, Save:
   "Commission must be between 0% and 50%." Nothing saved.
6. Book a ride, then change the waiting fee to ₦40 before the driver arrives. **Expected:** that ride still charges
   ₦25 a minute; the next ride ₦40.
7. Undo changes after typing. **Expected:** the fields go back to the saved values.
8. Put the values back to the spec's (step 1) when done.

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Admin (desktop) |  |  |  |
| Android  |        |      |        |
