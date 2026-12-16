# Pulse

Minecraft Java 26.3 / Fabric / Java 25.

Pulse 5.33.2 connects the live Pulse relay for verified account presence,
current-server chat, shared cosmetics and client-reported global boards.
The Updates card opens its controls, the Phone card can disable the Z pull-out
shortcut, and website apps have corrected scrolling, bounded faster capture
and official-site autoplay permission.
See [release notes](Pulse-5.33.2-RELEASE.md), [game guide](Pulse-5.33.2-GAMES.md) and
[how updates work](Pulse-UPDATES.md).

Download the client JAR from [Releases](https://github.com/ryrythebest27/pulse-updates/releases).
Install the current release manually once to gain the updater. Existing 5.31+
profiles can download signed releases and install after a clean Minecraft exit.
Only Pulse is replaced, with a previous-JAR backup.

Keep the dependencies for your Fabric profile: Fabric API, SeedCrackerX, SeedMapper, Sodium,
Simple Voice Chat and the official MC Phone. Their original licenses and requirements apply.
Simple Voice Chat proximity audio needs server support; phone friend calls use their own service.

This repository contains reviewed Pulse text source. The matching source archive in Releases
also includes the small binary assets. Stockfish 18's corresponding source is supplied separately;
its executable is in the client JAR and retains its GPL license. SOURCE-BUILD.txt explains the
external build dependencies. Personal configuration, contacts, credentials, signing keys and
the third-party phone source fork are excluded.

The Pulse Cloudflare relay is deployed. Enable Pulse sharing in the phone privacy
settings and join multiplayer to use current-server chat, presence and global boards.
Rooms and score reports come from clients; the relay is not a game anti-cheat.
Blockymon currently supports friendly contact battles; global ranked matchmaking is pending.
