# QA: Profile photo and profile details

## What's new
Profile (29): the upload tile offers Take a photo (camera) or Choose from gallery, and uploads at once. The photo shows in the Profile
header and on the driver's home avatar. With a photo, the tile shows it; tapping it also offers Remove photo.
Camera photos are turned upright on the server. A photo and a buddy are one choice: saving a buddy removes the photo, uploading a photo clears the buddy.
The backend also accepts email, state and local government on `PUT /users/me` (no app fields for them yet).

## What it touches
App: `ProfileScreen`, `ProfileRepository`, `ProfileViewModel`, `UserAvatar` (new), `DriverHome`.
Backend: `ProfileService`, `UserController`, `photo/*` (storage and resizing), `PUBLIC_BASE_URL`, the `photos` volume.

## Setup
- Backend running (Docker: `docker compose up -d --build`, or IntelliJ with `docker compose up -d db`), with
  `PUBLIC_BASE_URL=http://<this computer's IP>:8080` in `.env` so phones can load the photos.
- Debug build on a phone on the same Wi-Fi; logged in as a passenger, then as a driver.
- A few photos on the phone: a normal one, a PNG, and one over 10 MB if you have it. A real phone for the camera
  steps (emulators have only a fake camera).

## Steps
1. Profile → tap the dashed camera tile. **Expected:** "Add a photo" with Take a photo and Choose from gallery
   (no Remove).
2. Choose from gallery → pick a photo. **Expected:** a spinner on the tile, then "Photo saved."; the header shows the photo, square and
   centred; the tile shows it with an ink ring; no buddy is selected.
3. Close and reopen the app. **Expected:** the photo is still there.
4. Tap the photo tile. **Expected:** "Change your photo" with Take a photo, Choose from gallery and Remove photo.
   Choose from gallery → pick another. **Expected:** the new photo replaces the old one.
4a. Tap the tile → Take a photo. First time: **Expected:** the camera permission request (iOS says it's for your
   profile photo). Allow, take a photo holding the phone upright. **Expected:** the header shows it the right way
   up. Repeat holding the phone sideways: still the right way up.
4b. Take a photo, then deny the permission on a fresh install (or cancel the camera). **Expected:** nothing changes,
   no error.
5. Tap the tile → Remove photo. **Expected:** "Photo removed."; the header shows initials; the tile is the dashed
   camera again.
6. Upload a photo, then tap a buddy. **Expected:** the header shows the buddy straight away (not saved yet).
   Tap Save profile. **Expected:** "Profile saved."; the tile goes back to the camera (the photo was removed).
7. Pick a photo over 10 MB. **Expected:** "This photo is too large. Choose one under 10 MB." and nothing changes.
8. Change the name and tap Save profile. **Expected:** "Profile saved."; the photo (if any) stays.
9. As a driver: upload a photo on Profile, go back to Home. **Expected:** the avatar at the top left is the photo.
10. Turn off Wi-Fi and pick a photo. **Expected:** a plain message saying you're not connected; nothing changes.

## Sign-off
| Platform | Tester | Date | Result |
|----------|--------|------|--------|
| Android  |        |      |        |
| iOS      |        |      |        |
