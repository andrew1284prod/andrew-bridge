"""Shared install/uninstall logic for Andrew's Bridge (Linux).

Used by the TUI app (server/tui_app.py), the AppImage installer
(server/installer_app.py) and mirrored by packaging/linux/uninstall.sh.
All destructive steps are logged through the caller's log callback.
"""

import getpass
import json
import os
import shutil
import signal
import subprocess
import sys
import time
from pathlib import Path

DATA_DIR_NAME = "andrewsbridgedata"

# Entries that used to live in the old ~/apkshare folder.
LEGACY_DATA_ENTRIES = ("apks", "shared", "inbox", "note-attachments", "notes.json", "notifications.log")


def sys_executable() -> str:
    return sys.executable or shutil.which("python3") or "/usr/bin/python3"


def _env_data_dir() -> Path | None:
    env = os.environ.get("ANDREWS_BRIDGE_DATA", "").strip()
    return Path(env).expanduser() if env else None


def _install_base() -> Path:
    """Directory holding the installed binaries (data lives inside it)."""
    payload = payload_dir()
    # Installed layouts: ~/.local/share/andrew-bridge or /opt/andrew-bridge.
    # Repo (server/) and AppImage (usr/lib/andrew-bridge) payloads fall
    # through to the per-user install location.
    if payload.name == "andrew-bridge" and payload.parent.name in ("share", "opt"):
        return payload
    return Path.home() / ".local" / "share" / "andrew-bridge"


def default_data_dir() -> Path:
    env_dir = _env_data_dir()
    if env_dir is not None:
        return env_dir
    return _install_base() / DATA_DIR_NAME


def _data_dir_for(install_dir: Path) -> Path:
    env_dir = _env_data_dir()
    return env_dir if env_dir is not None else install_dir / DATA_DIR_NAME


def user_paths() -> dict[str, Path]:
    local = Path.home() / ".local"
    install_dir = local / "share" / "andrew-bridge"
    return {
        "install_dir": install_dir,
        "launcher": local / "bin" / "andrew-bridge",
        "desktop": local / "share" / "applications" / "andrew-bridge.desktop",
        "icon": local / "share" / "icons" / "hicolor" / "scalable" / "apps" / "andrew-bridge.svg",
        "data_dir": _data_dir_for(install_dir),
    }


def system_paths() -> dict[str, Path]:
    install_dir = Path("/opt/andrew-bridge")
    return {
        "install_dir": install_dir,
        "launcher": Path("/usr/local/bin/andrew-bridge"),
        "desktop": Path("/usr/share/applications/andrew-bridge.desktop"),
        "icon": Path("/usr/share/icons/hicolor/scalable/apps/andrew-bridge.svg"),
        "data_dir": _data_dir_for(install_dir),
    }


def payload_dir() -> Path:
    return Path(__file__).resolve().parent


def is_installed() -> bool:
    for paths in (user_paths(), system_paths()):
        if (paths["install_dir"] / "tui_app.py").is_file() and paths["desktop"].is_file():
            return True
    return False


def installed_paths() -> dict[str, Path] | None:
    for paths in (user_paths(), system_paths()):
        if (paths["install_dir"] / "tui_app.py").is_file():
            return paths
    return None


def _legacy_config_dirs() -> list[Path]:
    home = Path.home()
    return [
        home / "Projects" / "InDevByMyself" / "andrew-bridge-data",
        home / ".local" / "share" / "andrew-bridge-data",
    ]


