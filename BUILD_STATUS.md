# Build status

## Release candidate 0.3.0
- Implemented Divine Ascension (G): 7-second camera-steered flight, destructive corridor clearing for breakable blocks, target capture, repeated damage, and release launch.
- Implemented Heaven's Punishment (H): 18-block target acquisition, 2.5-second aerial multi-hit sequence, and final launch.
- Ability cooldowns are stored on the artifact: 60 seconds for Ascension and 35 seconds for Punishment.
- Ability requests, target selection, damage, block changes, and cooldown validation run on the server.

## Validation
- GitHub Actions compilation is in progress for Minecraft 1.21.11 / Fabric.
- In-game behavior has not yet been tested on a dedicated server or multiplayer world.
- Do not treat the release as verified until the current workflow build passes.
