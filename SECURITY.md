# Security policy

## Supported versions

Only the [latest release](https://github.com/Yunnie-pin/GulaMacro/releases) gets fixes.

## Report a vulnerability

Do not open a public issue. Use [Report a vulnerability](https://github.com/Yunnie-pin/GulaMacro/security/advisories/new) on the Security tab; only the maintainers can read it.

Please describe the affected version, the steps, and what an attacker could do. Never include your own tokens, webhook addresses or exported macros.

## Good to know

- Macros are stored in the app's private storage, unencrypted. Exports are plain text and contain every address and token used in a macro.
- Plain `http` is allowed, because devices on a home network often offer nothing else. Use `https` for anything outside it.
- Only install an APK from the Releases page. Each one comes with a `.sha256` file to check the download.
