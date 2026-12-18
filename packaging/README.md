# Сервер Andrew's Bridge 43-Yolo (Linux, TUI)

Сервер — Python (`server/pc_server.py`, только stdlib), управление — терминальный TUI на Textual (`server/tui_app.py`). Сервер больше не умеет Windows-специфику (терминал, uinput — Linux-only механики).

## Linux (любой дистрибутив)

```sh
packaging/linux/install.sh
andrew-bridge   # или пункт «Andrew's Bridge» в меню приложений (откроется в терминале)
```

Ставит код в `~/.local/share/andrew-bridge`, команду в `~/.local/bin`, `.desktop`-файл (Terminal=true) и иконку. Нужен только python3 ≥ 3.10 и pip: Textual для TUI ставится в venv внутри папки установки (системные пакеты не трогаются, sudo не нужен). Установщик с дебагом (ANDREWS_BRIDGE_DEBUG=1 — пошаговый вывод): проверяет версию Python и stdlib-модули, компилируемость исходников, доступность `/dev/uinput` (предупреждения, не фатально), прогоняет smoke-тест `tui_app.py --check` и валидирует .desktop. Удаление — пункт «Удалить Andrew's Bridge» в самом TUI или `packaging/linux/uninstall.sh [--purge-data]`.

Все данные приложения (config.json: ник, SHA256-хэш пароля, порт, язык; рядом — apks/shared/inbox и заметки) лежат в папке `andrewsbridgedata` внутри папки установки — по умолчанию `~/.local/share/andrew-bridge/andrewsbridgedata` (переопределение: `ANDREWS_BRIDGE_DATA` или `--data-dir`). Все правки в TUI автосейвятся в конфиг немедленно; пароль в конфиге хранится только хэшем.

Виртуальный геймпад требует доступа к `/dev/uinput` (группа `input` или udev-правило) — без него геймпад вернёт понятную ошибку, остальное заработает.

## AppImage (один файл, любой современный дистрибутив x86_64)

```sh
packaging/linux/build-appimage.sh   # соберёт dist/AndrewsBridge-x86_64.AppImage (36 МБ)
chmod +x AndrewsBridge-x86_64.AppImage
./AndrewsBridge-x86_64.AppImage      # запустится УСТАНОВЩИК
```

AppImage — это установщик одним файлом, а не само приложение. При запуске он смотрит, установлено ли приложение уже: если да — прямо говорит «уже установлено, запускай из списка приложений» и предлагает переустановить или удалить; если нет — ведёт установку для текущего пользователя (без sudo) или системно в `/opt` (с sudo, пароль спросит терминал). Каждое действие — только после подтверждения, где видны все пути, а каждый шаг пишется в лог на экране. Внутри — standalone Python (python-build-standalone) с уже вшитым Textual и код приложения, системный Python не нужен; установщик копирует рантайм в папку приложения, поэтому после установки AppImage можно удалять. Данные/конфиг — в `andrewsbridgedata` внутри папки установки (`~/.local/share/andrew-bridge/andrewsbridgedata`, переопределение `ANDREWS_BRIDGE_DATA`). Готовый собранный файл лежит в `dist/`.

## Без TUI (headless)

```sh
python3 server/pc_server.py --port 8787 --nick MyPC --password-hash <sha256hex>
# или: ANDREWS_BRIDGE_NICK=MyPC ANDREWS_BRIDGE_PASSWORD_HASH=<sha256hex> python3 server/pc_server.py
```

Пустой пароль = открытый режим для локальной сети (обратная совместимость).
