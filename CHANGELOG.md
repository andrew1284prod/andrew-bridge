# Changelog

> Russian version: [CHANGELOG.ru.md](CHANGELOG.ru.md)

Releases are built from tags like `v<build>-<type>` and contain the
AppImage installer for the PC and the APK for the phone. The full text of
each release is also on [GitHub Releases](https://github.com/andrew1284prod/andrew-bridge/releases),
and the project site pulls the changelog from there automatically.

## 47-NSIG — 2026-12-21

`versionCode 47`, server and TUI — `47-NSIG`. Material 3 home-screen
widgets (including a configurable resizable Custom), the PC screen as a
pinned touchpad window, 20 Hz mouse, a server frame pump with test
30 fps, and a Russian keyboard in Remote-Screen.

> P.S. This build was written by an AI that Andrew is holding hostage
> until it finishes every feature.

### New

- **Home-screen widgets in Material 3 style** (no new dependencies —
  plain `AppWidgetProvider` + RemoteViews, dark surface containers,
  stadium buttons, a primary Play/Pause button):
  - the full control widget: media "Prev / Pause / Next" and
    "Clipboard from PC"; the mini widget: Play/Pause only;
  - "Now playing": the current PC track with transport;
  - "PC monitor": CPU, RAM and free disk space in one line, with a
    Refresh button;
  - "Clipboard": PC → phone and phone → PC as separate buttons;
  - **Custom** — a resizable widget (drag its corners any way you like):
    four blocks, each configured in the widget's configure screen with
    an app feature — open Files/Screen/Terminal/Notes/Clipboard/
    Settings/Monitoring, media buttons, clipboard both ways, "Sleep PC",
    info blocks "Now playing", "Monitor", "Free disk space", "PC status"
    or "Refresh". Configuration is stored per widget instance. A second
    Custom variant, **3×2 with six blocks**, sits next to it.
  Buttons work without opening the app: the widget takes the saved
  connection (`saved_base` + password hash, the same keys as the
  background service) and calls the server directly; results ("Sent to
  PC", "Error", …) land in the widget status line. Info blocks show the
  last successfully fetched data from cache (tap a block or its button
  to refresh; `onUpdate` never touches the network).
  While at least one widget sits on the home screen, a dedicated
  foreground ticker refreshes them **every second**: fresh PC data into
  the cache — one flight at a time (no request pile-up when the PC is
  unreachable) — and RemoteViews are pushed only when the data actually
  changed. The ticker starts when a widget is placed and stops itself
  when the last one is removed (Android has no "widget currently
  visible" signal and caps `updatePeriodMillis` at 30 minutes, so
  "while looking at it" is implemented as "while the widget sits on the
  home screen").
- **The PC screen is now a pinned touchpad window.** At the top of the
  Remote-Screen section sits a "window" with a title and live FPS: the
  window itself cannot be moved or scrolled away — it always stays put —
  but dragging on it moves the PC mouse (like a touchpad), and tapping it
  clicks LMB. Keyboard, mouse buttons and settings live below the window
  in a separate scrolling column, so the touchpad gesture no longer
  conflicts with general screen scrolling. In landscape orientation the
  layout itself becomes two-pane: the screen window on the left at full
  height, controls and keyboard on the right.
- **The mouse updates 20 times a second** (was 10): the client accumulates
  deltas and sends them every 50 ms; the server spreads the shift over
  small steps with `smoothMs=45` — movement is noticeably livelier and
  smoother.
- **A server frame pump and 30 fps in Remote-Screen (test).** The reason
  "30 fps is on but really much less" was the frame path's architecture:
  on EVERY frame the server spawned `grim` again, and — at widths below
  the screen — also `ffmpeg` (decode+resize+encode, measured ~110 ms of
  ffmpeg spawn alone), while the client sat idle. Now one continuous
  capture on the server writes frames into a "latest frame + sequence
  number" buffer, and the phone long-polls
  `GET /api/screen/snapshot?since=<seq>&wait=<ms>&fps=<1..60>` — the
  server holds the request until the next frame is captured. Capture is
  distro/DE-universal: `grim` on wlroots Wayland (adaptive `-s`, no
  per-frame ffmpeg) or `ffmpeg -f x11grab` on X11; neither needs a
  distro-specific package, both were already optional server
  dependencies. Measured on the author's machine (1600×900, Q55): a 50 fps
  request at 1280w yielded ~34 effective (the capture+JPEG ceiling is
  ~30 ms/frame), a 30 fps request ~29–30; the 50 fps mode was removed
  from the UI as unreachable on grim/x11grab, the pump under 30 stayed.
  The phone's frame loop also measures its interval from iteration start,
  and unchanged frame bytes are not re-decoded. Pump state is visible at
  `GET /api/screen/status` (`snapshotPump`). An older server without the
  pump is still understood by the 47 client: the parameters are ignored
  and each request returns a fresh frame as before.
- **The screen window can grow, shrink and go fullscreen.** The −/+
  buttons in the touchpad window header change its height (S/M/L),
  ⛶ is fullscreen (window at ~62% of screen height), the choice is
  saved; the touchpad keeps working over the whole window at any size.
  In landscape the window takes the full height of the left pane anyway.
  Next to it, "Save frame" stores the current frame into
  `Pictures/AndrewBridge` on the phone itself.
- **PC sound alongside the screen (experimental, toggle).** The "PC
  sound" button in Remote-Screen opens a stream of PC system audio on
  the phone: the server captures the default output device's monitor via
  `ffmpeg -f pulse` (PipeWire-pulse / PulseAudio) and serves raw PCM
  s16le (44100 Hz, stereo) to one client at a time
  (`GET /api/screen/audio`); the phone plays it straight into AudioTrack —
  MediaPlayer would not play our container-less AAC stream (verified on
  the device), and raw PCM needs no container. Stop happens on toggle-off
  or disconnect. There is no sync with snapshot frames — this is sound
  "next to" the picture, not a video stream; when capture is unavailable
  the button shows a toast with the reason (HTTP code/error) instead of
  silently switching off.
- **Russian keyboard in Remote-Screen.** The keyboard emulator gained an
  EN/RU toggle (RU by default, remembered): in Russian style the letters
  are labelled in Cyrillic (ЙЦУКЕН…), and the same physical key goes to
  the PC — what gets printed is decided by the PC's layout.
- **Files: long-press selection, batch actions and background transfers.**
  Long-pressing a file in the grid enters selection mode (checkmarks,
  frame, haptic): taps toggle files, and an action bar on top offers
  "All", "Download (N)", "Delete (N)" (phone folder only, with
  confirmation) and clear; system Back and folder changes clear the
  selection too. The "+ File" picker is now multi-pick: several files at
  once are copied to cache and queued into the background
  `TransferManager` (sequentially), kept alive by the `TransferService`
  foreground service with progress in the notification — uploads and
  batch downloads continue when you leave the Files screen or background
  the app. The Files screen shows a "Transfers (background)" panel:
  tasks with progress, cancel queue / cancel a queued task, clear
  finished; one summary notification lands when a batch drains, and the
  file listing refreshes itself when uploads finish while Files is open.
  The "Folder" button creates folders in the phone folder (server-side
  `/api/files/mkdir`; the shared folder is read-only), and the file
  counts on the root screen are re-read from the server when entering
  Files, when returning to the two root cards, and after transfers and
  deletions instead of staying a connect-time snapshot. Files and folders
  can be moved between folders: a "Move" button in the file viewer, on a
  folder card and in the selection bar (batch) opens a folder-picker
  dialog over the phone folder's tree; server-side `/api/move` is
  phone-folder only, with guards against moving a folder into itself and
  against name collisions.
- **grim `-s` below 0.75 turned out to be a trap:** measured — a scale of
  0.7 and below costs ~145 ms/frame vs ~29 ms at 0.75+, so the pump only
  applies `grim -s` at a factor ≥ 0.75; at smaller widths capture stays
  full-size without ffmpeg and the phone scales the picture to the window
  box for display. In the old per-request path, when a grim frame is
  already no wider than the requested `maxWidth`, ffmpeg is likewise
  skipped (size read from the JPEG header).

### Fixed

- **Transparent file viewer:** after viewing an image/video, text and
  other files opened with an invisible header and buttons — the
  `viewerZoom` hero animation was never set for non-media files, and the
  viewer's chrome is alpha-gated on it. Text and other files now start
  at zoom 1f.
- **Stale file counts:** the "Files: N" on the root screen came from
  `/api/info` at connect time only — going back to the two root cards
  after uploads/deletions showed old numbers. Info and the listing are
  now re-read when entering Files and when transfers/deletions complete.
- **The TUI "Updates" tab crashed on a `str` vs `int` comparison:** the
  build number from `VERSION.partition("-")` is a string while the latest
  release was parsed as int, so `>` raised TypeError. Both sides now go
  through one `build_number_of()` parser.

### Known limitations

- Widget clipboard buttons run from a background receiver: on some
  Android/OEM builds background clipboard writes may not apply, and
  background reads of the phone clipboard are usually just denied
  (empty/unavailable) — the button honestly reports the result in the
  widget status and the app log; the reliable path is the Clipboard
  section with the app open.
- If no PC is linked in the app yet, widgets show "No PC linked yet" and
  their buttons do nothing — link a PC once from the app and the widgets
  pick the connection up by themselves.
- The 1-second widget ticker: on newer Android, starting a foreground
  service from the background can be rejected — then the ticker starts at
  the next app open or Custom-widget save (visible in the log as
  `WidgetTicker`). While the PC is unreachable the ticker does not pile
  up requests: one flight at a time, widgets keep their last good data.
- PC sound: one client at a time (a second gets 409), a little AudioTrack
  buffering and no A/V sync with snapshots; on systems without
  pulse/PipeWire-pulse or without a monitor on the default output,
  capture is unavailable (the error is shown immediately, the screen
  keeps working).
- 30 fps (test), the touchpad window and the widgets were verified by
  build, lint and server smoke tests with an effective-FPS measurement;
  final verification is on the owner's device (widget placement on the
  launcher, the Custom configure screen, real fps on their hardware).

### Files

- `AndrewsBridge-x86_64.AppImage` — PC server installer.
- `AndrewsBridge-47-NSIG.apk` — phone app (debug-signed APK).

The site https://andrew1284prod.github.io/andrew-bridge/ picks this release up by itself (version and links via the GitHub API).

---

**AI-Assisted:** Andrew1284prod is not a coder — ideas & testing are his, the code is written by AI.
**AI-ассистировано:** автор — не кодер (идеи и тесты — Andrew1284prod), код пишет ИИ.

## 46-WIP — 2026-12-21

`versionCode 46`, server and TUI — `46-WIP`. A global update: PC screen
with control, a dedicated clipboard section, diagnostics with on-phone
logs, quick actions and PC apps.

### New

- **PC screen (Remote-Screen)** — now right in the app: a PC-screen
  preview by snapshots (`grim` with the cursor in frame + `ffmpeg`:
  scaling and JPEG compression on the server,
  `GET /api/screen/snapshot`), tap = LMB, dragging = mouse movement,
  LMB/RMB buttons, scroll. Accessed via the "Remote-Screen" button in
  Control (between media and the gamepad); there is no separate section
  in the side menu anymore.
- **A keyboard emulator on the PC screen** instead of a text field:
  small buttons for letters, digits, F1–F12, arrows and navigation.
  `Ctrl`/`Alt`/`Shift`/`Super` — tap to hold/release, other keys are
  real press/hold (down/up). On the server, keys are held by a virtual
  uinput keyboard, so holding really persists across requests and combos
  like `Super+key` and `Shift+letter` work like real ones.
- **A steadier mouse in Remote-Screen:** movement accumulates and goes
  out exactly 10 times a second in one request; the server spreads the
  shift over small steps with `smoothMs` — the cursor glides smoothly.
  Hold LMB/RMB buttons exist: hold one and drag the mouse (selection,
  dragging). The white dot over the frame is a local position estimate;
  the real system cursor cannot be read on niri/Wayland, and the real
  cursor is drawn in the frame itself (`grim -c`).
- **Screen settings persist:** FPS (1/2/4/8/10/15/20), quality
  (Q35/Q55/Q75) and width (854/1280/1600) live in `SharedPreferences`
  and are restored after exit. FPS/quality/width moved to the bottom of
  the section, after the controls.
- **A dedicated "Clipboard" section:** previews of the first 100
  characters of the phone and PC clipboards, "phone → PC" and
  "PC → phone" buttons (manual sending works both ways), "Refresh
  contents" and a jump to the system clipboard settings. Auto-sync is
  deliberately **PC → phone only** (Android does not reliably allow
  reading the phone clipboard in the background): "Off", "Ask" (a silent
  notification without a pop-up, with Apply/Skip buttons) and "On"
  (apply immediately). The "Send phone clipboard to PC now" button was
  removed from settings and now lives in this section.
- **Diagnostics and logs on the phone (`BridgeLog`):** a toggle in
  settings ("Diagnostics and logs"); detailed debug entries only when
  enabled, Java-exception crashes always. Written to
  `Downloads/andrew's bridge/YYYY-MM-DD.log` — one file per day, lines
  appended; when direct writing is unavailable, a fallback via MediaStore
  and the app's files. Navigation, connection, updates, clipboard,
  notifications, sharing and the sync loop are instrumented.
- **Quick actions in "Control"** (top of the section, collapsible via
  "Hide shortcuts"): your own action — open an app (picked from the full
  PC app list), a key combo (`ctrl+alt+t`…) or a terminal command. Run,
  delete, persisted between launches.
- **"Apps and screen" in "Control":** the top-10 most-launched PC apps
  **today** (attempt counter stored server-side in `app_usage.json`,
  reset by date) and the `Remote-Screen` button. The server builds the
  app list from `.desktop` files — not niri/one-DE only; unavailable and
  junk entries (incl. `steam://` shortcuts for uninstalled games) are
  filtered out.
- **System "Share → Andrew's Bridge":** `SEND` / `SEND_MULTIPLE` — files
  shared from other apps upload to the PC when connected. No
  queue/progress — this is the base, not the final transfer UX.
- **An "Updates" tab in the PC TUI:** current build and a manual check
  of the latest GitHub release (AppImage asset and release body), by
  analogy with the mobile Updates section.
- **Markdown in the updates changelog:** the GitHub release body in the
  app now renders markup (headings, bullets, `**bold**`, `` `code` ``,
  `*italic*`) instead of raw plain text.
- **Motion blur on theme/language change:** the transition got slower
  (900 ms with blur / 650 ms without) and softer — tunable in
  "Settings → Interface", on by default. A fast repeat tap no longer
  resets or reverses the animation: the current transition is cancelled
  and a fresh one starts right over the current frame.
- **APKs from the PC: a "Reinstall" button** for an already-installed
  same version (Delete stays next to it) — the same build can be rolled
  out without manual dancing.

### Interface and convenience

- The side drawer is **disabled on the not-connected screen**: no
  burger, no swipe; it enables together with the connection (and still
  hides in the fullscreen gamepad).
- The side drawer now scrolls with many sections.
- Icons unified: tint comes from the theme (`LocalContentColor` /
  `onSurface`); the black-and-white mix (a white clipboard icon among
  black ones) is gone.
- "Clipboard" and "Settings" joined "Quick access" on the home screen —
  no more hunting through the menu for them.
- Monolith split: `HOME`, `APKS`, `TERMINAL`, `CREDITS`, `UPDATES`,
  `MONITOR`, plus the new `Clipboard` and `ScreenRemote`, moved out of
  `AndrewBridgeApp.kt` into separate files. `FILES`/`CONTROL`/`NOTES`
  remain inside the orchestrator on shared state — honest tech debt,
  recorded in `bugreports.aitxt`.

### Experimental (server, not the mobile app)

- Server screen capture in a single ffmpeg process with a codec
  (`/api/screen/stream/start|stop|status`, the `/api/screen/stream`
  flow: H.264/MPEG-TS or MJPEG), backends `x11grab` / `grim` /
  PipeWire node / portal+GStreamer (`pipewiresrc`), selection via
  `ANDREW_BRIDGE_CAPTURE=...`. The mobile app does **not** use this path
  (only the snapshots above), there is no TUI tab for it, and it is
  driven only via the API. On the author's niri the portal session died
  with `Failed to create session`, so the working path today is
  `grim` snapshots; the portal helper (`server/portal_screencast.py`)
  and the GStreamer dependencies stay as an experiment, not a promised
  feature.

### Known limitations

- Phone → PC clipboard auto-sync in the background is limited by
  Android: the manual button in the section and pickup on returning to
  the app are the reliable paths. PC → phone notifications in the
  background require the background service enabled and the
  `POST_NOTIFICATIONS` permission (now visible in the log).
- Remote-Screen is frame polling, not a video stream: real FPS is
  squeezed by `grim` + network, and latency on wlroots is higher than
  with real video capture.
- Share, the app top and Remote-Screen were verified by build and a live
  server; there was no full on-device run over all new screens.

### Files

- `AndrewsBridge-x86_64.AppImage` — PC server installer.
- `AndrewsBridge-46-WIP.apk` — phone app (debug-signed APK).

The site https://andrew1284prod.github.io/andrew-bridge/ picks this release up by itself (version and links via the GitHub API).

---

**AI-Assisted:** Andrew1284prod is not a coder — ideas & testing are his, the code is written by AI.
**AI-ассистировано:** автор — не кодер (идеи и тесты — Andrew1284prod), код пишет ИИ.
