# QA: complaints to Tin HQ on WhatsApp

## What's new
- "Send on WhatsApp" on the complaint form opens WhatsApp to Tin HQ (0816 771 7499) with the complaint typed in:
  topic, what happened, the trip (if chosen) and who sent it. The user adds photos and sends it there.
- The form no longer has Add photo / Attach file or the call-back line; it says to add photos in WhatsApp and shows
  HQ's number to call.
- Help shows "Questions? Chat with us on WhatsApp"; the assistant points there when it can't answer.
- Profile → "Send a complaint to Tin HQ" now opens the form (was "coming soon").

## What it touches
Complaint (30), Help (31), Trip details' "Get help with this trip", the driver-ID check's Report, Profile.

## Setup
- A phone with WhatsApp, logged in as a passenger with at least one past trip; a second phone without WhatsApp.
- Someone at HQ watching the 0816 771 7499 WhatsApp.

## Steps
1. Help → the complaint button. Pick "Wrong fare", leave the latest trip, write a sentence, tap Send on WhatsApp.
   **Expected:** WhatsApp opens on HQ's chat with: "Tin Ride complaint · Wrong fare", the text, "Trip: <pickup> →
   <drop-off>, <day date time>, ride <8 characters>", and "From: <name> (passenger), 0803 …". Nothing is sent until you
   tap Send in WhatsApp.
2. Add a photo in WhatsApp and send. **Expected:** HQ receives the message and photo.
3. Repeat with "No trip". **Expected:** no Trip line.
4. Tap Send on WhatsApp with nothing written. **Expected:** "Tell us what happened first."; WhatsApp doesn't open.
5. Activity → a trip → Trip details → Get help with this trip. **Expected:** the form with that trip chosen.
6. During a ride, the driver-ID check → Report. **Expected:** the form with Safety and the ride chosen.
7. Profile → Send a complaint to Tin HQ. **Expected:** the form opens.
8. Help: type a question to the assistant. **Expected:** it says it can't answer yet and points to WhatsApp; the
   "Questions? Chat with us on WhatsApp" card opens HQ's chat with nothing typed in.
9. On the phone without WhatsApp, tap Send on WhatsApp. **Expected:** WhatsApp's web page opens (offers to install);
   "No WhatsApp? Call Tin HQ on 0816 771 7499" dials HQ.
10. Repeat 1 as a driver. **Expected:** "(driver)" in the From line.

## Sign-off
| Platform | Tester | Date | Result |
|---|---|---|---|
| Android | | | |
| iOS | | | |
