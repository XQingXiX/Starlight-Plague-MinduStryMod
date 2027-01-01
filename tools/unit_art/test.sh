#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
unit=art/lumen-kestrel
tool=tools/unit_art/unit.py
sha256sum "$unit"/*.aseprite > "$work/sources"
if python3 "$tool" init tools/unit_art/kestrel.json > "$work/error" 2>&1; then exit 1; fi
grep 'already exists' "$work/error"
python3 "$tool" export "$unit" --stage "$work/sprites"
test "$(find "$work/sprites" -name '*.png' | wc -l)" -eq 3
sha256sum build/unit_art/lumen-kestrel/*.png > "$work/images"
python3 "$tool" export "$unit"
if python3 "$tool" export "$unit" --stage "$work/sprites" > "$work/error" 2>&1; then exit 1; fi
grep 'already exists in package' "$work/error"
sha256sum -c "$work/images" "$work/sources"
