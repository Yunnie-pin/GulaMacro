# Contributing to GulaMacro

Thanks for helping. Bug reports, translations, documentation and code are all welcome.

## Before you start

- **Bug:** open an issue with the bug form. Phone model and Android version matter, because manufacturers limit background apps in different ways.
- **New trigger, constraint or action, or a larger change:** open an issue first, so nobody builds something that does not fit. The app stays small on purpose.
- **Small fix or translation:** open a pull request directly.
- **Security problem:** do not open an issue, see [SECURITY.md](SECURITY.md).

Macros can contain webhook addresses, tokens, places and network names. Remove them before you share an export, a log or a screenshot.

## Set up

You need JDK 17 or newer and the Android SDK 37.1. Android Studio installs both.

```
git clone https://github.com/Yunnie-pin/GulaMacro.git
cd GulaMacro
./gradlew assembleDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`. The debug app has its own id, so it can be installed next to the released one.

## Rules

[AGENTS.md](AGENTS.md) holds the rules for code, for humans and AI tools alike. The short version:

- English for code, comments, commits and documentation.
- The simplest solution that is correct, and no new dependency without a written reason.
- Every bug fix comes with a test that fails without it. New engine, evaluator or plugin behavior has unit tests.
- AI assistance is allowed, fully automated contributions are not: review and test everything yourself, and open the pull request yourself.

## Where things are

Everything below is in `app/src/main/java/id/gulamacro/`.

| Folder | Content |
|---|---|
| `core/` | Macro model and engine, independent of the screens |
| `plugins/` | Triggers, constraints and actions, one class each |
| `data/` | Storage, import and export |
| `service/` | Foreground service, alarms, tiles and shortcuts |
| `ui/` | Compose screens, the macro editor and the theme |

The landing page is plain HTML and CSS in `site/`, without a build step. Open `site/index.html` in a browser to see it.

### Add a trigger, constraint or action

1. Write a class in `plugins/` that implements the matching interface, with unit tests.
2. Register it in `AppGraph.kt`.
3. Describe its name, icon and fields in `ui/catalog/PluginCatalog.kt`.
4. Add its texts to `res/values/strings.xml`.
5. Add it to [docs/MACRO-FORMAT.md](docs/MACRO-FORMAT.md) and to the list in `site/index.html`.

### Translate

Copy `app/src/main/res/values/strings.xml` to `values-<language>/strings.xml` and translate the texts. Leave out entries marked `translatable="false"`, and keep placeholders such as `%1$s`.

## Check your change

```
./gradlew lintDebug testDebugUnitTest assembleRelease
```

CI runs the same checks and fails when the release APK is larger than 5 MB.

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org), for example `fix(actions): ...` or `feat(triggers): ...`.

By contributing you agree that your work is licensed under the [GNU General Public License v3.0](LICENSE).
