#!/usr/bin/env bash
# Compile the checked-in assets and sources without regenerating art or bumping the version.
set -euo pipefail
cd "$(dirname "$0")/.."
version=$(awk -F'"' '/^version:/{print $2}' mod.hjson)
if [[ ! "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ || "${1:-v$version}" != "v$version" ]]; then
    echo "Expected tag v$version matching mod.hjson" >&2
    exit 1
fi
sdk="${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"
cache=build/release-ci
mkdir -p "$cache" dist/release
game="$cache/Mindustry.jar"
digest=6ba1e7d9464d212eba7b1aa1808a1812b9924c0be766faa4a54a2f1511fb31a1
if ! echo "$digest  $game" | sha256sum --check --status 2>/dev/null; then
    curl -fsSL --retry 4 https://github.com/Anuken/Mindustry/releases/download/v160.9/Mindustry.jar -o "$game"
    echo "$digest  $game" | sha256sum --check
fi
work=$(mktemp -d "$cache/build.XXXXXXXX")
trap 'rm -rf -- "$work"' EXIT
mkdir "$work/classes" "$work/dex"
find src -name '*.java' | LC_ALL=C sort > "$work/sources"
javac --release 17 -encoding UTF-8 -cp "$game" -d "$work/classes" @"$work/sources"
jar cf "$work/code.jar" -C "$work/classes" .
"$sdk/build-tools/36.0.0/d8" --min-api 26 --lib "$sdk/platforms/android-35/android.jar" \
    --classpath "$game" --output "$work/dex" "$work/code.jar"
python3 - "$work" <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
import sys
work = Path(sys.argv[1])
out = work / "starlight.jar"
with ZipFile(out, "w") as jar:
    for root in (Path("."), work / "classes", work / "dex"):
        paths = [Path("mod.hjson"), Path("icon.png")] if root == Path(".") else []
        for folder in (map(Path, ["content", "maps", "sprites", "sounds", "bundles"]) if paths else [root]):
            paths.extend(p for p in folder.rglob("*") if p.is_file())
        for path in sorted(paths):
            jar.writestr(ZipInfo(path.relative_to(root).as_posix()), path.read_bytes(), ZIP_DEFLATED)
with ZipFile(out) as jar:
    assert jar.testzip() is None
    assert jar.read("starlight/StarlightMod.class").startswith(bytes.fromhex("cafebabe"))
    assert jar.read("maps/starlight-landing.msav") == Path("maps/starlight-landing.msav").read_bytes()
    dex = jar.read("classes.dex")
    assert dex.startswith(b"dex\n") and b"Lstarlight/StarlightMod;" in dex
out.replace("dist/release/starlight.jar")
PY
sha256sum dist/release/starlight.jar
