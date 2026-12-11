# Build status

## Release candidate 0.5.1
- Added a third independently authorized artifact: Azure Void Gem.
- Azure passive: Speed III only.
- G — Event Horizon: opens a rift 9 blocks along the player's view direction, pulls living entities within a 12-block radius for 5 seconds, applies blindness and immobilizing effects near the centre, then deals 22 damage and launches caught entities outward when the rift collapses.
- H — Celestial Annihilation: launches eight independently homing meteors at living entities within 40 blocks. Each meteor deals 34 damage within a 6-block blast radius, applies strong knockback and permanently destroys breakable terrain in a 4.5-block crater. Block entities/containers and unbreakable blocks are protected from terrain removal.
- Both Azure abilities use the existing shared G/H keybind payload; server-side routing selects the artifact held in either hand.
- Added /godforged give_azure <player> and /godforged remove_azure <player>; /godforged status and reset now include all three artifact tokens.
- World data remains backward-compatible with existing one-token and two-token artifact saves.
- Dedicated Azure texture is intentionally deferred; its item temporarily uses the existing GODFORGED texture until dedicated artwork is ready.

## Validation
- Corrected Minecraft 1.21.11 sound-event holder and particle-option API usage found by the first compile.
- Increased meteor homing speed and spawn height; Azure passive remains Speed III only.
- Automated Fabric 1.21.11 build is triggered by this commit.
- Meteor tracking, rift immobilization, destructive craters, and multiplayer damage require in-game playtesting.
