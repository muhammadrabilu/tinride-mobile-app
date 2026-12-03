# Shared settings for the design scripts. Override DEVICE / PX_PER_DP / STATUS_PX for another emulator.
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
W=$ROOT/build/design-check
B=$W/bin
ADB=${ADB:-$(grep sdk.dir "$ROOT/local.properties" | cut -d= -f2)/platform-tools/adb}
DEVICE=${DEVICE:-emulator-5554}
# The emulator is set to 390 dp wide (adb shell wm density 443 on a 1080 px screen): 2.76923 px per dp
PX_PER_DP=${PX_PER_DP:-2.76923}
STATUS_PX=${STATUS_PX:-142}
SCREEN_PX=${SCREEN_PX:-2424}
