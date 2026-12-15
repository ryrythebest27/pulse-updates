# Pulse 5.31.0 — Game Center and Dungeon of Doom

This release adds a Game Center to the held phone, with Dungeon of Doom, UNO bot tables, Connect Four, cooperative Minesweeper, 2048, a daily word puzzle, Block Blast and Emerald Grower. Existing Chess, Elytra Flight and Emerald Ascension open from the same library. Stopwatch, walking statistics, the local Pulse EM wallet, daily rewards and portable save codes are integrated. Existing phone icon order is preserved.

Dungeon of Doom has three branching floors, 39 cards, 27 enemies including three phase bosses, 16 relics, four classes, camps, shops, events, upgrades, daily seeded runs, achievements, collections, run history and 20 Ascension difficulties. Combat and random state save between decisions. Winning earns a bounded local EM reward; the dungeon's spendable emeralds stay within the run.

Phone game views render at 560×1194 and support light and dark themes. Source-generated illustrations and animations are included. Confirmed save imports can recover unreadable or newer-version files while archiving the originals. Windows save renames retry brief access-denied locks; persistent failures preserve the previous save and roll back the transaction.

The signed updater is new. Existing users need to install this version manually once. Future signed Pulse releases can download in the background and install after a normal Minecraft exit. Updates has check, download, cancel and automatic-update controls. Only Pulse is replaced; a previous-JAR backup is kept. Minecraft is never relaunched with copied account arguments. See [Pulse-UPDATES.md](Pulse-UPDATES.md).

Connect Four and Minesweeper use accepted challenges to existing mutual phone contacts. Real two-PC reconnect, music and badge visibility still need real-account testing. Simulated contact tests are identified as simulations. The public full pack uses the official MC Phone dependency; the separately reviewed personal source fork is not redistributed by this release. Working microphone capture is unchanged.

This is a feature checkpoint. Bed Defense, Blockymon, Block Auto Pets, World Guessr, Redstone Rush, web apps, new cosmetics and contact parties are continuing work. They are hidden until implemented. The live server chat, universal presence and global rankings still need the paused relay deployment. Existing unrelated Minecraft features are retained.

Validation includes 209 updater assertions and separate-process installation tests; 190 Dungeon assertions and 2,112 simulated runs; save, PCM, contact-history and UNO checks; existing security and chess regressions; and isolated native Minecraft phone checks. Build-specific hashes and the final native results are supplied with the release. These checks do not constitute a malware-free guarantee or measured human game-balance results.
