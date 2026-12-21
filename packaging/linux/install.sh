#!/bin/sh
# Andrew's Bridge TUI server installer for Linux (any distro with python3 >= 3.10).
# Server is stdlib-only; the TUI needs `textual`, installed into a venv
# inside the install dir (no system packages touched, no sudo).
# Installs code to ~/.local/share/andrew-bridge (binaries); all app data
# (config, notes, shared files) lives in andrewsbridgedata inside that same
# dir (override with ANDREWS_BRIDGE_DATA). Logs every step;
# ANDREWS_BRIDGE_DEBUG=1 enables shell tracing.
set -eu

log() { printf '[install] %s\n' "$*"; }
warn() { printf '[install] WARNING: %s\n' "$*" >&2; }
die() { printf '[install] ERROR: %s\n' "$*" >&2; exit 1; }
[ -n "${ANDREWS_BRIDGE_DEBUG:-}" ] && set -x

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
REPO_DIR="$(CDPATH= cd -- "$SCRIPT_DIR/../.." && pwd)"
INSTALL_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/andrew-bridge"
BIN_DIR="${XDG_BIN_HOME:-$HOME/.local/bin}"
APP_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/applications"
ICON_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/icons/hicolor/scalable/apps"
VENV_DIR="$INSTALL_DIR/venv"

log "repo: $REPO_DIR"
log "install dir: $INSTALL_DIR"
log "venv: $VENV_DIR"

# --- prerequisites -----------------------------------------------------------
command -v python3 >/dev/null 2>&1 || die "python3 not found in PATH; install Python >= 3.10 first"
PYVER=$(python3 -c 'import sys; print("%d.%d" % sys.version_info[:2])')
log "python3 version: $PYVER ($(command -v python3))"
python3 -c 'import sys; sys.exit(0 if sys.version_info >= (3, 10) else 1)' \
    || die "Python >= 3.10 required, found $PYVER"
python3 -c 'import termios, tty, http.server, json, urllib.request' \
    || die "required stdlib modules unavailable (termios/tty/http.server)"
command -v pip3 >/dev/null 2>&1 || python3 -m pip --version >/dev/null 2>&1 \
    || die "pip not found (needed to install 'textual' into the venv); install python3-pip first"
log "prerequisites ok"

# --- source sanity -------------------------------------------------------------
for f in "$REPO_DIR/server/pc_server.py" "$REPO_DIR/server/tui_app.py" \
         "$REPO_DIR/server/installer_app.py" "$REPO_DIR/server/bridge_install.py"; do
    [ -f "$f" ] || die "missing source file: $f"
done
python3 -m py_compile "$REPO_DIR/server/pc_server.py" "$REPO_DIR/server/tui_app.py" \
    "$REPO_DIR/server/installer_app.py" "$REPO_DIR/server/bridge_install.py" \
    || die "source files do not compile"
log "sources compile ok"

# --- environment warnings (non-fatal) -----------------------------------------
if [ -e /dev/uinput ]; then
    if python3 -c 'import os; os.open("/dev/uinput", os.O_RDWR)' 2>/dev/null; then
        log "/dev/uinput: writable (virtual gamepad ok)"
    else
        warn "/dev/uinput exists but is not writable by $USER — virtual gamepad will fail;"
        warn "add yourself to the 'input' group (sudo usermod -aG input $USER) and re-login."
    fi
else
    warn "/dev/uinput not found — load the module first: sudo modprobe uinput (virtual gamepad needs it)"
fi

# --- install -------------------------------------------------------------------
log "copying app files..."
mkdir -p "$INSTALL_DIR" "$INSTALL_DIR/andrewsbridgedata" "$BIN_DIR" "$APP_DIR" "$ICON_DIR"
cp "$REPO_DIR/server/pc_server.py" "$INSTALL_DIR/"
cp "$REPO_DIR/server/tui_app.py" "$INSTALL_DIR/"
cp "$REPO_DIR/server/installer_app.py" "$INSTALL_DIR/"
cp "$REPO_DIR/server/bridge_install.py" "$INSTALL_DIR/"
cp "$REPO_DIR/server/tray_app.py" "$INSTALL_DIR/"
cp "$REPO_DIR/server/portal_screencast.py" "$INSTALL_DIR/"
cp -r "$REPO_DIR/server/assets" "$INSTALL_DIR/assets"
log "app files copied"

log "creating venv and installing textual..."
if [ ! -x "$VENV_DIR/bin/python" ]; then
    python3 -m venv "$VENV_DIR" \
        || die "venv creation failed — install the python3-venv package for your distro and retry"
