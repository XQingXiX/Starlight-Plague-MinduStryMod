#!/usr/bin/env bash
# Optional local CLI. Keep Aseprite and its data outside the mod package.
set -euo pipefail
unset DISPLAY WAYLAND_DISPLAY
cd "$(dirname "$0")/../.."
mkdir -p build/aseprite-cli
dest="$PWD/build/aseprite-cli"
work=$(mktemp -d "$PWD/build/ase-compile.XXXXXXXX")
trap 'rm -rf -- "$work"' EXIT
cd "$work"
version=v1.3.18.7
if [[ ! -f src.zip ]]; then
    curl -fL --retry 2 "https://github.com/aseprite/aseprite/releases/download/$version/Aseprite-$version-Source.zip" -o src.zip.part
    mv src.zip.part src.zip
fi
echo '51942914c0d714a840e9e4c69a88e5455b83c15c32005f811263773fda620618  src.zip' | sha256sum -c -
unzip -qo src.zip -d src
cmake -G Ninja -S src -B out -DCMAKE_POLICY_VERSION_MINIMUM=3.5 -DLAF_BACKEND=none \
    -DCMAKE_BUILD_TYPE=Release -DCMAKE_CXX_FLAGS_RELEASE="-O0 -DNDEBUG" \
    -DENABLE_UPDATER=OFF -DENABLE_NEWS=OFF -DENABLE_WEBSOCKET=OFF
ninja -C out -j"${JOBS:-6}" aseprite
cp -r out/bin/data out/bin/aseprite src/EULA.txt "$dest/"
"$dest/aseprite" -b --version
