# Design check

Every screen must look exactly like its SVG in `docs/design/screens/`. These tools let you check that on an Android
emulator, by overlaying the running app on the design. macOS only: they use Xcode's `swiftc`, WebKit, AppKit and
CoreGraphics.

## Setup (once)
```bash
bash tools/design/setup.sh                    # builds the tools into build/design-check
adb -s emulator-5554 shell wm density 443     # makes a 1080 px wide emulator 390 dp wide, like the designs
python3 -I tools/design/fake_api.py &         # a local API that returns the designs' sample data (port 8099)
```
Point a debug build at the fake API for the session only, and revert both changes afterwards:
- `Constance.BASE_URL = "http://10.0.2.2:8099"`
- `android:usesCleartextTraffic="true"` on `<application>`

Log in with 803 123 4567 (passenger), 805 987 6543 (driver) or 803 555 0142 (park); any code works. When you're done,
run `adb shell wm density reset`.

## Check a screen
```bash
bash tools/design/compare.sh home "17 Home"   # then open build/design-check/cmp/home-overlay.png
bash tools/design/cols.sh "17 Home" 30        # edges down x = 30 dp: design | app
bash tools/design/rows.sh "17 Home" 94        # edges along y = 94 dp
bash tools/design/tap.sh 195 391              # tap at design coordinates
```
In the overlay, anything not in place shows double. `cols.sh` and `rows.sh` turn that into numbers: pair the edges
and fix the gap. The designs measure bottom bars and buttons from the very bottom of the screen; use `-ovb.png` for
those.

## How screens are built to match
- Read positions from the SVG (`python3 tools/design/svgdump.py "docs/design/screens/17 Home.svg"`).
- Place text by its baseline (`Modifier.paddingFromBaseline(top = …)`) and boxes by their top edge, rather than
  stacking spacings; it's exact by construction.
- Bottom padding of a screen's last element: `designBottom(distance)`.
- Icons come from the designs: `TinIcons` (one colour, tint them) and `TinArt` (multi-coloured). To add one,
  run `bash tools/design/icons.sh`, find its number in `build/design-check/icons.svg`, name it in `genicons.py`,
  and run again.
- Some differences can't be removed: emoji come from the phone's font, and Android draws Plus Jakarta Sans a
  few percent narrower or wider in places.
