# Pulse 5.33.5 — TikTok phone layout and Search

TikTok gains a native phone Search bar and compact More/Muted/Sound controls. Enter or Go searches the fixed official TikTok site. More contains For You, Back and Reload. Search text is bounded to 96 characters; normal site accounts, restrictions and permission boundaries still apply.

TikTok uses a mobile user agent/client hints and touch support inside the existing 560×936 WebView, at 1.25 zoom without a device-metrics override. This is the official website in the phone, not TikTok's native Android/iOS app. Krillion retains 1.75 zoom. Normal navigation cancellation is handled without treating it as a crashed page. No automated social actions or new cosmetic models are added.

The user confirmed 5.33.4 desktop-feed playback, scrolling and Sound. The authorized existing phone-profile check stopped at a normal login dialog; no login, account or social action was submitted. The mobile site may need a fresh sign-in. Optional app-download prompts keep their normal X/cancel control. The signed-in mobile feed still needs confirmation on the user's account after updating. A guest proof does not establish every account-specific video/dialog behavior. No new FPS or autoplay-causality claim is made; the 30 FPS cap is a ceiling, not a promised rate.

The exact final JAR passed **134 native web checks**, including the actual native Search UI, **175 C# policy/search/cancellation checks** and **210 updater checks**. Isolated mobile guest wire, geometry and trusted input were checked at 560×936 / zoom 1.25 without a metrics override; video time advanced: yes. This is not a signed-in mobile account test. Hash-matched isolated final JAR/helper copies passed local Defender scanning, exit0/no threats. Source/helper correspondence and the signed-update manifest were checked. A scan is not an absolute safety guarantee.

- JAR: `pulse-5.33.5+26.3.jar`, 79929941 bytes, SHA-256 `5da68c5efcf749f1285590e5b9058084dd54080ba6e387c79a5c3af426e2ef2a`.
- Embedded helper SHA-256: `4f15c655c98969dcbf21087960b1e9b56711942969d922fde868715308284c47`.

The full manual pack retains the same six third-party client mods and two optional Paper plugins byte for byte from 5.33.4, with source/license notices/checksums. It contains seven client JARs total, no fresh configs, no saves and no installer. Existing progression, phone schema 3, calls, microphone/voice settings and system volume are retained.


