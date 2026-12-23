#!/usr/bin/env bash
# Never start a graphical client in the caller's mount or network namespace.
set -euo pipefail
work=$(realpath "$1")
gamejar=$(realpath "$2")
mode=${3:-client}
[[ -d "$work" && -f "$gamejar" ]]
command -v bwrap >/dev/null || { echo "Cannot isolate X11 without bwrap" >&2; exit 1; }
# The private /tmp isolates pathname sockets and .X*-lock files. A private
# network namespace is also required for Linux abstract X11 sockets.
exec bwrap --die-with-parent --new-session --unshare-user --unshare-pid --unshare-ipc --unshare-net \
    --ro-bind / / --dev /dev --proc /proc --tmpfs /tmp --dir /tmp/.X11-unix --tmpfs /run --tmpfs /var/lib/xkb \
    --bind "$work" /tmp/work --ro-bind "$gamejar" /tmp/desktop.jar --chdir /tmp/work \
    --clearenv --setenv PATH "$PATH" --setenv HOME /tmp/work --setenv XDG_DATA_HOME /tmp/work/data \
    --setenv LIBGL_ALWAYS_SOFTWARE 1 --setenv MESA_GL_VERSION_OVERRIDE 4.6 \
    --setenv MESA_GLSL_VERSION_OVERRIDE 460 --setenv SDL_VIDEODRIVER x11 \
    --setenv SDL_VIDEO_X11_NET_WM_BYPASS_COMPOSITOR 0 \
    -- /bin/bash -s -- "$(readlink /proc/self/ns/mnt)" "$(readlink /proc/self/ns/net)" \
        "$mode" "${TANK_PREVIEW:-false}" "${PREVIEW_FRAMES:-0}" <<'SANDBOX'
set -euo pipefail
[[ -n "$1" && -n "$2" && "$(readlink /proc/self/ns/mnt)" != "$1" && "$(readlink /proc/self/ns/net)" != "$2" ]]
[[ ! -v DISPLAY && ! -v WAYLAND_DISPLAY && ! -v XAUTHORITY && ! -v DBUS_SESSION_BUS_ADDRESS ]]
[[ -d /tmp/.X11-unix && -z "$(ls -A /tmp/.X11-unix)" && ! -e /tmp/.X99-lock ]]
if [[ "$3" == --isolation-check ]]; then
    test -r /tmp/desktop.jar
    command -v Xvfb
    command -v java
    echo "PASS isolated X11 namespaces (no display started)"
    exit 0
fi
[[ "$3" == client || "$3" == multiplayer ]]
export __EGL_VENDOR_LIBRARY_FILENAMES=/usr/share/glvnd/egl_vendor.d/50_mesa.json __GLX_VENDOR_LIBRARY_NAME=mesa
ulimit -c 0
Xvfb :99 -displayfd 3 -screen 0 1280x720x24 -nolisten tcp 3>display >xlog 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true; wait "$pid" 2>/dev/null || true' EXIT
for i in {1..50}; do
    kill -0 "$pid"
    [[ -s display ]] && break
    sleep .1
done
[[ "$(cat display)" == 99 && -S /tmp/.X11-unix/X99 ]]
export DISPLAY=:99
if [[ "$4" == rail-audio ]]; then
    export ALSA_CONFIG_PATH=/tmp/work/null.conf SDL_AUDIODRIVER=dummy SDL_AUDIO_DRIVER=dummy
    printf 'pcm.!default { type null }\n' > "$ALSA_CONFIG_PATH"
fi
if [[ "$3" == multiplayer ]]; then
    run_peer(){
        mkdir -p "/tmp/work/$2/tmp"
        timeout 55 java -Djava.io.tmpdir="/tmp/work/$2/tmp" -Dpeer="$1" -Dmindustry.data.dir="/tmp/work/$2" -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=1 -Duser.home=/tmp/work -cp ".:/tmp/desktop.jar" TestClient >"$1.log" 2>&1
    }
    run_peer host data & host=$!
    for i in {1..180}; do [[ -f host-ready ]] && break; kill -0 "$host"; sleep .1; done
    run_peer guest guest & guest=$!
    wait "$guest"
    wait "$host"
    exit
fi
timeout 85 java -Dmindustry.data.dir=/tmp/work/data -DtankPreview="$4" -DpreviewFrames="$5" -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=1 -Duser.language=zh -Duser.country=CN -Duser.home=/tmp/work -cp ".:/tmp/desktop.jar" TestClient >log 2>&1
SANDBOX
