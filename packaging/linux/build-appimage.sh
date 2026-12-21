#!/bin/sh
# Build a single-file AppImage (x86_64 Linux) with a bundled Python.
# Downloads a python-build-standalone tarball and appimagetool into
# dist/.cache (reused on rebuilds), bakes textual into the bundled python,
# assembles AppDir and builds dist/AndrewsBridge-x86_64.AppImage.
# No sudo needed. The resulting AppImage is the INSTALLER (installer_app.py),
# not the app itself.
set -eu

log() { printf '[appimage] %s\n' "$*"; }
die() { printf '[appimage] ERROR: %s\n' "$*" >&2; exit 1; }
[ -n "${ANDREWS_BRIDGE_DEBUG:-}" ] && set -x

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
REPO_DIR="$(CDPATH= cd -- "$SCRIPT_DIR/../.." && pwd)"
DIST_DIR="$REPO_DIR/dist"
CACHE_DIR="$DIST_DIR/.cache"
APPDIR="$DIST_DIR/AppDir"
OUT="$DIST_DIR/AndrewsBridge-x86_64.AppImage"

command -v curl >/dev/null 2>&1 || die "curl is required to download the Python runtime"
mkdir -p "$CACHE_DIR" "$DIST_DIR"

# --- bundled Python (python-build-standalone, stripped install_only) ----------
PY_TARBALL="$CACHE_DIR/python-standalone.tar.gz"
if [ ! -f "$PY_TARBALL" ]; then
    log "finding latest python-build-standalone x86_64 tarball..."
    PY_URL=$(python3 - <<'PY'
import json, urllib.request, re
req = urllib.request.Request(
    "https://api.github.com/repos/astral-sh/python-build-standalone/releases/latest",
    headers={"User-Agent": "andrew-bridge-build"},
)
data = json.load(urllib.request.urlopen(req, timeout=30))
for asset in data.get("assets", []):
    name = asset.get("name", "")
    if re.search(r"cpython-3\.(12|13)\.\d+\+.*-x86_64-unknown-linux-gnu-install_only_stripped\.tar\.gz$", name):
        print(asset["browser_download_url"])
        break
PY
    )
    [ -n "$PY_URL" ] || die "no suitable python-build-standalone asset found"
    log "downloading $PY_URL"
    curl -L --fail -o "$PY_TARBALL" "$PY_URL"
fi

# --- appimagetool --------------------------------------------------------------
APPIMAGETOOL="$CACHE_DIR/appimagetool-x86_64.AppImage"
if [ ! -f "$APPIMAGETOOL" ]; then
    log "downloading appimagetool..."
    curl -L --fail -o "$APPIMAGETOOL" \
        "https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-x86_64.AppImage"
    chmod +x "$APPIMAGETOOL"
fi

# --- assemble AppDir -------------------------------------------------------------
log "assembling AppDir at $APPDIR"
rm -rf "$APPDIR"
mkdir -p "$APPDIR/usr/bin" "$APPDIR/usr/lib/andrew-bridge" \
    "$APPDIR/usr/share/icons/hicolor/512x512/apps"

# bundled python (tarball extracts a top-level python/ dir)
tar -xzf "$PY_TARBALL" -C "$APPDIR/usr/lib"
mv "$APPDIR/usr/lib/python" "$APPDIR/usr/lib/python312" 2>/dev/null || true
[ -x "$APPDIR/usr/lib/python312/bin/python3" ] || die "bundled python3 missing after extract"

cp "$REPO_DIR/server/pc_server.py" "$APPDIR/usr/lib/andrew-bridge/"
cp "$REPO_DIR/server/tui_app.py" "$APPDIR/usr/lib/andrew-bridge/"
cp "$REPO_DIR/server/installer_app.py" "$APPDIR/usr/lib/andrew-bridge/"
cp "$REPO_DIR/server/bridge_install.py" "$APPDIR/usr/lib/andrew-bridge/"
cp "$REPO_DIR/server/tray_app.py" "$APPDIR/usr/lib/andrew-bridge/"
cp "$REPO_DIR/server/portal_screencast.py" "$APPDIR/usr/lib/andrew-bridge/"
cp -r "$REPO_DIR/server/assets" "$APPDIR/usr/lib/andrew-bridge/assets"
cp "$REPO_DIR/server/assets/andrew-bridge-logo.png" "$APPDIR/andrew-bridge.png"
cp "$REPO_DIR/server/assets/andrew-bridge-logo.png" "$APPDIR/usr/share/icons/hicolor/512x512/apps/andrew-bridge.png"
ln -sf andrew-bridge.png "$APPDIR/.DirIcon"

# textual (TUI library) into the bundled python
"$APPDIR/usr/lib/python312/bin/python3" -m pip install --quiet "textual>=8,<9" "dbus-fast>=2,<4" \
    || die "pip install textual into bundled python failed"
log "textual installed into bundled python"

cat > "$APPDIR/usr/bin/andrew-bridge" <<'EOF'
#!/bin/sh
APPDIR_REAL="$(dirname -- "$(dirname -- "$0")")"
exec "$APPDIR_REAL/lib/python312/bin/python3" "$APPDIR_REAL/lib/andrew-bridge/tui_app.py" "$@"
EOF
chmod +x "$APPDIR/usr/bin/andrew-bridge"

cat > "$APPDIR/AppRun" <<'EOF'
#!/bin/sh
# The AppImage is an INSTALLER: it installs the app for the current user
# (or removes/reinstalls it) — the installed copy is launched from the
# applications menu afterwards.
exec "$APPDIR/usr/lib/python312/bin/python3" "$APPDIR/usr/lib/andrew-bridge/installer_app.py" "$@"
EOF
chmod +x "$APPDIR/AppRun"

cat > "$APPDIR/andrew-bridge.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Version=1.0
Name=Andrew's Bridge
Comment=Сервер Andrew's Bridge (TUI): файлы, уведомления и геймпад телефона на ПК
Exec=andrew-bridge
Icon=andrew-bridge
Terminal=true
Categories=Network;RemoteAccess;
Keywords=bridge;server;android;gamepad;
StartupWMClass=AndrewsBridge
EOF

# sanity: bundled python runs and imports our code
log "smoke-testing bundled python imports..."
PYTHONDONTWRITEBYTECODE=1 "$APPDIR/usr/lib/python312/bin/python3" -c "
import sys
sys.path.insert(0, '$APPDIR/usr/lib/andrew-bridge')
import pc_server, tui_app, installer_app, bridge_install
print('imports ok')
" || die "bundled python smoke test failed"

# --- build ---------------------------------------------------------------------
log "building $OUT"
rm -f "$OUT"
if "$APPIMAGETOOL" --appimage-extract-and-run "$APPDIR" "$OUT" >/dev/null 2>&1; then
    :
elif ARCH=x86_64 "$APPIMAGETOOL" "$APPDIR" "$OUT"; then
    :
else
    die "appimagetool failed (see output above)"
fi
chmod +x "$OUT"
log "built: $OUT ($(du -h "$OUT" | cut -f1))"
log "smoke test: $OUT --check"
"$OUT" --check || die "AppImage --check failed"
log "Done."
