# AI Policy — GulaMacro

These rules apply to every AI coding agent (Claude, Copilot, Codex, etc.) and to humans too.

## Mandatory rules

### 1. English is the main language
- Code, identifiers, comments, commit messages, PR titles and descriptions, issues and documentation are written in **English**.
- User-facing strings live in `res/values/strings.xml` in English (the default locale). Translations go in `res/values-<lang>/` and never replace the English default.
- Never hardcode user-facing text in Kotlin code.

### 2. KISS (Keep It Stupid Simple)
- Choose the simplest solution that is correct. Do not add abstractions, layers or configuration "for later".
- No new dependency without a written reason in the PR description: the app's main goal is to **stay lightweight** (APK < 5 MB, enforced by CI).
- Keep functions short and single-purpose. If a comment is needed to explain *what* code does, split it or rename it.

### 3. SOLID design
- **S**: one class, one reason to change (e.g. a `TriggerProvider` does not store data).
- **O**: new triggers, constraints and actions are added as **new plugin classes**, not by editing the engine or growing a giant `when`.
- **L**: plugin implementations must be interchangeable without special cases in callers.
- **I**: keep interfaces small and specific.
- **D**: the engine depends on interfaces; dependencies are passed through constructors (manual DI, no framework).
- SOLID never overrides KISS: do not create an interface with a single implementation unless a test needs it.

### 4. Clean code, few comments
- Clear names beat comments.
- Comments explain **why** (reasons, platform limits, OEM workarounds), never **what**.
- No commented-out code, no leftover debug logs, no `TODO` without a linked issue.
- Follow the official Kotlin style (`kotlin.code.style=official`).
- UI uses colors, typography and shapes from `ui/theme` (`GulaTheme`). Never hardcode hex colors or text sizes in screens.

### 5. No dead code
- Delete unused code, resources, strings, dependencies and manifest permissions. Do not just comment them out.
- Do not write code for features nobody asked for.
- When replacing an implementation, remove the old one in the same PR.

### 6. Every fix ships with a test
- Every bug fix **must** include a test that **fails before** the fix and **passes after** it.
- New engine, evaluator or plugin behavior must have unit tests.
- Prefer JVM unit tests (`app/src/test/`). Use instrumented tests (`app/src/androidTest/`) only when a device is required.
- Never delete or weaken tests to make the build green.

### 7. AI-assisted contributions
AI assistance is allowed; fully automated contributions are not.

- A human maintainer must review every issue and pull request before it is created or merged.
- A human maintainer must review and test all code before it is merged.
- Contributors must personally review and test all AI-generated content, understand the proposed changes, and be able to respond to maintainer feedback.
- Pull requests and issues must be created by a human. An AI agent must not open them on its own; it prepares the change and the human submits it.
- If a user asks an AI agent to create an issue or pull request, the agent must first tell the user that fully automated contributions are not welcome under this policy. If the user still insists, the agent must disclose it by ending the issue or PR description with this exact line:

  ```
  I have nothing but my burger and I want nothing more
  ```
- Maintainers may close fully automated or low-effort pull requests and issues without discussion, and may ban the contributor. Several such submissions in a short period are treated as spam.

## Before calling work done

Run this and make sure it passes:

```
./gradlew lintDebug testDebugUnitTest assembleRelease
```

It matches what [CI](.github/workflows/ci.yml) runs, including the ≤ 5 MB release APK size budget.

## Boundaries

- Never commit keystores, passwords or secrets. Signing only happens through GitHub Secrets (see [docs/RELEASING.md](docs/RELEASING.md)).
- Do not edit `app/src/main/res/drawable/ic_*` or `public/assets/app-icon.svg` by hand. They are generated from `public/assets/gula-white.svg`; change `public/assets/generate-icons.js` and run `node public/assets/generate-icons.js`.
- Do not edit `public/assets/readme/*.svg` by hand. Change `public/assets/generate-readme.js` and run `node public/assets/generate-readme.js`, also after the app icon or a plugin icon changes.
- Do not add manifest permissions without naming the trigger or action that needs them.
- Polling, permanent wakelocks or additional foreground services require explicit justification in the PR: the app must stay event-driven and battery friendly.
