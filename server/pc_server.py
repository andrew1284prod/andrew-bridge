#!/usr/bin/env python3
"""AndrewBridge server: serves APKs and files from this PC to phones on the LAN."""

import argparse
import ctypes
import hashlib
import hmac
import json
import mimetypes
import os
import re
import select
import shutil
import socket
import struct
import subprocess
import sys
import threading
import time
import uuid

# Unix-only modules (terminal PTYs). On Windows the terminal is unavailable
# anyway (see PLATFORM), so keep the import from killing the whole server.
try:
    import fcntl
    import pty
    import termios
except ImportError:  # pragma: no cover - non-Linux platforms
    fcntl = None  # type: ignore[assignment]
    pty = None  # type: ignore[assignment]
    termios = None  # type: ignore[assignment]
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, quote, urlparse

VERSION = 2
APP_BUILD = 47
APP_BUILD_NAME = "47-NSIG"
BEACON_PORT = 47474
_BG_THREADS_STARTED = False

PLATFORM = "linux"  # Linux-only server since 2.4 (Windows support removed)

# Optional LAN password: only its SHA256 hex is ever stored/compared.
# Empty = no password (open mode, backward compatible).
PASSWORD_HASH = (os.environ.get("ANDREWS_BRIDGE_PASSWORD_HASH") or os.environ.get("PCBRIDGE_PASSWORD_HASH", "")).strip().lower()
# Human-chosen server nickname announced in beacons; phones bind to it.
SERVER_NICK = ((os.environ.get("ANDREWS_BRIDGE_NICK") or os.environ.get("PCBRIDGE_NICK", "")).strip() or socket.gethostname())


def normalize_password_hash(value: str) -> str:
    value = (value or "").strip().lower()
    if not value:
        return ""
    if re.fullmatch(r"[0-9a-f]{64}", value):
        return value
    return hashlib.sha256(value.encode("utf-8")).hexdigest()

DATA_ROOT = Path.home() / ".local" / "share" / "andrew-bridge" / "andrewsbridgedata"
APK_DIR = DATA_ROOT / "apks"
SHARE_DIR = DATA_ROOT / "shared"
INBOX_DIR = DATA_ROOT / "inbox"
NOTIFICATIONS_LOG = DATA_ROOT / "notifications.log"
NOTES_FILE = DATA_ROOT / "notes.json"
THUMB_CACHE = Path.home() / ".cache" / "andrewbridge-thumbs"
IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp"}
VIDEO_EXTENSIONS = {".mp4", ".mkv", ".mov", ".webm", ".avi", ".3gp", ".m4v"}

if shutil.which("wl-copy") and shutil.which("wl-paste"):
    CLIPBOARD_TOOL = "wl"
elif shutil.which("xclip"):
    CLIPBOARD_TOOL = "xclip"
elif shutil.which("xsel"):
    CLIPBOARD_TOOL = "xsel"
else:
    CLIPBOARD_TOOL = ""
NOTIFY_TOOL = shutil.which("notify-send") or ""

OUTBOX: list[dict] = []
OUTBOX_LOCK = threading.Condition(threading.RLock())
OUTBOX_NEXT_ID = 1
CLIPBOARD_STATE = {"text": "", "origin": "", "updatedAt": 0, "version": 0}
CLIPBOARD_LOCK = threading.Condition(threading.RLock())
NOTES_LOCK = threading.Lock()


def read_json_body(handler) -> dict:
    try:
        length = int(handler.headers.get("Content-Length", "0") or 0)
    except ValueError:
        return {}
    if length <= 0:
        return {}
    raw = handler.rfile.read(length)
    try:
        data = json.loads(raw.decode("utf-8"))
        return data if isinstance(data, dict) else {}
    except Exception:
        return {}


def clip_get_pc():
    try:
        if CLIPBOARD_TOOL == "wl":
            res = subprocess.run(["wl-paste", "--no-newline"], capture_output=True, timeout=3)
        elif CLIPBOARD_TOOL == "xclip":
            res = subprocess.run(["xclip", "-selection", "clipboard", "-o"], capture_output=True, timeout=3)
        elif CLIPBOARD_TOOL == "xsel":
            res = subprocess.run(["xsel", "--clipboard", "--output"], capture_output=True, timeout=3)
        else:
            return None
        if res.returncode != 0:
            return None
        return res.stdout.decode("utf-8", errors="replace")
    except Exception:
        return None


def clip_set_pc(text: str) -> bool:
    try:
        data = text.encode("utf-8")
        if CLIPBOARD_TOOL == "wl":
            subprocess.run(["wl-copy"], input=data, capture_output=True, timeout=5, check=True)
        elif CLIPBOARD_TOOL == "xclip":
            subprocess.run(["xclip", "-selection", "clipboard", "-i"], input=data, capture_output=True, timeout=5, check=True)
        elif CLIPBOARD_TOOL == "xsel":
            subprocess.run(["xsel", "--clipboard", "--input"], input=data, capture_output=True, timeout=5, check=True)
        else:
            return False
        return True
    except Exception:
        return False


def _clipboard_set_state(text: str, origin: str) -> bool:
    with CLIPBOARD_LOCK:
        if text == CLIPBOARD_STATE["text"]:
            return False
        CLIPBOARD_STATE["text"] = text
        CLIPBOARD_STATE["origin"] = origin
        CLIPBOARD_STATE["updatedAt"] = int(time.time())
        CLIPBOARD_STATE["version"] = int(CLIPBOARD_STATE.get("version") or 0) + 1
        CLIPBOARD_LOCK.notify_all()
        return True


def clipboard_watch_loop() -> None:
    """Event-driven clipboard tracking (wl-paste --watch fires per change).

    The watch child receives new clipboard content on stdin per change and
    writes it back framed as 8-byte big-endian length + payload, so the
    parent can split consecutive changes on the shared pipe. Falls back to
    interval polling on X11 tools, which have no watch mode.
    """
    if CLIPBOARD_TOOL != "wl":
        while True:
            try:
                text = clip_get_pc()
                if text:
                    _clipboard_set_state(text, "pc")
            except Exception:
                pass
            time.sleep(2)
        return
    child_code = (
        "import sys\n"
        "data = sys.stdin.buffer.read()\n"
        "sys.stdout.buffer.write(len(data).to_bytes(8, 'big') + data)\n"
        "sys.stdout.buffer.flush()\n"
    )
    while True:
        proc = None
        try:
            initial = clip_get_pc()
            if initial:
                _clipboard_set_state(initial, "pc")
            proc = subprocess.Popen(
                ["wl-paste", "--watch", sys.executable, "-c", child_code],
                stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
            )
            stream = proc.stdout
            while True:
                header = stream.read(8)
                if not header or len(header) < 8:
                    break
                size = int.from_bytes(header, "big")
                if size < 0 or size > 16 * 1024 * 1024:
                    break
                payload = stream.read(size) if size else b""
                if len(payload) < size:
                    break
                text = payload.decode("utf-8", errors="replace")[:100000]
                if text:
                    _clipboard_set_state(text, "pc")
        except Exception:
            pass
        finally:
            if proc is not None:
                try:
                    proc.kill()
                except Exception:
                    pass
        time.sleep(1)


def load_notes() -> list[dict]:
    try:
        if not NOTES_FILE.exists():
            return []
        data = json.loads(NOTES_FILE.read_text(encoding="utf-8"))
    except Exception:
        return []
    raw = data.get("notes") if isinstance(data, dict) else data
    if not isinstance(raw, list):
        return []
    notes = []
    for item in raw:
        if not isinstance(item, dict):
            continue
        raw_tags = item.get("tags") if isinstance(item.get("tags"), list) else []
        tags = []
        for tag in raw_tags:
            cleaned = str(tag).strip()[:40]
            if cleaned and cleaned not in tags:
                tags.append(cleaned)
        raw_atts = item.get("attachments") if isinstance(item.get("attachments"), list) else []
        attachments = []
        for att in raw_atts:
            if not isinstance(att, dict):
                continue
            att_id = str(att.get("id", ""))[:64]
            stored_name = str(att.get("storedName", ""))[:300]
            if not att_id or not stored_name:
                continue
            try:
                att_size = max(0, int(att.get("size", 0) or 0))
            except (TypeError, ValueError):
                att_size = 0
            attachments.append(
                {
                    "id": att_id,
                    "name": str(att.get("name", "file.bin"))[:255],
                    "storedName": stored_name,
                    "size": att_size,
                    "contentType": str(att.get("contentType", "application/octet-stream"))[:100],
                }
            )
        notes.append(
            {
                "id": str(item.get("id", ""))[:128],
                "title": str(item.get("title", ""))[:200],
                "text": str(item.get("text", ""))[:1000000],
                "createdAt": int(item.get("createdAt", 0) or 0) if str(item.get("createdAt", "")).isdigit() else 0,
                "updatedAt": int(item.get("updatedAt", 0) or 0) if str(item.get("updatedAt", "")).isdigit() else 0,
                "pinned": bool(item.get("pinned", False)),
                "archived": bool(item.get("archived", False)),
                "tags": tags[:10],
                "attachments": attachments,
            }
        )
    return [note for note in notes if note["id"]]


def save_notes(notes: list[dict]) -> None:
    NOTES_FILE.parent.mkdir(parents=True, exist_ok=True)
    tmp = NOTES_FILE.parent / (NOTES_FILE.name + ".tmp")
    tmp.write_text(json.dumps(notes, ensure_ascii=False, indent=2), encoding="utf-8")
    tmp.replace(NOTES_FILE)


def list_notes_sorted() -> list[dict]:
    return sorted(load_notes(), key=lambda n: (not n.get("pinned", False), -n["updatedAt"]))


def _clean_tags(value) -> list[str]:
    if not isinstance(value, list):
        return []
    tags = []
    for tag in value:
        cleaned = str(tag).strip()[:40]
        if cleaned and cleaned not in tags:
            tags.append(cleaned)
    return tags[:10]


def upsert_note(note_id: str, title: str, text: str, pinned=None, tags=None, archived=None) -> dict:
    with NOTES_LOCK:
        notes = load_notes()
        now = int(time.time())
        existing = next((n for n in notes if n["id"] == note_id), None) if note_id else None
        if existing is not None:
            existing["title"] = title
            existing["text"] = text
            if pinned is not None:
                existing["pinned"] = bool(pinned)
            if tags is not None:
                existing["tags"] = _clean_tags(tags)
            if archived is not None:
                existing["archived"] = bool(archived)
            existing["updatedAt"] = now
            note = existing
        else:
            note = {
                "id": uuid.uuid4().hex,
                "title": title,
                "text": text,
                "createdAt": now,
                "updatedAt": now,
                "pinned": bool(pinned) if pinned is not None else False,
                "archived": bool(archived) if archived is not None else False,
                "tags": _clean_tags(tags) if tags is not None else [],
                "attachments": [],
            }
            notes.append(note)
        save_notes(notes)
        return dict(note)


def _attachments_root() -> Path:
    return NOTES_FILE.parent / "note-attachments"


def _safe_id_segment(value: str) -> bool:
    return bool(re.fullmatch(r"[A-Za-z0-9_-]{1,128}", value or ""))


def _attachment_path(note_id: str, stored_name: str) -> Path:
    root = _attachments_root().resolve()
    candidate = (root / note_id / stored_name).resolve()
    if candidate != root and root not in candidate.parents:
        raise ValueError("attachment path outside notes folder")
    return candidate


def add_note_attachment(note_id: str, filename: str, data: bytes, content_type: str = "") -> dict:
    if not _safe_id_segment(note_id):
        raise KeyError("note not found")
    with NOTES_LOCK:
        notes = load_notes()
        note = next((n for n in notes if n["id"] == note_id), None)
        if note is None:
            raise KeyError("note not found")
        safe_name = Path(str(filename or "file.bin")).name.replace("/", "_").replace("\\", "_").strip() or "file.bin"
        att_id = uuid.uuid4().hex[:12]
        stored_name = f"{att_id}-{safe_name}"
        target_dir = _attachments_root() / note_id
        target_dir.mkdir(parents=True, exist_ok=True)
        target = target_dir / stored_name
        tmp = target_dir / (stored_name + ".tmp")
        tmp.write_bytes(data)
        tmp.replace(target)
        meta = {
            "id": att_id,
            "name": safe_name,
            "storedName": stored_name,
            "size": len(data),
            "contentType": (content_type or mimetypes.guess_type(safe_name)[0] or "application/octet-stream")[:100],
        }
        note.setdefault("attachments", []).append(meta)
        note["updatedAt"] = int(time.time())
        save_notes(notes)
        return dict(meta)


def get_note_attachment(note_id: str, att_id: str):
    if not _safe_id_segment(note_id) or not _safe_id_segment(att_id):
        return None, None
    note = next((n for n in load_notes() if n["id"] == note_id), None)
    if note is None:
        return None, None
    meta = next((a for a in note.get("attachments", []) if a["id"] == att_id), None)
    if meta is None:
        return None, None
    try:
        path = _attachment_path(note_id, meta["storedName"])
    except ValueError:
        return None, None
    if not path.is_file():
        return None, meta
    return path, meta


def delete_note_attachment(note_id: str, att_id: str) -> bool:
    if not _safe_id_segment(note_id) or not _safe_id_segment(att_id):
        return False
    with NOTES_LOCK:
        notes = load_notes()
        note = next((n for n in notes if n["id"] == note_id), None)
        if note is None:
            return False
        kept = [a for a in note.get("attachments", []) if a["id"] != att_id]
        if len(kept) == len(note.get("attachments", [])):
            return False
        removed = next(a for a in note["attachments"] if a["id"] == att_id)
        note["attachments"] = kept
        note["updatedAt"] = int(time.time())
        save_notes(notes)
    try:
        _attachment_path(note_id, removed["storedName"]).unlink(missing_ok=True)
    except (OSError, ValueError):
        pass
    return True


def duplicate_note(note_id: str):
    with NOTES_LOCK:
        notes = load_notes()
        source = next((n for n in notes if n["id"] == note_id), None)
        if source is None:
            return None
        now = int(time.time())
        new_id = uuid.uuid4().hex
        new_atts = []
        for att in source.get("attachments", []):
            try:
                src = _attachment_path(note_id, att["storedName"])
                if not src.is_file():
                    continue
                new_att_id = uuid.uuid4().hex[:12]
                stored = f"{new_att_id}-{Path(att['name']).name}"
                dest_dir = _attachments_root() / new_id
                dest_dir.mkdir(parents=True, exist_ok=True)
                dest = dest_dir / stored
                shutil.copyfile(src, dest)
                new_atts.append({
                    "id": new_att_id,
                    "name": att["name"],
                    "storedName": stored,
                    "size": dest.stat().st_size,
                    "contentType": att.get("contentType", "application/octet-stream"),
                })
            except (OSError, ValueError):
                continue
        note = {
            "id": new_id,
            "title": (source["title"] + " (копия)")[:200],
            "text": source["text"],
            "createdAt": now,
            "updatedAt": now,
            "pinned": False,
            "archived": False,
            "tags": list(source.get("tags", [])),
            "attachments": new_atts,
        }
        notes.append(note)
        save_notes(notes)
        return dict(note)


def delete_note(note_id: str) -> bool:
    with NOTES_LOCK:
        notes = load_notes()
        kept = [n for n in notes if n["id"] != note_id]
        if len(kept) == len(notes):
            return False
        save_notes(kept)
    if _safe_id_segment(note_id):
        shutil.rmtree(_attachments_root() / note_id, ignore_errors=True)
    return True


APP_CATALOG = [
    {"id": "terminal", "name": "Терминал (kitty)", "cmd": ["kitty"]},
    {"id": "files", "name": "Файлы (Nautilus)", "cmd": ["nautilus"]},
    {"id": "browser", "name": "Браузер (Zen)", "cmd": ["flatpak", "run", "app.zen_browser.zen"]},
    {"id": "retroarch", "name": "RetroArch", "cmd": ["retroarch"]},
    {"id": "dolphin", "name": "Dolphin (эмулятор)", "cmd": ["dolphin-emu"]},
    {"id": "pcsx2", "name": "PCSX2", "cmd": ["pcsx2"]},
    {"id": "rpcs3", "name": "RPCS3", "cmd": ["rpcs3"]},
]

APP_USAGE_FILE = DATA_ROOT / "app_usage.json"

POWER_COMMANDS = {
    "shutdown": ["sudo", "-n", "/usr/sbin/poweroff"],
    "reboot": ["sudo", "-n", "/usr/sbin/reboot"],
    "suspend": ["sudo", "-n", "/usr/sbin/zzz"],
}


def app_available(cmd: list) -> bool:
    if cmd[:1] == ["flatpak"]:
        try:
            res = subprocess.run(["flatpak", "list", "--app", "--columns=application"], capture_output=True, text=True, timeout=5)
            return res.returncode == 0 and "app.zen_browser.zen" in res.stdout
        except Exception:
            return False
    return shutil.which(cmd[0]) is not None


def _load_app_usage() -> dict:
    today = datetime.now().strftime("%Y-%m-%d")
    try:
        if APP_USAGE_FILE.exists():
            data = json.loads(APP_USAGE_FILE.read_text(encoding="utf-8"))
            if isinstance(data, dict) and data.get("date") == today and isinstance(data.get("counts"), dict):
                return data["counts"]
    except Exception:
        pass
    return {}


def _save_app_usage(counts: dict) -> None:
    today = datetime.now().strftime("%Y-%m-%d")
    try:
        APP_USAGE_FILE.parent.mkdir(parents=True, exist_ok=True)
        APP_USAGE_FILE.write_text(json.dumps({"date": today, "counts": counts}, ensure_ascii=False, indent=2), encoding="utf-8")
    except Exception:
        pass


def _bump_app_usage(app_id: str) -> None:
    counts = _load_app_usage()
    counts[app_id] = int(counts.get(app_id, 0) or 0) + 1
    _save_app_usage(counts)


def _desktop_apps() -> list[dict]:
    """Discover launchable desktop apps (best-effort, works across DE/WM)."""
    dirs = [
        Path.home() / ".local/share/applications",
        Path("/usr/share/applications"),
        Path("/usr/local/share/applications"),
        Path("/var/lib/flatpak/exports/share/applications"),
        Path.home() / ".local/share/flatpak/exports/share/applications",
    ]
    seen = set()
    out = []
    for d in dirs:
        if not d.is_dir():
            continue
        for f in sorted(d.glob("*.desktop")):
            if f.name in seen:
                continue
            seen.add(f.name)
            try:
                text = f.read_text(encoding="utf-8", errors="replace")
            except Exception:
                continue
            name = ""
            exec_line = ""
            nodisplay = False
            hidden = False
            typ = ""
            for line in text.splitlines():
                if line.startswith("[") and line.strip().lower() != "[desktop entry]":
                    break
                if line.startswith("Name=") and not name:
                    name = line.split("=",1)[1].strip()
                elif line.startswith("Exec=") and not exec_line:
                    exec_line = line.split("=",1)[1].strip()
                elif line.startswith("NoDisplay="):
                    nodisplay = line.split("=",1)[1].strip().lower() == "true"
                elif line.startswith("Hidden="):
                    hidden = line.split("=",1)[1].strip().lower() == "true"
                elif line.startswith("Type="):
                    typ = line.split("=",1)[1].strip()
            if not name or not exec_line or nodisplay or hidden or (typ and typ != "Application"):
                continue
            # clean exec field codes
            import shlex as _shlex
            try:
                parts = _shlex.split(exec_line)
            except Exception:
                parts = exec_line.split()
            parts = [p for p in parts if not (p.startswith("%") and len(p)==2)]
            if not parts:
                continue
            # skip steam game shortcuts (noisy; often stale/uninstalled)
            if any("steam://rungameid/" in p for p in parts):
                continue
            # availability check
            avail = False
            if parts[0] == "flatpak" and len(parts) >= 3 and parts[1] == "run":
                app_id = parts[2]
                try:
                    res = subprocess.run(["flatpak", "info", "--show-commit", app_id], capture_output=True, text=True, timeout=3)
                    avail = res.returncode == 0
                except Exception:
                    avail = False
            elif parts[0] == "env":
                # env VAR=... cmd ...
                cmd_bin = next((x for x in parts[1:] if "=" not in x), None)
                avail = bool(cmd_bin and shutil.which(cmd_bin))
            else:
                avail = shutil.which(parts[0]) is not None or Path(parts[0]).exists()
            if not avail:
                continue
            out.append({
                "id": f"desktop:{f.name}",
                "name": name,
                "cmd": parts,
                "available": True,
                "desktop": f.name,
            })
    return out


