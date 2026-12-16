# Pulse 5.33.2 — phone web, updates and live Pulse social

This release combines the live Pulse relay with phone browser, input and update fixes. Existing games, Pulse Bank, call cameras and cosmetic models remain available.

- **Live Pulse players:** compatible clients share current-server presence, heart badges, catalog cosmetics, filtered chat and personal-best leaderboards through the fixed relay. Accepted phone friendship and a Paper plugin are not required for this path. Other viewers need compatible Pulse to render its badges/accessories.
- **Phone web:** TikTok and Krillion retain their real official pages and zoom-correct wheel input. A bounded streamed-frame path has a 30 FPS target cap; final native measurements were approximately **17 FPS Krillion / 22 FPS TikTok**, not guaranteed delivered rates.
- **Official-site autoplay policy:** permits Autoplay only if requested while both the active page and request origin match that app's official allowlist. Other permissions remain denied. Apps start muted; use **Sound** for audio. This policy alone does not establish a fix for the user's signed-in feed issue.
- **Updates card:** opens the update screen and **Automatic updates** settings. Background checks/installations follow saved settings and signed-release verification.
- **Phone card:** under **Pulse module customizer → Phone**, off blocks **Pull out phone** and its visual. Existing calls, game saves and other services retain separate controls/lifecycles.

The relay requires a valid Mojang-signed UUID certificate and proof over a fresh challenge. A genuine Minecraft client has completed authentication and joined its current-server room. This proves one real-account connection, not completed two-PC badge, call, gift or Spotify testing.

Public names are presentation data. The relay first tries the fixed official lookup, then a matching fresh Mojang-signed public profile property. If that name service is unavailable or has no property, the verified account can use a deterministic `p_` UUID display label cached for at most 60 seconds. Invalid signatures, stale attestations and UUID mismatches do not qualify. Client-side resolution uses matching Minecraft player-list UUIDs or a fixed official public UUID lookup; it does not change authenticated identity.

Mojang issuer keys normally come from the fixed official registry. A daily GitHub workflow refreshes a reviewed public snapshot for narrowly classified upstream availability failures. Snapshots expire absolutely after seven days; fresh authoritative lists replace older keys. See [security/privacy](Pulse-5.33.2-SECURITY.md) for provenance and limits.

Phone saves stay at schema **3**, accept schema 1/2 migration and retain autosave/portable force-save codes. They remain local per Minecraft account on that PC. Close Minecraft and preserve saves/configs when replacing matching JARs. Pulse EM does not convert the original public phone-bank balance.

Verification used the immutable final JAR and its exact packaged helper:

| Component evidence | Observed result / limit |
| --- | --- |
| Final Sodium native web checks | **98 passed**; Krillion **17.18 FPS**, TikTok **22.26 FPS**. |
| Final vanilla native web checks | **103 passed**; Krillion **17.21 FPS**, TikTok **22.34 FPS**. |
| Final native social checks | **99 passed**. All three Java runs exited0 with clean shutdown. |
| Original local-media probe | **61 checks passed again against the exact final helper**: VP8 play/time/decoded frames, rAF and changing video-only captures; both private browsers exited. |
| Public guest TikTok probe | Real video played; time **1.666→3.230 s**, frames **51→99**, no blocked media. This is not the user's signed-in feed. |

Neither media probe emitted an Autoplay permission event; the local deny-autoplay control also played. These results prove playback capability, not an autoplay-permission cause or fix. The user reported a white/gray signed-in feed while it worked in a normal browser. That account-specific issue has not been verified on this final update; signed-in playback/resolution still needs checking after installation.

| Final release evidence | Status |
| --- | --- |
| Final JAR | **79,923,077 bytes; 823 classes**. SHA-256 `28359601290c7edb40c32cddef5afbe77f7eca6c5147740c482c9fce7eeebbea`. |
| Packaged helper | **53,248 bytes**. SHA-256 `39cc46ff57eb5e17e52b563c714ba92ee78aabf1a45d9bf31391001557a08cba`. |
| C# policy/stream checks | **106 + 124 passed** against the exact stream sources. |
| Signed updater | **210 checks passed** using the exact final JAR. |
| Defender | **No threats found, exit0**; isolated scan copies matched final JAR/helper hashes. |

Source, signatures and package inventories are supplied alongside the release; their own checksums identify those files without treating a package hash as its own content.

Relay source passed 60 local tests, including generated certificate/proof cases and a 64-account ten-minute simulation. A scan or test result is not an absolute safety guarantee. No new cosmetic models or verified real two-PC Spotify fix are claimed. FaceTime/phone microphone capture, Simple Voice Chat configuration and system volume are unchanged. Read [the phone guide](Pulse-5.33.2-GAMES.md) for controls.
