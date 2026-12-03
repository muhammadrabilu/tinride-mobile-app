#!/bin/bash
# Builds the comparison tools into build/design-check (macOS: needs Xcode's swiftc). Run once per checkout.
set -e
ROOT=$(cd "$(dirname "$0")/../.." && pwd); W=$ROOT/build/design-check
mkdir -p "$W/bin" "$W/fonts" "$W/ref" "$W/cmp"
for t in render crop overlay edges hedges montage; do swiftc -O "$ROOT/tools/design/$t.swift" -o "$W/bin/$t" 2>/dev/null; done
F=$ROOT/shared/src/commonMain/composeResources/font
cp "$F/jakarta_regular.ttf" "$W/fonts/PlusJakartaSans-Regular.ttf"
cp "$F/jakarta_semibold.ttf" "$W/fonts/PlusJakartaSans-SemiBold.ttf"
cp "$F/jakarta_bold.ttf" "$W/fonts/PlusJakartaSans-Bold.ttf"
cp "$F/jakarta_extrabold.ttf" "$W/fonts/PlusJakartaSans-ExtraBold.ttf"
echo "Tools in $W/bin"
