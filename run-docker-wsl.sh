#!/bin/sh
set -eu

if ! uname -r | grep -qi microsoft; then
    echo "Run this script from a WSL 2 terminal (for example, Ubuntu on Windows)." >&2
    exit 1
fi

case ${DISPLAY:-} in
    :[0-9]*)
        display_number=${DISPLAY#:}
        display_number=${display_number%%.*}
        ;;
    *)
        echo "WSLg DISPLAY is missing. Update WSL, start your WSL 2 distro, and try again." >&2
        exit 1
        ;;
esac

if [ ! -S "/tmp/.X11-unix/X$display_number" ]; then
    echo "WSLg X11 socket is missing. Run 'wsl --update' in Windows PowerShell, then restart WSL." >&2
    exit 1
fi

if ! command -v docker >/dev/null 2>&1 || ! docker info >/dev/null 2>&1; then
    echo "Start Docker Desktop and enable WSL Integration for this distro in Docker Desktop settings." >&2
    exit 1
fi

cd "$(dirname "$0")"
docker build -t javafx-app:1.0 .
exec docker run --rm --init \
    -e DISPLAY="$DISPLAY" \
    -v /tmp/.X11-unix:/tmp/.X11-unix \
    javafx-app:1.0
