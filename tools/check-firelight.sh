#!/usr/bin/env bash
# Checks that this app's copy of the Firelight kit, and of the design guide docs/FIRELIGHT.md, is the same as Hearth's.
# The kit is 26 drawing files, FireSounds.kt (the sounds) and HearthFolder.kt, the names of the one Hearth folder (all listed in FILES below), that Hearth, Cauldron, Ember, Wildfire and Skewer share; only their package line differs. Hearth's copy on its main branch is the original.
#
#   tools/check-firelight.sh <folder of this app's kit>
#
# In Hearth it only checks that all kit files are there. In the other apps it downloads Hearth's kit files and fails
# when any of them differs, apart from the package line. It compares with Hearth's branch of the same name if there is
# one, else with Hearth's main. Run by the build workflow before the APK is built.
set -euo pipefail

KIT_DIR="${1:?usage: tools/check-firelight.sh KIT_FOLDER}"
FILES="FireSpec FirePalette FireFocus FireSurfaces FireHints FireMarks FireType FireIcons FireButtons FireKeys FireDialog FireStates FireMenus FireSetup FireSplash FireTour FireBar FireHeader FireTiles FireCards FireQuick FireField FireGamePage FireStarting FireSettings FireSkewer FireSounds HearthFolder"
HEARTH_BASE="${FIRELIGHT_HEARTH_BASE:-https://raw.githubusercontent.com/robsretroroom/hearth_frontend}"
KIT_PATH="app/src/main/kotlin/app/hearth/home/ui/firelight"
# Compare with Hearth's branch of the same name when there is one (so a change can be tried on a branch in all these apps
# before it reaches Hearth's main), else with Hearth's main.
REF="${FIRELIGHT_HEARTH_REF:-${GITHUB_HEAD_REF:-${GITHUB_REF_NAME:-main}}}"
SELF_REPO="${GITHUB_REPOSITORY:-}"

missing=0
for f in $FILES; do
  if [ ! -f "$KIT_DIR/$f.kt" ]; then
    echo "Firelight kit: $KIT_DIR/$f.kt is missing"
    missing=1
  fi
done
if [ ! -f docs/FIRELIGHT.md ]; then
  echo "Firelight: the design guide docs/FIRELIGHT.md is missing"
  missing=1
fi
[ "$missing" -eq 0 ] || exit 1

if [ "$SELF_REPO" = "robsretroroom/hearth_frontend" ] || [ "${FIRELIGHT_IS_HEARTH:-0}" = "1" ]; then
  echo "Firelight kit: this is Hearth, the original. All kit files and the guide are there."
  exit 0
fi

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
differs=0
for f in $FILES; do
  if ! curl -fsSL "$HEARTH_BASE/$REF/$KIT_PATH/$f.kt" -o "$tmp/$f.kt" 2>/dev/null; then
    if [ "$REF" = "main" ] || ! curl -fsSL "$HEARTH_BASE/main/$KIT_PATH/$f.kt" -o "$tmp/$f.kt"; then
      echo "Firelight kit: could not download Hearth's $f.kt"
      exit 1
    fi
  fi
  if ! diff -u <(grep -v '^package ' "$tmp/$f.kt") <(grep -v '^package ' "$KIT_DIR/$f.kt") > "$tmp/$f.diff"; then
    echo "Firelight kit: $f.kt differs from Hearth's copy:"
    cat "$tmp/$f.diff"
    differs=1
  fi
done

GUIDE_PATH="docs/FIRELIGHT.md"
if ! curl -fsSL "$HEARTH_BASE/$REF/$GUIDE_PATH" -o "$tmp/guide.md" 2>/dev/null; then
  if [ "$REF" = "main" ] || ! curl -fsSL "$HEARTH_BASE/main/$GUIDE_PATH" -o "$tmp/guide.md"; then
    echo "Firelight: could not download Hearth's $GUIDE_PATH"
    exit 1
  fi
fi
if ! diff -u "$tmp/guide.md" "$GUIDE_PATH" > "$tmp/guide.diff"; then
  echo "Firelight: $GUIDE_PATH differs from Hearth's copy:"
  cat "$tmp/guide.diff"
  differs=1
fi

if [ "$differs" -ne 0 ]; then
  echo "Copy Hearth's Firelight kit into $KIT_DIR unchanged (keep only this app's package line), and Hearth's docs/FIRELIGHT.md unchanged."
  exit 1
fi
echo "Firelight: all kit files and the guide match Hearth's."
