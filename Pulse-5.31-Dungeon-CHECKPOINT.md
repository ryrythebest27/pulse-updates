# Dungeon of Doom development checkpoint

Dungeon of Doom is now implemented in the development client. The installed client remains 5.30.1; this checkpoint has not been installed or published.

The game includes three branching dungeon floors, 39 original cards, 27 enemy types including three bosses with changing phases, 16 relics, four classes, card upgrades, shops and removal, camps, treasure, events, visible enemy intentions, daily seeded runs, achievements, collection tracking, run history, and 20 additional Ascension difficulties. Defeat retains permanent discoveries and unlocks. Winning unlocks the Artificer and further difficulty levels.

Every decision saves. The portable phone save code includes the current deck, card piles, combat status, route and random-generator state. A completed run earns up to 150 local Pulse EM, capped at 300 per UTC day; repeated result views do not duplicate rewards. In-run emeralds remain separate from that wallet.

The original block illustrations are generated locally from reviewed Java code. No borrowed game sprites, remote images or extra executable dependencies were added. The UI works through mouse clicks, includes both phone themes, and renders at 560×1194.

Validation:

- 190 Dungeon assertions passed, including every card effect, card conservation, exact regeneration durations, boss phase predictions, save/resume, achievements, and Artificer energy triggers.
- 2,016 strategic runs were simulated across all 21 difficulty levels, with at least one completed run at every level. A further 96 random-play runs demonstrated that card and route choices materially affect results: the tested strategy won 90/96 base runs; random choices won 18/96. These are simulation results, not measured human win rates.
- The native phone checks passed with 119 checks using the reviewed phone and with 119 using the official phone. They exercised actual map, card, shop, rest, upgrade, event, treasure and reward controls, plus saving, class unlocks, daily runs and reward idempotence.
- Existing save/puzzle/contact tests remain passing. Confirmed imports can now recover a protected save while archiving unreadable or newer-version originals.

Native tests use isolated fake accounts, block microphone capture and close automatically. Their window is sized and positioned at the upper left to avoid the user's bottom-middle autoclick every four minutes. Actual installed mods, worlds and microphone settings remain unchanged.

Other requested games, cosmetics, the signed updater and live social features remain separate outstanding work. Cloudflare signup and deployment remain paused.