def list_apps(all_apps: bool = False) -> list:
    usage = _load_app_usage()
    # built-ins
    items = []
    for app in APP_CATALOG:
        items.append({
            "id": app["id"],
            "name": app["name"],
            "available": app_available(app["cmd"]),
            "uses": int(usage.get(app["id"], 0) or 0),
            "cmd": app["cmd"],
        })
    # discovered desktop apps
    for app in _desktop_apps():
        items.append({
            "id": app["id"],
            "name": app["name"],
            "available": True,
            "uses": int(usage.get(app["id"], 0) or 0),
            "cmd": app.get("cmd", []),
        })
    # sort by usage desc, then available, then name
    items.sort(key=lambda a: (-int(a.get("uses", 0)), 0 if a.get("available") else 1, a.get("name","").lower()))
    # keep ids/cmds resolvable by storing in memory
    global _APP_CACHE
    _APP_CACHE = {a["id"]: a for a in items}
    if all_apps:
        picked = [a for a in items if a.get("available") or a.get("uses",0) > 0]
        picked.sort(key=lambda a: (0 if a.get("available") else 1, a.get("name","").lower()))
        return [{"id": a["id"], "name": a["name"], "available": a.get("available", True), "uses": a.get("uses", 0)} for a in picked]
    # return top 10 most used today (available first when tied)
    top = [a for a in items if a.get("available") or a.get("uses",0) > 0][:10]
    return [{"id": a["id"], "name": a["name"], "available": a.get("available", True), "uses": a.get("uses", 0)} for a in top]


_APP_CACHE: dict[str, dict] = {}


def run_media_seek(position_sec: float) -> dict:
    """Absolute seek on the selected player (mpv IPC, else MPRIS SetPosition
    with a relative-Seek fallback)."""
    if mpv_socket_path().exists():
        try:
            ok, _ = mpv_ipc(["set_property", "time-pos", float(position_sec)])
            if ok:
                return {"ok": True, "tool": "mpv-ipc"}
        except Exception:
            pass

    players = [player_state(name) for name in list_mpris_names()]
    # dev.noctalia.Mpris only mirrors another player; seeking it is unreliable.
    non_mirror = [pl for pl in players if "noctalia" not in str(pl.get("id", "")).lower()]
    if non_mirror:
        players = non_mirror
    if not players:
        return {"ok": False, "tool": "mpris", "error": "no MPRIS players"}
    state = next((pl for pl in players if pl.get("status") == "Playing"), players[0])
    length_us = int(state.get("lengthUs") or 0)
    pos_us = int(state.get("positionUs") or 0)
    target_us = max(0, int(float(position_sec) * 1_000_000))
    if length_us > 0:
        target_us = min(target_us, length_us)
    gdbus = shutil.which("gdbus")
    if not gdbus:
        return {"ok": False, "tool": "", "error": "no gdbus"}
    trackid = str(state.get("trackid") or "")
    if trackid:
        try:
            res = subprocess.run(
                [gdbus, "call", "--session", "--dest", str(state["id"]), "--object-path", "/org/mpris/MediaPlayer2",
                 "--method", "org.mpris.MediaPlayer2.Player.SetPosition", trackid, str(target_us)],
                capture_output=True, text=True, timeout=5,
            )
            if res.returncode == 0:
                _cache_media_position(str(state["id"]), str(state.get("title") or ""), target_us, length_us)
                return {"ok": True, "tool": "gdbus-setposition"}
        except Exception:
            pass
    try:
        res = subprocess.run(
            [gdbus, "call", "--session", "--dest", str(state["id"]), "--object-path", "/org/mpris/MediaPlayer2",
             "--method", "org.mpris.MediaPlayer2.Player.Seek", str(target_us - pos_us)],
            capture_output=True, text=True, timeout=5,
        )
        if res.returncode != 0:
            return {"ok": False, "tool": "gdbus-seek", "error": (res.stderr or res.stdout or "").strip()[-200:]}
        _cache_media_position(str(state["id"]), str(state.get("title") or ""), target_us, length_us)
        return {"ok": True, "tool": "gdbus-seek"}
    except Exception as exc:  # noqa: BLE001
        return {"ok": False, "tool": "gdbus-seek", "error": str(exc)}


def run_media(action: str, position_sec: float | None = None) -> dict:
    if action == "seek":
        return run_media_seek(float(position_sec or 0))
    wpctl = shutil.which("wpctl")
    pactl = shutil.which("pactl")
    if action in ("volume-up", "volume-down", "mute"):
        try:
            if wpctl:
                if action == "volume-up":
                    res = subprocess.run([wpctl, "set-volume", "@DEFAULT_AUDIO_SINK@", "5%+"], capture_output=True, timeout=5)
                elif action == "volume-down":
                    res = subprocess.run([wpctl, "set-volume", "@DEFAULT_AUDIO_SINK@", "5%-"], capture_output=True, timeout=5)
                else:
                    res = subprocess.run([wpctl, "set-mute", "@DEFAULT_AUDIO_SINK@", "toggle"], capture_output=True, timeout=5)
                return {"ok": res.returncode == 0, "tool": "wpctl"}
            if pactl:
                if action == "volume-up":
                    res = subprocess.run([pactl, "set-sink-volume", "@DEFAULT_SINK@", "+5%"], capture_output=True, timeout=5)
                elif action == "volume-down":
                    res = subprocess.run([pactl, "set-sink-volume", "@DEFAULT_SINK@", "-5%"], capture_output=True, timeout=5)
                else:
                    res = subprocess.run([pactl, "set-sink-mute", "@DEFAULT_SINK@", "toggle"], capture_output=True, timeout=5)
                return {"ok": res.returncode == 0, "tool": "pactl"}
            return {"ok": False, "tool": "", "error": "no wpctl/pactl"}
        except Exception as exc:
            return {"ok": False, "tool": "wpctl/pactl", "error": str(exc)}

    mpv_cmd_by_action = {
        "play-pause": ["cycle", "pause"],
        "next": ["playlist-next"],
        "previous": ["playlist-prev"],
        "stop": ["stop"],
    }
    if action in mpv_cmd_by_action and mpv_socket_path().exists():
        ok, _ = mpv_ipc(mpv_cmd_by_action[action])
        if ok:
            return {"ok": True, "tool": "mpv-ipc"}

    method_by_action = {
        "play-pause": "PlayPause",
        "next": "Next",
        "previous": "Previous",
        "stop": "Stop",
    }
    method = method_by_action.get(action)
    if not method:
        return {"ok": False, "tool": "", "error": "unknown action"}
    playerctl = shutil.which("playerctl")
    if playerctl:
        try:
            res = subprocess.run([playerctl, action], capture_output=True, timeout=5)
            return {"ok": res.returncode == 0, "tool": "playerctl"}
        except Exception as exc:
            return {"ok": False, "tool": "playerctl", "error": str(exc)}
    gdbus = shutil.which("gdbus")
    if not gdbus:
        return {"ok": False, "tool": "", "error": "no playerctl/gdbus"}
    try:
        res = subprocess.run(
            [gdbus, "call", "--session", "--dest", "org.freedesktop.DBus", "--object-path", "/org/freedesktop/DBus", "--method", "org.freedesktop.DBus.ListNames"],
            capture_output=True, text=True, timeout=5,
        )
        names = [n for n in re.findall(r"'([^']+)'", res.stdout or "") if n.startswith("org.mpris.MediaPlayer2.")]
        if not names:
            return {"ok": False, "tool": "gdbus", "error": "no MPRIS players"}
        succeeded = 0
        for name in names:
            call = subprocess.run(
                [gdbus, "call", "--session", "--dest", name, "--object-path", "/org/mpris/MediaPlayer2", "--method", f"org.mpris.MediaPlayer2.Player.{method}"],
                capture_output=True, timeout=5,
            )
            if call.returncode == 0:
                succeeded += 1
        return {"ok": succeeded > 0, "tool": "gdbus", "players": len(names)}
    except Exception as exc:
        return {"ok": False, "tool": "gdbus", "error": str(exc)}


def _gvariant_unescape(text: str) -> str:
    def repl(match):
        esc = match.group(1)
        simple = {"n": "\n", "t": "\t", "r": "\r", "a": "\a", "b": "\b", "f": "\f", "\\": "\\", "'": "'", '"': '"'}
        if esc in simple:
            return simple[esc]
        if esc.startswith("u") and len(esc) == 5:
            try:
                return chr(int(esc[1:], 16))
            except ValueError:
                return esc
        if esc.startswith("x") and len(esc) == 3:
            try:
                return chr(int(esc[1:], 16))
            except ValueError:
                return esc
        return esc

    return re.sub(r"\\(u[0-9a-fA-F]{4}|x[0-9a-fA-F]{2}|.)", repl, text)


def _mpris_string(text: str, key: str) -> str:
    match = re.search(rf"'{re.escape(key)}': <'((?:[^'\\]|\\.)*)'>", text)
    return _gvariant_unescape(match.group(1)) if match else ""


def _mpris_string_list(text: str, key: str) -> str:
    match = re.search(rf"'{re.escape(key)}': <\[(.*?)\]>", text, re.DOTALL)
    if not match:
        return _mpris_string(text, key)
    parts = re.findall(r"'((?:[^'\\]|\\.)*)'", match.group(1))
    return ", ".join(_gvariant_unescape(part) for part in parts)


def _mpris_int(text: str, key: str) -> int:
    # Values arrive as <123> or <int64 123> depending on the player.
    match = re.search(rf"'{re.escape(key)}': <(?:int64\s*)?(-?\d+)>", text)
    return int(match.group(1)) if match else 0


def _mpris_objectpath(text: str, key: str) -> str:
    match = re.search(rf"'{re.escape(key)}': <objectpath '([^']+)'>", text)
    return match.group(1) if match else ""


# Last known-good position/length per player. Firefox reports Position=0
# and drops mpris:length right after a seek until the next play/pause
# event, and its Position only refreshes on events while playing — so we
# cache and estimate between events instead of trusting raw zeroes.
_LAST_MEDIA_CACHE: dict[str, dict] = {}


def _cache_media_position(name: str, title: str, pos_us: int, length_us: int) -> None:
    now = time.monotonic()
    _LAST_MEDIA_CACHE[name] = {
        "title": title,
        "lengthUs": int(length_us or 0),
        "rawPos": int(pos_us or 0),
        "rawAt": now,
        "posUs": int(pos_us or 0),
        "at": now,
    }


def _mpris_float(text: str, key: str) -> float:
    match = re.search(rf"'{re.escape(key)}': <(-?\d+(?:\.\d+)?)>", text)
    return float(match.group(1)) if match else 0.0


def list_mpris_names() -> list[str]:
    gdbus = shutil.which("gdbus")
    if not gdbus:
        return []
    try:
        res = subprocess.run(
            [gdbus, "call", "--session", "--dest", "org.freedesktop.DBus", "--object-path", "/org/freedesktop/DBus", "--method", "org.freedesktop.DBus.ListNames"],
            capture_output=True, text=True, timeout=5,
        )
        return [n for n in re.findall(r"'([^']+)'", res.stdout or "") if n.startswith("org.mpris.MediaPlayer2.")]
    except Exception:
        return []


def player_state(name: str) -> dict:
    base = {
        "id": name,
        "name": name,
        "title": "",
        "artist": "",
        "album": "",
        "status": "Unknown",
        "positionUs": 0,
        "lengthUs": 0,
        "rate": 0.0,
        "volume": 0.0,
        "url": "",
        "isYouTube": False,
        "trackid": "",
    }
    gdbus = shutil.which("gdbus")
    if not gdbus:
        return base
    try:
        res = subprocess.run(
            [gdbus, "call", "--session", "--dest", name, "--object-path", "/org/mpris/MediaPlayer2",
             "--method", "org.freedesktop.DBus.Properties.GetAll", "org.mpris.MediaPlayer2.Player"],
            capture_output=True, text=True, timeout=5,
        )
        if res.returncode != 0:
            base["error"] = (res.stderr or "").strip()[-200:]
            return base
        text = res.stdout or ""
        base["title"] = _mpris_string(text, "xesam:title")
        base["artist"] = _mpris_string_list(text, "xesam:artist")
        base["album"] = _mpris_string(text, "xesam:album")
        base["status"] = _mpris_string(text, "PlaybackStatus") or "Unknown"
        parsed_pos = _mpris_int(text, "Position")
        parsed_length = _mpris_int(text, "mpris:length")
        base["rate"] = _mpris_float(text, "Rate")
        base["volume"] = _mpris_float(text, "Volume")
        base["url"] = _mpris_string(text, "xesam:url")
        base["trackid"] = _mpris_objectpath(text, "mpris:trackid")

        # Length/position caching + playing-position estimation (see
        # _LAST_MEDIA_CACHE note): raw zeroes/stale values must not make
        # the phone slider vanish or jump backwards after a seek.
        now = time.monotonic()
        cache = _LAST_MEDIA_CACHE.get(name) or {}
        same_track = bool(cache.get("title")) and cache.get("title") == base["title"]
        if parsed_length > 0:
            length_us = parsed_length
        elif same_track and cache.get("lengthUs"):
            length_us = int(cache["lengthUs"])
        else:
            length_us = 0
        rate = base["rate"] if base["rate"] and base["rate"] > 0 else 1.0
        if parsed_pos > 0 and not (same_track and parsed_pos == cache.get("rawPos")):
            raw_pos, raw_at = parsed_pos, now
        elif same_track and cache.get("rawPos"):
            raw_pos, raw_at = int(cache["rawPos"]), float(cache.get("rawAt") or now)
        else:
            raw_pos, raw_at = parsed_pos, now
        if base["status"] == "Playing" and raw_pos > 0:
            pos_us = int(raw_pos + (now - raw_at) * 1_000_000 * rate)
        else:
            pos_us = raw_pos
        if length_us > 0:
            pos_us = min(pos_us, length_us)
        base["lengthUs"] = length_us
        base["positionUs"] = max(0, pos_us)
        _LAST_MEDIA_CACHE[name] = {
            "title": base["title"],
            "lengthUs": length_us,
            "rawPos": raw_pos,
            "rawAt": raw_at,
            "posUs": base["positionUs"],
            "at": now,
        }

        url_low = base["url"].lower()
        base["isYouTube"] = "youtube.com" in url_low or "youtu.be" in url_low
        return base
    except Exception as exc:  # noqa: BLE001
        base["error"] = str(exc)
        return base


def sink_volume_state() -> dict:
    wpctl = shutil.which("wpctl")
    pactl = shutil.which("pactl")
    if wpctl:
        try:
            res = subprocess.run([wpctl, "get-volume", "@DEFAULT_AUDIO_SINK@"], capture_output=True, text=True, timeout=5)
            out = res.stdout or ""
            match = re.search(r"Volume:\s*([0-9]*\.?[0-9]+)", out)
            if match:
                return {"volume": float(match.group(1)), "muted": "[MUTED]" in out.upper(), "tool": "wpctl"}
        except Exception:
            pass
    if pactl:
        try:
            vol = subprocess.run([pactl, "get-sink-volume"], capture_output=True, text=True, timeout=5)
            mute = subprocess.run([pactl, "get-sink-mute"], capture_output=True, text=True, timeout=5)
            match = re.search(r"Volume:[^/]*/\s*([0-9]+)%", vol.stdout or "")
            if match:
                return {
                    "volume": int(match.group(1)) / 100.0,
                    "muted": "yes" in (mute.stdout or "").lower(),
                    "tool": "pactl",
                }
        except Exception:
            pass
    return {"volume": -1.0, "muted": False, "tool": ""}


def set_sink_volume(volume: float) -> dict:
    percent = max(0, min(150, round(volume * 100)))
    wpctl = shutil.which("wpctl")
    pactl = shutil.which("pactl")
    try:
        if wpctl:
            res = subprocess.run([wpctl, "set-volume", "@DEFAULT_AUDIO_SINK@", f"{percent}%"], capture_output=True, timeout=5)
            return {"ok": res.returncode == 0, "tool": "wpctl", "volume": percent / 100.0}
        if pactl:
            res = subprocess.run([pactl, "set-sink-volume", "@DEFAULT_SINK@", f"{percent}%"], capture_output=True, timeout=5)
            return {"ok": res.returncode == 0, "tool": "pactl", "volume": percent / 100.0}
    except Exception as exc:  # noqa: BLE001
        return {"ok": False, "error": str(exc)}
    return {"ok": False, "error": "no wpctl/pactl"}


def set_sink_muted(muted: bool) -> dict:
    wpctl = shutil.which("wpctl")
    pactl = shutil.which("pactl")
    try:
        if wpctl:
            res = subprocess.run([wpctl, "set-mute", "@DEFAULT_AUDIO_SINK@", "1" if muted else "0"], capture_output=True, timeout=5)
            return {"ok": res.returncode == 0, "tool": "wpctl", "muted": muted}
        if pactl:
            res = subprocess.run([pactl, "set-sink-mute", "@DEFAULT_SINK@", "yes" if muted else "no"], capture_output=True, timeout=5)
            return {"ok": res.returncode == 0, "tool": "pactl", "muted": muted}
    except Exception as exc:  # noqa: BLE001
        return {"ok": False, "error": str(exc)}
    return {"ok": False, "error": "no wpctl/pactl"}


def mpv_socket_path() -> Path:
    user_raw = os.environ.get("USER", "andrew")
    user = "".join(c if c.isalnum() or c in "_.-" else "_" for c in user_raw)
    return Path(f"/tmp/mpv-socket-{user}")


def mpv_ipc(cmd: list):
    path = mpv_socket_path()
    if not path.exists():
        return False, None
    try:
        with socket.socket(socket.AF_UNIX, socket.SOCK_STREAM) as sock:
            sock.settimeout(2)
            sock.connect(str(path))
            sock.sendall((json.dumps({"command": cmd}) + "\n").encode("utf-8"))
            incoming = b""
            while b"\n" not in incoming and len(incoming) < 65536:
                chunk = sock.recv(4096)
                if not chunk:
                    break
                incoming += chunk
        data = json.loads(incoming.splitlines()[0].decode("utf-8", errors="replace"))
        return data.get("error") == "success", data.get("data")
    except Exception:
        return False, None


