#!/usr/bin/env python3
"""Andrew's Bridge installer (Textual TUI, also the AppImage entry point).

Run it when no installation exists to install the app (per-user by default,
optionally system-wide with sudo), or when already installed to reinstall /
remove it. Every step is logged on screen; nothing happens without an
explicit confirmation showing exactly where things will be written.
"""

import locale
import os
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import bridge_install
from tui_app import ConfirmModal

from textual.app import App, ComposeResult
from textual.containers import Horizontal, Vertical
from textual.widgets import Button, Checkbox, Footer, Header, Label, RadioButton, RadioSet, RichLog
from textual import work

VERSION = "44-NSIG"


class InstallerApp(App):
    TITLE = "Andrew's Bridge — Installer"
    SUB_TITLE = VERSION
    CSS = """
    Screen { background: #14181d; color: #e8edf2; }
    Header { background: #0e7490; color: white; }
    Footer { background: #1d242e; }
    Vertical { height: 1fr; padding: 0 1; }
    Horizontal { height: auto; }
    Label { width: 1fr; }
    Label#titleLabel { text-style: bold; }
    Label#statusLabel { text-style: bold; color: #7dd3fc; margin-bottom: 1; }
    Label.muted { color: #93a3b5; }
    #log { height: 1fr; min-height: 4; border: solid #33404f; margin: 1 0; }
    Button { margin-right: 1; }
    ConfirmModal { align: center middle; }
    #confirmBox { width: 64; height: auto; border: thick #0e7490; background: #1d242e; padding: 1 2; }
    #confirmText { width: 1fr; margin-bottom: 1; }
    #confirmButtons { height: auto; }
    """

    def __init__(self):
        super().__init__()
        system_lang = (locale.getlocale()[0] or "").lower()
        self.lang = "ru" if system_lang.startswith("ru") else "en"

    def t(self, ru: str, en: str) -> str:
        return en if self.lang == "en" else ru

    def compose(self) -> ComposeResult:
        yield Header(show_clock=False)
        with Vertical():
            yield Label("Andrew's Bridge", id="titleLabel")
            yield Label("", id="statusLabel")
            yield Label("", id="pathsLabel", classes="muted")
            with RadioSet(id="scopeRadio"):
                yield RadioButton("", id="scopeUser", value=True)
                yield RadioButton("", id="scopeSystem")
            yield Checkbox("", id="purgeCheck")
            with Horizontal():
                yield Button("", id="actionButton", variant="primary")
                yield Button("", id="deleteButton", variant="error")
                yield Button("", id="quitButton")
            yield RichLog(id="log")
        yield Footer()

    def on_mount(self) -> None:
        self._apply_language()
        self.refresh_mode()
        if bridge_install.is_installed():
            self._log(self.t(
                "Приложение уже установлено — его можно запустить из списка приложений или командой andrew-bridge.",
                "The app is already installed — launch it from your app list or with the andrew-bridge command.",
            ))
        else:
            self._log(self.t("Приложение не установлено.", "The app is not installed yet."))

    def _apply_language(self) -> None:
        lang_en = self.lang == "en"
        self.query_one("#scopeUser", RadioButton).label = self.t(
            "Для текущего пользователя (без sudo)", "For the current user (no sudo)"
        )
        self.query_one("#scopeSystem", RadioButton).label = self.t(
            "Вся система (/opt, нужен sudo)", "System-wide (/opt, needs sudo)"
        )
        self.query_one("#purgeCheck", Checkbox).label = self.t(
            "Также удалить данные (andrewsbridgedata: заметки, файлы, входящие)",
            "Also delete data (andrewsbridgedata: notes, files, incoming)",
        )
        self.query_one("#quitButton", Button).label = self.t("Выход", "Quit")
        self.refresh_mode()

    def _log(self, line: str) -> None:
        try:
            self.query_one("#log", RichLog).write(line)
        except Exception:
            pass

    def _system_wide(self) -> bool:
        try:
            return self.query_one("#scopeRadio", RadioSet).pressed_button.id == "scopeSystem"
        except Exception:
            return False

    def refresh_mode(self) -> None:
        installed = bridge_install.is_installed()
        paths = bridge_install.installed_paths() or (
            bridge_install.system_paths() if self._system_wide() else bridge_install.user_paths()
        )
        if installed:
            self.query_one("#statusLabel", Label).update(
                self.t(
                    "Andrew's Bridge уже установлен — запустить его можно через список приложений "
                    "(или командой andrew-bridge). Ниже можно переустановить или удалить.",
                    "Andrew's Bridge is already installed — launch it from your app list "
                    "(or with the andrew-bridge command). Reinstall or remove it below.",
                )
            )
            self.query_one("#actionButton", Button).label = self.t("Переустановить", "Reinstall")
            self.query_one("#deleteButton", Button).visible = True
            self.query_one("#purgeCheck", Checkbox).visible = True
            self.query_one("#scopeRadio", RadioSet).visible = False
        else:
            self.query_one("#statusLabel", Label).update(
                self.t("Приложение не установлено.", "The app is not installed yet.")
            )
            self.query_one("#actionButton", Button).label = self.t("Установить", "Install")
            self.query_one("#deleteButton", Button).visible = False
            self.query_one("#purgeCheck", Checkbox).visible = False
            self.query_one("#scopeRadio", RadioSet).visible = True
        self.query_one("#pathsLabel", Label).update(
            self.t(
                f"Файлы: {paths['install_dir']}\nКоманда: {paths['launcher']}\n"
                f"Пункт меню: {paths['desktop']}\nДанные/конфиг: {paths['data_dir']}",
                f"Files: {paths['install_dir']}\nCommand: {paths['launcher']}\n"
                f"Menu entry: {paths['desktop']}\nData/config: {paths['data_dir']}",
            )
        )

    def on_radio_set_changed(self, event: RadioSet.Changed) -> None:
        self.refresh_mode()

    async def on_button_pressed(self, event: Button.Pressed) -> None:
        button_id = event.button.id or ""
        if button_id == "quitButton":
            self.exit()
        elif button_id == "actionButton":
            self._install_flow()
        elif button_id == "deleteButton":
            self._uninstall_flow()

    @work
    async def _install_flow(self) -> None:
        system = self._system_wide()
        paths = bridge_install.system_paths() if system else bridge_install.user_paths()
        message = self.t(
            f"Установить Andrew's Bridge?\n\n"
            f"Файлы приложения: {paths['install_dir']}\n"
            f"Команда запуска: {paths['launcher']}\n"
            f"Пункт меню: {paths['desktop']}\n"
            f"Данные и конфиг: {paths['data_dir']}\n\n"
            + ("Потребуется sudo для записи в системные каталоги." if system else "sudo не потребуется."),
            f"Install Andrew's Bridge?\n\n"
            f"App files: {paths['install_dir']}\n"
            f"Launcher command: {paths['launcher']}\n"
            f"Menu entry: {paths['desktop']}\n"
            f"Data and config: {paths['data_dir']}\n\n"
            + ("sudo will be needed to write to system directories." if system else "No sudo needed."),
        )
        confirmed = await self.push_screen_wait(
            ConfirmModal(message, self.t("Установить", "Install"), self.t("Отмена", "Cancel"))
        )
        if not confirmed:
            return
        self._log(self.t("Начинаю установку…", "Starting installation…"))
        needs_sudo = system and not os.access("/opt", os.W_OK)
        try:
            if needs_sudo:
                with self.suspend():
                    bridge_install.install_app(
                        system_wide=True,
                        log=lambda line: print(line, flush=True),
                        sudo_runner=lambda cmd, stdin_text=None: subprocess.run(
                            ["sudo"] + cmd, input=stdin_text, text=True, check=True
                        ),
                    )
            else:
                bridge_install.install_app(
                    system_wide=system,
                    log=self._log,
                    sudo_runner=None,
                )
        except Exception as exc:  # noqa: BLE001
            self._log(self.t(f"Ошибка установки: {exc}", f"Install error: {exc}"))
            return
        self._log(self.t(
            "Готово. Запустите приложение из списка приложений или командой andrew-bridge.",
            "Done. Launch the app from your app list or with the andrew-bridge command.",
        ))
        self.refresh_mode()

    @work
    async def _uninstall_flow(self) -> None:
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
        self._log(self.t("Удаляю…", "Removing…"))
        try:
            installed = bridge_install.installed_paths()
            needs_sudo = bool(
                installed
                and str(installed["install_dir"]).startswith("/opt")
                and not os.access(installed["install_dir"].parent, os.W_OK)
            )
            if needs_sudo:
                self._log(self.t("Потребуется sudo для удаления системной установки.", "sudo will be needed to remove the system-wide install."))
                with self.suspend():
                    removed = bridge_install.uninstall_app(
                        purge,
                        log=lambda line: print(line, flush=True),
                        sudo_runner=lambda cmd, stdin_text=None: subprocess.run(
                            ["sudo"] + cmd, input=stdin_text, text=True, check=True
                        ),
                    )
            else:
                removed = bridge_install.uninstall_app(purge, log=self._log)
        except Exception as exc:  # noqa: BLE001
            self._log(self.t(f"Ошибка удаления: {exc}", f"Remove error: {exc}"))
            return
        self._log(self.t(f"Готово, удалено путей: {len(removed)}", f"Done, removed paths: {len(removed)}"))
        self.refresh_mode()


def main(argv: list[str] | None = None) -> int:
    args = list(sys.argv[1:] if argv is None else argv)
    if "--check" in args:
        print(f"installed: {bridge_install.is_installed()}")
        print(f"user paths: {bridge_install.user_paths()}")
        print(f"system paths: {bridge_install.system_paths()}")
        return 0
    app = InstallerApp()
    app.run()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
