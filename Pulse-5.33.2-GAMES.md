# Pulse 5.33.2 phone guide

Join a world, press **Z** for **Pull out phone**, then **Down Arrow** to focus mouse controls. Change keybinds in Minecraft's controls. **Pulse module customizer → Phone** can disable pulling out/showing the phone; this visual switch does not end existing calls or erase progress. Calls, social sharing and game services retain their own controls.

## Phone web and updates

**TikTok** and **Krillion** show their real official websites. They require Windows x64, packaged browser components and Microsoft WebView2 Runtime. Krillion's **Daily** and **Party** buttons open official routes. Normal accounts, ads, subscriptions and regional/site restrictions still apply.

Use **Sound** to unmute, **Reload** if a page stops responding, and TikTok's **Back** for page history. Scroll over the page with the wheel or drag vertically. Coordinates and wheel movement follow the page's zoom scale. The policy can permit an official site's Autoplay request; it does not guarantee every video autoplays. Camera, microphone and other permissions remain denied.

The streamed-frame transport uses bounded work and a 30 FPS target cap. Final native tests measured **17.18/17.21 FPS Krillion** and **22.26/22.34 FPS TikTok** in Sodium/vanilla respectively. These are observed rates, not performance guarantees. Website decoding, Minecraft rendering, source video and the PC determine visible quality/FPS.

An original local video/silent-audio probe passed **61 checks against the exact final helper**. A separate public guest TikTok video also played and advanced time/decoded frames without blocked media. Neither emitted Autoplay permission; the local deny control played too, so permission causality is unproven. The user reported a white/gray signed-in feed while normal-browser playback worked; that account-specific issue still needs checking after this update. The guest page fit the document width at 320×535 CSS pixels inside the 560×936 phone viewport; that does not prove every dialog fits or the actual feed delivers high-resolution video.

Open **Updates** to inspect status and **Automatic updates**. Saved settings govern background checks/installations. Releases must pass signing-key, origin, version, size and hash checks. Replacement waits for clean Minecraft exit and retains a previous-JAR backup.

## Pulse people, cosmetics and scores

In multiplayer, open **Pulse chat** and check its real status. **Chat** sends to the current-server room; **Players** lists connected Pulse users. Select someone to request phone friendship. The existing phone service must be online and they must accept before contact games/calls work. Public presence exposes no phone number.

**Privacy → Pulse social** toggles the relay. New saves start enabled; updates keep saved settings/blocks. Off stops this connection/future reports, not previously stored leaderboard rows. Contacts, calls and music use separate controls. Recent chat is bounded memory cleared on room/connection changes. Local blocks hide chat/board rows on your device; they do not ban Minecraft users or block calls.

A `p_…` label means the account UUID is verified while its public name is unavailable; it is not a claimed Minecraft username. Matching local player-list UUIDs and fixed official public lookups can resolve that label. Missing lookup results retain it without changing identity.

Enable **Pulse badges and server sync** for the heart logo in Tab and over matching players. Compatible viewers in the same room do not need accepted friendship or a Pulse server plugin. Disconnect/server changes clear live presence; aliases/proxies can split rooms.

**Cosmetics** retains fixed-price hats, glasses, capes and animated pets purchased with Pulse EM; this patch adds no models. **Share my equipped look** is separate from local visibility controls. Hiding your preview can leave sharing enabled. Vanilla clients cannot render these accessories; messages carry fixed catalog IDs.

**Leaderboards** ranks Emerald Ascension material/reset stage before lifetime amount: five emeralds outrank any dirt quantity. Flight ranks best pipe count. **All Pulse** returns top scores; **Friends & you** filters those rows and can omit friends outside that list. Scores are client-reported personal bests, not verified ratings or EM awards.

## Retained games and saves

Open **Games** and search by title or aliases such as “flappy,” “dungeon” or “tower defense.”

| Game | Starting point |
| --- | --- |
| **Blockymon** | Pick a starter, explore, weaken wild creatures and offer a Bondberry. Camp, train and evolve across eight regions with 60 original creatures. |
| **Block Auto Pets** | Buy pets/food, arrange five pets, merge copies and freeze offers. The leftmost fights first. |
| **Bed Defense** | Select a tile, build and start waves. Drag to pan/rotate; wheel or +/− zooms. Protect the bed. |
| **Dungeon of Doom** | Choose a class/route, read enemy intent and spend energy on cards. Three floors end in bosses. |
| **Redstone Rush** | Hit **D/F/J/K** or pads at the hit line. Accuracy/combos score more; use timing setup. |
| **World Guessr** | Study landmarks and place an atlas marker for five guesses. Its generated world is separate from your Minecraft world. |
| **UNO / UNO Party** | Play bots or accepted contacts; match color/symbol. The host must stay connected. |
| **Wordle / Minesweeper** | Use word clues, or reveal/hold to flag. Tap an uncovered number to chord when flag counts match. |
| **2048 / Block Blast** | Merge equal tiles or fit shapes to clear lines. |
| **Connect Four / Chess** | Choose local/bot or accepted contact play. Chess review follows the game; custom practice is separate. |
| **Elytra Flight** | Click for a firework boost through gaps. Best pipes give base production **1 + 0.005 × score**; 200 pipes = 2×. |
| **Emerald Ascension** | Follow connected upgrades and read reset previews. Materials are separate from spendable Pulse EM. |

Redstone Rush retains original songs and local-audio/disc practice grids with BPM/offset setup, without popular-song downloads or universal authored charts. **Phone → Game animations** reduces decorative movement.

Contact games need compatible Pulse/MC Phone, accepted friendship and a working phone service. Invite through **Contacts**, **Duels** or **Challenge**. This is separate from the relay; global ranked Blockymon/matchmaking is not supplied.

**Pulse Bank** holds saved game EM, daily rewards, activity and contact gifts. Supported rewards, slow/capped Emerald Grower and fixed-price cosmetics use it. The original public bank remains separate without conversion. Inspect pending gift status before starting another transfer.

Games autosave regularly and after important actions. In Game Center, choose **Force save & copy code** and keep the code outside Minecraft. Restore through **Load code from clipboard**, inspect the preview and press **Restore**. Schema3 accepts earlier schemas; keep a backup before downgrading. Saves are local per account, not cloud-synchronized.

The final JAR passed **98 Sodium web checks, 103 vanilla web checks and 99 social checks**, with clean exits, including actual Updates controls, Phone off, wheel and helper lifecycle. Existing calls/cameras remain available; FaceTime/phone microphones and system volume are unchanged. Real multi-PC calls, gifts and Spotify playback are not established by simulated tests. See [release evidence](Pulse-5.33.2-RELEASE.md) and [security/privacy](Pulse-5.33.2-SECURITY.md).