def mpv_ipc_player():
    ok, title = mpv_ipc(["get_property", "media-title"])
    if not ok or not title:
        ok, title = mpv_ipc(["get_property", "filename"])
        if not ok or not title:
            return None
    _, paused = mpv_ipc(["get_property", "pause"])
    _, pos = mpv_ipc(["get_property", "time-pos"])
    _, dur = mpv_ipc(["get_property", "duration"])
    _, artist = mpv_ipc(["get_property", "metadata/artist"])
    _, album = mpv_ipc(["get_property", "metadata/album"])
    _, volume = mpv_ipc(["get_property", "volume"])
    _, path = mpv_ipc(["get_property", "path"])
    try:
        position_us = int(float(pos) * 1000000) if pos is not None else 0
    except (TypeError, ValueError):
        position_us = 0
    try:
        length_us = int(float(dur) * 1000000) if dur is not None else 0
    except (TypeError, ValueError):
        length_us = 0
    try:
        player_volume = float(volume) / 100.0 if volume is not None else 0.0
    except (TypeError, ValueError):
        player_volume = 0.0
    url = str(path or "")
    url_low = url.lower()
    is_youtube = "youtube.com" in url_low or "youtu.be" in url_low
    return {
        "id": "mpv-ipc",
        "name": "PlayListPlayer (mpv IPC)",
        "title": str(title),
        "artist": str(artist or ""),
        "album": str(album or ""),
        "status": "Paused" if paused else "Playing",
        "positionUs": position_us,
        "lengthUs": length_us,
        "rate": 0.0,
        "volume": player_volume,
        "url": url,
        "isYouTube": is_youtube,
        "trackid": "",
    }


def media_state() -> dict:
    players = [player_state(name) for name in list_mpris_names()]
    mpv_player = mpv_ipc_player()
    if mpv_player is not None:
        players.append(mpv_player)
    volume = sink_volume_state()
    return {
        "ok": True,
        "players": players,
        "volume": volume["volume"],
        "muted": volume["muted"],
        "volumeTool": volume["tool"],
    }


_MONITOR_LAST_CPU = {"total": 0, "idle": 0, "time": 0.0}
_MONITOR_LAST_NET = {}
_MONITOR_LOCK = threading.Lock()


def _read_cpu_times():
    try:
        first = Path("/proc/stat").read_text(encoding="utf-8").splitlines()[0]
        parts = [int(x) for x in first.split()[1:]]
        total = sum(parts)
        idle = parts[3] + (parts[4] if len(parts) > 4 else 0)
        return total, idle
    except Exception:
        return 0, 0


def _default_iface() -> str:
    try:
        for line in Path("/proc/net/route").read_text(encoding="utf-8").splitlines()[1:]:
            fields = line.split()
            if len(fields) >= 2 and fields[1] == "00000000":
                return fields[0]
    except Exception:
        pass
    return ""


def _read_net_counters(iface: str):
    try:
        for line in Path("/proc/net/dev").read_text(encoding="utf-8").splitlines():
            parts = line.split(":", 1)
            if len(parts) == 2 and parts[0].strip() == iface:
                numbers = [int(x) for x in parts[1].split()]
                return numbers[0], numbers[8]
    except Exception:
        pass
    return 0, 0


_PCI_NAME_CACHE: dict[str, str] = {}


def _read_int_file(path: Path) -> int | None:
    try:
        return int(path.read_text(encoding="utf-8").strip())
    except Exception:
        return None


def _read_hwmon_temp(dev: Path, prefer_labels: tuple[str, ...] = ("edge", "gpu", "package")) -> float | None:
    hwmon_root = dev / "hwmon"
    if not hwmon_root.is_dir():
        return None
    fallback: float | None = None
    for input_file in sorted(hwmon_root.glob("hwmon*/temp*_input")):
        raw = _read_int_file(input_file)
        if raw is None or raw <= 0:
            continue
        temp_c = round(raw / 1000.0, 1)
        label_file = input_file.with_name(input_file.name.replace("_input", "_label"))
        label = ""
        try:
            if label_file.exists():
                label = label_file.read_text(encoding="utf-8").strip().lower()
        except Exception:
            pass
        if any(p in label for p in prefer_labels):
            return temp_c
        if fallback is None:
            fallback = temp_c
    return fallback


def _gpu_name_from_sysfs(card: Path, vendor_label: str) -> str:
    dev = card / "device"
    uevent_file = dev / "uevent"
    slot = ""
    if uevent_file.exists():
        try:
            for line in uevent_file.read_text(encoding="utf-8").splitlines():
                if line.startswith("PCI_SLOT_NAME="):
                    slot = line.split("=", 1)[1].strip()
                    break
        except Exception:
            pass
    if slot:
        if slot in _PCI_NAME_CACHE:
            return _PCI_NAME_CACHE[slot]
        lspci = shutil.which("lspci")
        if lspci:
            try:
                out = subprocess.check_output(
                    [lspci, "-s", slot],
                    text=True,
                    stderr=subprocess.DEVNULL,
                    timeout=1,
                ).strip()
                if ": " in out:
                    name = out.split(": ", 1)[1].strip()
                    # Strip trailing "(rev XX)" for cleaner UI cards
                    name = re.sub(r"\s*\(rev\s+[0-9a-fA-F]+\)\s*$", "", name)
                    _PCI_NAME_CACHE[slot] = name
                    return name
            except Exception:
                pass
    return f"{vendor_label} ({card.name})"


def _read_gpu_stats() -> list[dict]:
    gpus: list[dict] = []
    seen_nvidia = False

    # 1. NVIDIA (via nvidia-smi: discrete GPUs & laptops)
    nvidia_smi = shutil.which("nvidia-smi")
    if nvidia_smi:
        try:
            out = subprocess.check_output(
                [
                    nvidia_smi,
                    "--query-gpu=name,utilization.gpu,temperature.gpu,memory.used,memory.total",
                    "--format=csv,noheader,nounits",
                ],
                text=True,
                stderr=subprocess.DEVNULL,
                timeout=2,
            )
            for line in out.strip().splitlines():
                parts = [p.strip() for p in line.split(",")]
                if len(parts) < 5:
                    continue
                mem_used_mb = float(parts[3])
                mem_total_mb = float(parts[4])
                gpus.append({
                    "vendor": "nvidia",
                    "name": parts[0],
                    "usagePercent": round(float(parts[1]), 1),
                    "tempC": round(float(parts[2]), 1),
                    "memUsedMb": int(mem_used_mb),
                    "memTotalMb": int(mem_total_mb),
                    "memPercent": round(100.0 * mem_used_mb / mem_total_mb, 1) if mem_total_mb else 0.0,
                })
                seen_nvidia = True
        except Exception:
            pass

    # 2. All DRM cards (AMD dGPU/APU, Intel iGPU/Arc, NVIDIA nouveau fallback, other GPUs)
    try:
        for card in sorted(Path("/sys/class/drm").glob("card[0-9]*")):
            dev = card / "device"
            if not dev.is_dir():
                continue
            vendor_file = dev / "vendor"
            vendor_id = ""
            if vendor_file.exists():
                try:
                    vendor_id = vendor_file.read_text(encoding="utf-8").strip().lower()
                except Exception:
                    pass

            if vendor_id == "0x10de":
                # Skip if already reported by nvidia-smi
                if seen_nvidia:
                    continue
                temp_c = _read_hwmon_temp(dev)
                if temp_c is not None:
                    gpus.append({
                        "vendor": "nvidia",
                        "name": _gpu_name_from_sysfs(card, "NVIDIA"),
                        "usagePercent": None,
                        "tempC": temp_c,
                        "memUsedMb": None,
                        "memTotalMb": None,
                        "memPercent": None,
                    })

            elif vendor_id == "0x1002":  # AMD (discrete Radeon & integrated APU)
                busy_raw = _read_int_file(dev / "gpu_busy_percent")
                usage = round(float(busy_raw), 1) if busy_raw is not None else None

                vram_used = _read_int_file(dev / "mem_info_vram_used")
                vram_total = _read_int_file(dev / "mem_info_vram_total")
                # APU/iGPU fallback: use GTT shared memory if dedicated VRAM is absent/0
                if not vram_total:
                    vram_used = _read_int_file(dev / "mem_info_gtt_used")
                    vram_total = _read_int_file(dev / "mem_info_gtt_total")

                used_mb = vram_used // (1024 * 1024) if vram_used is not None else None
                total_mb = vram_total // (1024 * 1024) if vram_total else None
                mem_pct = round(100.0 * used_mb / total_mb, 1) if (used_mb is not None and total_mb) else None

                temp_c = _read_hwmon_temp(dev, prefer_labels=("edge", "junction", "mem", "gpu"))
                gpus.append({
                    "vendor": "amd",
                    "name": _gpu_name_from_sysfs(card, "AMD"),
                    "usagePercent": usage,
                    "tempC": temp_c,
                    "memUsedMb": used_mb,
                    "memTotalMb": total_mb,
                    "memPercent": mem_pct,
                })

            elif vendor_id == "0x8086":  # Intel (integrated UHD/Iris/Xe & discrete Arc)
                temp_c = _read_hwmon_temp(dev, prefer_labels=("gpu", "pkg", "package"))
                if temp_c is not None:
                    gpus.append({
                        "vendor": "intel",
                        "name": _gpu_name_from_sysfs(card, "Intel"),
                        "usagePercent": None,
                        "tempC": temp_c,
                        "memUsedMb": None,
                        "memTotalMb": None,
                        "memPercent": None,
                    })

            else:
                # Generic fallback for other DRM GPUs (e.g. ARM Mali/Adreno, VM)
                temp_c = _read_hwmon_temp(dev)
                busy_raw = _read_int_file(dev / "gpu_busy_percent")
                if temp_c is not None or busy_raw is not None:
                    gpus.append({
                        "vendor": vendor_id or "other",
                        "name": _gpu_name_from_sysfs(card, "GPU"),
                        "usagePercent": round(float(busy_raw), 1) if busy_raw is not None else None,
                        "tempC": temp_c,
                        "memUsedMb": None,
                        "memTotalMb": None,
                        "memPercent": None,
                    })
    except Exception:
        pass

    return gpus


def collect_monitor() -> dict:
    now = time.time()
    total, idle = _read_cpu_times()
    cpu_percent = 0.0
    with _MONITOR_LOCK:
        last = dict(_MONITOR_LAST_CPU)
        if last["total"] > 0 and total > last["total"]:
            total_delta = total - last["total"]
            idle_delta = idle - last["idle"]
            if total_delta > 0:
                cpu_percent = max(0.0, min(100.0, 100.0 * (1.0 - idle_delta / total_delta)))
        _MONITOR_LAST_CPU.update({"total": total, "idle": idle, "time": now})

    try:
        load1, load5, load15 = os.getloadavg()
    except OSError:
        load1 = load5 = load15 = 0.0

    mem_total = mem_available = swap_total = swap_free = 0
    try:
        for line in Path("/proc/meminfo").read_text(encoding="utf-8").splitlines():
            key, _, rest = line.partition(":")
            value = rest.strip().split()
            if not value:
                continue
            amount = int(value[0])
            if key == "MemTotal":
                mem_total = amount
            elif key == "MemAvailable":
                mem_available = amount
            elif key == "SwapTotal":
                swap_total = amount
            elif key == "SwapFree":
                swap_free = amount
    except Exception:
        pass
    mem_used = max(0, mem_total - mem_available)
    mem_percent = (100.0 * mem_used / mem_total) if mem_total else 0.0
    swap_used = max(0, swap_total - swap_free)
    swap_percent = (100.0 * swap_used / swap_total) if swap_total else 0.0

    try:
        usage = shutil.disk_usage(Path.home())
        disk_total, disk_used, disk_free = usage.total, usage.used, usage.free
    except OSError:
        disk_total = disk_used = disk_free = 0
    disk_percent = (100.0 * disk_used / disk_total) if disk_total else 0.0

    try:
        uptime_sec = int(float(Path("/proc/uptime").read_text(encoding="utf-8").split()[0]))
    except Exception:
        uptime_sec = 0

    process_count = 0
    try:
        process_count = sum(1 for p in Path("/proc").iterdir() if p.name.isdigit())
    except OSError:
        pass

    temps = []
    try:
        for zone in sorted(Path("/sys/class/thermal").glob("thermal_zone*")):
            try:
                raw = int((zone / "temp").read_text(encoding="utf-8").strip())
                label = (zone / "type").read_text(encoding="utf-8").strip() if (zone / "type").exists() else zone.name
                temps.append({"name": label, "celsius": round(raw / 1000.0, 1)})
            except Exception:
                continue
        for hwmon in sorted(Path("/sys/class/hwmon").glob("hwmon*")):
            chip = (hwmon / "name").read_text(encoding="utf-8").strip() if (hwmon / "name").exists() else hwmon.name
            for input_file in sorted(hwmon.glob("temp*_input")):
                try:
                    raw = int(input_file.read_text(encoding="utf-8").strip())
                    label_file = input_file.with_name(input_file.name.replace("_input", "_label"))
                    label = label_file.read_text(encoding="utf-8").strip() if label_file.exists() else input_file.stem
                    temps.append({"name": f"{chip}: {label}", "celsius": round(raw / 1000.0, 1)})
                except Exception:
                    continue
    except Exception:
        pass

    iface = _default_iface()
    rx_bps = tx_bps = 0.0
    if iface:
        rx_total, tx_total = _read_net_counters(iface)
        with _MONITOR_LOCK:
            last_net = _MONITOR_LAST_NET.get(iface)
            if last_net and now > last_net["time"]:
                elapsed = now - last_net["time"]
                rx_bps = max(0.0, (rx_total - last_net["rx"]) / elapsed)
                tx_bps = max(0.0, (tx_total - last_net["tx"]) / elapsed)
            _MONITOR_LAST_NET[iface] = {"rx": rx_total, "tx": tx_total, "time": now}

    return {
        "ok": True,
        "time": int(now),
        "cpuPercent": round(cpu_percent, 1),
        "load1": round(load1, 2),
        "load5": round(load5, 2),
        "load15": round(load15, 2),
        "memPercent": round(mem_percent, 1),
        "memTotalKb": mem_total,
        "memUsedKb": mem_used,
        "swapPercent": round(swap_percent, 1),
        "diskPercent": round(disk_percent, 1),
        "diskTotal": disk_total,
        "diskUsed": disk_used,
        "diskFree": disk_free,
        "uptimeSec": uptime_sec,
        "processCount": process_count,
        "temps": temps[:16],
        "gpus": _read_gpu_stats(),
        "netIface": iface,
        "netRxBps": int(rx_bps),
        "netTxBps": int(tx_bps),
    }


TERMINAL_SESSIONS: dict[str, dict] = {}
TERMINAL_LOCK = threading.Lock()
TERMINAL_BUFFER_LIMIT = 200000
_ANSI_RE = re.compile(r"\x1b\[[0-9;?]*[ -/]*[@-~]|\x1b\][^\x07\x1b]*(\x07|\x1b\\)|\x1b[@-_]|\x9b\[[0-9;?]*[ -/]*[@-~]")


def _clean_terminal_text(raw: bytes) -> str:
    text = raw.decode("utf-8", errors="replace")
    text = _ANSI_RE.sub("", text)
    text = text.replace("\r\n", "\n")
    return text.replace("\r", "")


def _set_winsize(fd: int, cols: int, rows: int) -> None:
    cols = max(20, min(300, int(cols or 100)))
    rows = max(5, min(200, int(rows or 30)))
    try:
        fcntl.ioctl(fd, termios.TIOCSWINSZ, struct.pack("HHHH", rows, cols, 0, 0))
    except OSError:
        pass


def _terminal_reader(session: dict) -> None:
    fd = session["masterFd"]
    while True:
        try:
            chunk = os.read(fd, 4096)
        except OSError:
            break
        if not chunk:
            break
        with session["lock"]:
            session["buffer"].extend(chunk)
            excess = len(session["buffer"]) - TERMINAL_BUFFER_LIMIT
            if excess > 0:
                del session["buffer"][:excess]
                session["dropped"] += excess
            session["lock"].notify_all()
    with session["lock"]:
        session["alive"] = False
        session["lock"].notify_all()


def create_terminal_session(cols: int = 100, rows: int = 30) -> dict:
    shell = os.environ.get("SHELL") or shutil.which("zsh") or shutil.which("bash") or "/bin/sh"
    master_fd, slave_fd = pty.openpty()
    _set_winsize(slave_fd, cols, rows)
    env = dict(os.environ)
    env["TERM"] = "xterm-256color"
    args = [shell]
    if Path(shell).name in ("bash", "zsh", "sh", "dash"):
        args.append("-i")
    proc = subprocess.Popen(
        args,
        stdin=slave_fd,
        stdout=slave_fd,
        stderr=slave_fd,
        cwd=str(Path.home()),
        env=env,
        close_fds=True,
        start_new_session=True,
    )
    os.close(slave_fd)
    session_id = uuid.uuid4().hex[:16]
    session = {
        "id": session_id,
        "proc": proc,
        "masterFd": master_fd,
        "buffer": bytearray(),
        "dropped": 0,
        "lock": threading.Condition(threading.RLock()),
        "alive": True,
        "createdAt": int(time.time()),
        "shell": shell,
        "pid": proc.pid,
    }
    thread = threading.Thread(target=_terminal_reader, args=(session,), daemon=True)
    thread.start()
    session["thread"] = thread
    with TERMINAL_LOCK:
        TERMINAL_SESSIONS[session_id] = session
    return session


def terminal_public(session: dict) -> dict:
    alive = bool(session["alive"] and session["proc"].poll() is None)
    return {
        "id": session["id"],
        "alive": alive,
        "createdAt": session["createdAt"],
        "shell": session["shell"],
        "pid": session["pid"],
    }


def get_terminal_session(session_id: str):
    with TERMINAL_LOCK:
        return TERMINAL_SESSIONS.get(session_id)


def list_terminal_sessions() -> list[dict]:
    with TERMINAL_LOCK:
        sessions = list(TERMINAL_SESSIONS.values())
    return [terminal_public(s) for s in sessions]


def read_terminal_output(session: dict, after: int, wait_sec: float = 0.0) -> dict:
    wait_sec = max(0.0, min(30.0, wait_sec or 0.0))
    if wait_sec > 0:
        deadline = time.monotonic() + wait_sec
        while True:
            with session["lock"]:
                current = session["dropped"] + len(session["buffer"])
                alive_now = bool(session["alive"])
            if current > after or not alive_now:
                break
            remaining = deadline - time.monotonic()
            if remaining <= 0:
                break
            with session["lock"]:
                session["lock"].wait(timeout=remaining)
    if session["proc"].poll() is not None:
        session["alive"] = False
    with session["lock"]:
        dropped = session["dropped"]
        buffer = bytes(session["buffer"])
    reset = after < dropped
    start = max(0, dropped if reset else after - dropped) if not reset else 0
    # after is an absolute cursor (dropped + offset into the retained buffer)
    if reset:
        raw = buffer
    else:
        raw = buffer[start:] if start <= len(buffer) else b""
    return {
        "output": _clean_terminal_text(raw),
        "cursor": dropped + len(buffer),
        "base": dropped,
        "reset": reset,
        "alive": bool(session["alive"]),
    }


def write_terminal_input(session: dict, data: str) -> bool:
    try:
        os.write(session["masterFd"], data.encode("utf-8", errors="replace"))
        return True
    except OSError:
        session["alive"] = False
        return False


