# Pulse 5.33 — security and privacy

The release is built from Pulse source. Six third-party client mods and both optional Paper plugins retain their exact reviewed 5.32 bytes and original licenses. Official MC Phone is unchanged; no personal phone fork or upstream phone source is bundled. `BUILD-VALIDATION.json`, the build inventory and checksums identify the exact artifacts and tests.

Input normalization runs only at Pulse phone-app dispatch. Built-in fields keep native handling; this is not a system-wide input hook. Game feedback is capped presentation data: it never enters saves, consumes game RNG, delays transactions or grants currency. The Wordle supplement is the [MIT community list](https://github.com/tabatkins/wordle-list); licenses and credits are included.

Schema 3 accepts schema 1/2 progress. Imports remain size/nesting bounded and model-validated before replacement, with recoverable files and explicit restore confirmation. Old clients protect newer-schema saves. Export a backup code before a downgrade; automatic cloud saving is not provided.

Pulse Bank uses the saved game wallet and a bounded contact-gift ledger. It neither imports nor edits the public phone balance. Only old `pay`/`daily` bank operations are blocked; ordinary contact/call/audio traffic is separate. Capability confirmation precedes reservation; economic transitions save before acknowledgment, duplicates credit once, and silence alone cannot refund an already credited transfer. This is local game currency, not a tamper-proof financial system. Native framed tests use simulated contacts.

Cosmetics carry catalog IDs rather than arbitrary peer models, textures, scripts or wallet edits. Player matching uses UUID-backed identity. Local visibility and public sharing are separate, with migration preserving previous privacy choices. Compatible Pulse viewers and a supported sharing connection are required.

The front camera renders Minecraft scenery, not the desktop or a webcam. Its renderer, chunk tracker, bounded workers and readback belong to the camera. Real block updates are forwarded without consuming primary tracking sets. World/resource/logout invalidation rejects stale copies; pending teardown detaches Sodium workers before GPU cleanup. Native tests check terrain ownership, worker counts, poses/equipment and clean exit. Speaking borders reuse existing voice levels. Microphone implementation, configuration and system volume remain unchanged.

The source-built optional browser helper uses pinned Microsoft WebView2 SDK 1.0.4402.50 files. The client verifies its six-file manifest and rejects unexpected adjacent files. Standard Windows directory variables prevent framework caches from breaking that verification. Separate account/app profiles do not import other browser cookies or credentials. Fixed bounded input commands, official-page HTTPS allowlists and restrictions on device/screen access, uploads, downloads, popups and host objects remain. Normal site restrictions and ads still apply.

Defender found no threats in an isolated hash-verified final JAR copy and the new helper/three pinned DLLs, with remediation disabled and no public uploads. This is a scan result, not a guarantee about every dependency. Real multi-PC calls, gifts and Spotify playback are not claimed by simulated tests.

Signed updates verify Ed25519, exact size/hash, version and fixed release origin. Replacement waits for clean Minecraft exit and keeps a previous-JAR backup. Publisher keys stay outside source, packages and GitHub. The manual pack has no installer scripts and changes no saves itself.

Cloudflare deployment still awaits account authorization; the compiled endpoint remains disabled and public chat/global boards are hidden. Existing mutual-phone-contact services are separate. No global matchmaking or real-account relay authentication is claimed.
