<div align="center">

<p><strong>English</strong> | <a href="README.ru.md">Русский</a></p>

<img src="server/assets/andrew-bridge-logo.svg" alt="Andrew's Bridge" width="128">

# Andrew's Bridge

**Your phone and your PC on one local network:** files, notifications,
clipboard, notes, terminal, media, PC screen with mouse and keyboard,
quick actions and a virtual gamepad — everything is controlled from
the phone, the server lives on the PC.

[![Latest release](https://img.shields.io/github/v/release/andrew1284prod/andrew-bridge?label=release)](https://github.com/andrew1284prod/andrew-bridge/releases)
[![Android](https://img.shields.io/badge/Android-API%2029%2B-green)](#)
[![Python](https://img.shields.io/badge/Python-%E2%89%A5%203.10-blue)](#)
[![Platform](https://img.shields.io/badge/platform-Linux-lightgrey)](#)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)

</div>

> 🇬🇧 The main text is in English. The Russian version is
> [README.ru.md](README.ru.md). Коротко по-русски: *Andrew's Bridge позволяет
> Android-телефону управлять Linux-ПК по локальной сети — файлы,
> уведомления, буфер обмена, заметки, терминал, медиа, экран ПК с мышью
> и клавиатурой, быстрые действия и виртуальный геймпад. Сервер на ПК —
> Python с Textual TUI.*

## Features

- **Files** — two folders: what the phone sent (`inbox`) and what the PC
  shares (`shared`). Photo/video previews, downloads, and for the phone
  folder: adding (multiple files at once, in the background), creating
  folders, renaming, deleting and editing text files. File counts on the
  root screen and the listing are re-read from the server when entering
  Files and after transfers/deletions. Long-press selects files: batch
  download and (in the phone folder) batch delete with confirmation.
  Moving between folders is available from the file viewer, a folder
  card and the selection bar (folder picker dialog; phone folder only).
  Uploads to the PC are multi-pick and run in the background: a transfer
  queue in a foreground service with progress in the notification and a
  "Transfers" panel on the Files screen (batch downloads into phone
  Downloads run through the same queue). System "Share → Andrew's
  Bridge": files shared from other apps go to the PC when connected
  (no queue/progress — the basics).
- **APKs from the PC** — the phone sees APKs from the server folder,
  compares their versions with installed ones and offers
  install/update/delete; an already-installed same version gets
  "Reinstall".
- **Notifications and clipboard** — phone notifications pop up on the PC,
  PC messages can be pushed to the phone. The clipboard has its own
  section: 100-char previews on both sides, manual send in both
  directions. Auto-sync is one-way only — PC → phone (Android does not
  reliably allow reading the phone clipboard in the background):
  "Off" / "Ask" (silent notification with Apply/Skip) / "On" (immediately).
- **Notes** — list with search, tags, pinning, archive, duplication and
  attachments (photos/files up to 50 MB), editable from both the phone
  and the desktop TUI.
- **PC screen (Remote-Screen)** — a snapshot preview (`grim` with the
  cursor in frame + `ffmpeg` scaling/compression on the server; when the
  frame is already no wider than requested, ffmpeg is skipped) in a
  pinned touchpad window at the top of the section: the window itself
  never moves or scrolls away, dragging on it moves the PC mouse, tap =
  LMB. Window height cycles with −/+ (S/M/L) or goes fullscreen at ~62%
  of screen height with ⛶, and the choice is saved; in landscape
  orientation the layout becomes two-pane — window on the left at full
  height, controls on the right. The "PC sound" toggle (experimental)
  streams PC system audio alongside the snapshots as raw PCM from the
  default output monitor (ffmpeg pulse → AudioTrack on the phone; one
  client, no A/V sync), and "Save frame" stores the current frame into
  `Pictures/AndrewBridge`. Plus hold LMB/RMB and drag, scroll — mouse
  movement goes to the PC 20 times a second with smoothing. A full
  on-screen keyboard (letters, digits, F1–F12, arrows, navigation) with
  an EN/RU label toggle: in Russian style the labels are Cyrillic, the
  same physical key is sent to the PC (the printed character follows the
  PC layout). `Ctrl`/`Alt`/`Shift`/`Super` — tap to hold/release for
  combos, other keys are real press/hold via a virtual uinput keyboard
  on the PC. FPS (1–30; 30 is a test mode: the server runs a continuous
  frame pump — one capture into a latest-frame buffer, the phone
  long-polls the next frame by sequence number; grim with adaptive `-s`
  on wlroots or ffmpeg x11grab on X11, real FPS is capture+JPEG-bound),
  quality and width are tunable and saved; unchanged frames are not
  re-decoded. Opened via the "Remote-Screen" button in Control; it is
  not in the side menu. This is frame polling, not a video stream; the
  white dot over the frame is a local estimate, the real cursor is drawn
  in the snapshot itself.
- **Home-screen widgets (Material 3)** — seven of them: full (media +
  "Clipboard from PC"), mini (Play/Pause), "Now playing" (PC track +
  transport), "PC monitor" (CPU/RAM/free disk), "Clipboard" (both
  directions) and **Custom** in two sizes — resizable widgets with 4
  blocks (2×2) and 6 blocks (3×2); each block picks an app feature in
  the widget's configure screen (open Files/Screen/Terminal/…, media,
  clipboard, Sleep PC, info blocks for monitor/track/disk/status).
  They work without opening the app, from the saved connection; results
  land in the widget status line, info blocks show the last fetched
  data from cache. While widgets sit on the home screen, a foreground
  ticker refreshes them every second (fresh PC data — one flight at a
  time, widgets re-pushed only when data changed) and stops itself when
  the last widget is removed.
- **Quick actions and PC apps** — at the top of "Control" (collapsible
  via "Hide shortcuts"): your own buttons — launch an app (picked from
  the full PC app list), a key combo or a terminal command. There too:
  the top-10 most-launched PC apps today (the server counts launches by
  date and discovers apps from `.desktop` files — not niri-only) and the
  "Remote-Screen" button.
- **PC control** — power (shutdown/reboot/sleep), media (MPRIS players
  and PlayListPlayer: track, position, volume), system monitoring
  (CPU/RAM/disk/temperatures/network).
- **Gamepad** — a fullscreen phone gamepad, layout presets, a button
  editor and remapping, a virtual controller on the PC via
  `/dev/uinput`, rumble from games back to the phone.
- **Terminal** — real PTY shell sessions on the PC (multiple sessions,
  input, quick keys), running as the PC owner.
- **Background service** — restart after phone reboot, notification
  polling in the background. Autoconnect is configured per PC with a
  toggle on the home screen (via UDP beacon, even if the IP changed),
  with a "Disconnect from this PC" button there. The side drawer is
  disabled while not connected to a PC (no burger, no swipe) and
  scrolls when there are many sections.
- **Diagnostics and logs** — a toggle in settings: detailed logs go to
  `Downloads/andrew's bridge/YYYY-MM-DD.log` (one file per day), crashes
  always — even with debug logging off. Navigation, connection, updates,
  clipboard, notifications and sync are covered.
- **Language and appearance** — phone and TUI UI in Russian/English; on
  the phone the language switches with a mini button next to the theme
  icon in the header, defaulting to the system language. Theme/language
  changes use a slower snapshot transition with optional motion blur
  ("Settings → Interface", on by default); tapping again mid-transition
  starts a fresh transition over the current frame instead of resetting.
- **App updates** — an "Updates" section next to Credits (always
  second-to-last, cannot be moved, can be hidden): at launch the app
  checks the latest GitHub release, a "!" badge announces a newer build,
  the update downloads and installs from inside the app, and the release
  body renders as markdown. The check can be disabled in settings
  (Wi-Fi-only mode included). The connected server's version and
  compatibility are in there too. The PC has the same check in the TUI
  "Updates" tab.

## Quick start

Phone and PC must be on the same network (one router or a phone hotspot).

### 1. Server on the PC (Linux)

**Option A — single-file installer (recommended).** Download
`AndrewsBridge-x86_64.AppImage` from the [latest release](https://github.com/andrew1284prod/andrew-bridge/releases):

```sh
chmod +x AndrewsBridge-x86_64.AppImage
./AndrewsBridge-x86_64.AppImage   # the installer launches
```

The AppImage is an installer, not the app itself: it installs the app for
the current user (no sudo) or system-wide into `/opt` (with sudo), and can
reinstall/remove it. Inside is a standalone Python with Textual baked in —
no system Python needed. The AppImage can be deleted after installation.

**Option B — from sources:**

```sh
git clone https://github.com/andrew1284prod/andrew-bridge.git
cd andrew-bridge
packaging/linux/install.sh
andrew-bridge   # or the "Andrew's Bridge" entry in the app menu
```

Only `python3 >= 3.10` and `pip` are needed. Code lands in
`~/.local/share/andrew-bridge`, Textual into a venv inside the install
folder, no system packages touched, no sudo. Removal:
`packaging/linux/uninstall.sh` (user data kept; `--purge-data` for a full
wipe).

### 2. App on the phone (Android)

Download the APK from the latest release and install it (allow installs
from unknown sources for your browser/file manager). On the phone screen,
allow notification access if you want phone notifications on the PC.

### 3. Connecting

Launch the TUI on the PC ("Server" tab): nickname, optional password
(stored only as a SHA256 hash), port `8787`. The phone finds the server
via UDP beacon and connects by nickname — even if the PC's IP changed.

All app data (config, notes, `apks/shared/inbox` folders) lives in
`andrewsbridgedata` inside the install folder — by default
`~/.local/share/andrew-bridge/andrewsbridgedata`
(override: `ANDREWS_BRIDGE_DATA` or `--data-dir`).

## Building from source

### Android app

Requirements: JDK 17+, Android SDK with platform 35 (`app/build.gradle`:
`compileSdk 35`, `minSdk 29`).

```sh
export ANDROID_HOME=$HOME/Android/sdk   # or sdk.dir in local.properties (not in the repo)
./gradlew assembleDebug
# result: app/build/outputs/apk/debug/app-debug.apk
```

> The project has no release signing config, so `assembleRelease` gives an
> unsigned APK. The publicly installable one is the debug APK, and it is
> what lands in GitHub releases.

### Server and TUI manually

The server is pure-stdlib Python. Textual and dbus-fast are only needed by
the TUI, the installer and `tray_app.py`:

```sh
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt

.venv/bin/python server/tui_app.py    # desktop TUI
./run.sh --port 8787                  # headless server
```

### AppImage installer

```sh
packaging/linux/build-appimage.sh    # needs curl and network on first build
# result: dist/AndrewsBridge-x86_64.AppImage
```

The script downloads python-build-standalone and `appimagetool` into
`dist/.cache` (reused on rebuilds), bakes Textual into the bundled Python
and assembles the AppDir. The resulting AppImage is the installer (see
above), not the app itself.

## Optional system tools

The core runs on pure Python, but some features degrade without external
programs on the PC:

| Tool | What it gives |
|---|---|
| `ffmpeg` | image/video thumbnails, scaling and JPEG compression of screen snapshots |
| Android SDK (`aapt2`) | APK versions in the server folder |
| `wl-copy`/`xclip` | PC ↔ phone clipboard |
| `grim` | PC screen preview (`GET /api/screen/snapshot`, cursor in frame) |
| PulseAudio/PipeWire-pulse (`pactl`) | PC sound for Remote-Screen (default-sink monitor) |
| GStreamer `pipewiresrc` | only the experimental server-side stream (see API) |
| `gdbus` | MPRIS media (browsers, MPRIS players) |
| `wpctl`/`pactl` | system volume from the phone |
| `/dev/uinput` access | virtual mouse and gamepad |

## Security

- The server listens **only on the local network**. Never forward the port
  to the internet.
- The password (optional but recommended) is stored in the config only as
  a SHA256 hash; the phone sends it in the `X-AndrewBridge-Auth` header.
- The terminal and power controls act as the PC owner — this is a feature
  for your own network, not a public service.

## API (briefly)

The server serves only an API (no web pages): files (`/api/files`,
`/api/file`, `/api/thumbnail`, …), APKs (`/api/apks`), PC apps
(`/api/apps` — today's top-10, `/api/apps?all=1` — the full available
list), notes (`/api/notes`, attachments), notifications (`/api/notify`,
`/api/push`, `/api/outbox`), clipboard (`/api/clipboard`), media/power
(`/api/media`, `/api/power`), input (`/api/input/mouse|key|gamepad`;
keys — `action: press|down|up`, mouse — `smoothMs`), screen
(`GET /api/screen/snapshot?quality=&maxWidth=&since=&wait=&fps=` — a
Remote-Screen snapshot; with `since` it long-polls the pump's next frame,
answering `204`/`X-Frame-Seq`; pump, stream and error state is at
`GET /api/screen/status`; PC sound — `GET /api/screen/audio`, raw PCM
s16le 44100 Hz from the default-sink monitor, one client), terminal
(`/api/terminal/sessions`, …), monitoring (`/api/monitor`), gamepad
rumble (`/api/gamepad/rumble`), app launching (`/api/launch`).

Experimental and server-only (the mobile app does not use it, there is no
TUI tab): a managed screen stream in a single ffmpeg process —
`POST /api/screen/stream/start|stop`, `GET /api/screen/status`, the
`GET /api/screen/stream` flow (H.264/MPEG-TS or MJPEG; capture backends
`x11grab`/`grim`/PipeWire node/portal+GStreamer, selected via
`ANDREW_BRIDGE_CAPTURE`). The portal session did not start on the author's
niri, so the working path today is the grim snapshots above.

```sh
curl -X POST -H 'Content-Type: application/json' \
  -d '{"title":"Hi","text":"message from the PC"}' \
  http://localhost:8787/api/push
```

## Repository structure

```text
app/                  Android app (Kotlin + Jetpack Compose + Material 3)
                      AndrewBridgeApp.kt — the orchestrator (state, navigation,
                      FILES/CONTROL/NOTES inline); HOME/APKS/TERMINAL/
                      MONITOR/CREDITS/UPDATES/CLIPBOARD/SCREEN screens are
                      separate *Screen.kt files, logs are BridgeLog.kt,
                      background transfers are Transfers.kt
server/
  pc_server.py        HTTP server: API, beacon, uinput, media, terminal, screen
  tui_app.py          desktop TUI (Textual), tabs Server/Notes/
                      Settings/Updates/Credits/Remove
  installer_app.py    the installer launched from the AppImage
  bridge_install.py   shared install/remove logic
  tray_app.py         tray integration (dbus-fast)
  portal_screencast.py  experimental portal ScreenCast helper (ctypes/libdbus)
  assets/             logo (svg/png)
packaging/linux/      install.sh, uninstall.sh, build-appimage.sh, .desktop, icon
docs/                 project site (GitHub Pages, main:/docs)
CHANGELOG.md          release history (English; Russian: CHANGELOG.ru.md)
README.ru.md          this README in Russian
requirements.txt      textual + dbus-fast for manual runs (see above)
```

## Versions

The current version is always visible in the dynamic Latest release badge
at the top of this README and on the [project site](https://andrew1284prod.github.io/andrew-bridge/).
In code, the phone version is `versionCode`/`versionName` in
`app/build.gradle`, the server version is `APP_BUILD`/`APP_BUILD_NAME` in
`server/pc_server.py`; app and TUI credits take the build from there
automatically. Releases are built from tags like `v<build>-<type>` and
contain the AppImage installer and the APK. What's new in each build is in
[CHANGELOG.md](CHANGELOG.md) ([Russian](CHANGELOG.ru.md)) and in the GitHub
release text.

## Credits

Tester, engine of progress and idea developer — **Andrew1284prod**.

**AI-Assisted:** Andrew1284prod is not a coder — ideas & testing are his, the code is written by AI.
**AI-ассистировано:** автор — не кодер (идеи и тесты — Andrew1284prod), код пишет ИИ.

## License

MIT — see [LICENSE](LICENSE).
