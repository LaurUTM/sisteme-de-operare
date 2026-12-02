#!/bin/sh
set -eu

if [ "$(uname -s)" != Darwin ]; then
    echo "This launcher expects XQuartz on macOS." >&2
    exit 1
fi

if [ -x /opt/X11/bin/xauth ]; then
    xauth_bin=/opt/X11/bin/xauth
elif command -v xauth >/dev/null 2>&1; then
    xauth_bin=$(command -v xauth)
else
    echo "XQuartz is required. Install and start it before running this script." >&2
    exit 1
fi

host_display=${DISPLAY:-$(launchctl getenv DISPLAY 2>/dev/null || true)}
host_display=${host_display:-:0}
display_number=${host_display##*:}
display_number=${display_number%%.*}

case "$display_number" in
    ''|*[!0-9]*)
        echo "Cannot determine the XQuartz display number from DISPLAY=$host_display." >&2
        exit 1
        ;;
esac

x11_port=$((6000 + display_number))
if ! nc -z 127.0.0.1 "$x11_port" >/dev/null 2>&1; then
    echo "XQuartz is not listening on TCP port $x11_port. Run 'defaults write org.xquartz.X11 nolisten_tcp -bool false', then quit and reopen XQuartz." >&2
    exit 1
fi

auth_file=$(mktemp "$HOME/.javafx-xauth.XXXXXX")
trap 'rm -f "$auth_file"' EXIT
chmod 600 "$auth_file"

"$xauth_bin" nlist "$host_display" | sed 's/^..../ffff/' | "$xauth_bin" -f "$auth_file" nmerge -
if [ -z "$("$xauth_bin" -f "$auth_file" nlist)" ]; then
    echo "No XQuartz authentication cookie was found for $host_display. Open a new terminal after starting XQuartz and try again." >&2
    exit 1
fi

export X11_AUTH_FILE="$auth_file"
export X11_DISPLAY="host.docker.internal:$display_number"

docker compose up --build
