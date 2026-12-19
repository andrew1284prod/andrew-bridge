<div align="center">

<img src="server/assets/andrew-bridge-logo.svg" alt="Andrew's Bridge" width="128">

# Andrew's Bridge

**Телефон и ПК в одной локальной сети:** файлы, уведомления, буфер обмена,
заметки, терминал, медиа, мышь/клавиатура и виртуальный геймпад —
всё управляется с телефона, сервер живёт на ПК.

[![Latest release](https://img.shields.io/github/v/release/andrew1284prod/andrew-bridge?label=release)](https://github.com/andrew1284prod/andrew-bridge/releases)
[![Android](https://img.shields.io/badge/Android-API%2029%2B-green)](#)
[![Python](https://img.shields.io/badge/Python-%E2%89%A5%203.10-blue)](#)
[![Platform](https://img.shields.io/badge/platform-Linux-lightgrey)](#)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)

</div>

> 🇷🇺 Основной текст — на русском. Коротко по-английски: *Andrew's Bridge lets an
> Android phone control a Linux PC over the local network — shared files,
> notifications, notes, a terminal, media controls and a virtual gamepad
> (via `/dev/uinput`). The PC side is a Python server with a Textual TUI.*

## Возможности

- **Файлы** — две папки: присланное с телефона (`inbox`) и общее с ПК
  (`shared`). Превью картинок/видео, скачивание, для папки телефона —
  добавление, переименование, удаление и правка текстовых файлов.
- **APK с ПК** — телефон видит APK из папки сервера, сравнивает версии с
  установленными и предлагает установить/обновить/удалить.
- **Уведомления и буфер обмена** — уведомления телефона всплывают на ПК,
  на телефон можно пушить с ПК; синхронизация буфера обмена (опционально).
- **Заметки** — список с поиском, тегами, закреплением, архивом,
  дублированием и вложениями (фото/файлы до 50 МБ), редактируются и с телефона,
  и из TUI на ПК.
- **Управление ПК** — питание (выключение/перезагрузка/сон), медиа
  (MPRIS-плееры и PlayListPlayer: трек, позиция, громкость), мониторинг
  системы (CPU/RAM/диск/температуры/сеть).
- **Геймпад** — полноэкранный геймпад телефона, пресеты раскладки, редактор
  кнопок и ремаппинг, виртуальный контроллер на ПК через `/dev/uinput`,
  вибрация из игр обратно на телефон.
- **Терминал** — настоящие PTY-сессии shell на ПК (несколько сессий, ввод,
  быстрые клавиши), выполняются под пользователем владельца.
- **Фоновая служба** — перезапуск после перезагрузки телефона, опрос
  уведомлений в фоне. Автоподключение настраивается отдельно для каждого ПК
  тумблером на главном экране (по UDP-beacon, даже если сменился IP), там же
  кнопка «Отключиться от этого ПК».
- **Язык** — интерфейс телефона и TUI: русский/английский; на телефоне язык
  переключается мини-кнопкой рядом с иконкой темы в шапке (с побуквенной
  анимацией), по умолчанию — язык системы.
- **Обновления приложения** — раздел «Обновления» рядом с Credits (всегда
  предпоследний, двигать нельзя, скрыть можно): при запуске приложение
  сверяется с последним GitHub-релизом, о доступном билде предупреждает
  значок «!», обновление скачивается и ставится прямо из приложения.
  Проверка отключается в настройках (есть режим «только Wi-Fi»). Там же
  видна версия подключённого сервера и их совместимость.

## Быстрый старт

Телефон и ПК должны быть в одной сети (один роутер или хотспот телефона).

### 1. Сервер на ПК (Linux)

**Вариант A — установщик одним файлом (рекомендуется).** Скачай
`AndrewsBridge-x86_64.AppImage` из [последнего релиза](https://github.com/andrew1284prod/andrew-bridge/releases):

```sh
chmod +x AndrewsBridge-x86_64.AppImage
./AndrewsBridge-x86_64.AppImage   # запустится установщик
```

AppImage — это установщик, а не само приложение: он ставит приложение для
текущего пользователя (без sudo) или системно в `/opt` (с sudo), либо
переустанавливает/удаляет уже установленное. Внутри — standalone Python с
вшитым Textual, системный Python не нужен. После установки AppImage можно
удалять.

**Вариант B — из исходников:**

```sh
git clone https://github.com/andrew1284prod/andrew-bridge.git
cd andrew-bridge
packaging/linux/install.sh
andrew-bridge   # или пункт «Andrew's Bridge» в меню приложений
```

Нужны только `python3 >= 3.10` и `pip`. Код ставится в
`~/.local/share/andrew-bridge`, Textual — в venv внутри папки установки,
системные пакеты не трогаются, sudo не нужен. Удаление:
`packaging/linux/uninstall.sh` (данные пользователя при этом сохраняются;
полная чистка — с флагом `--purge-data`).

### 2. Приложение на телефон (Android)

Скачай APK из последнего релиза и установи (понадобится разрешить установку
из неизвестных источников для браузера/файлового менеджера). Там же, на
экране телефона, разреши доступ к уведомлениям, если нужны уведомления
телефона на ПК.

### 3. Подключение

Запусти TUI на ПК (вкладка «Сервер»): ник, необязательный пароль (хранится
только SHA256-хэш), порт `8787`. Телефон находит сервер по UDP-beacon и
подключается по нику — даже если у ПК сменился IP.

Все данные приложения (конфиг, заметки, папки `apks/shared/inbox`) лежат в
`andrewsbridgedata` внутри папки установки —
по умолчанию `~/.local/share/andrew-bridge/andrewsbridgedata`
(переопределение: `ANDREWS_BRIDGE_DATA` или `--data-dir`).

## Сборка из исходников

### Android-приложение

Требования: JDK 17+, Android SDK с платформой 35 (`app/build.gradle`:
`compileSdk 35`, `minSdk 29`).

```sh
export ANDROID_HOME=$HOME/Android/sdk   # или sdk.dir в local.properties (не в репозитории)
./gradlew assembleDebug
# результат: app/build/outputs/apk/debug/app-debug.apk
```

> В проекте нет signing config для release, поэтому `assembleRelease` даст
> неподписанный APK. Устанавливаемый публично — debug APK, он и кладётся в
> GitHub-релизы.

### Сервер и TUI вручную

Сервер — чистый stdlib Python. Textual и dbus-fast нужны только TUI,
установщику и `tray_app.py`:

```sh
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt

.venv/bin/python server/tui_app.py    # десктопное TUI
./run.sh --port 8787                  # headless-сервер
```

### AppImage-установщик

```sh
packaging/linux/build-appimage.sh    # нужны curl и сеть при первой сборке
# результат: dist/AndrewsBridge-x86_64.AppImage
```

Скрипт скачивает python-build-standalone и `appimagetool` в `dist/.cache`
(переиспользуется при пересборках), вшивает Textual в bundled Python и
собирает AppDir. Итоговый AppImage — установщик (см. выше), не само
приложение.

## Опциональные системные инструменты

Ядро работает на чистом Python, но часть функций деградирует без внешних
программ на ПК:

| Инструмент | Что даёт |
|---|---|
| `ffmpeg` | миниатюры картинок/видео для телефона |
| Android SDK (`aapt2`) | версии APK в папке сервера |
| `wl-copy`/`xclip` | буфер обмена ПК ↔ телефон |
| `grim` | превью экрана (`GET /api/screen`) |
| `gdbus` | MPRIS-медиа (браузеры, плееры с MPRIS) |
| `wpctl`/`pactl` | системная громкость с телефона |
| доступ к `/dev/uinput` | виртуальные мышь и геймпад |

## Безопасность

- Сервер слушается **только в локальной сети**. Не пробрасывай порт в интернет.
- Пароль (необязателен, но рекомендуется) хранится в конфиге только как
  SHA256-хэш; телефон шлёт его заголовком `X-AndrewBridge-Auth`.
- Терминал и управление питанием выполняют действия от имени пользователя
  владельца ПК — это фича для своей сети, а не публичный сервис.

## API (кратко)

Сервер отдаёт только API (без веб-страниц): файлы (`/api/files`,
`/api/file`, `/api/thumbnail`, …), APK (`/api/apks`), заметки
(`/api/notes`, вложения), уведомления (`/api/notify`, `/api/push`,
`/api/outbox`), буфер (`/api/clipboard`), медиа/питание
(`/api/media`, `/api/power`), ввод (`/api/input/mouse|key|gamepad`),
экран (`/api/screen`), терминал (`/api/terminal/sessions`, …),
мониторинг (`/api/monitor`), rumble геймпада (`/api/gamepad/rumble`).

```sh
curl -X POST -H 'Content-Type: application/json' \
  -d '{"title":"Привет","text":"сообщение с ПК"}' \
  http://localhost:8787/api/push
```

## Структура репозитория

```text
app/                  Android-приложение (Kotlin + Jetpack Compose + Material 3)
server/
  pc_server.py        HTTP-сервер: API, beacon, uinput, медиа, терминал
  tui_app.py          десктопное TUI (Textual)
  installer_app.py    установщик, запускаемый из AppImage
  bridge_install.py   общая логика установки/удаления
  tray_app.py         tray-интеграция (dbus-fast)
  assets/             логотип (svg/png)
packaging/linux/      install.sh, uninstall.sh, build-appimage.sh, .desktop, иконка
requirements.txt      textual + dbus-fast для ручного запуска (см. выше)
```

## Версии

Актуальная версия всегда видна в динамическом бейдже Latest release в
начале README и на [сайте проекта](https://andrew1284prod.github.io/andrew-bridge/).
В коде версия телефона задана полями `versionCode`/`versionName` в
`app/build.gradle`, версия сервера — `APP_BUILD`/`APP_BUILD_NAME` в
`server/pc_server.py`; кредиты в приложении и TUI берут билд оттуда же
автоматически. Релизы собираются из тегов вида `v<билд>-<тип>` и содержат
установщик AppImage и APK.

## Credits

Тестер, двигатель прогресса и разработчик идей — **Andrew1284prod**.

**AI-Assisted:** Andrew1284prod is not a coder — ideas & testing are his, the code is written by AI.
**AI-ассистировано:** автор — не кодер (идеи и тесты — Andrew1284prod), код пишет ИИ.

## Лицензия

MIT — см. [LICENSE](LICENSE).
