# Pulse 5.32 security and privacy review

No RAT behavior was found in the reviewed new Pulse code. The review found and
fixed save-boundary and audio-lifecycle defects described below. This is a
source review supported by focused tests and local antivirus checks, not an
absolute guarantee about every dependency, device driver or future release.
Retained third-party mods were not independently rewritten.

## Scope and concrete fixes

Reviewed the new Dungeon of Doom, Blockymon, Bed Defense, Auto Pets, Redstone
Rush, World Guessr, UNO Party, cosmetics, phone web helper/client, PC-music
receiver, undeployed social client, signed updater and packaging code. The
new gameplay models do not contain file, process or network access; those
operations belong to the separate save, transport and helper components.
No credential stealing, arbitrary remote-command execution, or covert new
microphone/desktop capture was found in this reviewed scope.

Six reproducible import-boundary bugs were corrected: Blockymon evolution
statistics and expedition counts could overflow; Bed Defense run counts,
entity IDs and its maximum wave could become invalid; UNO Party round counts
could overflow. Statistics now saturate, Bed Defense rebases live entity IDs
and their references, and its maximum wave completes safely. All six cases
pass the combined 56-check regression. Blockymon also protects breeding
cooldown arithmetic and other lifetime statistics.

Rapidly replacing a rhythm song previously created concurrent full-song
synthesis jobs. Playback now has one bounded worker and one pending job,
removes superseded work, checks cancellation while generating samples, and
prevents an old worker from clearing a newer song's loading state. Forty
rapid replacements retain one active synthesis job and only the latest
pending request. Existing rhythm scoring/replay/waveform checks still pass.

## Saves and peer messages

Phone saves are per Minecraft account, with bounded reads, validated model
sizes, finite-number checks, staged replacement and recoverable backups.
Unrecognized newer saves are protected instead of overwritten. Save-code
imports are limited to 2 MiB of code, 16 MiB after decompression and 64 levels
of JSON nesting; model validation happens before an imported state replaces
current progress. Failed saved transactions roll back before peer
acknowledgments or rewards are confirmed.

Contact games use the existing mutual-contact transport, explicit challenge
acceptance and bounded messages. Replay-based games recompute outcomes rather
than trusting an incoming claimed score. UNO guests receive their own hand
and public counts; the outgoing view excludes other private hands, deck
order, membership tokens and the host's random seed. Cosmetic packets contain
catalog appearance IDs, not executable models or wallet changes. These are
casual client-side games, not a claim of tamper-proof competitive rankings.

## Phone web apps and executable trust

TikTok and Krillion display their real official websites. Top-level browsing
is restricted to allowlisted HTTPS domains: tiktok.com / www.tiktok.com /
m.tiktok.com and krillion.io / www.krillion.io. External site resources must
pass the helper's public-HTTPS policy. Website availability, sign-in prompts,
advertisements and playback restrictions remain under the website's control.

The source-built helper accepts only fixed bounded commands and returns its
own WebView PNG frames and fixed status messages. There is no desktop capture,
arbitrary JavaScript bridge, caller-supplied URL or arbitrary CDP method. It
denies microphone, camera, geolocation, screen capture, notifications,
clipboard access, downloads, file uploads, host objects and arbitrary new
windows. Profiles are isolated by Minecraft account and app; ordinary site
cookies persist for optional manual sign-in. It does not import an existing
browser profile or extract account cookies/tokens. Closing the app stops its
owned helper; queues, image dimensions, process lifetime and IO are bounded.

The six-file helper bundle and manifest are hash/size checked during packaging
and extraction. Microsoft WebView2 SDK 1.0.4402.50 DLLs are pinned, and source
hashes are recorded in `vendor/phone-web-lock.json`. Its runtime remains an
official Microsoft dependency. Other retained pinned dependencies include
official MC Phone 0.21.0, Gson, BreakInfinity and the selected SeedRay
world-generation code. Licenses remain attached. Source export now includes
the helper source, lock and rebuild instructions while excluding browser
profiles, personal config, cached/test binaries and publisher private keys.

Local Microsoft Defender 4.18.26110.10-0 custom scans completed with exit 0
and **no threats found** for `PulsePhoneWeb.exe`,
`Microsoft.Web.WebView2.Core.dll`, `Microsoft.Web.WebView2.WinForms.dll` and
`WebView2Loader.dll`. All four matched the reviewed bundle lock before the
scan. Remediation was disabled; no public malware-scanning service was used.
Logs are in `.work/phone532/defender-web-*.txt`. These results apply to those
files, not a subsequently built release JAR.

## Music and microphone boundaries

The PC-music change replaces receiver playback only. It tries bounded real
output formats, closes failed owned lines, clamps software gain, bounds PCM
frames and buffering, and shows output errors instead of silent success.
It adds no host-audio capture, new microphone capture or system-volume change.
Existing phone voice/capture and Simple Voice Chat behavior are separate.

The retained `VoiceIO.java` source still matches its reviewed SHA-256:
`653921a9cbf909696bca97a96b5017dfdff157b94ea1643c5c940af39409d350`.

Native development-build tests passed with both the official MC Phone
dependency and the retained reviewed phone variant. They fed exactly 15 raw
PCM frames and actual Opus packets through the real receiver hook/decoder
into a fake SourceDataLine, verified frame sizes, format fallback, cleanup,
Music UI errors/backoff, and that host-capture process/thread references were
untouched. This establishes real hook/decoder integration with simulated
output. It does **not** establish that a real two-PC Spotify listening session
works. The reviewed fork is test evidence, not a claim that it is the public
dependency being distributed.

## Updates and undeployed services

The updater fetches the fixed public Pulse GitHub release manifest and accepts
only a verified Ed25519 signature with the expected mod/version, exact release
URL, SHA-256 and size. Its isolated helper rechecks the signed payload before
replacement, waits for Minecraft to exit and preserves a rollback backup.
Update requests do not attach Minecraft tokens, chat, saves or browser data.
Signing verifies the publishing identity and file integrity; it does not
replace reviewing each update's code.

The Cloudflare relay has **not** been deployed. `RelayEndpoint.DEPLOYED`
remains false, and the public chat/global leaderboard apps are hidden and not
registered. Its fixed WSS destination is inactive; no configurable relay URL
is accepted. The new relay authentication code signs a domain-separated nonce
with Minecraft's existing profile key and sends only its public certificate
and proof, never an account access token or private key. Offline tests with
disposable keys, fake WebSockets and a mock Mojang verifier passed; no real
account relay authentication or live deployment is claimed.

Final release evidence: Pulse 5.32.0 SHA-256 `2d0f74d51621945a066c96a4c50b9acf565be5209b29c151a5898183db82e471` passed 514 isolated official-phone native checks and 210 updater checks. The direct-file Defender scan was skipped; a dedicated directory scan of an identical hash-verified copy completed with no threats, exit 0, remediation disabled. No installed user profile or microphone was used by the native tests.