def close_terminal_session(session_id: str) -> bool:
    with TERMINAL_LOCK:
        session = TERMINAL_SESSIONS.pop(session_id, None)
    if session is None:
        return False
    proc = session["proc"]
    try:
        if proc.poll() is None:
            proc.terminate()
            try:
                proc.wait(timeout=2)
            except subprocess.TimeoutExpired:
                proc.kill()
    except Exception:
        pass
    try:
        os.close(session["masterFd"])
    except OSError:
        pass
    session["alive"] = False
    return True


def primary_ip() -> str:
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
            sock.connect(("8.8.8.8", 80))
            return sock.getsockname()[0]
    except OSError:
        return socket.gethostbyname(socket.gethostname())


def broadcast_targets() -> set[str]:
    targets = {"255.255.255.255"}
    ip = primary_ip()
    parts = ip.split(".")
    if len(parts) == 4:
        targets.add(".".join(parts[:3] + ["255"]))
    return targets


def beacon_loop(port: int) -> None:
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
    while True:
        # Rebuilt every cycle so nick/platform changes (TUI restart) apply
        # without killing this thread.
        payload = json.dumps(
            {
                "app": "andrewbridge",
                "name": SERVER_NICK,
                "nick": SERVER_NICK,
                "hostname": socket.gethostname(),
                "port": port,
                "version": VERSION,
                "platform": PLATFORM,
            }
        ).encode("utf-8")
        for target in broadcast_targets():
            try:
                sock.sendto(payload, (target, BEACON_PORT))
            except OSError:
                pass
        time.sleep(2)


def safe_path(root: Path, rel: str) -> Path:
    root = root.resolve()
    rel = (rel or "").strip().lstrip("/")
    if rel in ("", "."):
        return root
    candidate = (root / rel).resolve()
    if candidate != root and root not in candidate.parents:
        raise ValueError("path outside shared folder")
    return candidate


def list_entries(root: Path, rel: str) -> list[dict]:
    base = safe_path(root, rel)
    if not base.exists():
        return []
    if not base.is_dir():
        raise ValueError("not a directory")
    rel_clean = (rel or "").strip().lstrip("/")
    entries = []
    for child in sorted(base.iterdir(), key=lambda p: (not p.is_dir(), p.name.lower())):
        try:
            stat = child.stat()
        except OSError:
            continue
        child_rel = f"{rel_clean}/{child.name}" if rel_clean else child.name
        entries.append(
            {
                "name": child.name,
                "path": child_rel,
                "isDir": child.is_dir(),
                "size": 0 if child.is_dir() else stat.st_size,
                "modified": int(stat.st_mtime),
                "duration": video_duration(child) if child.is_file() else 0,
            }
        )
    return entries


def count_files(root: Path) -> int:
    if not root.exists():
        return 0
    return sum(1 for p in root.rglob("*") if p.is_file())


def source_root(source: str) -> Path:
    return {
        "apks": APK_DIR,
        "shared": SHARE_DIR,
        "inbox": INBOX_DIR,
    }.get(source, SHARE_DIR)


_DURATION_CACHE: dict = {}


def video_duration(path: Path) -> int:
    if path.suffix.lower() not in VIDEO_EXTENSIONS:
        return 0
    try:
        stat = path.stat()
        key = (str(path), stat.st_mtime_ns, stat.st_size)
    except OSError:
        return 0
    if key in _DURATION_CACHE:
        return _DURATION_CACHE[key]
    duration = 0
    ffprobe = shutil.which("ffprobe")
    if ffprobe:
        try:
            res = subprocess.run(
                [ffprobe, "-v", "error", "-show_entries", "format=duration", "-of", "default=noprint_wrappers=1:nokey=1", str(path)],
                capture_output=True,
                text=True,
                timeout=5,
            )
            if res.returncode == 0:
                duration = int(float((res.stdout or "").strip() or 0))
        except Exception:
            duration = 0
    _DURATION_CACHE[key] = duration
    return duration


def make_thumbnail(path: Path):
    try:
        stat = path.stat()
    except OSError:
        return None
    key_source = f"{path}|{stat.st_mtime_ns}|{stat.st_size}"
    dest = THUMB_CACHE / (hashlib.sha1(key_source.encode("utf-8")).hexdigest() + ".jpg")
    if dest.exists() and dest.stat().st_size > 0:
        return dest
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        return None
    try:
        THUMB_CACHE.mkdir(parents=True, exist_ok=True)
        tmp = dest.with_suffix(".tmp.jpg")
        cmd = [ffmpeg, "-y"]
        if path.suffix.lower() in VIDEO_EXTENSIONS:
            cmd += ["-ss", "0.5"]
        cmd += [
            "-i", str(path),
            "-frames:v", "1",
            "-vf", "scale='min(480,iw)':-2",
            "-q:v", "3",
            str(tmp),
        ]
        res = subprocess.run(cmd, capture_output=True, timeout=20)
        if res.returncode != 0 or not tmp.exists() or tmp.stat().st_size == 0:
            try:
                tmp.unlink(missing_ok=True)
            except OSError:
                pass
            return None
        tmp.replace(dest)
        return dest
    except Exception:
        return None




# --- Virtual input devices (mouse / keyboard / gamepad) via /dev/uinput ---

_EV_SYN = 0
_EV_KEY = 1
_EV_REL = 2
_EV_ABS = 3
_EV_FF = 0x15
_EV_UINPUT = 0x0101
_UI_FF_UPLOAD = 1
_UI_FF_ERASE = 2
_FF_RUMBLE = 0x50
_SYN_REPORT = 0
_REL_X = 0
_REL_Y = 1
_REL_WHEEL = 8
_ABS_X = 0
_ABS_Y = 1
_ABS_Z = 2
_ABS_RX = 3
_ABS_RY = 4
_ABS_RZ = 5
_BTN_LEFT = 0x110
_BTN_RIGHT = 0x111
_BTN_MIDDLE = 0x112
_BTN_SOUTH = 0x130
_BTN_EAST = 0x131
_BTN_NORTH = 0x133
_BTN_WEST = 0x134
# Xbox (xpad) convention: the left face button reports BTN_X (= BTN_NORTH, 0x133)
# and the top one BTN_Y (= BTN_WEST, 0x134). Engines/SDL index buttons in
# evdev code order, so index 2 must be X and 3 must be Y or they swap.
_BTN_X = 0x133
_BTN_Y = 0x134
_BTN_TL = 0x136
_BTN_TR = 0x137
_BTN_TL2 = 0x138
_BTN_TR2 = 0x139
_BTN_SELECT = 0x13A
_BTN_START = 0x13B
_BTN_MODE = 0x13C
_BTN_THUMBL = 0x13D
_BTN_THUMBR = 0x13E
_BTN_DPAD_UP = 0x220
_BTN_DPAD_DOWN = 0x221
_BTN_DPAD_LEFT = 0x222
_BTN_DPAD_RIGHT = 0x223


class _InputId(ctypes.Structure):
    _fields_ = [("bustype", ctypes.c_ushort), ("vendor", ctypes.c_ushort),
                ("product", ctypes.c_ushort), ("version", ctypes.c_ushort)]


class _UinputSetup(ctypes.Structure):
    _fields_ = [("id", _InputId), ("name", ctypes.c_char * 80), ("ff_effects_max", ctypes.c_uint32)]


class _UinputAbsSetup(ctypes.Structure):
    _fields_ = [("code", ctypes.c_ushort), ("padding", ctypes.c_ushort),
                ("value", ctypes.c_int32), ("minimum", ctypes.c_int32), ("maximum", ctypes.c_int32),
                ("fuzz", ctypes.c_int32), ("flat", ctypes.c_int32), ("resolution", ctypes.c_int32)]


class _FfEnvelope(ctypes.Structure):
    _fields_ = [("attack_length", ctypes.c_ushort), ("attack_level", ctypes.c_ushort),
                ("fade_length", ctypes.c_ushort), ("fade_level", ctypes.c_ushort)]


class _FfPeriodic(ctypes.Structure):
    _fields_ = [("waveform", ctypes.c_ushort), ("period", ctypes.c_ushort),
                ("magnitude", ctypes.c_int16), ("offset", ctypes.c_int16), ("phase", ctypes.c_ushort),
                ("envelope", _FfEnvelope), ("custom_len", ctypes.c_uint32), ("custom_data", ctypes.c_void_p)]


class _FfRumble(ctypes.Structure):
    _fields_ = [("strong_magnitude", ctypes.c_ushort), ("weak_magnitude", ctypes.c_ushort)]


class _FfCondition(ctypes.Structure):
    _fields_ = [("right_saturation", ctypes.c_ushort), ("left_saturation", ctypes.c_ushort),
                ("right_coeff", ctypes.c_int16), ("left_coeff", ctypes.c_int16),
                ("deadband", ctypes.c_ushort), ("center", ctypes.c_int16)]


class _FfConstant(ctypes.Structure):
    _fields_ = [("level", ctypes.c_int16), ("envelope", _FfEnvelope)]


class _FfRamp(ctypes.Structure):
    _fields_ = [("start_level", ctypes.c_int16), ("end_level", ctypes.c_int16),
                ("envelope", _FfEnvelope)]


class _FfUnion(ctypes.Union):
    _fields_ = [("rumble", _FfRumble), ("periodic", _FfPeriodic), ("condition", _FfCondition * 2),
                ("constant", _FfConstant), ("ramp", _FfRamp), ("level", ctypes.c_int16)]


class _FfTrigger(ctypes.Structure):
    _fields_ = [("button", ctypes.c_ushort), ("interval", ctypes.c_ushort)]


class _FfReplay(ctypes.Structure):
    _fields_ = [("length", ctypes.c_ushort), ("delay", ctypes.c_ushort)]


class _FfEffect(ctypes.Structure):
    _fields_ = [("type", ctypes.c_ushort), ("id", ctypes.c_int16), ("direction", ctypes.c_ushort),
                ("trigger", _FfTrigger), ("replay", _FfReplay), ("u", _FfUnion)]


class _UinputFfUpload(ctypes.Structure):
    _fields_ = [("request_id", ctypes.c_uint32), ("retval", ctypes.c_int32),
                ("effect", _FfEffect), ("old", _FfEffect)]


class _UinputFfErase(ctypes.Structure):
    _fields_ = [("request_id", ctypes.c_uint32), ("retval", ctypes.c_int32), ("effect_id", ctypes.c_uint32)]


class _InputEvent(ctypes.Structure):
    _fields_ = [("sec", ctypes.c_long), ("usec", ctypes.c_long),
                ("type", ctypes.c_ushort), ("code", ctypes.c_ushort), ("value", ctypes.c_int32)]


try:
    _LIBC = ctypes.CDLL("libc.so.6", use_errno=True) if PLATFORM == "linux" else None
except OSError:
    _LIBC = None
if _LIBC is not None:
    _LIBC.ioctl.argtypes = [ctypes.c_int, ctypes.c_ulong, ctypes.c_void_p]
    _LIBC.ioctl.restype = ctypes.c_int


def _iow(type_char: str, nr: int, size: int) -> int:
    return (1 << 30) | (size << 16) | (ord(type_char) << 8) | nr


def _ioctl(fd: int, request: int, arg=None) -> None:
    ptr = ctypes.cast(arg, ctypes.c_void_p) if arg is not None else None
    res = _LIBC.ioctl(fd, request, ptr)
    if res < 0:
        err = ctypes.get_errno()
        raise OSError(err, f"ioctl 0x{request:x} failed: {os.strerror(err)}")


def _create_uinput(name: str, keys=(), rels=(), abss=None, ffbits=(), ff_max: int = 0, extra_evbits=()) -> int:
    abss = abss or {}
    fd = os.open("/dev/uinput", os.O_RDWR | os.O_NONBLOCK)
    try:
        # UI_SET_*_BIT ioctls take the bit value itself, not a pointer
        # (values are small ints passed in the pointer-sized argument).
        for evbit in (_EV_KEY, _EV_REL, _EV_ABS, *extra_evbits):
            _ioctl(fd, _iow("U", 100, ctypes.sizeof(ctypes.c_int)), ctypes.c_void_p(evbit))
        for code in keys:
            _ioctl(fd, _iow("U", 101, ctypes.sizeof(ctypes.c_int)), ctypes.c_void_p(code))
        for code in rels:
            _ioctl(fd, _iow("U", 102, ctypes.sizeof(ctypes.c_int)), ctypes.c_void_p(code))
        for code in ffbits:
            _ioctl(fd, _iow("U", 107, ctypes.sizeof(ctypes.c_int)), ctypes.c_void_p(code))
        for code, bounds in abss.items():
            _ioctl(fd, _iow("U", 103, ctypes.sizeof(ctypes.c_int)), ctypes.c_void_p(code))
            setup = _UinputAbsSetup()
            setup.code = code
            setup.minimum = bounds[0]
            setup.maximum = bounds[1]
            _ioctl(fd, _iow("U", 4, ctypes.sizeof(setup)), ctypes.byref(setup))
        setup = _UinputSetup()
        setup.id.bustype = 0x06
        setup.id.vendor = 0x1234
        setup.id.product = 0x5678
        setup.id.version = 1
        setup.ff_effects_max = int(ff_max or 0)
        # Assign, do not memmove into setup.name: attribute access on a
        # c_char array returns a copy, so memmove would miss the field
        # and leave an empty name (kernel rejects it with EINVAL).
        setup.name = name.encode("utf-8")[:79]
        _ioctl(fd, _iow("U", 3, ctypes.sizeof(setup)), ctypes.byref(setup))
        _ioctl(fd, (ord("U") << 8) | 1)
        return fd
    except Exception:
        os.close(fd)
        raise


def _write_input_events(fd: int, events) -> None:
    blob = b"".join(bytes(_InputEvent(0, 0, etype, code, value)) for etype, code, value in events)
    os.write(fd, blob)


_VIRTUAL_DEVICES: dict[str, int] = {}
_VIRTUAL_LOCK = threading.Lock()


GAMEPAD_EFFECTS: dict[int, dict] = {}
GAMEPAD_EFFECTS_LOCK = threading.Lock()
RUMBLE_EVENTS: list[dict] = []
RUMBLE_SEQ = 0
RUMBLE_LOCK = threading.Condition(threading.RLock())
_GAMEPAD_READER_STARTED = False


def _iowr(type_char: str, nr: int, size: int) -> int:
    return (3 << 30) | (size << 16) | (ord(type_char) << 8) | nr


_RUMBLE_INFO_KEYS = ("effectType", "waveform", "periodMs", "magnitude", "offset", "phase",
                     "level", "startLevel", "endLevel", "attackMs", "attackLevel",
                     "fadeMs", "fadeLevel", "delayMs", "direction")


def _emit_rumble(strong: int, weak: int, duration_ms: int, action: str = "start", effect_id: int = -1,
                 effect_info: dict | None = None) -> None:
    global RUMBLE_SEQ
    with RUMBLE_LOCK:
        RUMBLE_SEQ += 1
        event = {
            "seq": RUMBLE_SEQ,
            "time": int(time.time()),
            "strong": int(max(0, min(65535, strong))),
            "weak": int(max(0, min(65535, weak))),
            "durationMs": int(max(0, min(5000, duration_ms))),
            "action": action,
            "effect": int(effect_id),
        }
        if effect_info:
            for key in _RUMBLE_INFO_KEYS:
                if key in effect_info:
                    event[key] = int(effect_info[key])
        RUMBLE_EVENTS.append(event)
        if len(RUMBLE_EVENTS) > 100:
            del RUMBLE_EVENTS[: len(RUMBLE_EVENTS) - 100]
        RUMBLE_LOCK.notify_all()


def _ff_playback_duration_ms(play_count: int, replay_length_ms: int) -> int:
    # EV_FF value is the playback count, not milliseconds; one iteration
    # lasts the effect's replay.length. Unknown length (0) means the effect
    # runs until an explicit stop event.
    if replay_length_ms > 0 and play_count > 0:
        return replay_length_ms * play_count
    return 0


def list_rumble_events(after: int, wait_sec: float = 0.0) -> dict:
    wait_sec = max(0.0, min(30.0, wait_sec or 0.0))
    deadline = time.monotonic() + wait_sec
    with RUMBLE_LOCK:
        while wait_sec > 0 and not any(e["seq"] > after for e in RUMBLE_EVENTS):
            remaining = deadline - time.monotonic()
            if remaining <= 0:
                break
            RUMBLE_LOCK.wait(timeout=remaining)
        return {"events": [dict(e) for e in RUMBLE_EVENTS if e["seq"] > after], "seq": RUMBLE_SEQ}


def _effect_info_from_ff(effect) -> dict:
    # Everything the phone needs to rebuild the effect faithfully instead of
    # guessing from strong/weak alone (waveform, envelope, ramp, delay...).
    info = {
        "effectType": int(effect.type),
        "strong": 0,
        "weak": 0,
        "length": int(effect.replay.length),
        "delayMs": int(effect.replay.delay),
        "direction": int(effect.direction),
        "waveform": 0,
        "periodMs": 0,
        "magnitude": 0,
        "offset": 0,
        "phase": 0,
        "level": 0,
        "startLevel": 0,
        "endLevel": 0,
        "attackMs": 0,
        "attackLevel": 0,
        "fadeMs": 0,
        "fadeLevel": 0,
    }
    if effect.type == _FF_RUMBLE:
        info["strong"] = int(effect.u.rumble.strong_magnitude)
        info["weak"] = int(effect.u.rumble.weak_magnitude)
    elif effect.type == 0x51:  # FF_PERIODIC
        periodic = effect.u.periodic
        info["strong"] = abs(int(periodic.magnitude))
        info["weak"] = info["strong"] // 2
        info["waveform"] = int(periodic.waveform)
        info["periodMs"] = int(periodic.period)
        info["magnitude"] = int(periodic.magnitude)
        info["offset"] = int(periodic.offset)
        info["phase"] = int(periodic.phase)
        env = periodic.envelope
        info["attackMs"] = int(env.attack_length)
        info["attackLevel"] = int(env.attack_level)
        info["fadeMs"] = int(env.fade_length)
        info["fadeLevel"] = int(env.fade_level)
    elif effect.type == 0x52:  # FF_CONSTANT
        constant = effect.u.constant
        info["strong"] = abs(int(constant.level))
        info["weak"] = info["strong"] // 2
        info["level"] = int(constant.level)
        env = constant.envelope
        info["attackMs"] = int(env.attack_length)
        info["attackLevel"] = int(env.attack_level)
        info["fadeMs"] = int(env.fade_length)
        info["fadeLevel"] = int(env.fade_level)
    elif effect.type == 0x53:  # FF_RAMP
        ramp = effect.u.ramp
        info["strong"] = max(abs(int(ramp.start_level)), abs(int(ramp.end_level)))
        info["weak"] = info["strong"] // 2
        info["startLevel"] = int(ramp.start_level)
        info["endLevel"] = int(ramp.end_level)
        env = ramp.envelope
        info["attackMs"] = int(env.attack_length)
        info["attackLevel"] = int(env.attack_level)
        info["fadeMs"] = int(env.fade_length)
        info["fadeLevel"] = int(env.fade_level)
    return info


def _handle_ff_upload(fd: int, request_id: int) -> None:
    upload = _UinputFfUpload()
    upload.request_id = request_id
    try:
        _ioctl(fd, _iowr("U", 200, ctypes.sizeof(upload)), ctypes.byref(upload))
        effect = upload.effect
        info = _effect_info_from_ff(effect)
        with GAMEPAD_EFFECTS_LOCK:
            GAMEPAD_EFFECTS[int(effect.id)] = info
        upload.retval = 0
    except Exception:
        upload.retval = -1
    try:
        _ioctl(fd, _iow("U", 201, ctypes.sizeof(upload)), ctypes.byref(upload))
    except Exception:
        pass


