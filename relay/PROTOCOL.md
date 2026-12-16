# Pulse relay v1 wire contract

Endpoint: `wss://pulse-relay.ryrythebest27.workers.dev/v1/ws` after authorized deployment. JSON text only. Fields below are exact; unknown fields/types are rejected.

Server challenge: `{t:"challenge",v:1,nonce:<43-char unpadded base64url of 32 random bytes>,expires:<epoch-ms>}`.

Client authentication: `{t:"auth",v:1,uuid:<canonical lowercase UUID>,key:<canonical padded base64 SPKI>,keySig:<base64 Mojang signature>,keyExpires:<epoch-ms>,sig:<base64 SHA256withRSA challenge proof>}`.

Proof bytes are UTF-8 `pulse-relay:v1:` + exact nonce string. The Mojang certificate signs raw 16-byte UUID + signed 8-byte big-endian expiry milliseconds + DER key bytes, using SHA1withRSA. The certificate must use the actual UUID-bound profile-key signature from Minecraft 26.3. No user-supplied name or token is accepted.

Server success: `{t:"ready",v:1,uuid,name}`.

After ready:

| Client message | Server response / broadcast |
| --- | --- |
| `{t:"room",room:<32-lowercase-hex or empty>}` | `{t:"presence",room,people:[{uuid,name,look:{hat,glasses,cape,pet}}]}`; empty room leaves and returns empty people |
| `{t:"look",look:{hat,glasses,cape,pet}}` | Updated room presence; each slot is empty or one catalog ID of that slot |
| `{t:"chat",text:<1–240 UTF-16 chars>}` | `{t:"chat",room,id:<UUID>,uuid,name,text:<normalized>,at:<epoch-ms>}` only to that room |
| `{t:"score",tier:<integer0–40>,log:<finite±1e12>,flight:<integer0–1e6>}` | No success frame; durable personal best updated |
| `{t:"boards"}` | `{t:"boards",industry:[{uuid,name,tier,log}],flight:[{uuid,name,score}]}`, at most50 per list |
| `{t:"ping"}` | `{t:"pong"}` |

Errors: `{t:"error",code:"filtered"|"rate"|"room"|"capacity"}`. `filtered` changes neither chat history nor recipients; there is no server chat history. `rate` consumes applicable budgets and repeated flooding closes the socket. `room` means join a room before chatting. `capacity` means a bounded room/score service limit was reached.

Close codes:4000 malformed protocol;4001 authentication required/failed/timed out;4002 certificate/session expired;4003 heartbeat stale;4004 replaced by same UUID;4009 repeated rate violation. HTTP429 indicates pre-upgrade capacity/rate denial. Ordinary1000/1001 may occur on departure/connection failure. Clients should reconnect with backoff and a fresh challenge proof, never replay an old nonce signature.

No phone number is public. Clients may use authenticated UUIDs to request a contact through their existing phone API, subject to its own explicit friend-acceptance flow.

Frame sizes, category budgets, catalogue and storage bounds are specified in [README](README.md) and centralized in `src/protocol.mjs` / `src/hub.mjs`.
