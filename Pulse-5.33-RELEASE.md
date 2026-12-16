# Pulse 5.33 — phone input, feedback and call fixes

- Fixed real hardware keyboard input in phone games and web apps, including rhythm keys, text entry, Backspace and shortcuts. Built-in phone fields keep their native handling.
- Added Game Center search by title and aliases such as “flappy,” “dungeon,” “tower defense” and “super auto pets.”
- Added Dungeon hit flashes, recoil, damage numbers and defeat effects; UNO/Party card travel and action notices; Auto Pets and Blockymon hit reactions; and Bed Defense build/upgrade/wave feedback. Turn off **Phone → Game animations** for reduced motion.
- Fixed Minesweeper's safe first reveal after placing starter flags. Existing generated boards retain flag protection; historical contact replays remain readable.
- Expanded accepted Wordle guesses, including **WAQFS** and **VOZHD**, with the MIT community list. Daily answers are unchanged.
- Corrected missing Elytra Flight head/body geometry; the glider now includes the player.
- Improved new Block Auto Pets arenas: clearer front order/XP, unused-gold confirmation, round 5/9 shop slots, no automatic gold interest and better-stat merges. Existing arenas keep their old economy.
- Unified daily rewards, game EM, cosmetics and contact gifts under **Pulse Bank**. The original public phone balance remains untouched; there is no conversion. Updated friends confirm bank support before EM is reserved.
- Separated cosmetic sharing from local visibility and tightened player identity matching. Hats, capes, glasses and pets render on actual Minecraft characters for compatible Pulse viewers over supported contact/presence paths.
- Replaced the call camera's reuse of the main terrain renderer with a bounded independent scene. Real edits still appear, while the main chunk cache stays intact. Sodium builders unload on call end and are capped at two for the camera.
- Added a bottom call-control tray, speaking borders and tap-to-pin video tiles, with bounded capture/quality improvements.
- Repaired TikTok/Krillion startup caused by framework cache files appearing beside the helper. Real pages load inside the phone; normal website sign-ins, ads and restrictions still apply. Windows x64 and Microsoft WebView2 Runtime are required.

All existing unrelated modules and games remain. Phone saves migrate from schema 1/2 to **3**; automatic saves and portable backup codes remain available. Keep a pre-update backup for downgrades because older clients protect newer saves instead of editing them.

The pack includes source, licenses, exact checksums and `BUILD-VALIDATION.json`. Native tests cover official MC Phone with vanilla/Sodium rendering, actual SDL input, bank framing, game effects and clean shutdown. Local Defender scans of the matching JAR copy and browser bundle found no threats. Simulated contacts are not a substitute for testing a real multi-PC call, gift or Spotify setup.

Cloudflare account authorization is still pending. Universal Pulse presence, public chat and global boards remain hidden; supported phone-contact features work separately. Ranked Blockymon/global matchmaking remain unavailable. Official MC Phone remains a separate, unchanged dependency, and microphone capture/settings are unchanged.
