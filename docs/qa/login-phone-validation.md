# QA: Nigerian phone number check on Login

## What's new
Login (05) only sends a code to a Nigerian mobile number: 11 digits starting 070, 071, 080, 081, 090 or 091, typed
with or without the 0, or pasted with +234. Otherwise Send code shows what's wrong under the field.

## What it touches
`LoginScreen`; the shared phone helpers in `shared/.../ui/component/Inputs.kt` (`isNigerianMobile`,
`nigerianMobileError`, `nigerianPhoneNumber`). Sign-up screens are unchanged.

## Setup
Debug build, Login open (Welcome → Get started, or Screens → 05 Login).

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

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