def migrate_legacy_data(log=lambda line: None, data_dir: Path | None = None) -> Path:
    """One-time migration into andrewsbridgedata: copies a legacy config and
    moves known data entries from the old apkshare folder. Idempotent and
    never raises — a failed migration must not stop the app from starting."""
    target = Path(data_dir) if data_dir is not None else default_data_dir()
    try:
        home = Path.home()
        legacy_cfg_dir: Path | None = None
        legacy_cfg: dict = {}
        for cand in _legacy_config_dirs():
            cfg_path = cand / "config.json"
            if cfg_path.is_file():
                legacy_cfg_dir = cand
                try:
                    raw = json.loads(cfg_path.read_text(encoding="utf-8"))
                    if isinstance(raw, dict):
                        legacy_cfg = raw
                except Exception:
                    pass
                break

        target_cfg = target / "config.json"
        same_dir = legacy_cfg_dir is not None and os.path.normpath(str(legacy_cfg_dir)) == os.path.normpath(str(target))
        if legacy_cfg_dir is not None and not same_dir and not target_cfg.is_file():
            target.mkdir(parents=True, exist_ok=True)
            migrated = {k: v for k, v in legacy_cfg.items() if k != "apkshare_root"}
            migrated["data_root"] = str(target)
            tmp = target_cfg.with_suffix(".json.tmp")
            tmp.write_text(json.dumps(migrated, ensure_ascii=False, indent=2), encoding="utf-8")
            tmp.replace(target_cfg)
            log(f"migrated config: {legacy_cfg_dir / 'config.json'} -> {target_cfg}")

        legacy_roots: list[Path] = []
        old_root = legacy_cfg.get("apkshare_root") or legacy_cfg.get("data_root")
        if old_root:
            legacy_roots.append(Path(str(old_root)).expanduser())
        legacy_roots.append(home / "apkshare")

        target_empty = not any((target / entry).exists() for entry in LEGACY_DATA_ENTRIES)
        if target_empty:
            seen: set[str] = set()
            for root in legacy_roots:
                key = os.path.normpath(str(root))
                if key in seen or key == os.path.normpath(str(target)) or not root.is_dir():
                    continue
                seen.add(key)
                for entry in LEGACY_DATA_ENTRIES:
                    src = root / entry
                    if src.exists():
                        target.mkdir(parents=True, exist_ok=True)
                        shutil.move(str(src), str(target / entry))
                        log(f"moved data: {src} -> {target / entry}")
                if any((target / entry).exists() for entry in LEGACY_DATA_ENTRIES):
                    break
    except Exception as exc:  # noqa: BLE001
        log(f"WARNING: legacy data migration failed: {exc}")
    return target


def _desktop_content(exec_path: str) -> str:
    return (
        "[Desktop Entry]\n"
        "Type=Application\n"
        "Version=1.0\n"
        "Name=Andrew's Bridge\n"
        "Comment=Сервер Andrew's Bridge (TUI): файлы, уведомления и геймпад телефона на ПК\n"
        f"Exec={exec_path}\n"
        "Icon=andrew-bridge\n"
        "Terminal=true\n"
        "Categories=Network;RemoteAccess;\n"
        "Keywords=bridge;server;android;gamepad;\n"
        "StartupWMClass=AndrewsBridge\n"
    )


def _bundled_python(payload: Path) -> Path | None:
    # AppImage layout: usr/lib/andrew-bridge (this file) + usr/lib/python312
    candidate = payload.parent / "python312" / "bin" / "python3"
    return candidate if candidate.is_file() else None


def _run(cmd: list[str], log) -> None:
    log("$ " + " ".join(cmd))
    result = subprocess.run(cmd, capture_output=True, text=True, timeout=600)
    if result.stdout.strip():
        log(result.stdout.strip())
    if result.returncode != 0:
        raise RuntimeError(f"command failed ({result.returncode}): {' '.join(cmd)}\n{result.stderr.strip()}")


def runtime_dep_hint() -> str | None:
    """Return install hint for optional screen-stream dep if missing."""
    if shutil.which("gst-inspect-1.0"):
        r = subprocess.run(["gst-inspect-1.0", "pipewiresrc"], capture_output=True, text=True)
        if r.returncode == 0:
            return None
    # map common distros
    if shutil.which("xbps-install"):
        return "sudo xbps-install -Sy gstreamer1-pipewire"
    if shutil.which("apt-get"):
        return "sudo apt-get install -y gstreamer1.0-pipewire"
    if shutil.which("pacman"):
        return "sudo pacman -S --needed gst-plugin-pipewire"
    if shutil.which("dnf"):
        return "sudo dnf install -y gstreamer1-plugin-pipewire pipewire-gstreamer"
    if shutil.which("zypper"):
        return "sudo zypper install -y gstreamer-plugin-pipewire"
    if shutil.which("apk"):
        return "sudo apk add gst-plugins-good pipewire-gstreamer"
    return "install your distro's GStreamer PipeWire plugin (pipewiresrc) for universal Wayland screen streaming"


