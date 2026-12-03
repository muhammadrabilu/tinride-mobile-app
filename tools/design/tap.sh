#!/bin/bash
# tap.sh <x dp> <y dp>: tap the emulator at design coordinates (y from below the status bar)
source "$(dirname "$0")/env.sh"
# Only tap Tin Ride: if another app is in front, stop rather than tap it
if ! "$ADB" -s "$DEVICE" shell dumpsys window | grep -q "mCurrentFocus=.*com.tinride"; then
  echo "tap.sh: Tin Ride isn't in front; not tapping" >&2; exit 1
fi
"$ADB" -s "$DEVICE" shell input tap "$(python3 -c "print(int(round($1*$PX_PER_DP)))")" "$(python3 -c "print(int(round($2*$PX_PER_DP))+$STATUS_PX)")"
