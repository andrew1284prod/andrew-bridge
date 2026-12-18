#!/bin/sh
# Andrew's Bridge uninstaller (Linux, per-user install). Removes the installed
# binaries (but not the data folder next to them), the launcher, menu entry
# and icon. App data lives in andrewsbridgedata inside the install dir and is
# kept unless --purge-data is passed; without purge only config.json is
# removed so a leftover password hash does not linger.
set -eu

log() { printf '[uninstall] %s\n' "$*"; }
warn() { printf '[uninstall] WARNING: %s\n' "$*" >&2; }

PURGE_DATA=0
for arg in "$@"; do
    case "$arg" in
        --purge-data) PURGE_DATA=1 ;;
        -h|--help)
            echo "Usage: uninstall.sh [--purge-data]"
            echo "  --purge-data  also delete andrewsbridgedata (config, notes, shared/inbox files)"
            exit 0
            ;;
        *) warn "unknown argument ignored: $arg" ;;
    esac
done

DATA_HOME="${XDG_DATA_HOME:-$HOME/.local/share}"
BIN_DIR="${XDG_BIN_HOME:-$HOME/.local/bin}"
INSTALL_DIR="$DATA_HOME/andrew-bridge"
if [ -n "${ANDREWS_BRIDGE_DATA:-}" ]; then
    DATA_DIR="$ANDREWS_BRIDGE_DATA"
else
    DATA_DIR="$INSTALL_DIR/andrewsbridgedata"
fi

log "stopping running Bridge processes..."
# bracket trick avoids matching this script's own command line
pkill -f "[a]ndrew-bridge/tui_app\.py" 2>/dev/null || true
pkill -f "[a]ndrew-bridge/pc_server\.py" 2>/dev/null || true
sleep 1

log "removing installed app files (keeping $DATA_DIR)..."
for entry in pc_server.py tui_app.py installer_app.py bridge_install.py tray_app.py \
             assets python312 venv __pycache__; do
    rm -rf "$INSTALL_DIR/$entry"
done
rm -f "$BIN_DIR/andrew-bridge"
rm -f "$DATA_HOME/applications/andrew-bridge.desktop"
rm -f "$DATA_HOME/icons/hicolor/scalable/apps/andrew-bridge.svg"
# Wine-integration leftovers from the old Windows-build experiment.
rm -rf "$DATA_HOME/applications/wine/Programs/Andrew's Bridge"
rm -f "$DATA_HOME"/icons/hicolor/*/apps/*_AndrewsBridge.0.png

if [ "$PURGE_DATA" = "1" ]; then
    for root in "$DATA_DIR" "$HOME/apkshare"; do
        case "$root" in
            */andrewsbridgedata|*/apkshare)
                if [ -e "$root" ]; then
                    warn "purging data folder: $root"
                    rm -rf "$root"
                fi
                ;;
            *)
                warn "refusing to purge suspicious path: $root"
                ;;
        esac
    done
    rmdir "$INSTALL_DIR" 2>/dev/null || true
else
    log "keeping app data in $DATA_DIR — pass --purge-data to delete it too"
    rm -f "$DATA_DIR/config.json" "$DATA_DIR/config.json.tmp"
fi

# Legacy config-only dirs from before andrewsbridgedata.
rm -rf "$HOME/Projects/InDevByMyself/andrew-bridge-data" "$DATA_HOME/andrew-bridge-data"

if command -v update-desktop-database >/dev/null 2>&1; then
    update-desktop-database "$DATA_HOME/applications" >/dev/null 2>&1 || true
fi
if command -v gtk-update-icon-cache >/dev/null 2>&1; then
    gtk-update-icon-cache -f -t "$DATA_HOME/icons/hicolor" >/dev/null 2>&1 || true
fi

log "Done. Andrew's Bridge is removed (source tree in Projects/InDevByMyself/pc-bridge is untouched)."
