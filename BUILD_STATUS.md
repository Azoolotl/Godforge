# Build status

## Release candidate 0.4.0
- Added the Crimson Gem using the uploaded transparent crimson artwork as its item texture.
- Added separate world-unique authorization and administrator commands: `/godforged give_crimson <player>` and `/godforged remove_crimson <player>`.
- G and H remain the same shared keybinds; the server routes each request based on the authorized gem held in either hand.
- Crimson passive: Strength II only.
- Crimson Pursuit: launches the user upward, then homes into the selected nearby target for up to five mace-style impacts. Each strike is tuned to approximate a Density II smash after a roughly 17-block fall (23 damage points before armor), with a Wind-Burst-like relaunch between strikes.
- Crimson Cataclysm: charges a wide crimson shockwave, launches nearby targets, then dives into the nearest target and detonates a heavier second area impact.
- GODFORGED damaging ability ticks/strikes increased by 50% (3.0 to 4.5 magic damage; 4.0 to 6.0 strike damage). Existing GODFORGED passives and ability keybinds are retained.
- Existing worlds keep their original GODFORGED artifact token; the saved-data format appends the second gem token while remaining backward-compatible with old single-token saves.

## Validation
- Automated Fabric 1.21.11 build is triggered by this commit.
- In-game combat damage, targeting, animation smoothness, and multiplayer behavior still require a live playtest.
