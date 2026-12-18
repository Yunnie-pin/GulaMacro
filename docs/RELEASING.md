# Releasing GulaMacro

Releases are created automatically by [`release.yml`](../.github/workflows/release.yml) whenever a `vX.Y.Z` tag is pushed. The result is a GitHub Release containing `GulaMacro-X.Y.Z.apk` and its `.sha256` file.

## 1. Create a keystore (once)

```
keytool -genkeypair -v -keystore gulamacro-release.jks -alias gulamacro -keyalg RSA -keysize 4096 -validity 10000
```

Store the `.jks` file and its passwords somewhere safe (a password manager). **If the keystore is lost, users must uninstall the app before they can install any update.**

## 2. Add GitHub Secrets

Repository → Settings → Secrets and variables → Actions → *New repository secret*:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | The `.jks` file encoded as base64 (see below) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias, e.g. `gulamacro` |
| `KEY_PASSWORD` | Key password |

Get the base64 value in PowerShell:

```
[Convert]::ToBase64String([IO.File]::ReadAllBytes("gulamacro-release.jks")) | Set-Clipboard
```

## 3. Release

```
git tag v0.1.0
git push origin v0.1.0
```

- `versionName` = `0.1.0`, `versionCode` = `MAJOR*10000 + MINOR*100 + PATCH` (MINOR and PATCH at most 99).
- `0.x.y` versions are automatically marked as *pre-release*.
- Release notes are generated from the PRs and commits since the previous tag.

## Local release build (optional)

Set the same environment variables CI uses, then build:

```
$env:GULA_KEYSTORE_FILE="C:\path\gulamacro-release.jks"; $env:GULA_KEYSTORE_PASSWORD="..."; $env:GULA_KEY_ALIAS="gulamacro"; $env:GULA_KEY_PASSWORD="..."; ./gradlew assembleRelease
```

Without these variables, `assembleRelease` produces an *unsigned* APK (CI uses it for the size check).
