# Pulse

Minecraft Java 26.3 / Fabric / Java 25.

The 5.31.0 checkpoint adds the phone Game Center, Dungeon of Doom, puzzles, UNO bot tables,
contact Connect Four/cooperative Minesweeper, utilities, portable saves and signed updates.
See [release notes](Pulse-5.31-RELEASE.md) and [how updates work](Pulse-UPDATES.md).

Download the client JAR from [Releases](https://github.com/ryrythebest27/pulse-updates/releases).
Existing users must install 5.31.0 manually once. Subsequent signed Pulse releases can install
after a clean Minecraft exit. Only Pulse is replaced, with a previous-JAR backup.

Keep the dependencies for your Fabric profile: Fabric API, SeedCrackerX, SeedMapper, Sodium,
Simple Voice Chat and the official MC Phone. Their original licenses and requirements apply.
Simple Voice Chat proximity audio needs server support; phone friend calls use their own service.

This repository contains reviewed Pulse text source. The matching source archive in Releases
also includes the small binary assets. Stockfish 18's corresponding source is supplied separately;
its executable is in the client JAR and retains its GPL license. SOURCE-BUILD.txt explains the
external build dependencies. Personal configuration, contacts, credentials, signing keys and
the third-party phone source fork are excluded.

Further large games and cosmetics remain in development. Live server chat, universal presence
and global rankings await the paused hosting setup. Unimplemented games are hidden in the UI.
