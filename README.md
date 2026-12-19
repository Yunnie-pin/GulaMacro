<p align="center">
  <img src="public/assets/app-icon.svg" width="120" alt="GulaMacro">
</p>

<h1 align="center">GulaMacro</h1>
<p align="center">Lightweight Android automation: trigger → condition → action.</p>

[![CI](https://github.com/Yunnie-pin/GulaMacro/actions/workflows/ci.yml/badge.svg)](https://github.com/Yunnie-pin/GulaMacro/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Yunnie-pin/GulaMacro?include_prereleases)](https://github.com/Yunnie-pin/GulaMacro/releases)
[![License: GPL v3](https://img.shields.io/badge/license-GPLv3-blue.svg)](LICENSE)

GulaMacro runs small automations on your phone: when something happens, and your conditions are met, it does what you chose. The app is event-driven instead of polling, and its APK stays under 5 MB.

## Features

| | |
|---|---|
| **Triggers** | Time, device boot, battery level, charging, screen, Wi-Fi, Bluetooth, location, notifications, app opened or closed |
| **Constraints** | Time range, days of the week, battery level, charging state, variables |
| **Actions** | Notification, vibration, sound, ringer mode, flashlight, brightness, launch an app, open a link or screen, system buttons, tap a text, HTTP request, broadcast, variables, wait, if / else |
| **Organize** | Categories, tags, search, and workspaces that can be paused separately |
| **Start macros by hand** | From the app, Quick Settings tiles and launcher shortcuts |
| **Describe it** | Write what you want, send it to an AI chat app of your choice, and paste its answer. Connect your own AI (Claude, ChatGPT, Gemini, DeepSeek, OpenRouter or a server at home), and it takes one tap. Nothing is saved until you have checked it |
| **Change by asking** | "Make it 23:00" changes an existing macro, with undo. Web addresses, networks, devices and places are hidden from the AI |
| **Share** | Export and import, or [copy a macro as text](docs/MACRO-FORMAT.md) |

English and Indonesian, light and dark theme, 17 color palettes, Android 8.0 or newer.

## Download

The latest APK is on the [Releases](https://github.com/Yunnie-pin/GulaMacro/releases) page, with a `.sha256` file to check the download. Versions `0.x` are early releases: export your macros before an update.

Some manufacturers stop background apps. If macros do not run, open **Settings → Permissions** in the app and allow autostart and unrestricted battery use.

## Privacy

GulaMacro has no ads, accounts or analytics. It uses the internet only when one of your macros runs an "HTTP request" action, or when you ask an AI service you connected yourself for a macro.

Accessibility access is optional and only needed by macros that react to or control the open app. What is on the screen is read only at the moment a "Tap a text" action runs, and is never stored or logged.

Permissions are only asked for when a macro needs them. The [manifest](app/src/main/AndroidManifest.xml) names the trigger or action behind each one.

## Development

- Requirements: JDK 17 or newer and Android SDK 37.1, or Android Studio.
- Build and check: `./gradlew lintDebug testDebugUnitTest assembleRelease`
- How to contribute: [CONTRIBUTING.md](CONTRIBUTING.md), with the code rules for humans and AI in [AGENTS.md](AGENTS.md)
- Report a security problem: [SECURITY.md](SECURITY.md)
- Macro text format for copy and paste: [docs/MACRO-FORMAT.md](docs/MACRO-FORMAT.md)
- How to release: [docs/RELEASING.md](docs/RELEASING.md)

## License

GulaMacro is free software under the [GNU General Public License v3.0](LICENSE). You may use, change and share it; versions you distribute must stay under the same license and include their source code.

It uses Jetpack Compose, AndroidX, Kotlin, kotlinx.coroutines and kotlinx.serialization, all under the Apache License 2.0.
