<p align="center">
  <img src="branding/app-icon.svg" width="120" alt="GulaMacro">
</p>

<h1 align="center">GulaMacro</h1>
<p align="center">Lightweight Android automation: trigger → condition → action.</p>

[![CI](https://github.com/Yunnie-pin/GulaMacro/actions/workflows/ci.yml/badge.svg)](https://github.com/Yunnie-pin/GulaMacro/actions/workflows/ci.yml)

## Download

The latest APK is on the [Releases](https://github.com/Yunnie-pin/GulaMacro/releases) page.

## Privacy

GulaMacro has no ads, accounts or analytics. It uses the internet only when one of your macros runs an "HTTP request" action.

Accessibility access is optional and only needed by macros that react to or control the open app. What is on the screen is read only at the moment a "Tap a text" action runs, and is never stored or logged.

## Development

- Requirements: Android Studio (JDK 17+), Android SDK 37.1.
- Build and check: `./gradlew lintDebug testDebugUnitTest assembleRelease`
- Contribution rules (humans and AI): [AGENTS.md](AGENTS.md)
- Macro text format for copy and paste: [docs/MACRO-FORMAT.md](docs/MACRO-FORMAT.md)
- How to release: [docs/RELEASING.md](docs/RELEASING.md)
