# Pulse 5.33.4 — TikTok layout and phone browser keys

This hotfix gives TikTok its own 1.0 browser zoom so the narrow phone viewport can fit the site's feed/dialog layout. Krillion keeps 1.75 zoom. Clicks, drags and wheel movement use the active app's actual zoom. Browser arrow/PageDown input now includes explicit key and code values. Feed still opens TikTok's official For You route; sign-ins, restrictions and permission boundaries remain in place.

The signed-in feed still needs confirmation on the user's account after updating. This layout/input change does not establish that white videos or every account-specific issue are fixed. No new FPS or autoplay-causality claim is made. The existing 30 FPS cap remains a ceiling, not a delivered-rate promise.

The exact final JAR passed **106 native web checks** and **124 actual-helper input checks**, covering both zoom1.0/1.75, trusted pointer/wheel events and explicit Down/PageDown key/code semantics, with clean shutdown. No new guest-media result is claimed. Hash-matched isolated JAR/helper copies passed local Defender scanning, exit0/no threats. Source/helper correspondence and the signed-update manifest were checked. A scan is not an absolute safety guarantee.

An earlier native attempt observed a capture-counter reset. The repeat passed with additional assertions that the same browser instance stayed active for both samples; the earlier reset cause remains unconfirmed.

- JAR: `pulse-5.33.4+26.3.jar`, 79923407 bytes, SHA-256 `fb8236a198788bd2e94ab94073f811e69d2ffaaef76398825d7dc7c010ed0d89`.
- Embedded helper SHA-256: `7bf6bb88bf6fb57e618a7abd7060664b799249a56e8c449eef6719802e829189`.

The full manual pack retains the same six third-party client mods and two optional Paper plugins byte for byte from 5.33.3, with source/license notices/checksums. It contains seven client JARs total, no fresh configs, no saves and no installer. Existing progression, phone schema 3, calls, microphone/voice settings and system volume are retained.