fi
log "venv python: $("$VENV_DIR/bin/python" --version 2>&1)"
if "$VENV_DIR/bin/python" -c 'import textual' 2>/dev/null; then
    log "textual already present in venv"
else
    "$VENV_DIR/bin/python" -m pip install --quiet --upgrade pip \
        || die "pip upgrade failed (network problem?)"
    "$VENV_DIR/bin/python" -m pip install --quiet "textual>=8,<9" "dbus-fast>=2,<4" \
        || die "pip install textual failed (network problem?)"
    log "textual installed: $("$VENV_DIR/bin/python" -c 'import textual; print(textual.__version__)')"
fi

log "writing launcher..."
cat > "$BIN_DIR/andrew-bridge" <<EOF
#!/bin/sh
exec "$VENV_DIR/bin/python" "$INSTALL_DIR/tui_app.py" "\$@"
EOF
chmod +x "$BIN_DIR/andrew-bridge"

log "installing menu entry and icon..."
cp "$SCRIPT_DIR/andrew-bridge.desktop" "$APP_DIR/"
# Absolute Exec: desktop shells (Noctalia, GNOME...) may run with a PATH
# without ~/.local/bin, so a bare `andrew-bridge` would not resolve.
sed -i "s|^Exec=andrew-bridge\$|Exec=$BIN_DIR/andrew-bridge|" "$APP_DIR/andrew-bridge.desktop"
sed -i "s|^TryExec=.*|TryExec=$BIN_DIR/andrew-bridge|" "$APP_DIR/andrew-bridge.desktop" || true
grep -q "^TryExec=" "$APP_DIR/andrew-bridge.desktop" || sed -i "/^Exec=/a TryExec=$BIN_DIR/andrew-bridge" "$APP_DIR/andrew-bridge.desktop"
cp "$SCRIPT_DIR/andrew-bridge.svg" "$ICON_DIR/andrew-bridge.svg"

if command -v update-desktop-database >/dev/null 2>&1; then
    update-desktop-database "$APP_DIR" >/dev/null 2>&1 || warn "update-desktop-database failed (non-fatal)"
fi
if command -v desktop-file-validate >/dev/null 2>&1; then
    desktop-file-validate "$APP_DIR/andrew-bridge.desktop" \
        || warn "desktop file validation reported issues (see above)"
fi

# --- optional runtime deps for screen streaming (best-effort) -------------------
log "checking optional screen-stream deps (gstreamer pipewire plugin)..."
if gst-inspect-1.0 pipewiresrc >/dev/null 2>&1; then
    log "gst pipewiresrc: present"
else
    PKG=""
    if command -v xbps-install >/dev/null 2>&1; then PKG="gstreamer1-pipewire"; fi
    if command -v apt-get >/dev/null 2>&1; then PKG="gstreamer1.0-pipewire"; fi
    if command -v pacman >/dev/null 2>&1; then PKG="gst-plugin-pipewire"; fi
    if command -v dnf >/dev/null 2>&1; then PKG="gstreamer1-plugin-pipewire pipewire-gstreamer"; fi
    if command -v zypper >/dev/null 2>&1; then PKG="gstreamer-plugin-pipewire"; fi
    if command -v apk >/dev/null 2>&1; then PKG="gst-plugins-good pipewire-gstreamer"; fi
    if [ -n "$PKG" ]; then
        warn "gst pipewiresrc not found (needed for universal Wayland portal screen stream)."
        warn "Install it manually: sudo <pkg-manager> install $PKG"
    else
        warn "gst pipewiresrc not found; install your distro's gstreamer pipewire plugin for portal screen streaming."
    fi
fi

# --- smoke tests ------------------------------------------------------------------
log "smoke test (imports + tui --check)..."
(cd "$INSTALL_DIR" && "$VENV_DIR/bin/python" -c 'import textual, pc_server, tui_app, installer_app, bridge_install; print("imports ok")') \
    || die "smoke test failed: installed modules do not import"
(cd "$INSTALL_DIR" && "$VENV_DIR/bin/python" ./tui_app.py --check) || die "smoke test failed: tui_app.py --check"
[ -x "$BIN_DIR/andrew-bridge" ] || die "launcher was not created"
[ -f "$APP_DIR/andrew-bridge.desktop" ] || die "desktop entry was not created"
log "smoke tests passed"

echo
log "Done. Start it from the applications menu (\"Andrew's Bridge\") or run:"
log "  andrew-bridge"
log "App data/config: ${ANDREWS_BRIDGE_DATA:-$INSTALL_DIR/andrewsbridgedata}"
log "Remove it later via the TUI menu ('Remove Andrew's Bridge') or packaging/linux/uninstall.sh."