def install_app(system_wide: bool, log, sudo_runner=None) -> dict[str, Path]:
    """Installs the app payload. sudo_runner(cmd_list) runs a command through
    sudo (used only for system-wide installs); None means direct execution."""
    paths = system_paths() if system_wide else user_paths()
    payload = payload_dir()
    install_dir: Path = paths["install_dir"]
    log(f"install target: {install_dir}")
    log(f"data dir (config and app data, inside the install dir): {paths['data_dir']}")
    needs_sudo = system_wide and not os.access(install_dir.parent, os.W_OK)

    def run_privileged(cmd: list[str]) -> None:
        if needs_sudo:
            if sudo_runner is None:
                raise RuntimeError("system-wide install needs sudo, but no sudo runner was provided")
            sudo_runner(cmd)
        else:
            _run(cmd, log)

    # directories
    run_privileged(["mkdir", "-p", str(install_dir), str(paths["data_dir"]), str(paths["launcher"].parent),
                    str(paths["desktop"].parent), str(paths["icon"].parent)])
    # code files
    for name in ("pc_server.py", "tui_app.py", "installer_app.py", "bridge_install.py", "tray_app.py", "portal_screencast.py"):
        src = payload / name
        if src.is_file():
            run_privileged(["cp", str(src), str(install_dir / name)])
            log(f"copied {name}")
    assets = payload / "assets"
    if assets.is_dir():
        # rm first: plain `cp -r src dst` nests src inside dst on reinstall
        run_privileged(["rm", "-rf", str(install_dir / "assets")])
        run_privileged(["cp", "-r", str(assets), str(install_dir / "assets")])
        log("copied assets/")

    # python runtime: bundled (AppImage) -> copy it; else venv+textual or system python
    bundled = _bundled_python(payload)
    if bundled is not None:
        log(f"bundled python found: {bundled} — copying runtime")
        dst_python = install_dir / "python312"
        run_privileged(["rm", "-rf", str(dst_python)])
        run_privileged(["cp", "-r", str(bundled.parent.parent), str(dst_python)])
        python_exe = dst_python / "bin" / "python3"
    else:
        probe_exe = None
        for candidate in (sys_executable(), shutil.which("python3")):
            if candidate and subprocess.run(
                [candidate, "-c", "import textual"], capture_output=True, timeout=30
            ).returncode == 0:
                probe_exe = candidate
                break
        if probe_exe is not None:
            log(f"textual found in {probe_exe} — using it")
            python_exe = Path(probe_exe)
        else:
            venv_dir = install_dir / "venv"
            log(f"textual not in system python — creating venv at {venv_dir}")
            run_privileged(["python3", "-m", "venv", str(venv_dir)])
            python_exe = venv_dir / "bin" / "python"
            run_privileged([str(python_exe), "-m", "pip", "install", "--quiet", "textual>=8,<9", "dbus-fast>=2,<4"])
    log(f"python: {python_exe}")

    launcher = paths["launcher"]
    launcher_content = f'#!/bin/sh\nexec "{python_exe}" "{install_dir}/tui_app.py" "$@"\n'
    if needs_sudo:
        sudo_runner(["install", "-m", "755", "/dev/stdin", str(launcher)], stdin_text=launcher_content)
    else:
        launcher.write_text(launcher_content, encoding="utf-8")
        launcher.chmod(0o755)
    log(f"launcher: {launcher}")

    desktop_content = _desktop_content(str(launcher))
    if needs_sudo:
        sudo_runner(["install", "-m", "644", "/dev/stdin", str(paths["desktop"])], stdin_text=desktop_content)
    else:
        paths["desktop"].write_text(desktop_content, encoding="utf-8")
    log(f"desktop entry: {paths['desktop']}")

    svg_src = payload.parent / "packaging" / "linux" / "andrew-bridge.svg"
    if not svg_src.is_file():
        svg_src = payload / "assets" / "andrew-bridge-logo.svg"
    if svg_src.is_file():
        run_privileged(["cp", str(svg_src), str(paths["icon"])])
        log(f"icon: {paths['icon']}")

    if system_wide:
        # Data lives next to the binaries (/opt/...), but the app runs as the
        # user, so hand the data dir over to them.
        try:
            owner = getpass.getuser()
        except Exception:
            owner = None
        if owner:
            run_privileged(["chown", owner, str(paths["data_dir"])])
    paths["data_dir"].mkdir(parents=True, exist_ok=True)
    migrate_legacy_data(log, paths["data_dir"])
    log(f"data dir ready: {paths['data_dir']}")
    for cache_cmd in (
        ["update-desktop-database", str(paths["desktop"].parent)],
        ["gtk-update-icon-cache", "-f", "-t", str(paths["icon"].parent.parent.parent.parent)],
    ):
        if shutil.which(cache_cmd[0]):
            try:
                subprocess.run(cache_cmd, capture_output=True, timeout=30)
            except Exception:
                pass
    hint = runtime_dep_hint()
    if hint:
        log(f"WARNING: screen stream PipeWire plugin missing. For universal Wayland portal streaming run: {hint}")
    else:
        log("screen stream PipeWire plugin: ok")
    return paths


