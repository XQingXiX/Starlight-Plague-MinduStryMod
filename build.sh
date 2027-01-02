#!/usr/bin/env bash
# Build the Starlight Plague mod jar.
# Usage: ./build.sh            (build only)
#        ./build.sh --install  (build and copy into the game's mods folder)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
GAME_DIR="${GAME_DIR:-$HOME/.local/share/Steam/steamapps/common/Mindustry}"
DESKTOP_JAR="$GAME_DIR/jre/desktop.jar"
OUT="$ROOT/dist/starlight.jar"
BUILD="$ROOT/build"

if [[ ! -f "$DESKTOP_JAR" ]]; then
  echo "error: desktop.jar not found at $DESKTOP_JAR" >&2
  echo "Set GAME_DIR to your Mindustry installation directory." >&2
  exit 1
fi

# Rasterize the SVG source artwork into PNG sprites and regenerate bundles.
python3 "$ROOT/tools/gen_walls.py"
python3 "$ROOT/tools/gen_compact.py"
python3 "$ROOT/tools/gen_core_growth.py"
python3 "$ROOT/tools/gen_mortarian.py"
python3 "$ROOT/tools/gen_mortarian_trees.py"
python3 "$ROOT/tools/gen_mortarian_props.py"
python3 "$ROOT/tools/gen_blight.py"
python3 "$ROOT/tools/gen_pollution.py"
python3 "$ROOT/tools/gen_ore_synthesis.py"
python3 "$ROOT/tools/gen_tungsten.py"
python3 "$ROOT/tools/gen_myco.py"
python3 "$ROOT/tools/render_svg.py" >/dev/null
python3 "$ROOT/tools/gen_bundles.py" >/dev/null

rm -rf "$BUILD/classes" "$BUILD/jar"
mkdir -p "$BUILD/classes" "$BUILD/jar" "$ROOT/dist"

# Compile against the game's API (compiled for Java 17).
find "$ROOT/src" -name '*.java' -print0 | xargs -0 javac --release 17 -encoding UTF-8 \
  -cp "$DESKTOP_JAR" -d "$BUILD/classes"

cp -r "$ROOT/mod.hjson" "$ROOT/icon.png" "$ROOT/bundles" "$ROOT/content" "$ROOT/maps" "$ROOT/sprites" "$ROOT/sounds" "$BUILD/jar/"
cp -r "$BUILD/classes/." "$BUILD/jar/"

# Only opted-in Aseprite projects enter the package. Never overwrite SVG assets.
for marker in "$ROOT"/art/*/include-in-mod; do
  [[ -f "$marker" ]] || continue
  GAME_DIR="$GAME_DIR" python3 "$ROOT/tools/unit_art/unit.py" export "${marker%/*}" --stage "$BUILD/jar/sprites"
done

python3 "$ROOT/tools/package_mod.py" "$BUILD/jar" "$OUT" "$ROOT/mod.hjson"

echo "Built $OUT ($(du -h "$OUT" | cut -f1))"

if [[ "${1:-}" == "--install" ]]; then
  GAME_DIR="$GAME_DIR" bash "$ROOT/tools/install_mod.sh"
fi
