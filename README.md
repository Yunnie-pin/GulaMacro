<h1 align="center">
  <picture>
    <source media="(max-width: 768px) and (prefers-color-scheme: dark)" srcset="public/assets/readme/banner-mobile-dark.svg">
    <source media="(max-width: 768px)" srcset="public/assets/readme/banner-mobile-light.svg">
    <source media="(prefers-color-scheme: dark)" srcset="public/assets/readme/banner-dark.svg">
    <img src="public/assets/readme/banner-light.svg" width="100%" alt="GulaMacro: Android automation that stays light">
  </picture>
</h1>

<p align="center">
  <a href="https://github.com/Yunnie-pin/GulaMacro/releases"><img src="public/assets/readme/download.svg" width="230" alt="Download APK"></a>
  <a href="docs/MACRO-FORMAT.md"><img src="public/assets/readme/format.svg" width="230" alt="Macro format"></a>
</p>

<p align="center">
  <a href="https://github.com/Yunnie-pin/GulaMacro/actions/workflows/ci.yml"><img src="https://github.com/Yunnie-pin/GulaMacro/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/Yunnie-pin/GulaMacro/releases"><img src="https://img.shields.io/github/v/release/Yunnie-pin/GulaMacro?include_prereleases" alt="Release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPLv3-blue.svg" alt="License: GPL v3"></a>
</p>

<p align="center">
  <a href="#try-one-in-a-minute">Try it</a> ·
  <a href="#say-it-get-a-macro">AI</a> ·
  <a href="#features">Features</a> ·
  <a href="#download">Download</a> ·
  <a href="#common-questions">Questions</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#development">Development</a>
</p>

GulaMacro runs small automations on your phone: when something happens, and your conditions are met, it does what you chose. The app waits for events instead of checking all the time, and its APK stays under 5 MB.

## What a macro looks like

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="public/assets/readme/macro-battery-dark.svg">
    <img src="public/assets/readme/macro-battery-light.svg" width="260" alt="Low battery: when the battery is below 15%, if it is between 08:00 and 22:00, then notify me">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="public/assets/readme/macro-home-dark.svg">
    <img src="public/assets/readme/macro-home-light.svg" width="260" alt="Welcome home: when arriving home, then set the ringer to normal and open the music app">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="public/assets/readme/macro-status-dark.svg">
    <img src="public/assets/readme/macro-status-light.svg" width="260" alt="Phone status: when an hour has passed, then read the phone status and send it to Discord">
  </picture>
</p>

Start from a template, build your own step by step, or just say what you want.

## Say it, get a macro

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="public/assets/readme/ai-dark.svg">
    <img src="public/assets/readme/ai-light.svg" width="640" alt="You write: send my SMS notifications to Discord. The AI makes the macro. You write: leave out OTP codes, and the macro changes.">
  </picture>
</p>

- **Your choice of AI.** Paste the answer of any chat app, or connect Claude, ChatGPT, Gemini, DeepSeek, OpenRouter or a server at home and do it in one tap.
- **You stay in charge.** Nothing is saved until you have checked it, and every change can be undone.
- **Private things stay private.** When you change a macro, its web addresses, networks, devices and places are hidden from the AI. It does not need your Discord webhook either: put the address in yourself before you save.

## Try one in a minute

1. [Install the app](#download) and copy this text:

   ```json
   {
     "name": "Quiet night charging",
     "triggers": [
       { "type": "charging", "params": { "state": "connected" } }
     ],
     "constraints": [
       { "type": "time_range", "params": { "from": "22:00", "to": "06:00" } }
     ],
     "actions": [
       { "type": "ringer_mode", "params": { "mode": "silent" } }
     ]
   }
   ```

2. In the app, tap **+** and choose **Paste macro text**.
3. Allow what the macro asks for, then tap **Save**.

Tap ▶ in the editor to run the actions right away. The [macro format](docs/MACRO-FORMAT.md) lists everything a macro can contain.

## Features

| Part | What you can use |
|---|---|
| **When** (triggers) | Time, every few hours, device boot, battery level, charging, screen, Wi-Fi, Bluetooth, location, notifications, app opened or closed |
| **If** (constraints) | Time range, days of the week, battery level, charging state, variables |
| **Then** (actions) | Notification, vibration, sound, ringer mode, flashlight, brightness, launch an app, open a link or screen, press a system button, tap a text, HTTP request, broadcast, read the phone status, variables, wait, if / else |

**Create**
- **Say what you want** and [an AI makes the macro](#say-it-get-a-macro), or changes one you have.
- **Build it yourself** step by step, or start from a template.
- **Share.** Export and import, or copy a macro as text.

**Run**
- **Start by hand** from the app, Quick Settings tiles and launcher shortcuts.
- **A log that explains.** See what started a run, which step failed and why, and what needs your attention. An AI can help with a failed run.
- **Careful forwarding.** Web requests are tried again when there is no connection. Notifications with texts you choose, such as one-time codes, can be left out.

**Organize**
- Categories, tags, search, and workspaces that can be paused separately.
- English and Indonesian, light and dark theme, 17 color palettes.

## Download

1. Get the latest APK from the [Releases](https://github.com/Yunnie-pin/GulaMacro/releases) page. A `.sha256` file next to it lets you check the download.
2. Open it on a phone with Android 8.0 or newer, and allow the installation when Android asks.

Versions `0.x` are early releases: export your macros before an update.

## Common questions

<details>
<summary><b>My macros do not run while the phone is idle</b></summary>

Some manufacturers stop background apps. Open **Settings → Permissions** in the app and allow autostart and unrestricted battery use. The log shows times that were missed.
</details>

<details>
<summary><b>Android says "Restricted setting" when I allow notification or accessibility access</b></summary>

Android 13 and newer do this for apps installed from an APK file. Open the app info of GulaMacro, tap ⋮ at the top right, choose **Allow restricted settings**, and try again.
</details>

<details>
<summary><b>Can a macro turn Wi-Fi on or off?</b></summary>

No. Android 10 and newer do not let apps do that. Macros can react to Wi-Fi, though.
</details>

<details>
<summary><b>What should I remove before I share a macro?</b></summary>

Webhook addresses, passwords, tokens and places. They are part of the macro's text and of export files.
</details>

## Privacy

GulaMacro has no ads, accounts or analytics.

| | |
|---|---|
| **Internet** | Only when a macro runs an "HTTP request" action, or when you use an AI service you connected yourself |
| **Notifications** | Read only when you allow it, for macros that react to them. Their contents are never written to the log |
| **Screen contents** | Accessibility access is optional, for macros that react to or control the open app. The screen is read only at the moment a "Tap a text" action runs, and is never stored or logged |
| **Permissions** | Only asked for when a macro needs them. The [manifest](app/src/main/AndroidManifest.xml) names the trigger or action behind each one |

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
