# Pulse relay v1

Backend for same-server Pulse presence, catalog cosmetic looks, moderated live chat and global **client-reported** progression/flight personal-best boards. This directory has no client, microphone, account-token, wallet, wagering or executable-download integration.

Deployed endpoint: `wss://pulse-relay.ryrythebest27.workers.dev/v1/ws`. On 2026-12-16 the live health route, real Durable Object challenge, expiry/nonce handling and rejection of unauthenticated, duplicate-field and forged-certificate requests passed 24 checks. These are transport/negative-auth checks; real-account success is verified separately through Minecraft's normal signed profile-key manager.

## Local checks

Node 24+ is enough; there are no runtime or test npm dependencies:

```powershell
node --test test/*.test.mjs
```

Current result: **20/20 suites pass**. Tests use generated 4096-bit mock Mojang issuer keys, generated 2048-bit player keys, native WebCrypto, real in-memory SQLite through a Durable Object SQL API shim, fake sockets with structured-clone attachments, and a fake DO runtime. They test signed UUID/expiry/key binding, challenge replay, strict frame parsing, fixed-only outbound URLs, name/identity caches, dropped sessions, per-UUID budgets across reconnect, scope isolation, moderation, durable boards, row/socket/room bounds and alarm cleanup.

A ten-minute deterministic simulation connects 64 accounts, replaces sessions, reconstructs the hub 36 times, and checks **9,689 room-scoped chat deliveries** plus persistent scores. Cosmetic IDs are checked against the actual Java client catalog. No live accounts or external requests are used by tests.

Optional Java interoperability: `test/cross-language-fixture.mjs prepare <disposable-work-dir>` creates mock keys; the client's separate isolated `RelayProof.sign` harness writes `auth.json`; `verify <dir>` then checks that actual Java signature using the Node server verifier. Keep these disposable fixture files outside source/release inventory. Production has no test-key URL, environment switch, trust override or authentication bypass.

## Deployment handoff

The existing `wrangler.toml` uses Worker `pulse-relay`, binding `PULSE_RELAY`, class `PulseRelay` and a `new_sqlite_classes` migration `v1`. It contains no personal account ID, secret, paid-plan selection, KV namespace or external database. SQLite-backed Durable Objects are supported on Cloudflare's Free plan; account quotas still apply. [Cloudflare pricing](https://developers.cloudflare.com/durable-objects/platform/pricing/)

Deployment tooling pins Wrangler 4.173.1. The following is an **offline bundle check**, with metrics disabled and logs kept inside the workspace:

```powershell
$env:WRANGLER_SEND_METRICS='false'
$env:WRANGLER_HIDE_BANNER='true'
$env:WRANGLER_LOG_PATH='<workspace>/.work/cloudflare-tools/logs'
node ../.work/cloudflare-tools/node_modules/wrangler/bin/wrangler.js deploy --dry-run --outdir .wrangler/dry-run
```

The dry run and authorized free-plan deployment passed. `GET /v1/health` returns only `{service:"Pulse relay",v:1}`. Other public paths, methods and URL query parameters are rejected. Deployment must preserve the SQLite class/migration instead of deleting the object if existing boards should be retained.

The Worker uses `ctx.acceptWebSocket`, serializable attachments and alarm callbacks rather than intervals. The DO can hibernate between events and reconstruct sessions from attachments; its SQLite database preserves scores and rate budgets. [Hibernating WebSockets](https://developers.cloudflare.com/durable-objects/best-practices/websockets/), [SQLite storage](https://developers.cloudflare.com/durable-objects/api/sqlite-storage-api/)

## Identity and privacy

Each socket receives a unique 32-byte challenge. The player signs UTF-8 `pulse-relay:v1:` followed by the unpadded base64url nonce using SHA256withRSA. The server verifies the player's Mojang certificate using **only** the fixed HTTPS `playerCertificateKeys` registry and SHA1withRSA over UUID bytes, signed big-endian expiry milliseconds, then DER SPKI. Public player name lookup uses only the fixed Mojang profile endpoint and must match the same UUID. Certificates, public trust keys and profile responses are bounded, with 5-second fetch deadlines, no redirects, no access tokens and no `joinServer` call. Trust/name caches expire after 12 hours.

One active socket is allowed per verified UUID. Session expiry is the earlier of certificate expiry and 12 hours. Room membership is a **client-reported hash**, not proof of being connected to a Minecraft server; scores and allowed cosmetic IDs are also client reports, not wallet or anti-cheat authority. The client should render a badge/look only for UUIDs actually present in its Minecraft world and label boards as client reported.

Application code never reads/stores raw server addresses or IP headers. Rooms are lower-case 32-hex hashes. SQLite stores only UUID/name caches, public trust keys, best score pairs and rate budgets. No chat text, chat history, certificate proof or raw profile response enters SQLite or hibernation attachments. Chat exists only during delivery to currently connected room members. Worker observability is disabled, and code does not log chat, proof data or identity responses. Cloudflare's own infrastructure policies are separate from application storage.

Moderation rejects a conservative set of slurs, explicit sexual terms, threats, links and repeated-character/word spam, including common spacing, leetspeak, full-width and confusable evasion. It is supplemented by rate limits and client block/filter controls; it cannot guarantee detection of every abusive message.

## Bounds and persistence

- Client→server frames: 8 KiB UTF-8. Server→client frames: 64 KiB. Strict fields, duplicate-key detection, finite/exact numeric values, depth/node limits, canonical base64 and catalog-only looks.
- 256 total sockets; at most 32 awaiting authentication; 128 people per room; 50 rows per board response. One global DO name prevents arbitrary object creation from room IDs.
- Authentication expires after 60 seconds. Heartbeat every 30 seconds; removal after 90 seconds without a valid frame. A fresh authenticated connection replaces that UUID's previous session.
- Overall budget 30 messages/10 seconds. Chat: burst 3/10 seconds plus 12/minute; room/look: burst 2/2 seconds; score: 1/30 seconds; boards: 1/10 seconds; ping: burst 2/5 seconds. Reconnect: burst 3/minute per UUID; new connections: burst 32/minute globally.
- Scores store best `(tier, log)` lexicographically and best flight independently. A higher material tier always outranks any quantity of a lower tier. Ties use UUID order. Tier 0–40; finite log ±1e12; integer flight 0–1,000,000.
- At most 4,096 saved score accounts and public profile-cache rows, 8,192 rate accounts, and two fixed metadata records. Profile/rate caches evict the oldest row; a full score table retains existing progress and rejects new score rows with `capacity`.

SQLite and socket attachment state are intentionally separate. Closing/logout removes presence and looks; durable personal-best boards remain. There is no persistent chat backlog.
