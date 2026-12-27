#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
case "${1:-iphoneos}" in
    iphoneos) SIMULATOR=false; NAME=ios-device ;;
    iphonesimulator) SIMULATOR=true; NAME=ios-simulator ;;
    *) echo "usage: ios/skia.sh [iphoneos|iphonesimulator]" >&2; exit 2 ;;
esac
[ "$(uname -s)" = Darwin ] || { echo "ios/skia.sh: needs macOS with Xcode" >&2; exit 1; }
SKIA="$ROOT/third_party/skia"
OUT="$SKIA/out/$NAME"
COMMIT="$(sed -n 's/^COMMIT=//p' "$ROOT/tools/build_skia.sh")"
[ -n "$COMMIT" ] || { echo "ios/skia.sh: no Skia commit in tools/build_skia.sh" >&2; exit 1; }
if [ ! -d "$SKIA" ]; then
    git init -q "$SKIA"
    git -C "$SKIA" remote add origin https://skia.googlesource.com/skia
    git -C "$SKIA" fetch -q --depth 1 origin "$COMMIT"
    git -C "$SKIA" checkout -q FETCH_HEAD
fi
if [ "$(git -C "$SKIA" rev-parse HEAD)" != "$COMMIT" ]; then
    echo "ios/skia.sh: third_party/skia is not at the pinned commit $COMMIT" >&2
    exit 1
fi
python3 "$ROOT/tools/skia_sync.py" "$SKIA"
for p in "$ROOT"/tools/skia-patches/*.patch; do
    if git -C "$SKIA" apply --check "$p" 2>/dev/null; then
        git -C "$SKIA" apply "$p"
    elif git -C "$SKIA" apply --reverse --check "$p" 2>/dev/null; then
        :
    else
        echo "ios/skia.sh: cannot apply patch $(basename "$p")" >&2
        exit 1
    fi
done
sed -i '' 's/"arm64e"/"arm64"/' "$SKIA/gn/skia/BUILD.gn"
GN="${GN:-$("$ROOT/tools/build_gn.sh" | tail -n 1)}"
mkdir -p "$OUT"
{ echo "ios_use_simulator = $SIMULATOR"; cat "$ROOT/ios/skia-args.gn"; } > "$OUT/args.gn"
"$GN" gen "$OUT" --root="$SKIA"
ninja -C "$OUT" skia pathops skparagraph skshaper skunicode_core skunicode_icu
rm -f "$OUT/libpathops.a"
xcrun libtool -static -o "$OUT/libpathops.a" "$OUT"/obj/src/pathops/*.o
for lib in skia pathops skparagraph skshaper skunicode_core skunicode_icu skcms harfbuzz icu png jpeg webp wuffs zlib expat freetype2; do
    [ -f "$OUT/lib$lib.a" ] || echo "ios/skia.sh: note: no lib$lib.a (built into another library, or missing)"
done
ls -la "$OUT"/*.a
echo "$OUT"
