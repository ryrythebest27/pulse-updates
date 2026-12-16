# Pulse

Minecraft Java 26.3 / Fabric / Java 25.

Pulse 5.32.0 adds Blockymon, Bed Defense, Block Auto Pets, Redstone Rush, World Guessr,
contact UNO parties and an original 3D cosmetics shop to the phone Game Center.
See [release notes](Pulse-5.32-RELEASE.md), [game guide](Pulse-5.32-GAMES.md) and
[how updates work](Pulse-UPDATES.md).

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

Cloudflare hosting is paused at the user's request. Server-wide chat and global boards
remain disabled and hidden; the tested source is included for the later deployment.
Blockymon currently supports friendly contact battles; global ranked matchmaking is pending.