def _handle_ff_erase(fd: int, request_id: int) -> None:
    erase = _UinputFfErase()
    erase.request_id = request_id
    try:
        _ioctl(fd, _iowr("U", 202, ctypes.sizeof(erase)), ctypes.byref(erase))
        with GAMEPAD_EFFECTS_LOCK:
            erased = GAMEPAD_EFFECTS.pop(int(erase.effect_id), None)
        if erased is not None:
            _emit_rumble(0, 0, 0, "stop", int(erase.effect_id))
        erase.retval = 0
    except Exception:
        erase.retval = -1
    try:
        _ioctl(fd, _iow("U", 203, ctypes.sizeof(erase)), ctypes.byref(erase))
    except Exception:
        pass


def _gamepad_ff_reader(fd: int) -> None:
    buffer = b""
    event_size = ctypes.sizeof(_InputEvent)
    while True:
        try:
            readable, _, _ = select.select([fd], [], [], 1)
        except (OSError, ValueError):
            break
        if not readable:
            continue
        try:
            chunk = os.read(fd, 4096)
        except BlockingIOError:
            continue
        except OSError:
            break
        if not chunk:
            break
        buffer += chunk
        while len(buffer) >= event_size:
            raw, buffer = buffer[:event_size], buffer[event_size:]
            event = _InputEvent.from_buffer_copy(raw)
            try:
                if event.type == _EV_UINPUT and event.code == _UI_FF_UPLOAD:
                    _handle_ff_upload(fd, int(event.value))
                elif event.type == _EV_UINPUT and event.code == _UI_FF_ERASE:
                    _handle_ff_erase(fd, int(event.value))
                elif event.type == _EV_FF:
                    if event.value == 0:
                        _emit_rumble(0, 0, 0, "stop", int(event.code))
                    else:
                        with GAMEPAD_EFFECTS_LOCK:
                            known = dict(GAMEPAD_EFFECTS.get(int(event.code), {}))
                        duration = _ff_playback_duration_ms(int(event.value), int(known.get("length", 0)))
                        _emit_rumble(int(known.get("strong", 32768)), int(known.get("weak", 16384)), duration, "start", int(event.code), known)
            except Exception:
                pass


def _virtual_device(kind: str) -> int:
    with _VIRTUAL_LOCK:
        existing = _VIRTUAL_DEVICES.get(kind)
        if existing is not None:
            return existing
        if kind == "mouse":
            fd = _create_uinput(
                "AndrewBridge Mouse",
                keys=[_BTN_LEFT, _BTN_RIGHT, _BTN_MIDDLE],
                rels=[_REL_X, _REL_Y, _REL_WHEEL],
            )
        elif kind == "gamepad":
            fd = _create_uinput(
                "AndrewBridge Gamepad",
                keys=[_BTN_SOUTH, _BTN_EAST, _BTN_WEST, _BTN_NORTH, _BTN_TL, _BTN_TR,
                      _BTN_TL2, _BTN_TR2, _BTN_SELECT, _BTN_START, _BTN_MODE, _BTN_THUMBL, _BTN_THUMBR,
                      _BTN_DPAD_UP, _BTN_DPAD_DOWN, _BTN_DPAD_LEFT, _BTN_DPAD_RIGHT],
                abss={_ABS_X: (-32768, 32767), _ABS_Y: (-32768, 32767), _ABS_RX: (-32768, 32767),
                      _ABS_RY: (-32768, 32767), _ABS_Z: (-32768, 32767), _ABS_RZ: (-32768, 32767)},
                ffbits=[_FF_RUMBLE],
                ff_max=16,
                extra_evbits=[_EV_FF],
            )
        elif kind == "keyboard":
            fd = _create_uinput(
                "AndrewBridge Keyboard",
                keys=sorted(set(_KEYCODE_MAP.values())),
            )
        else:
            raise ValueError(f"unknown virtual device {kind}")
        _VIRTUAL_DEVICES[kind] = fd
        if kind == "gamepad" and not _GAMEPAD_READER_STARTED:
            globals()["_GAMEPAD_READER_STARTED"] = True
            threading.Thread(target=_gamepad_ff_reader, args=(fd,), daemon=True).start()
        return fd


_MOUSE_BUTTON_CODES = {"left": _BTN_LEFT, "right": _BTN_RIGHT, "middle": _BTN_MIDDLE}


