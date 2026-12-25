# QA: login codes by WhatsApp and SMS (Sendchamp)

## What's new
- In prod, login and sign-up codes are really sent: by WhatsApp (now the default choice) or SMS, through Sendchamp.
- If WhatsApp can't deliver, the code goes by SMS and the app says so ("…so we sent your code by SMS instead").
- If no provider can send, the user sees "We couldn't send your code. Try again in a minute." and can try again
  straight away (a failed send doesn't count against the limits).
- Admins' phones get "Login codes need attention" if Sendchamp is out of funds or refuses the key.
- Staging and dev are unchanged: nothing is sent, 123456 logs in.

## What it touches
Login, all three sign-ups (passenger, driver, park), the Verify screen. Backend: `com.tinride.auth.otp`.

## Setup
- A prod backend (`SPRING_PROFILES_ACTIVE=prod`) with `SENDCHAMP_API_KEY` set and the wallet funded.
- Two test phones: one on DND (dial 2442 to check) and one not; one number without WhatsApp.

## Steps
1. Start the backend without `SENDCHAMP_API_KEY` in prod. **Expected:** it stops at start-up saying
   SENDCHAMP_API_KEY isn't set.
2. Log in on the non-DND phone; Verify shows WhatsApp chosen; tap Send. **Expected:** a WhatsApp message with the
   code within ~10 s; entering it logs in.
3. Choose SMS, Send again (after the countdown). **Expected:** an SMS with the newest code; only that one works.
4. Repeat 3 on the DND phone. **Expected:** the SMS arrives (note the sender name and delay in the sign-off).
5. Log in with a number that has no WhatsApp, WhatsApp chosen. **Expected:** a toast says it went by SMS instead; SMS
   is now selected; the SMS arrives.
6. Sign up as a passenger, a driver (WhatsApp pill) and a park. **Expected:** each code arrives; the Verify screen
   says how it was sent.
7. Set a wrong `SENDCHAMP_API_KEY`, restart, try to log in. **Expected:** "We couldn't send your code. Try again in a
   minute."; an admin phone gets "Login codes need attention"; tapping Send again works at once after fixing the key.
8. Server log for steps 2–5. **Expected:** lines like `Login code for 234803****567 sent by WhatsApp via sendchamp
   (ref MN-OTP-…)`; never the code itself.
9. Staging (dev profile). **Expected:** nothing is sent; 123456 logs in.

## Sign-off
| Platform | Tester | Date | Result |
|---|---|---|---|
| Android | | | |
| iOS | | | |
