# Pulse 5.33.2 — security and privacy

The final 5.33.2 JAR is **79,923,077 bytes / 823 classes**, SHA-256 `28359601290c7edb40c32cddef5afbe77f7eca6c5147740c482c9fce7eeebbea`. Its packaged helper is **53,248 bytes**, SHA-256 `39cc46ff57eb5e17e52b563c714ba92ee78aabf1a45d9bf31391001557a08cba`. [Release evidence](Pulse-5.33.2-RELEASE.md) identifies the verified components and practical limits.

## Identity and public names

The client uses only source-pinned `wss://pulse-relay.ryrythebest27.workers.dev/v1/ws`. Peers, saves and servers cannot select a replacement endpoint. Minecraft's existing key manager supplies a public certificate and signs a fresh challenge locally. The relay verifies Mojang's certificate, UUID binding, nonce proof and expiry before name discovery. Passwords, access tokens and private keys are not sent. A genuine Minecraft account has completed authentication/current-room presence; two-PC visibility remains a separate test.

The official fixed public-key registry is authoritative. Narrow transport/403/429/5xx failures can use the owned repository's fixed public snapshot. The pinned daily GitHub workflow fetches only the official HTTPS registry, validates canonical RSA2048–4096 keys and commits only public data. Snapshots have provenance/digests and an absolute seven-day deadline, never extended by cache reloads. Fresh authoritative lists replace old keys; their observation watermark rejects older mirrors. Invalid/empty registry data and redirects do not select fallback. Stale mirrors fail closed. An outage can delay knowledge of issuer rotation/revocation within that bounded window; retrieval metadata is not a Mojang-signed freshness claim.

Player-certificate and profile-property issuer categories remain separate. Names first use a fixed official UUID lookup. If unavailable, the approved fixed MineTools public endpoint transports raw Mojang-signed profile properties. Only a valid property signature, matching UUID/name and signed age under 24 hours qualify, with five minutes of future skew. Decoded third-party names, texture URLs and images are not identity proof and are not fetched by verification.

Missing properties/permitted name-service outages may give an already verified UUID a deterministic `p_` plus fourteen UUID hex display label, cached at most 60 seconds. It is not a claimed Minecraft username. Invalid signatures, stale payloads, malformed/ambiguous properties and UUID mismatches still reject. This changes name availability, not certificate/nonce authentication.

Client display-name resolution acts only on exact UUID labels: matching local player-list UUIDs first, then one fixed official HTTPS UUID endpoint. It sends a public UUID without cookies, tokens or authentication headers, accepts only a matching UUID/valid name, rejects redirects and bounds time/body/queue/cache. Successes cache 12 hours and failures 60 seconds; disabled/disconnected sharing cancels work. Raw relay identity remains unchanged.

MineTools receives only the public UUID and ordinary request metadata from the relay, not phone/account secrets. Safe diagnostics contain allowlisted stage/error enums and numeric HTTP status, never names, UUIDs, profile bodies, certificates, signatures, chat or tokens. Signed identity does not prove an unmodified client, actual server membership, earned scores or cosmetic ownership. One live connection per UUID is allowed.

## Shared data and controls

Enabled **Pulse social** shares UUID/display label, a 32-hex current-server room hash, cosmetic catalog IDs and reported scores. New saves start enabled; existing preferences/blocks persist. **Pulse chat → Privacy** stops future relay publication, not stored leaderboard reports or separate Contacts/call/music services.

Rooms use truncated SHA-256 of the server endpoint. Raw addresses are not transmitted by this protocol, but hashes are not anonymous: known addresses can be guessed, modified clients can claim rooms and proxies can split them. Cloudflare handles ordinary network metadata such as connecting IPs.

Presence/looks/rate budgets can survive hibernation in session attachments. SQLite stores bounded public identity/trust caches, rate data and personal-best UUID/display-name/stage/amount/flight rows, not full game saves or wallet balances. Scores are client-reported, not verified ratings or authority to mint EM.

Chat goes to authenticated subscribers in the claimed room. Application code does not store chat history in SQLite or log bodies; clients keep bounded recent memory cleared on room/connection changes. The relay processes plaintext for filtering/delivery, so messages are not end-to-end encrypted. Recipients can copy them. Limits/filters reduce abuse without catching everything. Local blocks hide chat/board rows, not global bans or phone/Minecraft blocks. Public presence has no phone number.

Appearance uses fixed catalog IDs rather than downloadable models/scripts/URLs. Compatible Pulse viewers render the retained models. Sharing and local visibility are separate; presentation is not proof of ownership. Pulse Bank retains local gift receipts and leaves the original public bank balance unchanged. Local EM/saves are not tamper-proof financial records.

## Browser, updates and retained code

The Windows x64 WebView2 helper displays official TikTok/Krillion routes in bounded phone frames, using isolated account/app profiles. It does not import another browser's credentials. Top-level navigation is allowlisted; unsafe/private destinations, arbitrary windows, downloads, uploads, host objects and arbitrary script commands remain blocked. Autoplay is permitted only when requested while both active page and request origin match that app's official allowlist. Other permissions, including microphone, camera, location, notifications and clipboard, remain denied. Normal site restrictions/sign-in still apply.

The streamed-frame transport retains bounded frame/output handling and a 30 FPS target cap. Final Sodium native tests measured 17.18 FPS Krillion / 22.26 FPS TikTok; vanilla measured 17.21 / 22.34. These are observed rates, not promised delivered FPS. Fixed input commands respect zoom. The helper does not capture desktop/webcam or change system volume. Existing call cameras render Minecraft scenery. Turning **Phone** off blocks presentation, not existing calls or social sharing.

The local original-media probe passed **61 checks again against the exact final helper**, including VP8 playback/time/decoded frames, rAF, changing video-only captures and owned-browser shutdown. A separate guest TikTok probe observed real video time/frames advancing, successful HTTP200/206 media responses and no locally blocked media. Both used isolated private profiles and muted audio, without account/sign-in reuse. Neither emitted Autoplay permission, and the local deny control also played; no causal policy fix is established. These results do not verify the user's signed-in feed, every modal's fit or actual feed resolution. The reported signed-in white/gray issue versus working normal-browser playback needs rechecking after this update.

**Updates** opens its screen; saved settings control background checks/installation. Release acceptance requires pinned Ed25519 verification, fixed origin, version, exact size and SHA-256. Replacement waits for clean Minecraft exit and retains a backup. Signing keys are excluded from source/packages/GitHub. Preserve saves/configs during manual replacement.

Final inventories/hashes/license notices identify retained official dependencies; they were not all independently rewritten. No RAT behavior was found in reviewed Pulse/helper scope, without an absolute safety guarantee for every dependency or future site. FaceTime/phone microphone and VoiceIO implementation, Simple Voice Chat configuration and system volume are unchanged. No real two-PC Spotify fix is claimed.

## Final verification and limits

The exact final JAR passed **98 Sodium web checks, 103 vanilla web checks and 99 social checks**, all Java processes exit0 with clean shutdown. These cover actual Updates controls, Phone off, wheel, helper lifecycle and social fixtures. The exact stream sources passed **106 + 124 C# checks**; signed-update tests passed **210** using the final JAR. Relay source passed 60 local tests, including generated proofs, optional-name rejection and a 64-account ten-minute simulation.

Defender reported **no threats, exit0**, scanning isolated copies whose hashes matched the final JAR/helper. This was a local scan, not a public malware-service upload, and is not an absolute safety guarantee. Source/signature/package inventories accompany the release and identify their own files; no source or archive hash is invented here. No earlier artifact's scan or native result is substituted.
