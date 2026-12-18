#!/usr/bin/env python3
"""Andrew's Bridge tray icon (StatusNotifierItem over D-Bus).

Spawned detached by the TUI when the user closes it to the background.
Left-click on the icon reopens the TUI in a terminal; the context menu
can reopen it or stop the background server and exit. Exits quietly if
no StatusNotifierWatcher is available on the session bus.
"""

import argparse
import asyncio
import json
import locale
import os
import shutil
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from dbus_fast import BusType, Message, Variant
from dbus_fast.aio import MessageBus
from dbus_fast.constants import MessageType
from dbus_fast.service import PropertyAccess, ServiceInterface, dbus_method, dbus_property

import bridge_install

DATA_DIR: Path = Path.home()
OPEN_MARKER: str = ""
LANG = "en"


def _pick_lang(data_dir: Path) -> str:
    try:
        cfg = json.loads((data_dir / "config.json").read_text(encoding="utf-8"))
        pref = str(cfg.get("lang") or "auto")
        if pref in ("ru", "en"):
            return pref
    except Exception:
        pass
    system = (locale.getlocale()[0] or "").lower()
    return "ru" if system.startswith("ru") else "en"


def _t(ru: str, en: str) -> str:
    return ru if LANG == "ru" else en


def _open_tui() -> None:
    if OPEN_MARKER:
        Path(OPEN_MARKER).write_text("opened", encoding="utf-8")
        return
    script = Path(__file__).resolve().with_name("tui_app.py")
    cmd = [sys.executable, str(script), "--data-dir", str(DATA_DIR)]
    term_env = os.environ.get("TERMINAL", "").strip()
    candidates = ([term_env] if term_env else []) + [
        "kitty", "ghostty", "alacritty", "foot", "wezterm",
        "gnome-terminal", "konsole", "xfce4-terminal", "xterm",
    ]
    for entry in candidates:
        parts = entry.split()
        if not parts:
            continue
        exe = shutil.which(parts[0])
        if not exe:
            continue
        name = Path(parts[0]).name
        if name == "gnome-terminal":
            args = [exe, "--"] + cmd
        elif name == "foot":
            args = [exe] + parts[1:] + cmd
        else:
            args = [exe] + parts[1:] + ["-e"] + cmd
        try:
            subprocess.Popen(args, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
            return
        except Exception:
            continue


def _stop_everything() -> None:
    try:
        bridge_install.stop_background_server(DATA_DIR)
    except Exception:
        pass
    try:
        bridge_install.tray_pidfile(DATA_DIR).unlink(missing_ok=True)
    except Exception:
        pass
    os._exit(0)


class TrayMenu(ServiceInterface):
    def __init__(self):
        super().__init__("com.canonical.dbusmenu")
        self._revision = 1

    def _item_props(self, item_id: int) -> dict:
        if item_id == 1:
            label = _t("Открыть Andrew's Bridge", "Open Andrew's Bridge")
        else:
            label = _t("Остановить сервер и выйти", "Stop server and quit")
        return {
            "label": Variant("s", label),
            "enabled": Variant("b", True),
            "visible": Variant("b", True),
        }

    @dbus_method(name="GetLayout")
    def get_layout(self, id: "i", recursion_depth: "i", property_names: "as") -> "uv":
        children = Variant("a(ia{sv})", [(1, self._item_props(1)), (2, self._item_props(2))])
        layout = Variant("a{ia{sv}}", {0: {"children": children}})
        return [self._revision, layout]

    @dbus_method(name="GetGroupProperties")
    def get_group_properties(self, ids: "ai", property_names: "as") -> "a{ia{sv}}":
        return {i: self._item_props(i) for i in ids if i in (1, 2)}

    @dbus_method(name="AboutToShow")
    def about_to_show(self, id: "i") -> "b":
        return True


class TrayItem(ServiceInterface):
    def __init__(self):
        super().__init__("org.kde.StatusNotifierItem")

    @dbus_property(access=PropertyAccess.READ)
    def Category(self) -> "s":
        return "ApplicationStatus"

    @dbus_property(access=PropertyAccess.READ)
    def Id(self) -> "s":
        return "andrew-bridge"

    @dbus_property(access=PropertyAccess.READ)
    def Title(self) -> "s":
        return "Andrew's Bridge"

    @dbus_property(access=PropertyAccess.READ)
    def Status(self) -> "s":
        return "Active"

    @dbus_property(access=PropertyAccess.READ)
    def IconName(self) -> "s":
        return "andrew-bridge"

    @dbus_property(access=PropertyAccess.READ)
    def Menu(self) -> "o":
        return "/MenuPath"

    @dbus_method(name="Activate")
    def activate(self, x: "i", y: "i"):
        _open_tui()

    @dbus_method(name="SecondaryActivate")
    def secondary_activate(self, x: "i", y: "i"):
        _open_tui()

    @dbus_method(name="ContextMenu")
    def context_menu(self, x: "i", y: "i"):
        pass


async def _main() -> None:
    bus = await MessageBus(bus_type=BusType.SESSION).connect()
    bus.export("/StatusNotifierItem", TrayItem())
    bus.export("/MenuPath", TrayMenu())

    def on_message(msg) -> bool | None:
        try:
            if msg.message_type == MessageType.SIGNAL and msg.interface == "com.canonical.dbusmenu" and msg.member == "Event":
                body = msg.body or []
                item_id = int(body[0]) if body else 0
                if item_id == 1:
                    _open_tui()
                elif item_id == 2:
                    _stop_everything()
        except Exception:
            pass
        return None

    bus.add_message_handler(on_message)
    unique = bus.unique_name
    reply = await bus.call(Message(
        destination="org.kde.StatusNotifierWatcher",
        path="/StatusNotifierWatcher",
        interface="org.kde.StatusNotifierWatcher",
        member="RegisterStatusNotifierItem",
        signature="s",
        body=[f"{unique}/StatusNotifierItem"],
    ))
    if reply.message_type == MessageType.ERROR:
        print(f"tray: watcher registration failed: {reply.error_name} {reply.body}", flush=True)
        bus.disconnect()
        raise SystemExit(1)
    print("tray: registered", flush=True)
    await asyncio.Event().wait()


def main() -> int:
    global DATA_DIR, OPEN_MARKER, LANG
    parser = argparse.ArgumentParser(description="AndrewBridge tray icon")
    parser.add_argument("--data-dir", type=Path, default=bridge_install.default_data_dir())
    args = parser.parse_args()
    DATA_DIR = Path(args.data_dir)
    OPEN_MARKER = os.environ.get("ANDREWBRIDGE_TRAY_OPEN_MARKER", "")
    LANG = _pick_lang(DATA_DIR)
    asyncio.run(_main())
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
