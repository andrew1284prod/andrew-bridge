#!/usr/bin/env python3
"""Andrew's Bridge desktop app (Textual TUI): runs and manages the server.

Server controls (nick, optional LAN password, start/stop, log), the notes
editor (only available while the server is running) and the uninstaller all
live in this one terminal window. All app data — config.json (nick, SHA256
password hash, port, language) plus apks/shared/inbox folders and notes —
lives in one dedicated andrewsbridgedata directory next to the installed
binaries by default:

  $ANDREWS_BRIDGE_DATA, else ~/.local/share/andrew-bridge/andrewsbridgedata
  (or /opt/andrew-bridge/andrewsbridgedata for a system-wide install).

Every edit autosaves to that config immediately.
"""

import hashlib
import json
import locale
import re
import os
import shutil
import socket
import subprocess
import sys
import threading
import time
import urllib.request
from collections import deque
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import bridge_install
import pc_server

from textual.app import App, ComposeResult
from textual.binding import Binding
from textual.containers import Horizontal, Vertical, VerticalScroll
from textual.screen import ModalScreen
from textual import work
from textual.widgets import (
    Button,
    Checkbox,
    Footer,
    Header,
    Input,
    Label,
    ListItem,
    ListView,
    RichLog,
    TabbedContent,
    TabPane,
    TextArea,
)

VERSION = "47-NSIG"
BUILD_NUMBER, _, BUILD_SUFFIX = VERSION.partition("-")


def build_number_of(tag: str) -> int:
    """Leading build integer of a version/tag string ("47-NSIG"/"v47-NSIG" -> 47)."""
    m = re.match(r"v?(\d+)", str(tag).strip())
    return int(m.group(1)) if m else 0