def daemon_pidfile(data_dir: Path) -> Path:
    return Path(data_dir) / "server.pid"


def tray_pidfile(data_dir: Path) -> Path:
    return Path(data_dir) / "tray.pid"


def read_pidfile(path: Path) -> int | None:
    try:
        pid = int(Path(path).read_text(encoding="utf-8").strip())
        return pid if pid > 0 else None
    except Exception:
        return None


def pid_alive(pid: int | None) -> bool:
    if not pid:
        return False
    try:
        os.kill(pid, 0)
        return True
    except PermissionError:
        return True
    except OSError:
        return False


def daemon_pid(data_dir: Path) -> int | None:
    pid = read_pidfile(daemon_pidfile(data_dir))
    return pid if pid_alive(pid) else None


def spawn_background_server(data_dir: Path, nick: str, password_hash: str, port: int) -> int:
    """Starts pc_server.py detached (survives the TUI/terminal closing)."""
    data_dir = Path(data_dir)
    data_dir.mkdir(parents=True, exist_ok=True)
    script = payload_dir() / "pc_server.py"
    args = [
        sys.executable, str(script),
        "--port", str(int(port)),
        "--nick", nick or "PC",
        "--apk-dir", str(data_dir / "apks"),
        "--share-dir", str(data_dir / "shared"),
        "--inbox-dir", str(data_dir / "inbox"),
        "--notes-file", str(data_dir / "notes.json"),
    ]
    if password_hash:
        args += ["--password-hash", password_hash]
    logf = open(data_dir / "server.log", "ab")
    proc = subprocess.Popen(
        args, stdout=logf, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL,
        start_new_session=True, cwd=str(payload_dir()),
    )
    daemon_pidfile(data_dir).write_text(str(proc.pid), encoding="utf-8")
    return proc.pid


def _stop_pid(pid: int | None, pidfile: Path) -> bool:
    if not pid_alive(pid):
        try:
            pidfile.unlink(missing_ok=True)
        except OSError:
            pass
        return False
    try:
        os.kill(pid, signal.SIGTERM)
    except OSError:
        return False
    for _ in range(30):
        if not pid_alive(pid):
            break
        time.sleep(0.1)
    else:
        try:
            os.kill(pid, signal.SIGKILL)
        except OSError:
            pass
    try:
        pidfile.unlink(missing_ok=True)
    except OSError:
        pass
    return True


def stop_background_server(data_dir: Path) -> bool:
    return _stop_pid(read_pidfile(daemon_pidfile(data_dir)), daemon_pidfile(data_dir))


def spawn_tray_helper(data_dir: Path) -> int | None:
    """Starts the tray icon helper (detached); returns its pid or None."""
    data_dir = Path(data_dir)
    existing = read_pidfile(tray_pidfile(data_dir))
    if pid_alive(existing):
        return existing
    script = payload_dir() / "tray_app.py"
    if not script.is_file():
        return None
    data_dir.mkdir(parents=True, exist_ok=True)
    logf = open(data_dir / "tray.log", "ab")
    proc = subprocess.Popen(
        [sys.executable, str(script), "--data-dir", str(data_dir)],
        stdout=logf, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL,
        start_new_session=True, cwd=str(payload_dir()),
    )
    tray_pidfile(data_dir).write_text(str(proc.pid), encoding="utf-8")
    return proc.pid


def stop_tray_helper(data_dir: Path) -> bool:
    return _stop_pid(read_pidfile(tray_pidfile(data_dir)), tray_pidfile(data_dir))


def _kill_bridge_processes(log) -> None:
    try:
        out = subprocess.run(
            ["pgrep", "-f", "andrew-bridge/tui_app\\.py|[A]ndrewsBridge\\.exe"],
            capture_output=True, text=True, timeout=10,
        )
    except Exception:
        return
    for pid_text in out.stdout.split():
        try:
            pid = int(pid_text)
        except ValueError:
            continue
        if pid == os.getpid():
            continue
        try:
            os.kill(pid, 15)
            log(f"killed process {pid}")
        except OSError:
            pass


