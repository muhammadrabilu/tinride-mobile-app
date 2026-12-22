# QA: Nigerian phone number check on Login and sign up

## What's new
Login (05) and the three sign-up screens (02 passenger, 03 driver, 11 park) only send a code to a Nigerian mobile number: 11 digits starting 070, 071, 080, 081, 090 or 091, typed
with or without the 0, or pasted with +234. Otherwise Login shows what's wrong under the field, and sign up shows it as a message at the bottom. Every phone
field stops at 12 digits.

## What it touches
`LoginScreen`; the shared phone helpers in `shared/.../ui/component/Inputs.kt` (`isNigerianMobile`,
`nigerianMobileError`, `nigerianPhoneNumber`, `limitPhoneInput`); `SignUpScreen`, `DriverOnboardingScreens` (sign up
only; the next of kin's phone on KYC is unchanged), `ParkSignupScreen`.

## Setup
Debug build connected to the staging server, Login open (Welcome → Get started).

## Steps
1. Empty field. **Expected:** Send code is disabled.
2. Enter `0803 123 456`, tap Send code. **Expected:** "This number is too short…", field outlined red, stays on Login.
3. Enter `0603 123 4567`, tap Send code. **Expected:** "Enter a Nigerian mobile number. It starts with 070, 080, 081,
   090 or 091."
4. Edit the number. **Expected:** the error disappears.
5. Enter `0803 123 4567`, tap Send code. **Expected:** Verify (04) opens.
6. Repeat 5 with `803 123 4567` and a pasted `+234 803 123 4567`. **Expected:** Verify opens; the code goes to
   +2348031234567.
7. Try `0701…`, `0810…`, `0905…`, `0913…`. **Expected:** each is accepted.
8. Type 14 digits into any phone field. **Expected:** it stops at 12.
9. Passenger sign up (02): fill the form with `0603 123 4567`, tap Continue. **Expected:** "Enter a Nigerian mobile
   number…" and it stays on sign up. With `0803 123 4567`, **Expected:** Verify opens.
10. Repeat 9 on driver sign up (03, Register) and park sign up (11, Continue). **Expected:** the same.

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
