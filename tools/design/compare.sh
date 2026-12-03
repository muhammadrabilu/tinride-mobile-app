#!/bin/bash
# compare.sh <name> "<NN Screen>" [scroll px in the design render]
# Screenshot the emulator and compare with docs/design/screens/<NN Screen>.svg. Writes to build/design-check/cmp:
#   <name>-overlay.png  design and app at 50% each, top-aligned (anything off shows double)
#   <name>-ovb.png      the same, bottom-aligned (for bottom bars and buttons)
#   <name>-top.png, <name>-bottom.png  the two halves of the top-aligned overlay
source "$(dirname "$0")/env.sh"
"$ADB" -s "$DEVICE" exec-out screencap -p > "$W/cmp/raw.png"
H=$(python3 -c "print(int(844*$PX_PER_DP))")
"$B/crop" "$W/cmp/raw.png" "$W/cmp/app.png" 0 "$STATUS_PX" 1080 "$H" 1170
[ -f "$W/ref/$2.png" ] || (cd "$ROOT/docs/design/screens" && "$B/render" "$2.svg" "$W/ref/$2.png" "$W/fonts" 1.5)
"$B/crop" "$W/ref/$2.png" "$W/cmp/ref.png" 0 "${3:-0}" 1170 2532 1170
"$B/overlay" "$W/cmp/ref.png" "$W/cmp/app.png" "$W/cmp/$1-overlay.png"
"$B/crop" "$W/cmp/$1-overlay.png" "$W/cmp/$1-top.png" 0 0 1170 1300 900
"$B/crop" "$W/cmp/$1-overlay.png" "$W/cmp/$1-bottom.png" 0 1232 1170 1300 900
"$B/crop" "$W/cmp/raw.png" "$W/cmp/appb.png" 0 $((SCREEN_PX - H)) 1080 "$H" 1170
"$B/overlay" "$W/cmp/ref.png" "$W/cmp/appb.png" "$W/cmp/$1-ovb.png"
echo "$W/cmp/$1-overlay.png"