def uninstall_app(purge_data: bool, log, sudo_runner=None) -> list[Path]:
    """Removes the installed app: binaries, launcher, menu entry and icon.

    App data (andrewsbridgedata inside the install dir: config.json, notes,
    shared/inbox files) is kept unless purge_data is set; without purge only
    config.json is removed so a leftover password hash does not linger.
    sudo_runner(cmd_list) is used for targets the user cannot remove directly
    (system-wide installs under /opt etc.); None means no privilege escalation.
    Returns removed paths."""
    paths = installed_paths() or user_paths()
    data_dir: Path = paths["data_dir"]

    def _read_cfg(path: Path) -> dict:
        try:
            raw = json.loads(path.read_text(encoding="utf-8"))
            return raw if isinstance(raw, dict) else {}
        except Exception:
            return {}

    cfg = _read_cfg(data_dir / "config.json")
    if not cfg:
        for legacy_dir in _legacy_config_dirs():
            cfg = _read_cfg(legacy_dir / "config.json")
            if cfg:
                break
    data_root = Path(str(cfg.get("data_root") or cfg.get("apkshare_root") or data_dir)).expanduser()
    legacy_roots = [data_root, Path.home() / "apkshare"]

    _kill_bridge_processes(log)
    removed: list[Path] = []

    def _remove(target: Path) -> bool:
        if target.is_dir() and not target.is_symlink():
            shutil.rmtree(target, ignore_errors=True)
        elif target.exists() or target.is_symlink():
            try:
                target.unlink(missing_ok=True)
            except OSError:
                pass
        if target.exists() or target.is_symlink():
            if sudo_runner is None:
                return False
            log(f"needs sudo to remove: {target}")
            try:
                sudo_runner(["rm", "-rf", str(target)])
            except Exception as exc:  # noqa: BLE001
                log(f"WARNING: sudo could not remove {target}: {exc}")
                return False
        return not (target.exists() or target.is_symlink())

    def _remove_logged(target: Path) -> None:
        if not (target.exists() or target.is_symlink()):
            return
        if _remove(target):
            removed.append(target)
            log(f"removed {target}")
        else:
            log(f"WARNING: could not remove {target}")

    def _remove_install(install_dir: Path) -> None:
        # Binaries only: everything in the install dir except the data dir.
        if not install_dir.is_dir():
            return
        for child in sorted(install_dir.iterdir()):
            if child.name == DATA_DIR_NAME:
                continue
            _remove_logged(child)

    for flavour in (user_paths(), system_paths()):
        _remove_install(flavour["install_dir"])
        _remove_logged(flavour["launcher"])
        _remove_logged(flavour["desktop"])
        _remove_logged(flavour["icon"])

    # Wine-integration leftovers from the old Windows-build experiment: a
    # generated .desktop stub under wine/Programs plus a hashed icon file.
    # Neither our installer writes them nor anything else removes them.
    wine_apps = Path.home() / ".local" / "share" / "applications" / "wine" / "Programs" / "Andrew's Bridge"
    _remove_logged(wine_apps)
    for icon in (Path.home() / ".local" / "share" / "icons" / "hicolor").glob("*/apps/*_AndrewsBridge.0.png"):
        _remove_logged(icon)

    if purge_data:
        seen: set[str] = set()
        for root in [data_dir, *legacy_roots]:
            key = os.path.normpath(str(root))
            if key in seen:
                continue
            seen.add(key)
            if root.name in (DATA_DIR_NAME, "apkshare") and len(root.parts) >= 4 and root.exists():
                if _remove(root):
                    removed.append(root)
                    log(f"purged data folder {root}")
                else:
                    log(f"WARNING: could not purge {root}")
            elif root.exists():
                log(f"WARNING: refusing to purge suspicious path {root}")
    else:
        # Keep user files/notes, drop only the config (password hash inside).
        _remove_logged(data_dir / "config.json")
        log(f"kept app data in {data_dir} (pass purge to delete it too)")

    if purge_data:
        for flavour in (user_paths(), system_paths()):
            install_dir = flavour["install_dir"]
            if install_dir.is_dir() and not any(install_dir.iterdir()):
                _remove_logged(install_dir)

    # Legacy config-only dirs from before andrewsbridgedata.
    for legacy_dir in _legacy_config_dirs():
        if os.path.normpath(str(legacy_dir)) == os.path.normpath(str(data_dir)):
            continue
        _remove_logged(legacy_dir)
    for cache_cmd in (
        ["update-desktop-database", str(user_paths()["desktop"].parent)],
        ["gtk-update-icon-cache", "-f", "-t", str(user_paths()["icon"].parent.parent.parent.parent)],
    ):
        if shutil.which(cache_cmd[0]):
            try:
                subprocess.run(cache_cmd, capture_output=True, timeout=30)
            except Exception:
                pass
    return removed
