#!/bin/bash
# icons.sh: regenerate shared/.../ui/icon/TinIcons.kt from the icon groups in docs/design/screens/*.svg.
# Edit the index → name table in genicons.py (see build/design-check/icons.svg for the numbered sheet) and rerun.
source "$(dirname "$0")/env.sh"
mkdir -p "$W"
(cd "$ROOT/docs/design/screens" && python3 -I "$ROOT/tools/design/icons.py" "$W/icons.json" "$W/icons.svg")
python3 -I "$ROOT/tools/design/genicons.py" "$W/icons.json" x "$ROOT/shared/src/commonMain/kotlin/com/tinride/shared/ui/icon/TinIcons.kt"
