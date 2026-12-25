#!/usr/bin/env bash
# Keep the old inode readable for running clients that load classes lazily.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
jar="$root/dist/starlight.jar"
game="${GAME_DIR:-$HOME/.local/share/Steam/steamapps/common/Mindustry}"
primary="$game/saves/mods/starlight.jar"
mkdir -p "$(dirname "$primary")"
backup=""
stage=""
trap 'if [[ -n "$stage" ]]; then rm -f -- "$stage"; fi' EXIT
for target in "$primary" "$HOME"/.local/share/Mindustry/{mods,saves/mods,saves}/starlight.jar; do
    [[ "$target" == "$primary" || -f "$target" ]] || continue
    if [[ -L "$target" ]]; then target="$(realpath -e "$target")"; fi
    if [[ -f "$target" ]]; then
        if cmp -s "$jar" "$target"; then continue; fi
        if [[ -z "$backup" ]]; then
            backup="$(mktemp -d /opt/starlight-backups/install-XXXXXXXX)"
            echo "Backup $backup"
        fi
        cp -a --parents "$target" "$backup/"
        cmp "$target" "$backup$target"
    fi
    stage="$(mktemp "$(dirname "$target")/.starlight-XXXXXXXX")"
    install -m 644 "$jar" "$stage"
    cmp "$jar" "$stage"
    mv -fT -- "$stage" "$target"
    stage=""
    cmp "$jar" "$target"
    echo "Installed $target"
done