def sha256_hex(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def default_data_dir() -> Path:
    return bridge_install.default_data_dir()




class ConfigStore:
    def __init__(self, data_dir: Path):
        self.dir = Path(data_dir)
        self.path = self.dir / "config.json"
        self.data = {
            "nick": socket.gethostname(),
            "password_hash": "",
            "port": 8787,
            "data_root": "",
            "lang": "auto",
        }

    def load(self) -> dict:
        try:
            raw = json.loads(self.path.read_text(encoding="utf-8"))
            if isinstance(raw, dict):
                self.data.update({k: raw[k] for k in self.data if k in raw})
        except Exception:
            pass
        return self.data

    def save(self) -> None:
        self.dir.mkdir(parents=True, exist_ok=True)
        tmp = self.path.with_suffix(".json.tmp")
        tmp.write_text(json.dumps(self.data, ensure_ascii=False, indent=2), encoding="utf-8")
        tmp.replace(self.path)


class LogWriter:
    """Redirects stdout/stderr (server prints) into the RichLog widget.

    Threading note: the HTTP server runs in its own thread and prints access
    logs while answering requests that the UI thread itself made. Anything
    that blocks waiting for the UI loop (e.g. App.call_from_thread) would
    deadlock in that situation, so writes only enqueue lines (thread-safe,
    non-blocking); the app drains the queue into the widget on a timer.
    """

    def __init__(self, app: "BridgeTuiApp"):
        self.app = app

    def write(self, text: str) -> int:
        for line in text.rstrip("\n").splitlines():
            if line.strip():
                self.app.log_queue.append(line)
        return len(text)

    def flush(self) -> None:
        pass


class ConfirmModal(ModalScreen[bool]):
    """Yes/no confirmation dialog used by both apps in this module family."""

    def __init__(self, message: str, yes_label: str = "Да", no_label: str = "Нет"):
        super().__init__()
        self.message = message
        self.yes_label = yes_label
        self.no_label = no_label

    def compose(self) -> ComposeResult:
        with Vertical(id="confirmBox"):
            yield Label(self.message, id="confirmText")
            with Horizontal(id="confirmButtons"):
                yield Button(self.yes_label, id="confirmYes", variant="error")
                yield Button(self.no_label, id="confirmNo", variant="primary")

    def on_button_pressed(self, event: Button.Pressed) -> None:
        self.dismiss(event.button.id == "confirmYes")


class BridgeTuiApp(App):
    TITLE = "Andrew's Bridge"
    SUB_TITLE = f"{VERSION} · By andrew1284prod"
    CSS = """
    Screen { background: #14181d; color: #e8edf2; }
    Header { background: #0e7490; color: white; }
    Footer { background: #1d242e; }
    TabPane { padding: 0 1; }
    Horizontal { height: auto; }
    Label { width: 1fr; }
    #nickLabel, #passwordLabel, #portLabel { width: 19; margin-right: 1; }
    #nickInput, #passwordInput, #portInput { margin-bottom: 0; }
    Label#titleLabel { text-style: bold; }
    Label.section { text-style: bold; margin-top: 1; }
    Label.muted { color: #93a3b5; }
    Label#statusLabel { text-style: bold; color: #7dd3fc; }
    Input { margin-bottom: 1; width: 1fr; }
    Button { margin-right: 1; }
    ConfirmModal { align: center middle; }
    #confirmBox { width: 60; height: auto; border: thick #0e7490; background: #1d242e; padding: 1 2; }
    #confirmText { width: 1fr; margin-bottom: 1; }
    #confirmButtons { height: auto; }
    TabbedContent { height: 1fr; }
    #log { height: 1fr; min-height: 3; border: solid #33404f; }
    #notesList { width: 30; }
    #noteEditor { width: 1fr; margin-left: 1; }
    #noteTextArea { height: 8; }
    #noteTitleInput, #noteTagsInput { margin-bottom: 0; }
    /* NOTE: in a Horizontal, width:1fr means "full container width" per
       child in Textual, so equal shares must be percentages. Buttons also
       have a default min-width of 16, so a single row of four does not fit
       reliably - hence two rows of two at 49%. */
    #noteNewButton, #noteDuplicateButton { width: 49%; }
    #noteSaveButton, #noteDeleteButton { width: 49%; margin-right: 0; }
    """

    BINDINGS = [
        Binding("ctrl+q", "quit_app", "Quit", show=True),
    ]

    def __init__(self, data_dir: Path | None = None):
        super().__init__()
        if data_dir is None:
            # First run after the andrewsbridgedata rename: pull legacy
            # config/data into the new location before loading anything.
            bridge_install.migrate_legacy_data(log=lambda line: print(line, flush=True))
        self.data_dir = Path(data_dir) if data_dir else default_data_dir()
        self.store = ConfigStore(self.data_dir)
        self.config = self.store.load()
        self.config["data_root"] = str(self.data_dir)
        self.lang = self._resolve_lang()
        self.httpd = None
        self.server_thread: threading.Thread | None = None
        self.server_password_hash = ""
        self.notes_data: list[dict] = []
        self.current_note_id: str | None = None
        self.log_queue: deque[str] = deque(maxlen=200)
        self._apply_config_to_server(open_only=True)

    # -- config / language -------------------------------------------------------
    def t(self, ru: str, en: str) -> str:
        return en if self.lang == "en" else ru

    def _resolve_lang(self) -> str:
        pref = str(self.config.get("lang", "auto"))
        if pref in ("ru", "en"):
            return pref
        system = (locale.getlocale()[0] or "").lower()
        return "ru" if system.startswith("ru") else "en"

    def save_config(self) -> None:
        self.store.save()

    def _apply_config_to_server(self, open_only: bool = False) -> None:
        nick = str(self.config.get("nick") or socket.gethostname())
        pc_server.SERVER_NICK = nick
        pc_server.PASSWORD_HASH = str(self.config.get("password_hash") or "")
        root = self.data_dir
        pc_server.DATA_ROOT = root
        pc_server.APK_DIR = root / "apks"
        pc_server.SHARE_DIR = root / "shared"
        pc_server.INBOX_DIR = root / "inbox"
        pc_server.NOTES_FILE = root / "notes.json"
        pc_server.NOTIFICATIONS_LOG = root / "notifications.log"
        if not open_only:
            for folder in (pc_server.APK_DIR, pc_server.SHARE_DIR, pc_server.INBOX_DIR):
                folder.mkdir(parents=True, exist_ok=True)
        if self.httpd is not None:
            self.server_password_hash = pc_server.PASSWORD_HASH

    # -- compose -------------------------------------------------------------------
    def compose(self) -> ComposeResult:
        yield Header(show_clock=False)
        with TabbedContent():
            with TabPane(self.t("Сервер", "Server"), id="server"):
                yield Label("", id="statusLabel")
                yield Label("", id="addressLabel", classes="muted")
                with Horizontal(id="nickRow"):
                    yield Label("", id="nickLabel")
                    yield Input(value=str(self.config.get("nick") or ""), id="nickInput")
                with Horizontal(id="passwordRow"):
                    yield Label("", id="passwordLabel")
                    yield Input(password=True, id="passwordInput")
                    yield Checkbox("", id="showpassCheck")
                yield Label("", id="passwordHint", classes="muted")
                with Horizontal(id="portRow"):
                    yield Label("", id="portLabel")
                    yield Input(value=str(self.config.get("port") or 8787), id="portInput")
                with Horizontal():
                    yield Button("", id="startButton", variant="primary")
                    yield Button("", id="folderButton")
                    yield Button("", id="backgroundButton")
                    yield Button("", id="bgStopButton", variant="error")
                yield Label("", id="bgStatusLabel", classes="muted")
                yield Label("", id="logLabel", classes="section")
                yield RichLog(id="log")
            with TabPane(self.t("Заметки", "Notes"), id="notes"):
                with Horizontal():
                    yield ListView(id="notesList")
                    with VerticalScroll(id="noteEditor"):
                        yield Label("", id="noteTitleLabel")
                        yield Input(id="noteTitleInput")
                        yield TextArea(id="noteTextArea")
                        yield Label("", id="noteTagsLabel")
                        yield Input(id="noteTagsInput")
                        with Horizontal():
                            yield Checkbox("", id="notePinnedCheck")
                            yield Checkbox("", id="noteArchivedCheck")
                        with Horizontal():
                            yield Button("", id="noteNewButton")
                            yield Button("", id="noteSaveButton", variant="primary")
                        with Horizontal():
                            yield Button("", id="noteDuplicateButton")
                            yield Button("", id="noteDeleteButton", variant="error")
                        yield Label("", id="notesStatusLabel", classes="muted")
            with TabPane(self.t("Настройки", "Settings"), id="settings"):
                yield Label("", id="settingsLangLabel", classes="section")
                with Horizontal():
                    yield Button("EN", id="settingsLangEn")
                    yield Button("RU", id="settingsLangRu")
                yield Label("", id="dataDirLabel", classes="muted")
                yield Label("", id="configLabel", classes="muted")
                with Horizontal():
                    yield Button("", id="clearPasswordButton")
                    yield Button("", id="openDataButton")
            with TabPane(self.t("Обновления", "Updates"), id="updates"):
                yield Label("", id="updatesTitleLabel", classes="section")
                yield Label("", id="updatesCurrentLabel")
                yield Label("", id="updatesLatestLabel")
                yield Label("", id="updatesStatusLabel", classes="muted")
                with Horizontal():
                    yield Button("", id="checkUpdatesButton", variant="primary")
                yield Label("", id="updatesHintLabel", classes="muted")

            with TabPane("Credits", id="credits"):
                yield Label("", id="creditsTitleLabel", classes="section")
                yield Label("", id="creditsSubtitleLabel", classes="muted")
                yield Label("", id="creditsBodyLabel")
            with TabPane(self.t("Удалить Andrew's Bridge", "Remove Andrew's Bridge"), id="uninstall"):
                yield Label("", id="uninstallInfoLabel")
                yield Checkbox("", id="purgeCheck")
                with Horizontal():
                    yield Button("", id="deleteAppButton", variant="error")
                    yield Button("", id="cancelUninstallButton")
                yield Label("", id="uninstallStatusLabel", classes="muted")
        yield Footer()

    def on_mount(self) -> None:
        self.log_writer = LogWriter(self)
        # Server prints (stdout) and http.server access logs (stderr) both go
        # to the log widget. Textual's own rendering uses the real terminal
        # fd, so this does not break the screen.
        sys.stdout = self.log_writer  # type: ignore[assignment]
        sys.stderr = self.log_writer  # type: ignore[assignment]
        self.apply_language()
        self.refresh_state()
        self.refresh_stream_info()
        self.set_interval(0.15, self._drain_log_queue)

    def _drain_log_queue(self) -> None:
        if not self.log_queue:
            return
        try:
            rich_log = self.query_one("#log", RichLog)
        except Exception:
            return
        while self.log_queue:
            try:
                line = self.log_queue.popleft()
            except IndexError:
                break
            rich_log.write(line)

    # -- i18n ---------------------------------------------------------------------------
    def _set_text(self, widget_id: str, text: str) -> None:
        try:
            self.query_one(widget_id, Label).update(text)
        except Exception:
            pass

    def _set_button(self, widget_id: str, text: str) -> None:
        try:
            self.query_one(widget_id, Button).label = text
        except Exception:
            pass

    def apply_language(self) -> None:
        self.title = "Andrew's Bridge"
        self.sub_title = f"{VERSION} · By andrew1284prod"
        self._set_text("#nickLabel", self.t("Ник сервера", "Server nickname"))
        self._set_text("#passwordLabel", self.t("Пароль (необязательно)", "Password (optional)"))
        try:
            pw = self.query_one("#passwordInput", Input)
            pw.placeholder = (
                self.t("пароль задан (введи новый, чтобы сменить)", "password set (type to change)")
                if self.config.get("password_hash")
                else self.t("без пароля — открыт для локальной сети", "no password — open to the local network")
            )
        except Exception:
            pass
        self._set_text(
            "#passwordHint",
            self.t(
                "Рекомендуем пароль: без него любой в локальной сети сможет читать файлы, "
                "заметки и управлять ПК. Хранится только SHA256-хэш, телефон запомнит его.",
                "Strongly recommended: without a password anyone on the LAN can read files "
                "and control this PC. Only the SHA256 hash is stored.",
            ),
        )
        try:
            self.query_one("#showpassCheck", Checkbox).label = self.t("Показать пароль", "Show password")
        except Exception:
            pass
        self._set_text("#portLabel", self.t("Порт", "Port"))
        self._set_button("#folderButton", self.t("Папка данных", "Data folder"))
        self._set_button("#backgroundButton", self.t("В фон", "To background"))
        self._set_button("#bgStopButton", self.t("Остановить фон", "Stop background"))
        self._set_text("#updatesTitleLabel", self.t("Обновления Andrew's Bridge", "Andrew's Bridge updates"))
        self._set_text("#updatesCurrentLabel", self.t(f"Текущая сборка: {VERSION} (build {BUILD_NUMBER})", f"Current build: {VERSION} (build {BUILD_NUMBER})"))
        self._set_button("#checkUpdatesButton", self.t("Проверить обновления", "Check for updates"))
        self._set_text("#updatesHintLabel", self.t("Проверяет последний релиз GitHub (AppImage/сервер).", "Checks the latest GitHub release (AppImage/server)."))
        self._set_text("#creditsTitleLabel", self.t("Авторы", "Credits"))
        self._set_text("#creditsSubtitleLabel", self.t("Люди, которые тащат этот проект", "The people behind this project"))
        self._set_text(
            "#creditsBodyLabel",
            self.t(
                "Тестер — Andrew1284prod\n"
                "Двигатель прогресса — Andrew1284prod\n"
                "Разработчик идей — Andrew1284prod\n"
                "Кодер — AI\n"
                "\n"
                "Andrew's Bridge — телефон, ПК и одна локальная сеть. By andrew1284prod\n"
                "\n"
                f"Сборка {BUILD_NUMBER} — {BUILD_SUFFIX}\n"
                "S — Stable: стабильный релиз\n"
                "MRS — Maybe-Really-Stable: ну, почти стабильно\n"
                "BF — Bug-Fix: фикс багов\n"
                "HF — HotFix: срочный фикс\n"
                "NSIG — Not-Stable-I-Guess: нестабильно, наверное\n"
                "YOLO — Yolo: рискнули — улетело\n"
                "WIP — Work-In-Progress: ещё делается",
                "Tester — Andrew1284prod\n"
                "Engine of progress — Andrew1284prod\n"
                "Idea developer — Andrew1284prod\n"
                "Coder — AI\n"
                "\n"
                "Andrew's Bridge — phone, PC and one local network. By andrew1284prod\n"
                "\n"
                f"Build {BUILD_NUMBER} — {BUILD_SUFFIX}\n"
                "S — Stable: a stable release\n"
                "MRS — Maybe-Really-Stable: well, almost stable\n"
                "BF — Bug-Fix: bug fixes\n"
                "HF — HotFix: urgent fix\n"
                "NSIG — Not-Stable-I-Guess: not stable, I guess\n"
                "YOLO — Yolo: sent it anyway\n"
                "WIP — Work-In-Progress: still in progress"
            ),
        )
        self._set_text("#logLabel", self.t("Лог сервера", "Server log"))
        self._set_text("#noteTitleLabel", self.t("Заголовок", "Title"))
        self._set_text("#noteTagsLabel", self.t("Теги (через запятую)", "Tags (comma-separated)"))
        try:
            self.query_one("#notePinnedCheck", Checkbox).label = self.t("Закреплённая", "Pinned")
            self.query_one("#noteArchivedCheck", Checkbox).label = self.t("В архиве", "Archived")
        except Exception:
            pass
        self._set_button("#noteNewButton", self.t("Новая", "New"))
        self._set_button("#noteSaveButton", self.t("Сохранить", "Save"))
        self._set_button("#noteDuplicateButton", self.t("Дублировать", "Duplicate"))
        self._set_button("#noteDeleteButton", self.t("Удалить", "Delete"))
        self._set_text("#settingsLangLabel", self.t("Язык интерфейса", "Interface language"))
        self._set_text("#dataDirLabel", self.t(f"Данные приложения: {self.data_dir}", f"App data: {self.data_dir}"))
        self._set_text("#configLabel", self.t(f"Конфиг: {self.store.path}", f"Config: {self.store.path}"))
        self._set_button("#clearPasswordButton", self.t("Сбросить пароль", "Clear password"))
        self._set_button("#openDataButton", self.t("Открыть папку данных", "Open the data folder"))
        self._set_text(
            "#uninstallInfoLabel",
            self.t(
                "Будет удалено: файлы приложения, лаунчер, пункт меню, иконка и папка данных "
                "(конфиг с ником и хэшем пароля). Данные andrewsbridgedata (заметки и файлы) остаются, "
                "если не отметить галочку ниже.",
                "Will be removed: app files, launcher, menu entry, icon and the data folder "
                "(config with nickname and password hash). andrewsbridgedata data (notes and files) "
                "stays unless you tick the box below.",
            ),
        )
        try:
            self.query_one("#purgeCheck", Checkbox).label = self.t(
                "Также удалить данные (andrewsbridgedata: заметки, файлы, входящие)",
                "Also delete data (andrewsbridgedata: notes, files, incoming)",
            )
        except Exception:
            pass
        self._set_button("#deleteAppButton", self.t("Удалить приложение", "Delete the app"))
        self._set_button("#cancelUninstallButton", self.t("Отмена", "Cancel"))
        tabbed = self.query_one(TabbedContent)
        for tab_id, rus, eng in (
            ("server", "Сервер", "Server"),
            ("notes", "Заметки", "Notes"),
            ("settings", "Настройки", "Settings"),
            ("credits", "Credits", "Credits"),
            ("uninstall", "Удалить Andrew's Bridge", "Remove Andrew's Bridge"),
        ):
            try:
                tabbed.get_tab(tab_id).label = self.t(rus, eng)
            except Exception:
                pass
        self.refresh_state()

    def set_language(self, lang: str) -> None:
        if lang == self.lang:
            return
        self.lang = lang
        self.config["lang"] = lang
        self.save_config()
        self.apply_language()
        if self.httpd is not None:
            self.refresh_notes()

    # -- server control ---------------------------------------------------------------------
    @property
    def running(self) -> bool:
        return self.httpd is not None

    def start_server(self) -> None:
        if self.httpd is not None:
            return
        bg_pid = bridge_install.daemon_pid(self.data_dir)
        if bg_pid:
            self._set_text(
                "#statusLabel",
                self.t(
                    f"Сервер уже работает в фоне (pid {bg_pid}) — останови его кнопкой «Остановить фон», чтобы запустить в окне.",
                    f"Server is already running in the background (pid {bg_pid}) — stop it with 'Stop background' to run it in this window.",
                ),
            )
            return
        self._apply_config_to_server()
        self.server_password_hash = pc_server.PASSWORD_HASH
        port = int(self.config.get("port") or 8787)
        try:
            self.httpd = pc_server.create_server(port)
        except OSError as exc:
            self.query_one("#statusLabel", Label).update(
                self.t(f"Не удалось запустить (порт {port}): {exc}", f"Could not start (port {port}): {exc}")
            )
            self.httpd = None
            return
        self.server_thread = threading.Thread(target=self.httpd.serve_forever, daemon=True)
        self.server_thread.start()
        self.refresh_state()

    def stop_server(self) -> None:
        if self.httpd is None:
            return
        httpd, self.httpd = self.httpd, None
        httpd.shutdown()
        httpd.server_close()
        if self.server_thread is not None:
            self.server_thread.join(timeout=3)
            self.server_thread = None
        self.server_password_hash = ""
        self.refresh_state()

    def background_server(self) -> None:
        """Moves the server to a detached background daemon (survives closing the TUI)."""
        if bridge_install.daemon_pid(self.data_dir):
            self.refresh_state()
            return
        if self.running:
            self.stop_server()
        nick = str(self.config.get("nick") or socket.gethostname())
        pw_hash = str(self.config.get("password_hash") or "")
        port = int(self.config.get("port") or 8787)
        try:
            bridge_install.spawn_background_server(self.data_dir, nick, pw_hash, port)
        except Exception as exc:  # noqa: BLE001
            self._set_text("#bgStatusLabel", self.t(f"Фон не запустился: {exc}", f"Background failed to start: {exc}"))
            return
        for _ in range(25):
            try:
                with urllib.request.urlopen(f"http://127.0.0.1:{port}/api/health", timeout=1) as resp:
                    if resp.status == 200:
                        break
            except Exception:
                time.sleep(0.2)
        self.refresh_state()

    def stop_background(self) -> None:
        bridge_install.stop_background_server(self.data_dir)
        bridge_install.stop_tray_helper(self.data_dir)
        self.refresh_state()

    def toggle_server(self) -> None:
        if self.httpd is None:
            self.start_server()
        else:
            self.stop_server()

    def refresh_state(self) -> None:
        running = self.running
        port = int(self.config.get("port") or 8787)
        start_btn = self.query_one("#startButton", Button)
        start_btn.label = (
            self.t("Остановить сервер", "Stop server") if running else self.t("Запустить сервер", "Start server")
        )
        for widget_id in ("#nickInput", "#passwordInput", "#portInput"):
            try:
                self.query_one(widget_id, Input).disabled = running
            except Exception:
                pass
        if running:
            self._set_text("#statusLabel", self.t(f"Работает · ник «{pc_server.SERVER_NICK}»", f"Running · nick '{pc_server.SERVER_NICK}'"))
            self._set_text(
                "#addressLabel",
                self.t("Телефон подключается сюда: ", "The phone connects here: ")
                + f"http://{pc_server.primary_ip()}:{port}"
                + (self.t(" (с паролем)", " (with password)") if pc_server.PASSWORD_HASH else self.t(" (без пароля)", " (no password)")),
            )
        else:
            self._set_text("#statusLabel", self.t("Сервер остановлен", "Server stopped"))
            self._set_text("#addressLabel", "")
        self._set_notes_enabled(running)
        if not running:
            self._set_text("#notesStatusLabel", self._notes_stopped_text())
        else:
            self.refresh_notes()
        bg_pid = bridge_install.daemon_pid(self.data_dir)
        try:
            bg_label = self.query_one("#bgStatusLabel", Label)
            bg_label.display = "block" if bg_pid else "none"
            if bg_pid:
                bg_label.update(self.t(f"Фоновый сервер работает (pid {bg_pid})", f"Background server running (pid {bg_pid})"))
            self.query_one("#bgStopButton", Button).disabled = not bg_pid
            bg_btn = self.query_one("#backgroundButton", Button)
            bg_btn.disabled = bool(bg_pid)
            bg_btn.label = self.t("В фоне", "In background") if bg_pid else self.t("В фон", "To background")
        except Exception:
            pass

    # -- local API ------------------------------------------------------------------------------
    def _api(self, method: str, path: str, payload: dict | None = None):
        if not self.running:
            raise RuntimeError(self.t("Сервер не запущен", "Server is not running"))
        port = int(self.config.get("port") or 8787)
        url = f"http://127.0.0.1:{port}{path}"
        data = json.dumps(payload).encode("utf-8") if payload is not None else None
        headers = {"Content-Type": "application/json"}
        if self.server_password_hash:
            headers["X-AndrewBridge-Auth"] = self.server_password_hash
        req = urllib.request.Request(url, data=data, method=method, headers=headers)
        with urllib.request.urlopen(req, timeout=5) as resp:
            body = resp.read().decode("utf-8")
            return json.loads(body) if body else {}

    # -- notes -----------------------------------------------------------------------------------
    def _notes_stopped_text(self) -> str:
        return self.t(
            "Сервер не запущен. Заметки работают только при запущенном сервере — запусти его на вкладке «Сервер».",
            "Server is not running. Notes only work while the server is running — start it on the Server tab.",
        )

    def _set_notes_enabled(self, enabled: bool) -> None:
        for widget_id in (
            "#notesList", "#noteTitleInput", "#noteTextArea", "#noteTagsInput",
            "#notePinnedCheck", "#noteArchivedCheck", "#noteNewButton",
            "#noteSaveButton", "#noteDuplicateButton", "#noteDeleteButton",
        ):
            try:
                self.query_one(widget_id).disabled = not enabled
            except Exception:
                pass

    def refresh_notes(self) -> None:
        if not self.running:
            self._set_notes_enabled(False)
            self._set_text("#notesStatusLabel", self._notes_stopped_text())
            return
        self._set_notes_enabled(True)
        try:
            data = self._api("GET", "/api/notes")
        except Exception as exc:  # noqa: BLE001
            self._set_text("#notesStatusLabel", str(exc))
            return
        self.notes_data = data.get("notes") or []
        list_view = self.query_one("#notesList", ListView)
        list_view.clear()
        for note in self.notes_data:
            title = (note.get("title") or "").strip()
            if not title:
                first = (note.get("text") or "").splitlines()
                title = first[0] if first else self.t("Без названия", "Untitled")
            if note.get("archived"):
                title += self.t(" (архив)", " (archived)")
            if note.get("pinned"):
                title = "★ " + title
            list_view.append(ListItem(Label(title)))
        self._set_text("#notesStatusLabel", self.t(f"Заметок: {len(self.notes_data)}", f"Notes: {len(self.notes_data)}"))

    def _load_selected_note(self, index: int) -> None:
        if not (0 <= index < len(self.notes_data)):
            return
        note = self.notes_data[index]
        self.current_note_id = note.get("id")
        self.query_one("#noteTitleInput", Input).value = note.get("title") or ""
        self.query_one("#noteTextArea", TextArea).text = note.get("text") or ""
        self.query_one("#noteTagsInput", Input).value = ", ".join(note.get("tags") or [])
        self.query_one("#notePinnedCheck", Checkbox).value = bool(note.get("pinned"))
        self.query_one("#noteArchivedCheck", Checkbox).value = bool(note.get("archived"))

    def new_note(self) -> None:
        self.current_note_id = None
        self.query_one("#noteTitleInput", Input).value = ""
        self.query_one("#noteTextArea", TextArea).text = ""
        self.query_one("#noteTagsInput", Input).value = ""
        self.query_one("#notePinnedCheck", Checkbox).value = False
        self.query_one("#noteArchivedCheck", Checkbox).value = False
        self._set_text("#notesStatusLabel", self.t("Новая заметка", "New note"))

    def save_note(self) -> None:
        payload = {
            "id": self.current_note_id or "",
            "title": self.query_one("#noteTitleInput", Input).value,
            "text": self.query_one("#noteTextArea", TextArea).text,
            "pinned": bool(self.query_one("#notePinnedCheck", Checkbox).value),
            "archived": bool(self.query_one("#noteArchivedCheck", Checkbox).value),
            "tags": [tg.strip() for tg in self.query_one("#noteTagsInput", Input).value.split(",") if tg.strip()],
        }
        try:
            result = self._api("POST", "/api/notes", payload)
        except Exception as exc:  # noqa: BLE001
            self._set_text("#notesStatusLabel", self.t(f"Ошибка сохранения: {exc}", f"Save error: {exc}"))
            return
        saved = result.get("note") or {}
        if saved.get("id"):
            self.current_note_id = saved["id"]
        self._set_text("#notesStatusLabel", self.t("Сохранено", "Saved"))
        self.refresh_notes()

    def duplicate_note(self) -> None:
        if not self.current_note_id:
            self._set_text("#notesStatusLabel", self.t("Сначала выбери заметку", "Select a note first"))
            return
        try:
            result = self._api("POST", "/api/notes/duplicate", {"id": self.current_note_id})
        except Exception as exc:  # noqa: BLE001
            self._set_text("#notesStatusLabel", self.t(f"Ошибка дублирования: {exc}", f"Duplicate error: {exc}"))
            return
        copied = result.get("note") or {}
        if copied.get("id"):
            self.current_note_id = copied["id"]
        self._set_text("#notesStatusLabel", self.t("Копия создана", "Copy created"))
        self.refresh_notes()

    @work
    async def delete_note(self) -> None:
        if not self.current_note_id:
            self._set_text("#notesStatusLabel", self.t("Сначала выбери заметку", "Select a note first"))
            return
        confirmed = await self.push_screen_wait(
            ConfirmModal(
                self.t("Заметка удалится и на телефоне, и на ПК.", "The note will be deleted on the phone and on the PC."),
                self.t("Удалить", "Delete"),
                self.t("Отмена", "Cancel"),
            )
        )
        if not confirmed:
            return
        try:
            self._api("POST", "/api/notes/delete", {"id": self.current_note_id})
        except Exception as exc:  # noqa: BLE001
            self._set_text("#notesStatusLabel", self.t(f"Ошибка удаления: {exc}", f"Delete error: {exc}"))
            return
        self.new_note()
        self._set_text("#notesStatusLabel", self.t("Заметка удалена", "Note deleted"))
        self.refresh_notes()

    # -- uninstall ---------------------------------------------------------------------------------
    @work
    async def delete_app_flow(self) -> None:
        purge = bool(self.query_one("#purgeCheck", Checkbox).value)
        message = self.t(
            "Удалить Andrew's Bridge с этого компьютера?"
            + ("\nДанные andrewsbridgedata (заметки и файлы) будут удалены." if purge else "\nДанные andrewsbridgedata останутся."),
            "Remove Andrew's Bridge from this computer?"
            + ("\nandrewsbridgedata data (notes and files) will be deleted." if purge else "\nandrewsbridgedata data will stay."),
        )
        confirmed = await self.push_screen_wait(
            ConfirmModal(message, self.t("Удалить", "Delete"), self.t("Отмена", "Cancel"))
        )
        if not confirmed:
            return
        self.stop_server()
        bridge_install.uninstall_app(purge, log=lambda line: self.log_queue.append(line))
        self.exit()

    # -- events -------------------------------------------------------------------------------------
    def on_input_changed(self, event: Input.Changed) -> None:
        widget_id = event.input.id or ""
        value = event.value
        if widget_id == "nickInput":
            self.config["nick"] = value.strip() or socket.gethostname()
            self.save_config()
            self._apply_config_to_server(open_only=True)
        elif widget_id == "passwordInput":
            if value:
                self.config["password_hash"] = sha256_hex(value)
                self.save_config()
                self._apply_config_to_server(open_only=True)
        elif widget_id == "portInput":
            try:
                port = max(1024, min(65535, int(value)))
            except ValueError:
                return
            self.config["port"] = port
            self.save_config()

    def on_checkbox_changed(self, event: Checkbox.Changed) -> None:
        if event.checkbox.id == "showpassCheck":
            self.query_one("#passwordInput", Input).password = not event.value

    def on_list_view_selected(self, event: ListView.Selected) -> None:
        self._load_selected_note(event.list_view.index or 0)

    def _stream_url(self) -> str:
        host = pc_server.primary_ip() or "127.0.0.1"
        port = int(self.config.get("port") or 8787)
        return f"http://{host}:{port}/api/screen/stream"

    def refresh_stream_info(self) -> None:
        st = pc_server.screen_stream_status()
        running = bool(st.get("running"))
        mode = st.get("mode") or "-"
        fps = st.get("fps") or 0
        url = self._stream_url()
        backend = st.get('backend') or '-'
        status = self.t(
            f"Стрим: {'запущен' if running else 'остановлен'} · режим: {mode} · fps: {fps} · захват: {backend}",
            f"Stream: {'running' if running else 'stopped'} · mode: {mode} · fps: {fps} · capture: {backend}"
        )
        self._set_text("#streamStatusLabel", status)
        self._set_text("#streamUrlLabel", self.t(f"URL: {url}", f"URL: {url}") if running else self.t("URL появится после запуска стрима.", "URL will appear after stream starts."))
        hint = self.t(
            "Нормальный стрим через ffmpeg (один процесс, реальный кодек). "
            "По умолчанию H.264 (MPEG-TS) — можно открыть в mpv/VLC/ffplay: "
            f"mpv --no-cache --untimed --profile=low-latency '{url}'. "
            "OBS убран из приложения; эта вкладка управляет стримом напрямую.",
            "Normal stream via ffmpeg (single process, real codec). "
            "Default is H.264 (MPEG-TS) — open in mpv/VLC/ffplay: "
            f"mpv --no-cache --untimed --profile=low-latency '{url}'. "
            "OBS removed from app; this tab controls the stream directly."
        )
        self._set_text("#streamHintLabel", hint)

    def start_stream(self) -> None:
        try:
            st = pc_server.start_screen_stream(fps=15, max_width=1600, quality=55, codec="h264")
            self.notify(self.t("Стрим запущен", "Stream started"))
            print(f"screen stream started: {st}")
        except Exception as e:
            self.notify(self.t(f"Ошибка запуска стрима: {e}", f"Stream start error: {e}"), severity="error")
            print(f"screen stream start error: {e}")
        self.refresh_stream_info()

    def stop_stream(self) -> None:
        try:
            pc_server.stop_screen_stream()
            self.notify(self.t("Стрим остановлен", "Stream stopped"))
            print("screen stream stopped")
        except Exception as e:
            self.notify(self.t(f"Ошибка остановки: {e}", f"Stop error: {e}"), severity="error")
        self.refresh_stream_info()

    def check_updates(self) -> None:
        self._set_text("#updatesStatusLabel", self.t("Проверяю...", "Checking..."))
        def worker():
            try:
                import urllib.request, json as _json
                req = urllib.request.Request(
                    "https://api.github.com/repos/andrew1284prod/andrew-bridge/releases/latest",
                    headers={"User-Agent": "AndrewsBridge", "Accept": "application/vnd.github+json"}
                )
                with urllib.request.urlopen(req, timeout=8) as r:
                    data = _json.loads(r.read().decode("utf-8", errors="replace"))
                tag = str(data.get("tag_name") or "")
                name = str(data.get("name") or tag)
                body = str(data.get("body") or "")
                latest_build = build_number_of(tag)
                current = build_number_of(VERSION)
                if latest_build > current:
                    msg = self.t(f"Доступно обновление: {name} ({tag})", f"Update available: {name} ({tag})")
                elif latest_build == current and latest_build != 0:
                    msg = self.t(f"У тебя актуальная версия: {tag}", f"You are up to date: {tag}")
                else:
                    msg = self.t(f"Последний релиз: {name} ({tag})", f"Latest release: {name} ({tag})")
                appimage = ""
                for a in (data.get("assets") or []):
                    n = str(a.get("name") or "")
                    if n.lower().endswith(".appimage"):
                        appimage = str(a.get("browser_download_url") or "")
                        break
                extra = self.t(f"AppImage: {appimage}", f"AppImage: {appimage}") if appimage else ""
                def ui():
                    self._set_text("#updatesLatestLabel", msg)
                    hint = extra or self.t("Релизов AppImage в assets не найдено.", "No AppImage asset found in release.")
                    if body.strip():
                        hint = hint + "\n\n" + body.strip()[:800]
                    self._set_text("#updatesHintLabel", hint)
                    self._set_text("#updatesStatusLabel", self.t("Готово.", "Done."))
                self.call_from_thread(ui)
            except Exception as e:
                err = str(e)
                def ui():
                    self._set_text("#updatesStatusLabel", self.t(f"Ошибка проверки: {err}", f"Check failed: {err}"))
                try:
                    self.call_from_thread(ui)
                except Exception:
                    pass
        threading.Thread(target=worker, daemon=True).start()

    async def on_button_pressed(self, event: Button.Pressed) -> None:
        button_id = event.button.id or ""
        if button_id == "startButton":
            self.toggle_server()
        elif button_id == "folderButton":
            self._open_path(self.data_dir)
        elif button_id == "backgroundButton":
            self.background_server()
        elif button_id == "bgStopButton":
            self.stop_background()
        elif button_id == "langEn":
            self.set_language("en")
        elif button_id == "langRu":
            self.set_language("ru")
        elif button_id == "settingsLangEn":
            self.set_language("en")
        elif button_id == "settingsLangRu":
            self.set_language("ru")
        elif button_id == "noteNewButton":
            self.new_note()
        elif button_id == "noteSaveButton":
            self.save_note()
        elif button_id == "noteDuplicateButton":
            self.duplicate_note()
        elif button_id == "noteDeleteButton":
            self.delete_note()
        elif button_id == "clearPasswordButton":
            self.config["password_hash"] = ""
            self.save_config()
            self._apply_config_to_server(open_only=True)
            try:
                self.query_one("#passwordInput", Input).value = ""
            except Exception:
                pass
            self.apply_language()
        elif button_id == "openDataButton":
            self._open_path(self.data_dir)
        elif button_id == "checkUpdatesButton":
            self.check_updates()
        elif button_id == "deleteAppButton":
            self.delete_app_flow()
        elif button_id == "cancelUninstallButton":
            self._switch_tab("server")

    def _switch_tab(self, tab_id: str) -> None:
        # Programmatic tab switches are silently reverted by Textual while
        # focus sits on a widget inside the currently visible pane, so drop
        # focus first (mouse clicks on the tab header go through Textual's
        # own path and are unaffected).
        # blur() merely advances focus to the next widget in the old pane,
        # which makes Textual revert the switch on the next frame; clearing
        # the screen focus is the reliable way.
        try:
            self.screen.set_focus(None)
        except Exception:
            pass
        self.query_one(TabbedContent).active = tab_id

    def on_tabbed_content_tab_activated(self, event: TabbedContent.TabActivated) -> None:
        if event.pane.id == "notes":
            self.refresh_notes()

    def _open_path(self, path: Path) -> None:
        path.mkdir(parents=True, exist_ok=True)
        try:
            subprocess.Popen(
                ["xdg-open", str(path)],
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                start_new_session=True,
            )
        except Exception:
            pass

    def on_key(self, event) -> None:
        # 'l' toggles the interface language, unless a text field has focus
        # (then the letter belongs to the text being typed).
        if event.key == "l" and not isinstance(self.focused, (Input, TextArea)):
            self.set_language("ru" if self.lang == "en" else "en")

    def action_quit_app(self) -> None:
        # Closing the TUI hides it to the background: the server keeps
        # running as a detached daemon with a tray icon.
        try:
            if self.running:
                self.background_server()
            if bridge_install.daemon_pid(self.data_dir):
                bridge_install.spawn_tray_helper(self.data_dir)
        except Exception:
            pass
        self.stop_server()
        self.exit()


BridgeTuiApp.TITLE = "Andrew's Bridge"
BridgeTuiApp.SUB_TITLE = f"{VERSION} · By andrew1284prod"


def main(argv: list[str] | None = None) -> int:
    args = list(sys.argv[1:] if argv is None else argv)
    data_dir = None
    if "--data-dir" in args:
        idx = args.index("--data-dir")
        if idx + 1 < len(args):
            data_dir = Path(args[idx + 1]).expanduser()
    app = BridgeTuiApp(data_dir=data_dir)
    if "--check" in args:
        print(f"data dir: {app.data_dir}")
        print(f"config: {app.store.path} (exists={app.store.path.exists()})")
        print(f"nick: {app.config.get('nick')} lang: {app.lang}")
        return 0
    app.run()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