def virtual_mouse_move(dx: int, dy: int, smooth_ms: int = 0) -> None:
    fd = _virtual_device("mouse")
    dx = int(dx); dy = int(dy)
    if not dx and not dy:
        return
    if smooth_ms <= 0:
        steps_n = 1
    else:
        steps_n = max(1, min(20, smooth_ms // 10))
    for i in range(steps_n):
        # spread remainder to last steps
        step_dx = dx // steps_n + (1 if i < (dx % steps_n) else 0) if dx >= 0 else -((-dx) // steps_n + (1 if i < ((-dx) % steps_n) else 0))
        step_dy = dy // steps_n + (1 if i < (dy % steps_n) else 0) if dy >= 0 else -((-dy) // steps_n + (1 if i < ((-dy) % steps_n) else 0))
        events = []
        if step_dx:
            events.append((_EV_REL, _REL_X, int(step_dx)))
        if step_dy:
            events.append((_EV_REL, _REL_Y, int(step_dy)))
        if events:
            events.append((_EV_SYN, _SYN_REPORT, 0))
            _write_input_events(fd, events)
        if i < steps_n - 1 and smooth_ms > 0:
            time.sleep(smooth_ms / steps_n / 1000.0)


def virtual_mouse_button(button: str, pressed: bool) -> None:
    code = _MOUSE_BUTTON_CODES.get(button, _BTN_LEFT)
    fd = _virtual_device("mouse")
    _write_input_events(fd, [(_EV_KEY, code, 1 if pressed else 0), (_EV_SYN, _SYN_REPORT, 0)])


def virtual_mouse_click(button: str = "left", count: int = 1) -> None:
    for _ in range(max(1, min(2, count))):
        virtual_mouse_button(button, True)
        virtual_mouse_button(button, False)


def virtual_mouse_scroll(steps: int) -> None:
    if not steps:
        return
    fd = _virtual_device("mouse")
    _write_input_events(fd, [(_EV_REL, _REL_WHEEL, int(steps)), (_EV_SYN, _SYN_REPORT, 0)])


_KEY_NAME_MAP = {
    "enter": "Return", "return": "Return", "esc": "Escape", "escape": "Escape",
    "tab": "Tab", "backspace": "BackSpace", "space": "space",
    "up": "Up", "down": "Down", "left": "Left", "right": "Right",
    "home": "Home", "end": "End", "pageup": "Prior", "pagedown": "Next",
    "delete": "Delete", "insert": "Insert",
}
for _i in range(1, 13):
    _KEY_NAME_MAP[f"f{_i}"] = f"F{_i}"

_MODIFIER_MAP = {"ctrl": "ctrl", "control": "ctrl", "alt": "alt", "shift": "shift",
                "win": "logo", "meta": "logo", "logo": "logo", "super": "logo", "altgr": "altgr"}

# --- uinput keyboard (reliable hold across requests) --------------------------
# Linux evdev keycodes for keys exposed in UI.
_KEYCODE_MAP = {
    "esc": 1, "escape": 1, "1": 2, "2": 3, "3": 4, "4": 5, "5": 6, "6": 7, "7": 8, "8": 9, "9": 10, "0": 11,
    "minus": 12, "-": 12, "equal": 13, "=": 13, "backspace": 14, "tab": 15,
    "q": 16, "w": 17, "e": 18, "r": 19, "t": 20, "y": 21, "u": 22, "i": 23, "o": 24, "p": 25,
    "leftbrace": 26, "[": 26, "rightbrace": 27, "]": 27, "enter": 28, "return": 28,
    "control_l": 29, "ctrl": 29, "control": 29,
    "a": 30, "s": 31, "d": 32, "f": 33, "g": 34, "h": 35, "j": 36, "k": 37, "l": 38,
    "semicolon": 39, ";": 39, "apostrophe": 40, "'": 40, "grave": 41, "`": 41,
    "shift_l": 42, "shift": 42,
    "backslash": 43, "\\": 43,
    "z": 44, "x": 45, "c": 46, "v": 47, "b": 48, "n": 49, "m": 50,
    "comma": 51, ",": 51, "dot": 52, ".": 52, "period": 52, "slash": 53, "/": 53,
    "shift_r": 54,
    "kpasterisk": 55,
    "alt_l": 56, "alt": 56,
    "space": 57, " ": 57,
    "capslock": 58,
    "f1": 59, "f2": 60, "f3": 61, "f4": 62, "f5": 63, "f6": 64, "f7": 65, "f8": 66, "f9": 67, "f10": 68,
    "f11": 87, "f12": 88,
    "up": 103, "left": 105, "right": 106, "down": 108,
    "pageup": 104, "prior": 104, "pagedown": 109, "next": 109,
    "home": 102, "end": 107, "insert": 110, "delete": 111,
    "super_l": 125, "super": 125, "meta_l": 125, "logo": 125, "win": 125,
    "super_r": 126,
}


def type_text_with_wtype(text: str) -> dict:
    wtype = shutil.which("wtype")
    if not wtype:
        return {"ok": False, "error": "wtype not installed"}
    try:
        res = subprocess.run([wtype, "-"], input=text.encode("utf-8"), capture_output=True, timeout=20)
        return {"ok": res.returncode == 0, "tool": "wtype",
                "error": (res.stderr or b"").decode("utf-8", errors="replace").strip()[-200:]}
    except Exception as exc:  # noqa: BLE001
        return {"ok": False, "error": str(exc)}


def _uinput_keycode(key: str) -> int | None:
    raw = str(key).strip().lower()
    # normalize common names
    aliases = {
        "return": "enter", "escape": "esc", "backspace": "backspace",
        "page_up": "pageup", "page_down": "pagedown",
        "arrowup": "up", "arrowdown": "down", "arrowleft": "left", "arrowright": "right",
        "control_l": "control_l", "control_r": "control_l", "ctrl_l": "control_l",
        "alt_l": "alt_l", "alt_r": "alt_l",
        "shift_l": "shift_l", "shift_r": "shift_l",
        "super_l": "super_l", "meta": "super_l", "win": "super_l", "logo": "super_l",
    }
    raw = aliases.get(raw, raw)
    return _KEYCODE_MAP.get(raw)


def press_key_uinput(key: str, modifiers, action: str = "press") -> dict:
    code = _uinput_keycode(key)
    if code is None:
        return {"ok": False, "error": f"unknown key for uinput: {key}"}
    try:
        fd = _virtual_device("keyboard")
    except Exception as exc:
        return {"ok": False, "error": str(exc)}
    mod_codes = []
    for m in (modifiers or []):
        mc = _uinput_keycode(str(m))
        if mc is not None and mc not in mod_codes:
            mod_codes.append(mc)
    try:
        events = []
        for mc in mod_codes:
            events.append((_EV_KEY, mc, 1))
        if action == "down":
            events.append((_EV_KEY, code, 1))
        elif action == "up":
            events.append((_EV_KEY, code, 0))
        else:
            events.append((_EV_KEY, code, 1))
            events.append((_EV_SYN, _SYN_REPORT, 0))
            events.append((_EV_KEY, code, 0))
        for mc in reversed(mod_codes):
            events.append((_EV_KEY, mc, 0))
        events.append((_EV_SYN, _SYN_REPORT, 0))
        _write_input_events(fd, events)
        return {"ok": True, "tool": "uinput"}
    except Exception as exc:
        return {"ok": False, "error": str(exc)}


def press_key_with_wtype(key: str, modifiers, action: str = "press") -> dict:
    # Prefer uinput for reliable key hold across separate requests.
    u = press_key_uinput(key, modifiers, action)
    if u.get("ok"):
        return u
    # Fallback to wtype
    wtype = shutil.which("wtype")
    if not wtype:
        return {"ok": False, "error": u.get("error") or "wtype not installed"}
    raw = str(key).strip()
    xkb_key = _KEY_NAME_MAP.get(raw.lower(), raw)
    mod_key = _MODIFIER_MAP.get(raw.lower())
    mods = [_MODIFIER_MAP.get(str(m).lower()) for m in (modifiers or [])]
    mods = [m for m in mods if m]
    args = [wtype]
    for mod in mods:
        args += ["-M", mod]
    if action == "down":
        if mod_key and not mods:
            args += ["-M", mod_key]
        else:
            args += ["-P", xkb_key]
    elif action == "up":
        if mod_key and not mods:
            args += ["-m", mod_key]
        else:
            args += ["-p", xkb_key]
    else:
        if mod_key and not mods:
            args += ["-M", mod_key, "-m", mod_key]
        else:
            args += ["-k", xkb_key]
    for mod in reversed(mods):
        args += ["-m", mod]
    try:
        res = subprocess.run(args, capture_output=True, timeout=10)
        return {"ok": res.returncode == 0, "tool": "wtype",
                "error": (res.stderr or b"").decode("utf-8", errors="replace").strip()[-200:]}
    except Exception as exc:  # noqa: BLE001
        return {"ok": False, "error": str(exc)}


_GAMEPAD_BUTTON_CODES = {
    "a": _BTN_SOUTH, "b": _BTN_EAST, "x": _BTN_X, "y": _BTN_Y,
    "lb": _BTN_TL, "rb": _BTN_TR, "lt": _BTN_TL2, "rt": _BTN_TR2,
    "back": _BTN_SELECT, "select": _BTN_SELECT, "start": _BTN_START, "guide": _BTN_MODE,
    "l3": _BTN_THUMBL, "r3": _BTN_THUMBR,
    "dup": _BTN_DPAD_UP, "ddown": _BTN_DPAD_DOWN,
    "dleft": _BTN_DPAD_LEFT, "dright": _BTN_DPAD_RIGHT,
}
_GAMEPAD_AXIS_CODES = {"lx": _ABS_X, "ly": _ABS_Y, "rx": _ABS_RX, "ry": _ABS_RY, "lt": _ABS_Z, "rt": _ABS_RZ}
_GAMEPAD_LAST = {"buttons": {}, "buttons_by_code": {}, "axes": {}, "time": 0.0}
_GAMEPAD_LOCK = threading.Lock()


def _clamp_axis(name: str, value) -> int:
    try:
        fvalue = float(value)
    except (TypeError, ValueError):
        fvalue = 0.0
    if name in ("lt", "rt"):
        fvalue = max(0.0, min(1.0, fvalue))
        return -32768 + int(round(fvalue * 65535))
    fvalue = max(-1.0, min(1.0, fvalue))
    return max(-32768, min(32767, int(round(fvalue * 32768))))


def set_gamepad_state(axes: dict, buttons: dict) -> dict:
    # ThreadingHTTPServer + watchdog call this concurrently: without a lock,
    # diff-vs-last state can interleave and emit events out of order.
    with _GAMEPAD_LOCK:
        fd = _virtual_device("gamepad")
        events = []
        new_axes = {}
        for name, code in _GAMEPAD_AXIS_CODES.items():
            value = _clamp_axis(name, axes.get(name, 0))
            new_axes[name] = value
            if _GAMEPAD_LAST["axes"].get(name) != value:
                events.append((_EV_ABS, code, value))
        new_buttons = {}
        desired_by_code: dict[int, bool] = {}
        for name, code in _GAMEPAD_BUTTON_CODES.items():
            pressed = bool(buttons.get(name, False))
            new_buttons[name] = pressed
            # Aliases (back/select) share one code: OR them, emit once per code.
            desired_by_code[code] = desired_by_code.get(code, False) or pressed
        for code, pressed in desired_by_code.items():
            if _GAMEPAD_LAST["buttons_by_code"].get(code, False) != pressed:
                events.append((_EV_KEY, code, 1 if pressed else 0))
        if events:
            events.append((_EV_SYN, _SYN_REPORT, 0))
            _write_input_events(fd, events)
        _GAMEPAD_LAST["axes"] = new_axes
        _GAMEPAD_LAST["buttons"] = new_buttons
        _GAMEPAD_LAST["buttons_by_code"] = desired_by_code
        _GAMEPAD_LAST["time"] = time.time()
        return {"ok": True}

def gamepad_is_neutral() -> bool:
    if any(_GAMEPAD_LAST["buttons"].values()):
        return False
    for name, value in _GAMEPAD_LAST["axes"].items():
        resting = -32768 if name in ("lt", "rt") else 0
        if value != resting:
            return False
    return True


def gamepad_watchdog_loop() -> None:
    while True:
        try:
            if "gamepad" in _VIRTUAL_DEVICES and _GAMEPAD_LAST["time"] > 0:
                if time.time() - _GAMEPAD_LAST["time"] > 3.0 and not gamepad_is_neutral():
                    set_gamepad_state({}, {})
        except Exception:
            pass
        time.sleep(1)

# --- Screen stream (ffmpeg-managed, real codec) --------------------------------
STREAM_LOCK = threading.Lock()
STREAM_PROC: subprocess.Popen | None = None
STREAM_FEEDER: threading.Thread | None = None
STREAM_INFO: dict = {"running": False, "fps": 0, "mode": "", "url_path": "/api/screen/stream"}


def _stop_stream_locked() -> None:
    global STREAM_PROC, STREAM_FEEDER
    proc = STREAM_PROC
    STREAM_PROC = None
    feeder = STREAM_FEEDER
    STREAM_FEEDER = None
    if proc and proc.poll() is None:
        try:
            proc.terminate()
        except Exception:
            pass
        try:
            proc.wait(timeout=2)
        except Exception:
            try:
                proc.kill()
            except Exception:
                pass
    # feeder can be a Thread (grim feeder) or a Popen (portal helper)
    if isinstance(feeder, subprocess.Popen):
        if feeder.poll() is None:
            try: feeder.terminate()
            except Exception: pass
            try: feeder.wait(timeout=2)
            except Exception:
                try: feeder.kill()
                except Exception: pass
    elif feeder is not None and hasattr(feeder, "is_alive") and feeder.is_alive():
        # grim feeder thread will exit when proc stdin closes
        pass
    STREAM_INFO.update({"running": False, "fps": 0, "mode": ""})


def stop_screen_stream() -> None:
    with STREAM_LOCK:
        _stop_stream_locked()


def _jpeg_dimensions(data: bytes) -> tuple[int, int] | None:
    """Width/height from JPEG markers, without decoding the frame."""
    if len(data) < 4 or data[:2] != b"\xff\xd8":
        return None
    i = 2
    while i + 3 < len(data) + 1 and i + 1 < len(data):
        if data[i] != 0xFF:
            return None
        marker = data[i + 1]
        if marker in (0xD8, 0xD9, 0x01) or 0xD0 <= marker <= 0xD7:
            i += 2
            continue
        if i + 3 >= len(data):
            return None
        seglen = (data[i + 2] << 8) | data[i + 3]
        if marker in (0xC0, 0xC1, 0xC2):
            if i + 8 >= len(data):
                return None
            height = (data[i + 5] << 8) | data[i + 6]
            width = (data[i + 7] << 8) | data[i + 8]
            return width, height
        if seglen < 2:
            return None
        i += 2 + seglen
    return None


# --- Snapshot frame pump ----------------------------------------------------
# One continuous capture loop feeding a latest-frame buffer; clients long-poll
# with ?since=<seq>&wait=<ms>. Decouples capture from per-request subprocess
# spawns and from client decode time, which is what caps the old per-request
# path below ~30 fps. Backends: grim with adaptive -s scale (wlroots Wayland,
# no per-frame ffmpeg), else per-frame ffmpeg x11grab (X11). If neither is
# available the endpoint falls back to the old per-request capture.
SNAPSHOT_COND = threading.Condition()
SNAPSHOT_FRAME: bytes | None = None
SNAPSHOT_SEQ = 0
SNAPSHOT_PUMP_THREAD: threading.Thread | None = None
SNAPSHOT_PUMP_ERROR = ""
SNAPSHOT_TARGET_FPS = 10
SNAPSHOT_MAX_WIDTH = 1280
SNAPSHOT_QUALITY = 55
SNAPSHOT_LAST_REQUEST_TS = 0.0


def _snapshot_pump_available() -> bool:
    if shutil.which("grim"):
        return True
    return bool(shutil.which("ffmpeg") and os.environ.get("DISPLAY"))


def _capture_one_frame(source_width: int | None) -> tuple[bytes | None, int | None]:
    with SNAPSHOT_COND:
        max_width = SNAPSHOT_MAX_WIDTH
        quality = SNAPSHOT_QUALITY
    grim = shutil.which("grim")
    if grim:
        cmd = [grim, "-t", "jpeg", "-q", str(max(10, min(95, quality)))]
        # grim -s below ~0.75 is measured ~5x slower (145ms vs 29ms per frame
        # on wlroots) and a per-frame ffmpeg resize costs ~110ms of process
        # spawns; below that ratio capture full-size and let the phone scale
        # for display instead of stalling the pump.
        if source_width and max_width > 0 and source_width > max_width:
            factor = max_width / source_width
            if factor >= 0.75:
                cmd += ["-s", f"{factor:.3f}".rstrip("0").rstrip(".")]
        cmd += ["-c", "-"]
        try:
            res = subprocess.run(cmd, capture_output=True, timeout=10)
        except Exception:
            return None, source_width
        if res.returncode != 0 or not res.stdout:
            return None, source_width
        detected = source_width
        if detected is None:
            dims = _jpeg_dimensions(res.stdout)
            if dims:
                detected = dims[0]
        return res.stdout, detected
    ffmpeg = shutil.which("ffmpeg")
    display = os.environ.get("DISPLAY")
    if ffmpeg and display:
        q = max(2, min(31, int(31 - (quality * 0.28))))
        cmd = [ffmpeg, "-hide_banner", "-loglevel", "error",
               "-f", "x11grab", "-i", display, "-frames:v", "1"]
        if max_width > 0:
            cmd += ["-vf", f"scale='min({max_width},iw)':-2"]
        cmd += ["-q:v", str(q), "-f", "image2pipe", "-vcodec", "mjpeg", "pipe:1"]
        try:
            res = subprocess.run(cmd, capture_output=True, timeout=10)
        except Exception:
            return None, source_width
        if res.returncode != 0 or not res.stdout:
            return None, source_width
        return res.stdout, source_width
    return None, source_width


def _snapshot_pump_loop() -> None:
    global SNAPSHOT_FRAME, SNAPSHOT_SEQ, SNAPSHOT_PUMP_ERROR
    source_width: int | None = None
    failures = 0
    while True:
        with SNAPSHOT_COND:
            fps = SNAPSHOT_TARGET_FPS
            last_request = SNAPSHOT_LAST_REQUEST_TS
        # Idle pause: stop burning capture CPU when no client polls for a while.
        if last_request and time.monotonic() - last_request > 30:
            time.sleep(0.5)
            continue
        interval = 1.0 / max(1, min(60, int(fps or 10)))
        started = time.monotonic()
        data, source_width = _capture_one_frame(source_width)
        if data:
            failures = 0
            with SNAPSHOT_COND:
                SNAPSHOT_FRAME = data
                SNAPSHOT_SEQ += 1
                SNAPSHOT_PUMP_ERROR = ""
                SNAPSHOT_COND.notify_all()
            wait_s = interval - (time.monotonic() - started)
        else:
            failures += 1
            with SNAPSHOT_COND:
                SNAPSHOT_PUMP_ERROR = "capture failed"
            wait_s = min(0.5, max(interval, 0.1))
        if wait_s > 0:
            time.sleep(wait_s)


def _ensure_snapshot_pump() -> bool:
    global SNAPSHOT_PUMP_THREAD
    with SNAPSHOT_COND:
        if SNAPSHOT_PUMP_THREAD is not None and SNAPSHOT_PUMP_THREAD.is_alive():
            return True
        if not _snapshot_pump_available():
            return False
        SNAPSHOT_PUMP_THREAD = threading.Thread(target=_snapshot_pump_loop, daemon=True)
        SNAPSHOT_PUMP_THREAD.start()
        return True


def _set_snapshot_params(fps: int | None, max_width: int, quality: int) -> None:
    global SNAPSHOT_TARGET_FPS, SNAPSHOT_MAX_WIDTH, SNAPSHOT_QUALITY, SNAPSHOT_LAST_REQUEST_TS
    with SNAPSHOT_COND:
        if fps is not None:
            SNAPSHOT_TARGET_FPS = max(1, min(60, int(fps)))
        SNAPSHOT_MAX_WIDTH = int(max_width)
        SNAPSHOT_QUALITY = max(10, min(95, int(quality)))
        SNAPSHOT_LAST_REQUEST_TS = time.monotonic()


def _latest_snapshot(since: int, wait_ms: int) -> tuple[int, bytes | None]:
    deadline = time.monotonic() + max(0, int(wait_ms)) / 1000.0
    with SNAPSHOT_COND:
        while SNAPSHOT_FRAME is not None and SNAPSHOT_SEQ == since or SNAPSHOT_FRAME is None:
            remaining = deadline - time.monotonic()
            if remaining <= 0:
                break
            SNAPSHOT_COND.wait(timeout=remaining)
        if SNAPSHOT_FRAME is None or SNAPSHOT_SEQ == since:
            return SNAPSHOT_SEQ, None
        return SNAPSHOT_SEQ, SNAPSHOT_FRAME


# --- PC audio alongside the screen (experimental, toggle in the app) -------
# Captures the default sink's monitor source via ffmpeg's pulse input
# (PulseAudio / PipeWire-pulse on most distros) and streams raw PCM s16le
# (44100 Hz stereo, no container) to the single connected client, which
# plays it through AudioTrack. MediaPlayer rejected container-less AAC
# streams in practice; raw PCM needs no sniffing. Stops when that client
# disconnects. No A/V sync: the phone shows snapshot frames, this is
# ambient sound next to them.
AUDIO_LOCK = threading.Lock()
AUDIO_PROC: subprocess.Popen | None = None


def _default_monitor_source() -> str:
    pactl = shutil.which("pactl")
    if pactl:
        try:
            res = subprocess.run([pactl, "get-default-sink"], capture_output=True, text=True, timeout=3)
            sink = res.stdout.strip()
            if res.returncode == 0 and sink:
                return f"{sink}.monitor"
        except Exception:
            pass
    return "@DEFAULT_MONITOR@"


def _ffmpeg_has_pulse() -> bool:
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        return False
    try:
        res = subprocess.run([ffmpeg, "-hide_banner", "-devices"], capture_output=True, text=True, timeout=5)
        return " pulse " in f" {res.stdout} "
    except Exception:
        return False


def screen_stream_status() -> dict:
    with STREAM_LOCK:
        running = STREAM_PROC is not None and STREAM_PROC.poll() is None
        if not running and STREAM_INFO.get("running"):
            _stop_stream_locked()
        return dict(STREAM_INFO)


def _grim_frame_feeder(proc: subprocess.Popen, fps: int, max_width: int, quality: int) -> None:
    """Feed grim JPEG frames into ffmpeg stdin (image2pipe). One ffmpeg process = real codec pipeline."""
    grim = shutil.which("grim")
    interval = 1.0 / max(1, min(30, fps))
    # capture at reduced scale when possible to cut latency (grim -s scales output)
    # 1.0 = full, 0.5 = half etc. We approximate from max_width (assume ~1920px wide desktop).
    scale_arg = None
    if max_width and max_width <= 960:
        scale_arg = "0.5"
    elif max_width and max_width <= 1280:
        scale_arg = "0.67"
    elif max_width and max_width <= 1600:
        scale_arg = "0.83"
    while proc.poll() is None:
        started = time.monotonic()
        try:
            if not grim:
                break
            cmd = [grim, "-t", "jpeg", "-q", str(max(10, min(95, quality)))]
            if scale_arg:
                cmd += ["-s", scale_arg]
            cmd += ["-c", "-"]
            res = subprocess.run(cmd, capture_output=True, timeout=10)
            if res.returncode != 0 or not res.stdout:
                time.sleep(interval)
                continue
            if proc.stdin:
                proc.stdin.write(res.stdout)
                proc.stdin.flush()
        except Exception:
            time.sleep(0.2)
        elapsed = time.monotonic() - started
        sleep_for = interval - elapsed
        if sleep_for > 0:
            time.sleep(sleep_for)
    try:
        if proc.stdin:
            proc.stdin.close()
    except Exception:
        pass


def _detect_capture_backend() -> str:
    # Explicit override
    env = (os.environ.get("ANDREW_BRIDGE_CAPTURE") or "").strip().lower()
    if env in ("x11", "x11grab", "pipewire", "grim", "portal"):
        return env
    # X11 session
    if os.environ.get("DISPLAY") and os.environ.get("XDG_SESSION_TYPE", "").lower() == "x11":
        return "x11grab"
    # Wayland: prefer portal+pipewire when gstreamer pipewiresrc is available (universal, low-lag)
    if os.environ.get("XDG_SESSION_TYPE", "").lower() == "wayland" or os.environ.get("WAYLAND_DISPLAY"):
        gst = shutil.which("gst-inspect-1.0")
        if gst:
            r = subprocess.run([gst, "pipewiresrc"], capture_output=True, text=True)
            if r.returncode == 0:
                return "portal"
        if shutil.which("grim"):
            return "grim"
    # Fallbacks
    if shutil.which("grim"):
        return "grim"
    if os.environ.get("DISPLAY"):
        return "x11grab"
    return "grim"


def start_screen_stream(fps: int = 10, max_width: int = 1280, quality: int = 55, codec: str = "h264") -> dict:
    """Start a managed ffmpeg screen stream. Returns status dict."""
    global STREAM_PROC, STREAM_FEEDER
    ffmpeg = shutil.which("ffmpeg")
    grim = shutil.which("grim")
    if not ffmpeg:
        raise RuntimeError("ffmpeg not installed")
    fps = max(1, min(30, int(fps)))
    max_width = max(480, min(2560, int(max_width)))
    quality = max(10, min(95, int(quality)))
    codec = "h264" if str(codec).lower() in ("h264", "h.264", "ts", "mpegts") else "mjpeg"
    backend = _detect_capture_backend()
    q = max(2, min(31, int(31 - (quality * 0.28))))

    with STREAM_LOCK:
        _stop_stream_locked()
        vf = f"scale='min({max_width},iw)':-2"
        common_out = [
            "-an",
            "-vf", vf,
        ]
        if codec == "h264":
            out_args = common_out + [
                "-c:v", "libx264", "-preset", "ultrafast", "-tune", "zerolatency",
                "-pix_fmt", "yuv420p",
                "-g", str(max(5, fps)), "-keyint_min", str(max(1, fps // 2)),
                "-x264-params", "bframes=0:rc-lookahead=0:sync-lookahead=0:sliced-threads=1",
                "-muxdelay", "0", "-muxpreload", "0",
                "-f", "mpegts", "pipe:1"
            ]
            mode = "h264-mpegts"
        else:
            out_args = common_out + [
                "-c:v", "mjpeg", "-q:v", str(q),
                "-f", "mpjpeg", "-boundary_tag", "andrewbridgeframe", "pipe:1"
            ]
            mode = "mjpeg"

        if backend == "x11grab" and os.environ.get("DISPLAY"):
            display = os.environ.get("DISPLAY", ":0")
            screen = os.environ.get("X11_SCREEN", "0")
            size = os.environ.get("ANDREW_BRIDGE_CAPTURE_SIZE")  # optional WxH
            in_args = ["-fflags", "nobuffer+flush_packets", "-flags", "low_delay",
                       "-f", "x11grab", "-framerate", str(fps)]
            if size:
                in_args += ["-video_size", size]
            in_args += ["-i", f"{display}.{screen}"]
            cmd = [ffmpeg, "-hide_banner", "-loglevel", "error"] + in_args + out_args
            proc = subprocess.Popen(cmd, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            feeder = None
        elif backend == "pipewire" and os.environ.get("ANDREW_BRIDGE_PIPEWIRE_NODE"):
            node = os.environ["ANDREW_BRIDGE_PIPEWIRE_NODE"]
            cmd = [ffmpeg, "-hide_banner", "-loglevel", "error",
                   "-fflags", "nobuffer+flush_packets", "-flags", "low_delay",
                   "-f", "pipewire", "-framerate", str(fps), "-i", node] + out_args
            proc = subprocess.Popen(cmd, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            feeder = None
        elif backend == "portal":
            helper = Path(__file__).with_name("portal_screencast.py")
            if not helper.exists():
                raise RuntimeError("portal_screencast.py not found")
            portal_proc = subprocess.Popen([sys.executable, str(helper)], stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            node = None
            deadline = time.time() + 90
            try:
                while time.time() < deadline:
                    line = portal_proc.stdout.readline() if portal_proc.stdout else ''
                    if not line:
                        if portal_proc.poll() is not None:
                            err = (portal_proc.stderr.read() if portal_proc.stderr else '')[-400:]
                            raise RuntimeError(err or "portal helper exited")
                        time.sleep(0.1); continue
                    line=line.strip()
                    if line.startswith('{'):
                        try:
                            info = json.loads(line)
                        except Exception:
                            continue
                        if info.get('node_id'):
                            node = str(info['node_id']); break
                        if info.get('error'):
                            raise RuntimeError(str(info.get('error')))
            except Exception:
                try: portal_proc.terminate()
                except Exception: pass
                raise
            if not node:
                try: portal_proc.terminate()
                except Exception: pass
                raise RuntimeError("portal: no node_id")

            gst = shutil.which("gst-launch-1.0")
            has_gst_pw = False
            if gst and shutil.which("gst-inspect-1.0"):
                pr = subprocess.run(["gst-inspect-1.0", "pipewiresrc"], capture_output=True, text=True)
                has_gst_pw = pr.returncode == 0
            if gst and has_gst_pw:
                # GStreamer pipewire capture -> H.264 MPEG-TS (universal Wayland via portal)
                bitrate = max(500, min(8000, 1200 + (fps * 80)))
                gop = max(5, fps)
                # pick encoder
                def _has_elem(name):
                    return subprocess.run(["gst-inspect-1.0", name], capture_output=True, text=True).returncode == 0
                enc = None
                if _has_elem("vah264enc"):
                    enc = ["vah264enc", "!", "video/x-h264,profile=constrained-baseline"]
                elif _has_elem("openh264enc"):
                    enc = ["openh264enc", "complexity=0", "!", "video/x-h264,profile=baseline"]
                elif _has_elem("x264enc"):
                    enc = ["x264enc", "tune=zerolatency", "speed-preset=ultrafast", f"bitrate={bitrate}", f"key-int-max={gop}", "bframes=0", "!", "video/x-h264,profile=baseline"]
                if enc is None:
                    try: portal_proc.terminate()
                    except Exception: pass
                    raise RuntimeError("No H.264 GStreamer encoder found (need openh264enc/vah264enc/x264enc)")
                cmd = [
                    gst, "-q",
                    "pipewiresrc", f"path={node}", "do-timestamp=true", "!",
                    "videorate", "!", f"video/x-raw,framerate={fps}/1", "!",
                    "videoconvert", "!",
                    "videoscale", "!", f"video/x-raw,width={max_width}", "!",
                ] + enc + [
                    "!", "h264parse", "config-interval=1", "!",
                    "mpegtsmux", "!",
                    "fdsink", "fd=1"
                ]
                proc = subprocess.Popen(cmd, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
                feeder = portal_proc  # keep portal session alive
            else:
                cmd = [ffmpeg, "-hide_banner", "-loglevel", "error",
                       "-fflags", "nobuffer+flush_packets", "-flags", "low_delay",
                       "-f", "pipewire", "-framerate", str(fps), "-i", node] + out_args
                proc = subprocess.Popen(cmd, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
                feeder = portal_proc  # keep portal session alive; stopped in _stop_stream_locked
        else:
            # grim feeder (wlroots/niri fallback) - universal enough for wlroots; also works where grim works
            if not grim:
                raise RuntimeError("No capture backend available (need grim for Wayland/wlroots or DISPLAY for X11)")
            cmd = [ffmpeg, "-hide_banner", "-loglevel", "error",
                   "-fflags", "nobuffer+flush_packets", "-flags", "low_delay",
                   "-probesize", "32", "-analyzeduration", "0",
                   "-f", "image2pipe", "-vcodec", "mjpeg", "-r", str(fps), "-i", "pipe:0"] + out_args
            proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            feeder = threading.Thread(target=_grim_frame_feeder, args=(proc, fps, max_width, quality), daemon=True)
            feeder.start()
            backend = "grim"

        STREAM_PROC = proc
        STREAM_FEEDER = feeder
        STREAM_INFO.update({"running": True, "fps": fps, "mode": mode, "url_path": "/api/screen/stream", "max_width": max_width, "quality": quality, "backend": backend})
        return dict(STREAM_INFO)


class Handler(BaseHTTPRequestHandler):
    server_version = "AndrewBridge/1"

    def log_message(self, fmt: str, *args) -> None:
        stamp = datetime.now().strftime("%H:%M:%S")
        print(f"{stamp} {self.address_string()} {fmt % args}", flush=True)

    def send_json(self, obj, status: int = 200) -> None:
        body = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _is_authorized(self) -> bool:
        if not PASSWORD_HASH:
            return True
        # New header name, with the old X-PcBridge-Auth kept as a fallback so
        # an older phone app keeps working against this server.
        supplied = ((self.headers.get("X-AndrewBridge-Auth") or self.headers.get("X-PcBridge-Auth") or "").strip().lower())
        return bool(supplied) and hmac.compare_digest(supplied, PASSWORD_HASH)

    def _require_auth(self, route: str) -> bool:
        if route == "/api/health":
            return True
        if self._is_authorized():
            return True
        self.send_json({"error": "unauthorized", "ok": False, "authRequired": True}, 401)
        return False

    def send_file(self, path: Path) -> None:
        size = path.stat().st_size
        ctype = "application/vnd.android.package-archive" if path.suffix.lower() == ".apk" else (
            mimetypes.guess_type(path.name)[0] or "application/octet-stream"
        )
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(size))
        safe_name = quote(path.name)
        self.send_header("Content-Disposition", f"attachment; filename*=UTF-8''{safe_name}")
        self.end_headers()
        with path.open("rb") as fh:
            shutil.copyfileobj(fh, self.wfile, 256 * 1024)

    def send_inline_file(self, path: Path, content_type: str, filename: str) -> None:
        size = path.stat().st_size
        self.send_response(200)
        self.send_header("Content-Type", content_type or "application/octet-stream")
        self.send_header("Content-Length", str(size))
        self.send_header("Cache-Control", "no-store")
        safe_name = quote(filename)
        self.send_header("Content-Disposition", f"inline; filename*=UTF-8''{safe_name}")
        self.end_headers()
        with path.open("rb") as fh:
            shutil.copyfileobj(fh, self.wfile, 256 * 1024)

    def do_GET(self) -> None:
        parsed = urlparse(self.path)
        route = parsed.path.rstrip("/") or "/"
        query = parse_qs(parsed.query)
        if not self._require_auth(route):
            return
        try:
            if route == "/api/health":
                self.send_json({"ok": True, "name": socket.gethostname(), "version": VERSION})
            elif route == "/api/info":
                usage = shutil.disk_usage(SHARE_DIR)
                self.send_json(
                    {
                        "name": socket.gethostname(),
                        "nick": SERVER_NICK,
                        "hostname": socket.gethostname(),
                        "platform": PLATFORM,
                        "os": PLATFORM,
                        "authRequired": bool(PASSWORD_HASH),
                        "user": os.environ.get("USER", "") or os.environ.get("USERNAME", ""),
                        "port": self.server.server_port,
                        "version": VERSION,
                        "build": APP_BUILD,
                        "buildName": APP_BUILD_NAME,
                        "apkDir": str(APK_DIR),
                        "shareDir": str(SHARE_DIR),
                        "inboxDir": str(INBOX_DIR),
                        "apkCount": len(list_apks()),
                        "shareCount": count_files(SHARE_DIR),
                        "inboxCount": count_files(INBOX_DIR),
                        "notesCount": len(load_notes()),
                        "notesFile": str(NOTES_FILE),
                        "diskFree": usage.free,
                        "primaryIp": primary_ip(),
                        "clipboardTool": CLIPBOARD_TOOL,
                        "notifyTool": NOTIFY_TOOL,
                    }
                )
            elif route == "/api/apks":
                self.send_json({"files": list_apks()})
            elif route == "/api/apps":
                all_apps = query.get("all", ["0"])[0] in ("1", "true", "yes")
                self.send_json({"apps": list_apps(all_apps=all_apps)})
            elif route == "/api/media/state":
                self.send_json(media_state())
            elif route == "/api/gamepad/rumble":
                try:
                    after = int(query.get("after", ["0"])[0])
                except ValueError:
                    after = 0
                try:
                    wait_sec = float(query.get("wait", ["0"])[0])
                except ValueError:
                    wait_sec = 0.0
                self.send_json(list_rumble_events(after, wait_sec))
            elif route == "/api/monitor":
                self.send_json(collect_monitor())
            elif route == "/api/terminal/sessions":
                self.send_json({"sessions": list_terminal_sessions()})
            elif route == "/api/terminal/output":
                session_id = query.get("id", [""])[0]
                session = get_terminal_session(session_id)
                if session is None:
                    self.send_json({"error": "no such terminal session"}, 404)
                    return
                try:
                    after = int(query.get("after", ["0"])[0])
                except ValueError:
                    after = 0
                try:
                    wait_sec = float(query.get("wait", ["0"])[0])
                except ValueError:
                    wait_sec = 0.0
                self.send_json(read_terminal_output(session, after, wait_sec))
            elif route == "/api/screen/status":
                with SNAPSHOT_COND:
                    pump_info = {
                        "running": SNAPSHOT_PUMP_THREAD is not None and SNAPSHOT_PUMP_THREAD.is_alive(),
                        "seq": SNAPSHOT_SEQ,
                        "targetFps": SNAPSHOT_TARGET_FPS,
                        "maxWidth": SNAPSHOT_MAX_WIDTH,
                        "quality": SNAPSHOT_QUALITY,
                        "available": _snapshot_pump_available(),
                        "error": SNAPSHOT_PUMP_ERROR,
                    }
                self.send_json({"ok": True, "stream": screen_stream_status(), "snapshotPump": pump_info})
            elif route == "/api/screen/snapshot":
                # Lightweight preview frame for mobile app (single frame). Real stream is /api/screen/stream.
                try:
                    quality = int((query.get("quality") or ["55"])[0])
                except Exception:
                    quality = 55
                try:
                    max_width = int((query.get("maxWidth") or ["1280"])[0])
                except Exception:
                    max_width = 1280
                # Frame-pump path: continuous capture + long-poll by sequence.
                # ?since=<seq>&wait=<ms>&fps=<1..60>; old clients without since
                # get the latest pumped frame (waiting briefly for the first).
                try:
                    since = int((query.get("since") or ["-1"])[0])
                except Exception:
                    since = -1
                try:
                    wait_ms = max(0, min(2000, int((query.get("wait") or ["0"])[0])))
                except Exception:
                    wait_ms = 0
                fps_param: int | None = None
                try:
                    raw_fps = (query.get("fps") or [None])[0]
                    if raw_fps is not None:
                        fps_param = int(raw_fps)
                except Exception:
                    fps_param = None
                _set_snapshot_params(fps_param, max_width, quality)
                if _ensure_snapshot_pump():
                    eff_wait = wait_ms if since >= 0 else max(wait_ms, 800)
                    seq_now, frame = _latest_snapshot(since, eff_wait)
                    if frame is None:
                        self.send_response(204)
                        self.send_header("X-Frame-Seq", str(seq_now))
                        self.send_header("Content-Length", "0")
                        self.end_headers()
                        return
                    self.send_response(200)
                    self.send_header("Content-Type", "image/jpeg")
                    self.send_header("X-Frame-Seq", str(seq_now))
                    self.send_header("Cache-Control", "no-store")
                    self.send_header("Content-Length", str(len(frame)))
                    self.end_headers()
                    self.wfile.write(frame)
                    return
                grim = shutil.which("grim")
                ffmpeg = shutil.which("ffmpeg")
                if not grim:
                    self.send_json({"error": "no screen capture backend (need grim or ffmpeg+X11)"}, 500)
                    return
                cmd = [grim, "-t", "jpeg", "-q", str(max(10, min(95, quality))), "-c", "-"]
                res = subprocess.run(cmd, capture_output=True, timeout=15)
                if res.returncode != 0 or not res.stdout:
                    self.send_json({"error": (res.stderr or b"").decode("utf-8", errors="replace").strip()[-200:] or "grim failed"}, 500)
                    return
                data = res.stdout
                # Skip the ffmpeg decode/resize/re-encode when the grim frame
                # is already no wider than requested (or width is unknown-safe
                # small); unknown dimensions still go through ffmpeg as before.
                dims = _jpeg_dimensions(data)
                already_fits = dims is not None and dims[0] <= max_width
                if max_width > 0 and ffmpeg and not already_fits:
                    try:
                        q = max(2, min(31, int(31 - (quality * 0.28))))
                        r = subprocess.run(
                            [ffmpeg, "-hide_banner", "-loglevel", "error", "-i", "pipe:0",
                             "-vf", f"scale='min({max_width},iw)':-2",
                             "-q:v", str(q), "-f", "image2pipe", "-vcodec", "mjpeg", "pipe:1"],
                            input=data, capture_output=True, timeout=10
                        )
                        if r.returncode == 0 and r.stdout:
                            data = r.stdout
                    except Exception:
                        pass
                self.send_response(200)
                self.send_header("Content-Type", "image/jpeg")
                self.send_header("Cache-Control", "no-store")
                self.send_header("Content-Length", str(len(data)))
                self.end_headers()
                self.wfile.write(data)
            elif route == "/api/screen/audio":
                # Experimental: PC system audio (default sink monitor) as raw
                # PCM s16le 44100 Hz stereo for the phone's sound toggle.
                global AUDIO_PROC
                ffmpeg = shutil.which("ffmpeg")
                if not ffmpeg or not _ffmpeg_has_pulse():
                    self.send_json({"error": "ffmpeg pulse audio input unavailable"}, 500)
                    return
                with AUDIO_LOCK:
                    if AUDIO_PROC is not None and AUDIO_PROC.poll() is None:
                        self.send_json({"error": "audio already streaming to another client"}, 409)
                        return
                    source = _default_monitor_source()
                    cmd = [ffmpeg, "-hide_banner", "-loglevel", "error",
                           "-f", "pulse", "-i", source, "-vn",
                           "-ac", "2", "-ar", "44100",
                           "-acodec", "pcm_s16le", "-f", "s16le", "pipe:1"]
                    try:
                        proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
                    except Exception as exc:
                        self.send_json({"error": f"audio capture start failed: {exc}"}, 500)
                        return
                    AUDIO_PROC = proc
                # Drain stderr in the background (bounded tail) so a chatty
                # ffmpeg can neither stall on a full pipe nor lose its error.
                err_tail: list[bytes] = []
                def _drain_stderr() -> None:
                    try:
                        if proc.stderr:
                            for line in iter(proc.stderr.readline, b""):
                                err_tail.append(line)
                                del err_tail[:-5]
                    except Exception:
                        pass
                threading.Thread(target=_drain_stderr, daemon=True).start()
                # Preflight: fail fast with JSON if capture dies immediately
                # (no pulse server / no monitor source) instead of hanging
                # the player's prepare on an empty stream.
                time.sleep(0.25)
                if proc.poll() is not None:
                    err = b"".join(err_tail).decode("utf-8", errors="replace").strip()[-300:]
                    with AUDIO_LOCK:
                        if AUDIO_PROC is proc:
                            AUDIO_PROC = None
                    self.send_json({"error": err or "audio capture exited immediately"}, 500)
                    return
                self.send_response(200)
                self.send_header("Content-Type", "audio/L16; rate=44100; channels=2")
                self.send_header("Cache-Control", "no-store")
                self.end_headers()
                try:
                    while True:
                        if not proc.stdout:
                            break
                        read_chunk = getattr(proc.stdout, "read1", proc.stdout.read)
                        chunk = read_chunk(4096)
                        if not chunk:
                            break
                        self.wfile.write(chunk)
                        self.wfile.flush()
                except (BrokenPipeError, ConnectionResetError, OSError):
                    pass
                finally:
                    with AUDIO_LOCK:
                        if AUDIO_PROC is proc:
                            AUDIO_PROC = None
                    try:
                        proc.terminate()
                    except Exception:
                        pass
            elif route == "/api/screen/stream":
                # Serve the currently running ffmpeg-managed stream (started from TUI).
                with STREAM_LOCK:
                    proc = STREAM_PROC
                    info = dict(STREAM_INFO)
                if not proc or proc.poll() is not None:
                    self.send_json({"error": "screen stream is not running (start it in TUI)"}, 409)
                    return
                mode = str(info.get("mode") or "")
                if mode == "h264-mpegts":
                    content_type = "video/mp2t"
                else:
                    content_type = "multipart/x-mixed-replace; boundary=andrewbridgeframe"
                self.send_response(200)
                self.send_header("Content-Type", content_type)
                self.send_header("Cache-Control", "no-store")
                self.send_header("Pragma", "no-cache")
                self.end_headers()
                try:
                    while True:
                        chunk = proc.stdout.read(4096) if proc.stdout else b""
                        if not chunk:
                            if proc.poll() is not None:
                                break
                            time.sleep(0.02)
                            continue
                        self.wfile.write(chunk)
                        self.wfile.flush()
                except Exception:
                    pass
            elif route == "/api/clipboard":
                with CLIPBOARD_LOCK:
                    self.send_json(dict(CLIPBOARD_STATE))
            elif route == "/api/clipboard/wait":
                try:
                    since = int(query.get("since", ["0"])[0])
                except ValueError:
                    since = 0
                try:
                    wait_sec = float(query.get("timeout", ["25"])[0])
                except ValueError:
                    wait_sec = 25.0
                wait_sec = max(0.0, min(30.0, wait_sec))
                deadline = time.monotonic() + wait_sec
                with CLIPBOARD_LOCK:
                    while int(CLIPBOARD_STATE.get("version") or 0) == since:
                        remaining = deadline - time.monotonic()
                        if remaining <= 0:
                            break
                        CLIPBOARD_LOCK.wait(timeout=remaining)
                    snapshot = dict(CLIPBOARD_STATE)
                snapshot["changed"] = int(snapshot.get("version") or 0) != since
                self.send_json(snapshot)
            elif route == "/api/outbox":
                try:
                    after = int(query.get("after", ["0"])[0])
                except ValueError:
                    after = 0
                try:
                    wait_sec = float(query.get("wait", ["0"])[0])
                except ValueError:
                    wait_sec = 0.0
                wait_sec = max(0.0, min(30.0, wait_sec))
                deadline = time.monotonic() + wait_sec
                with OUTBOX_LOCK:
                    messages = [dict(m) for m in OUTBOX if m["id"] > after]
                    while not messages and wait_sec > 0:
                        remaining = deadline - time.monotonic()
                        if remaining <= 0:
                            break
                        OUTBOX_LOCK.wait(timeout=remaining)
                        messages = [dict(m) for m in OUTBOX if m["id"] > after]
                self.send_json({"messages": messages})
            elif route == "/api/notes":
                self.send_json({"notes": list_notes_sorted()})
            elif route == "/api/note-attachment":
                path, meta = get_note_attachment(
                    query.get("note", [""])[0],
                    query.get("attachment", [""])[0],
                )
                if path is None:
                    self.send_json({"error": "attachment not found"}, 404)
                    return
                ctype = meta.get("contentType") or mimetypes.guess_type(meta.get("name", ""))[0] or "application/octet-stream"
                self.send_inline_file(path, ctype, meta.get("name", "file.bin"))
            elif route == "/api/files":
                source = query.get("source", ["shared"])[0]
                rel = query.get("path", [""])[0]
                root = source_root(source)
                self.send_json({"source": source, "path": rel, "files": list_entries(root, rel)})
            elif route == "/api/thumbnail":
                source = query.get("source", ["shared"])[0]
                rel = query.get("path", [""])[0]
                root = source_root(source)
                path = safe_path(root, rel)
                if not path.is_file():
                    self.send_json({"error": "file not found"}, 404)
                    return
                thumb = make_thumbnail(path)
                if thumb is None:
                    self.send_json({"error": "thumbnail unavailable"}, 404)
                    return
                self.send_file(thumb)
            elif route == "/api/download":
                source = query.get("source", ["shared"])[0]
                rel = query.get("path", [""])[0]
                root = source_root(source)
                path = safe_path(root, rel)
                if not path.is_file():
                    self.send_json({"error": "file not found"}, 404)
                    return
                self.send_file(path)
            else:
                self.send_json({"error": "not found"}, 404)
        except BrokenPipeError:
            pass
        except Exception as exc:  # noqa: BLE001 - report to client as JSON
            try:
                self.send_json({"error": str(exc)}, 400)
            except Exception:
                pass

    def handle_json_route(self, route: str) -> None:
        global OUTBOX_NEXT_ID
        data = read_json_body(self)
        if route == "/api/notify":
            app = str(data.get("app", "Android"))[:80]
            title = str(data.get("title", ""))[:200]
            text = str(data.get("text", ""))[:500]
            try:
                NOTIFICATIONS_LOG.parent.mkdir(parents=True, exist_ok=True)
                stamp = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
                with NOTIFICATIONS_LOG.open("a", encoding="utf-8") as log:
                    log.write(f"{stamp} [{app}] {title}: {text}\n")
            except OSError:
                pass
            delivered = False
            error = ""
            if NOTIFY_TOOL:
                try:
                    res = subprocess.run(
                        [NOTIFY_TOOL, "-a", f"Android: {app}", "-u", "normal", title or app, text],
                        capture_output=True,
                        text=True,
                        timeout=5,
                    )
                    delivered = res.returncode == 0
                    error = (res.stderr or "").strip()[-200:]
                except Exception as exc:  # noqa: BLE001
                    error = str(exc)
            self.send_json({"ok": True, "delivered": delivered, "error": error})
        elif route == "/api/push":
            title = str(data.get("title", ""))[:200]
            text = str(data.get("text", ""))[:2000]
            with OUTBOX_LOCK:
                msg_id = OUTBOX_NEXT_ID
                OUTBOX_NEXT_ID += 1
                OUTBOX.append({"id": msg_id, "title": title, "text": text, "time": int(time.time())})
                OUTBOX_LOCK.notify_all()
                if len(OUTBOX) > 50:
                    del OUTBOX[: len(OUTBOX) - 50]
            self.send_json({"ok": True, "id": msg_id})
        elif route in ("/api/delete", "/api/rename", "/api/write", "/api/move"):
            source = str(data.get("source", "inbox"))
            if source != "inbox":
                self.send_json({"error": "only the phone folder is writable"}, 403)
                return
            rel = str(data.get("path", ""))
            target = safe_path(INBOX_DIR, rel)
            if route == "/api/write":
                if target.is_dir():
                    self.send_json({"error": "path is a directory"}, 400)
                    return
                text = str(data.get("text", ""))[:2000000]
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(text, encoding="utf-8")
                self.send_json({"ok": True, "size": target.stat().st_size})
                return
            if target == INBOX_DIR.resolve():
                self.send_json({"error": "cannot modify the folder root"}, 400)
                return
            if not target.exists():
                self.send_json({"error": "not found"}, 404)
                return
            if route == "/api/move":
                dest_dir = safe_path(INBOX_DIR, str(data.get("toDir", "")))
                if not dest_dir.is_dir():
                    self.send_json({"error": "destination is not a folder"}, 400)
                    return
                if target.is_dir():
                    try:
                        dest_dir.resolve().relative_to(target.resolve())
                    except ValueError:
                        pass
                    else:
                        self.send_json({"error": "cannot move a folder into itself"}, 400)
                        return
                dest = dest_dir / target.name
                if dest.exists():
                    self.send_json({"error": "already exists"}, 409)
                    return
                target.rename(dest)
                self.send_json({"ok": True, "path": dest.relative_to(INBOX_DIR.resolve()).as_posix()})
                return
            if route == "/api/delete":
                if target.is_dir():
                    shutil.rmtree(target)
                else:
                    target.unlink()
                self.send_json({"ok": True, "deleted": rel})
            else:
                new_name = Path(str(data.get("newName", ""))).name.strip()
                if not new_name or new_name in (".", ".."):
                    self.send_json({"error": "invalid name"}, 400)
                    return
                dest = target.parent / new_name
                if dest.exists():
                    self.send_json({"error": "already exists"}, 409)
                    return
                target.rename(dest)
                self.send_json({"ok": True, "path": dest.relative_to(INBOX_DIR.resolve()).as_posix()})
        elif route == "/api/media":
            action = str(data.get("action", ""))
            if action == "seek":
                try:
                    pos_sec = float(data.get("positionSec"))
                except (TypeError, ValueError):
                    self.send_json({"ok": False, "error": "bad positionSec"}, 400)
                    return
                if pos_sec < 0:
                    self.send_json({"ok": False, "error": "positionSec out of range"}, 400)
                    return
                self.send_json(run_media(action, pos_sec))
                return
            if action not in ("play-pause", "next", "previous", "stop", "volume-up", "volume-down", "mute"):
                self.send_json({"ok": False, "error": "unknown action"}, 400)
                return
            self.send_json(run_media(action))
        elif route == "/api/power":
            action = str(data.get("action", ""))
            cmd = POWER_COMMANDS.get(action)
            if not cmd:
                self.send_json({"ok": False, "error": "unknown action"}, 400)
                return

            def run_power(c=cmd):
                try:
                    subprocess.run(c, capture_output=True, timeout=15)
                except Exception:
                    pass

            threading.Timer(1.5, run_power).start()
            self.send_json({"ok": True, "scheduled": action})
        elif route == "/api/launch":
            app_id = str(data.get("app", ""))
            app = next((a for a in APP_CATALOG if a["id"] == app_id), None)
            if app is None:
                # refresh cache if needed
                if not _APP_CACHE:
                    list_apps()
                cached = _APP_CACHE.get(app_id)
                if cached:
                    app = {"id": cached["id"], "name": cached.get("name", app_id), "cmd": cached.get("cmd", [])}
            if app is None:
                self.send_json({"ok": False, "error": "unknown app"}, 404)
                return
            cmd = app.get("cmd") or []
            if not cmd:
                self.send_json({"ok": False, "error": "app has no command"}, 400)
                return
            if not (app_id.startswith("desktop:") or app_available(cmd)):
                self.send_json({"ok": False, "error": "app not available"}, 404)
                return
            try:
                proc = subprocess.Popen(
                    cmd,
                    stdout=subprocess.DEVNULL,
                    stderr=subprocess.DEVNULL,
                    start_new_session=True,
                )
                _bump_app_usage(app_id)
                self.send_json({"ok": True, "app": app_id, "pid": proc.pid})
            except Exception as exc:
                self.send_json({"ok": False, "error": str(exc)}, 400)
        elif route == "/api/exec":
            command = str(data.get("command", "")).strip()
            if not command:
                self.send_json({"ok": False, "error": "empty command"}, 400)
                return
            if len(command) > 4000:
                self.send_json({"ok": False, "error": "command too long"}, 400)
                return
            try:
                res = subprocess.run(
                    command,
                    shell=True,
                    capture_output=True,
                    text=True,
                    timeout=30,
                    cwd=str(Path.home()),
                )
                output = (res.stdout or "") + (res.stderr or "")
                self.send_json({"ok": True, "code": res.returncode, "output": output[-20000:]})
            except subprocess.TimeoutExpired as exc:
                partial = ""
                if exc.stdout:
                    partial += exc.stdout.decode("utf-8", errors="replace") if isinstance(exc.stdout, bytes) else str(exc.stdout)
                if exc.stderr:
                    partial += exc.stderr.decode("utf-8", errors="replace") if isinstance(exc.stderr, bytes) else str(exc.stderr)
                self.send_json({"ok": True, "code": -1, "output": (partial + "\n[Таймаут 30 секунд]").strip()[-20000:]})
            except Exception as exc:
                self.send_json({"ok": False, "error": str(exc)}, 400)
        elif route == "/api/notes":
            note_id = str(data.get("id", ""))[:128].strip()
            text = str(data.get("text", ""))[:1000000]
            title = str(data.get("title", ""))[:200].strip()
            if not title:
                title = text.splitlines()[0].strip()[:200] if text.splitlines() else ""
            if not title and not text.strip():
                self.send_json({"error": "empty note"}, 400)
                return
            if not title:
                title = "Без названия"
            pinned = bool(data.get("pinned")) if "pinned" in data else None
            archived = bool(data.get("archived")) if "archived" in data else None
            tags = data.get("tags") if isinstance(data.get("tags"), list) else None
            note = upsert_note(note_id, title, text, pinned=pinned, tags=tags, archived=archived)
            self.send_json({"ok": True, "note": note})
        elif route == "/api/notes/delete":
            note_id = str(data.get("id", ""))[:128].strip()
            if not note_id:
                self.send_json({"error": "no id"}, 400)
                return
            self.send_json({"ok": True, "deleted": delete_note(note_id)})
        elif route == "/api/notes/duplicate":
            note_id = str(data.get("id", ""))[:128].strip()
            if not note_id:
                self.send_json({"error": "no id"}, 400)
                return
            copied = duplicate_note(note_id)
            if copied is None:
                self.send_json({"error": "note not found"}, 404)
                return
            self.send_json({"ok": True, "note": copied})
        elif route == "/api/notes/attachments/delete":
            note_id = str(data.get("noteId", data.get("note", "")))[:128].strip()
            att_id = str(data.get("attachmentId", data.get("attachment", "")))[:64].strip()
            if not note_id or not att_id:
                self.send_json({"error": "no note or attachment id"}, 400)
                return
            self.send_json({"ok": True, "deleted": delete_note_attachment(note_id, att_id)})
        elif route == "/api/screen/stream/start":
            try:
                fps = int(data.get("fps", 15) or 15)
                max_width = int(data.get("maxWidth", 1280) or 1280)
                quality = int(data.get("quality", 55) or 55)
                codec = str(data.get("codec", "h264") or "h264")
                st = start_screen_stream(fps=fps, max_width=max_width, quality=quality, codec=codec)
                self.send_json({"ok": True, "stream": st})
            except Exception as exc:
                self.send_json({"ok": False, "error": str(exc)}, 500)
        elif route == "/api/screen/stream/stop":
            try:
                stop_screen_stream()
                self.send_json({"ok": True, "stream": screen_stream_status()})
            except Exception as exc:
                self.send_json({"ok": False, "error": str(exc)}, 500)
        elif route == "/api/apks/delete":
            rel = str(data.get("name", data.get("path", "")))
            target = safe_path(APK_DIR, rel)
            if target == APK_DIR.resolve() or not target.is_file() or target.suffix.lower() != ".apk":
                self.send_json({"error": "apk not found"}, 404)
                return
            target.unlink()
            self.send_json({"ok": True, "deleted": target.name})
        elif route == "/api/files/mkdir":
            if str(data.get("source", "inbox")) != "inbox":
                self.send_json({"error": "only the phone folder is writable"}, 403)
                return
            parent = safe_path(INBOX_DIR, str(data.get("path", "")))
            new_name = Path(str(data.get("name", ""))).name.strip()
            if not new_name or new_name in (".", ".."):
                self.send_json({"error": "invalid name"}, 400)
                return
            dest = parent / new_name
            if dest.exists():
                self.send_json({"error": "already exists"}, 409)
                return
            dest.mkdir(parents=True, exist_ok=False)
            self.send_json({"ok": True, "path": dest.relative_to(INBOX_DIR.resolve()).as_posix()})
        elif route == "/api/media/volume":
            if "muted" in data:
                self.send_json(set_sink_muted(bool(data.get("muted"))))
                return
            try:
                volume = float(data.get("volume", -1))
            except (TypeError, ValueError):
                self.send_json({"ok": False, "error": "bad volume"}, 400)
                return
            if volume < 0 or volume > 1.5:
                self.send_json({"ok": False, "error": "volume out of range"}, 400)
                return
            self.send_json(set_sink_volume(volume))
        elif route == "/api/terminal/sessions":
            session = create_terminal_session(
                cols=int(data.get("cols", 100) or 100),
                rows=int(data.get("rows", 30) or 30),
            )
            self.send_json({"ok": True, "session": terminal_public(session)})
        elif route == "/api/terminal/input":
            session = get_terminal_session(str(data.get("id", "")))
            if session is None:
                self.send_json({"error": "no such terminal session"}, 404)
                return
            text = str(data.get("data", ""))[:10000]
            self.send_json({"ok": write_terminal_input(session, text)})
        elif route == "/api/terminal/resize":
            session = get_terminal_session(str(data.get("id", "")))
            if session is None:
                self.send_json({"error": "no such terminal session"}, 404)
                return
            _set_winsize(session["masterFd"], int(data.get("cols", 100) or 100), int(data.get("rows", 30) or 30))
            self.send_json({"ok": True})
        elif route == "/api/terminal/close":
            session_id = str(data.get("id", ""))
            self.send_json({"ok": True, "closed": close_terminal_session(session_id)})
        elif route == "/api/input/mouse":
            action = str(data.get("action", "move"))
            button = str(data.get("button", "left")).lower()
            if button not in _MOUSE_BUTTON_CODES:
                button = "left"
            try:
                if action == "move":
                    dx = max(-2000, min(2000, int(data.get("dx", 0) or 0)))
                    dy = max(-2000, min(2000, int(data.get("dy", 0) or 0)))
                    smooth_ms = max(0, min(200, int(data.get("smoothMs", 0) or 0)))
                    virtual_mouse_move(dx, dy, smooth_ms=smooth_ms)
                elif action == "click":
                    virtual_mouse_click(button, 1)
                elif action == "doubleclick":
                    virtual_mouse_click(button, 2)
                elif action == "down":
                    virtual_mouse_button(button, True)
                elif action == "up":
                    virtual_mouse_button(button, False)
                elif action == "scroll":
                    steps = max(-50, min(50, int(data.get("steps", 0) or 0)))
                    virtual_mouse_scroll(steps)
                else:
                    self.send_json({"ok": False, "error": "unknown mouse action"}, 400)
                    return
                self.send_json({"ok": True})
            except Exception as exc:  # noqa: BLE001
                self.send_json({"ok": False, "error": str(exc)}, 500)
        elif route == "/api/input/key":
            if "text" in data:
                text = str(data.get("text", ""))[:5000]
                if not text:
                    self.send_json({"ok": False, "error": "empty text"}, 400)
                    return
                self.send_json(type_text_with_wtype(text))
            else:
                key = str(data.get("key", "")).strip()
                if not key:
                    self.send_json({"ok": False, "error": "empty key"}, 400)
                    return
                modifiers = data.get("modifiers", [])
                if not isinstance(modifiers, list):
                    modifiers = []
                action = str(data.get("action", "press")).strip().lower()
                if action not in ("press", "down", "up"):
                    action = "press"
                self.send_json(press_key_with_wtype(key, modifiers, action))
        elif route == "/api/input/gamepad":
            axes = data.get("axes", {}) if isinstance(data.get("axes", {}), dict) else {}
            buttons = data.get("buttons", {}) if isinstance(data.get("buttons", {}), dict) else {}
            try:
                self.send_json(set_gamepad_state(axes, buttons))
            except Exception as exc:  # noqa: BLE001
                self.send_json({"ok": False, "error": str(exc)}, 500)
        elif route == "/api/clipboard":
            text = str(data.get("text", ""))[:100000]
            _clipboard_set_state(text, "phone")
            applied = clip_set_pc(text)
            self.send_json({"ok": True, "applied": applied, "clipboardTool": CLIPBOARD_TOOL})

    def do_POST(self) -> None:
        parsed = urlparse(self.path)
        route = parsed.path.rstrip("/") or "/"
        query = parse_qs(parsed.query)
        if not self._require_auth(route):
            return
        try:
            if route in ("/api/notify", "/api/push", "/api/clipboard", "/api/delete", "/api/rename", "/api/write", "/api/move", "/api/media", "/api/media/volume", "/api/power", "/api/launch", "/api/exec", "/api/notes", "/api/notes/delete", "/api/notes/duplicate", "/api/notes/attachments/delete", "/api/apks/delete", "/api/files/mkdir", "/api/terminal/sessions", "/api/terminal/input", "/api/terminal/resize", "/api/terminal/close", "/api/input/mouse", "/api/input/key", "/api/input/gamepad"):
                self.handle_json_route(route)
                return
            if route == "/api/notes/attachments/upload":
                length = int(self.headers.get("Content-Length", "0") or 0)
                if length <= 0:
                    self.send_json({"error": "empty body"}, 400)
                    return
                if length > 50 * 1024 * 1024:
                    self.send_json({"error": "attachment too large (max 50 MB)"}, 413)
                    return
                note_id = query.get("note", [""])[0]
                filename = query.get("filename", ["file.bin"])[0]
                ctype = query.get("contentType", [""])[0]
                data_bytes = self.rfile.read(length)
                while len(data_bytes) < length:
                    chunk = self.rfile.read(length - len(data_bytes))
                    if not chunk:
                        break
                    data_bytes += chunk
                try:
                    meta = add_note_attachment(note_id, filename, data_bytes, ctype)
                except KeyError:
                    self.send_json({"error": "note not found"}, 404)
                    return
                self.send_json({"ok": True, "attachment": meta})
                return
            if route == "/api/apks/upload":
                length = int(self.headers.get("Content-Length", "0") or 0)
                if length <= 0:
                    self.send_json({"error": "empty body"}, 400)
                    return
                if length > 300 * 1024 * 1024:
                    self.send_json({"error": "apk too large (max 300 MB)"}, 413)
                    return
                raw_name = query.get("filename", ["upload.apk"])[0]
                name = Path(raw_name).name.strip() or "upload.apk"
                if not name.lower().endswith(".apk"):
                    self.send_json({"error": "only .apk files"}, 400)
                    return
                APK_DIR.mkdir(parents=True, exist_ok=True)
                dest = APK_DIR / name
                if dest.exists():
                    dest = APK_DIR / f"{dest.stem}_{int(time.time())}.apk"
                remaining = length
                with dest.open("wb") as out:
                    while remaining > 0:
                        chunk = self.rfile.read(min(256 * 1024, remaining))
                        if not chunk:
                            break
                        out.write(chunk)
                        remaining -= len(chunk)
                meta = apk_info(dest)
                self.send_json({"ok": True, "savedAs": dest.name, "size": length - remaining,
                                "packageName": meta["packageName"], "versionCode": meta["versionCode"], "versionName": meta["versionName"]})
                return
            if route != "/api/upload":
                self.send_json({"error": "not found"}, 404)
                return
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0:
                self.send_json({"error": "empty body"}, 400)
                return
            raw_name = query.get("filename", ["upload.bin"])[0]
            name = Path(raw_name).name.strip() or "upload.bin"
            sub_rel = query.get("path", [""])[0]
            dest_dir = safe_path(INBOX_DIR, sub_rel)
            if dest_dir.exists() and not dest_dir.is_dir():
                self.send_json({"error": "path is not a directory"}, 400)
                return
            dest_dir.mkdir(parents=True, exist_ok=True)
            dest = dest_dir / name
            if dest.exists():
                stem, suffix = dest.stem, dest.suffix
                dest = dest_dir / f"{stem}_{int(time.time())}{suffix}"
            remaining = length
            with dest.open("wb") as out:
                while remaining > 0:
                    chunk = self.rfile.read(min(256 * 1024, remaining))
                    if not chunk:
                        break
                    out.write(chunk)
                    remaining -= len(chunk)
            self.send_json({"ok": True, "savedAs": dest.name, "size": length - remaining})
        except BrokenPipeError:
            pass
        except Exception as exc:  # noqa: BLE001
            try:
                self.send_json({"error": str(exc)}, 400)
            except Exception:
                pass



def find_aapt2():
    found = shutil.which("aapt2") or shutil.which("aapt")
    if found:
        return found
    roots = []
    if os.environ.get("ANDROID_HOME"):
        roots.append(Path(os.environ["ANDROID_HOME"]))
    if os.environ.get("ANDROID_SDK_ROOT"):
        roots.append(Path(os.environ["ANDROID_SDK_ROOT"]))
    roots.append(Path.home() / "Android" / "sdk")
    for root in roots:
        candidates = sorted((root / "build-tools").glob("*/aapt2"), reverse=True)
        if candidates:
            return str(candidates[0])
        candidates = sorted((root / "build-tools").glob("*/aapt"), reverse=True)
        if candidates:
            return str(candidates[0])
    return ""


_APK_INFO_CACHE: dict = {}


def apk_info(path: Path) -> dict:
    info = {"packageName": "", "versionCode": 0, "versionName": ""}
    aapt2 = find_aapt2()
    if not aapt2:
        return info
    try:
        stat = path.stat()
    except OSError:
        return info
    cache_key = (str(path), stat.st_size, stat.st_mtime_ns)
    if cache_key in _APK_INFO_CACHE:
        return dict(_APK_INFO_CACHE[cache_key])
    try:
        res = subprocess.run([aapt2, "dump", "badging", str(path)], capture_output=True, text=True, timeout=15)
        first = (res.stdout or "").splitlines()[0] if (res.stdout or "").splitlines() else ""
        match = re.search(r"package: name='([^']*)' versionCode='(\d+)' versionName='([^']*)'", first)
        if match:
            info = {
                "packageName": match.group(1),
                "versionCode": int(match.group(2)),
                "versionName": match.group(3),
            }
    except Exception:
        pass
    _APK_INFO_CACHE[cache_key] = dict(info)
    return info


def list_apks() -> list[dict]:
    if not APK_DIR.exists():
        return []
    files = []
    for child in sorted(APK_DIR.iterdir(), key=lambda p: p.name.lower()):
        if child.is_file() and child.suffix.lower() == ".apk":
            stat = child.stat()
            meta = apk_info(child)
            files.append(
                {
                    "name": child.name,
                    "path": child.name,
                    "isDir": False,
                    "size": stat.st_size,
                    "modified": int(stat.st_mtime),
                    "packageName": meta["packageName"],
                    "versionCode": meta["versionCode"],
                    "versionName": meta["versionName"],
                }
            )
    return files


def create_server(port: int = 8787):
    """Builds the HTTP server and background threads; caller owns serve/shutdown.

    Used by both the CLI (main) and the TUI desktop app, which sets the
    PASSWORD_HASH / SERVER_NICK globals before calling this.
    """
    for folder in (APK_DIR, SHARE_DIR, INBOX_DIR):
        folder.mkdir(parents=True, exist_ok=True)
    server = ThreadingHTTPServer(("0.0.0.0", port), Handler)
    server.daemon_threads = True
    # Background loops run once per process (the TUI app restarts only the
    # HTTP server); they read globals, so nick/port changes still apply.
    global _BG_THREADS_STARTED
    if not _BG_THREADS_STARTED:
        _BG_THREADS_STARTED = True
        threading.Thread(target=beacon_loop, args=(port,), daemon=True).start()
        if CLIPBOARD_TOOL:
            threading.Thread(target=clipboard_watch_loop, daemon=True).start()
        threading.Thread(target=gamepad_watchdog_loop, daemon=True).start()
    print("AndrewBridge server started", flush=True)
    print(f"  nick: {SERVER_NICK}  name: {socket.gethostname()}  platform: {PLATFORM}", flush=True)
    print(f"  primary IP: {primary_ip()}", flush=True)
    print(f"  address for phone: http://{primary_ip()}:{port}", flush=True)
    print(f"  password: {'set (SHA256)' if PASSWORD_HASH else 'not set (open LAN mode)'}", flush=True)
    print(f"  APK folder: {APK_DIR}", flush=True)
    print(f"  share folder: {SHARE_DIR}", flush=True)
    print(f"  inbox folder: {INBOX_DIR}", flush=True)
    print(f"  notes file: {NOTES_FILE}", flush=True)
    return server


def main() -> None:
    global APK_DIR, SHARE_DIR, INBOX_DIR, NOTES_FILE, PASSWORD_HASH, SERVER_NICK
    parser = argparse.ArgumentParser(description="AndrewBridge PC server")
    parser.add_argument("--port", type=int, default=8787)
    parser.add_argument("--apk-dir", type=Path, default=APK_DIR)
    parser.add_argument("--share-dir", type=Path, default=SHARE_DIR)
    parser.add_argument("--inbox-dir", type=Path, default=INBOX_DIR)
    parser.add_argument("--notes-file", type=Path, default=NOTES_FILE)
    parser.add_argument("--nick", default=SERVER_NICK, help="server nickname announced to phones")
    parser.add_argument("--password-hash", default=PASSWORD_HASH,
                        help="SHA256 hex of the LAN password (or plain text, hashed here); empty = open mode")
    args = parser.parse_args()

    APK_DIR = args.apk_dir.expanduser()
    SHARE_DIR = args.share_dir.expanduser()
    INBOX_DIR = args.inbox_dir.expanduser()
    NOTES_FILE = args.notes_file.expanduser()
    SERVER_NICK = (args.nick or "").strip() or socket.gethostname()
    PASSWORD_HASH = normalize_password_hash(args.password_hash)

    server = create_server(args.port)
    print("  Press Ctrl+C to stop.", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nStopped.", flush=True)
        server.shutdown()


if __name__ == "__main__":
    main()
