#!/usr/bin/env bash
# Run against an isolated client. The original game data is never opened for writing.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"
game="${GAME_DIR:-$HOME/.local/share/Steam/steamapps/common/Mindustry}"
jarpath="$game/jre/desktop.jar"
testdir="$(mktemp -d /tmp/starlight-check-XXXXXXXX)"
echo "Test output in $testdir"
if [[ "${1:-}" == --isolation-check ]]; then
    exec bash "$root/tests/astral/isolated-client.sh" "$testdir" "$jarpath" --isolation-check
fi
mkdir -p "$testdir"/{data/mods,classes,frames}
cp "$root"/tests/astral/*.java "$testdir/"
if [[ "${1:-}" = --with-mods || "${2:-}" = --with-mods ]]; then
    cp -a "$HOME/.local/share/Mindustry/mods/." "$testdir/data/mods/"
fi
cp "$root/dist/starlight.jar" "$testdir/data/mods/"
if [[ -n "${T6_REFERENCE:-}" ]]; then
    mkdir "$testdir/reference"
    cp "$T6_REFERENCE"/Mortarian-*-T6.msav "$testdir/reference/"
fi
if [[ -n "${ORE_REFERENCE:-}" ]]; then
    mkdir -p "$testdir/reference"
    cp "$ORE_REFERENCE"/Mortarian-*-T[1-5].msav "$testdir/reference/"
fi
if [[ -n "${DRIVE_SAVE:-}" ]]; then cp "$DRIVE_SAVE" "$testdir/drive.msav"; fi
cd "$testdir"
javac -cp "$jarpath" TestClient.java
if [[ "${1:-}" == --multiplayer ]]; then
    javac --release 17 -cp "$jarpath" -d classes Multiplayer.java
    printf '%s\n' 'name: network-check' 'main: test.Multiplayer' 'java: true' 'minGameVersion: 160' 'dependencies: [starlight]' > classes/mod.hjson
    jar cf data/mods/network-check.jar -C classes .
    cp -r data guest
    bash "$root/tests/astral/isolated-client.sh" "$testdir" "$jarpath" multiplayer
    grep -h 'NETTEST' host.log guest.log
    grep -q 'NETTEST PASS' guest.log
    exit
fi
javac --release 17 -cp "$jarpath" -d classes Preview.java MortarianCheck.java CampaignBalance.java DefenseCheck.java CoreCheck.java
printf '%s\n' 'name: preview' 'main: test.Preview' 'java: true' 'minGameVersion: 160' 'dependencies: [starlight]' >classes/mod.hjson
jar cf data/mods/preview.jar -C classes .
bash "$root/tests/astral/isolated-client.sh" "$testdir" "$jarpath"
if [[ "${TANK_PREVIEW:-}" == rail-audio ]]; then
    grep -E 'RAIL SOUND|PASS RAIL AUDIO|AssertionError' log
    grep -q "PASS RAIL AUDIO" log
    exit
fi
if [[ "${TANK_PREVIEW:-}" == tank-art || "${TANK_PREVIEW:-}" == mech-art ]]; then
    grep -E "PASS (TANK|MECH) ART" log
    for frame in 0 1 2 3; do test -s "frames/$frame.png"; done
    exit
fi
if [[ "${TANK_PREVIEW:-}" == solar ]]; then
    grep -E "PASS SOLAR|AssertionError" log
    grep -q "PASS SOLAR boost 2" log
    exit
fi
if [[ "${TANK_PREVIEW:-}" == drills ]]; then
    grep -E "WATER|OVERLOAD|AssertionError" log
    grep -q "PASS DRILL WATER" log
    exit
fi
if [[ "${TANK_PREVIEW:-}" == cores ]]; then
    grep "CORE " log
    grep -q "PASS CORE " log
    test -s frames/cores.png
    exit
fi
if [[ "${TANK_PREVIEW:-}" == defenses ]]; then
    grep "FORT" log
    grep -q "PASS FORT" log
    exit
fi
if [[ "${TANK_PREVIEW:-}" == balance ]]; then
    grep "BALANCE" log
    grep -q "PASS BALANCE" log
    exit
fi
if [[ "${TANK_PREVIEW:-}" == mortarian ]]; then
    grep "PASS MORTARIAN" log
    test -s frames/planet.png
    test -s frames/terrain.png
    exit
fi
grep -E 'PASS MAT|SPREAD|PASS ALL|AssertionError|IMPACT|Error loading content' log
grep -q 'PASS COMPACT SUPPORT' log
grep -q 'PASS ALL TIERS' log
grep -q "PASS COLONY PAYLOADS" log
grep -q "PASS COLONY WAVES" log
grep -q 'PASS MATERIAL GATES' log
grep -q "PASS MAT" log
grep -q "PASS ENEMY WAVES 15 serpulo" log
grep -q "PASS SERPULO T4 CAP" log
grep -q "PASS PYRITE" log
grep -q "PASS PROGRESSION" log
grep -q "PASS CASCADE" log
if [[ "${TANK_PREVIEW:-}" == cascade ]] && (( ${PREVIEW_FRAMES:-0} >= 77 )); then
    grep -q "PASS CASCADE LANDINGS 6" log
fi
grep -q "PASS TUNGSTEN" log
grep -q "PASS FLARE ORES" log
grep -q "PASS SLAG CRACKER" log
grep -q "PASS FLUID SYSTEM" log
grep -q "PASS SOLIDIFIER" log
grep -q "PASS DUST SEPARATOR" log
grep -q "PASS ENEMY WAVES 15 erekir" log
grep -q "PASS LEGACY TANKS" log
if [[ -n "${DRIVE_SAVE:-}" ]]; then grep -q "PASS SAVE SAMPLE" log; fi
[[ $(grep -c 'PASS tier ' log) == 15 ]]
test -s frames/3.png
if (( ${PREVIEW_FRAMES:-0} >= 3 )); then
    if cmp -s frames/3.png frames/6.png; then
        echo "Preview animation did not advance" >&2
        exit 1
    fi
fi
