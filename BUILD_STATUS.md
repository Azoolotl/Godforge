# Build status

## Release candidate 0.3.1
- Refined animated GODFORGED crystal texture: four clean 32x32 pixel-art frames with transparent background.
- Divine Ascension explicitly advances the server player along camera direction at high speed, uses the fall-flying pose, clears breakable blocks along the route, and restores the player's original physics/gravity/pose after the 7-second flight.
- Heaven's Punishment now follows a six-strike sequence: lift target, punch, high knockback, five-tick stun, repeat six times, return target above its original horizontal position, then let gravity bring it down.
- Cooldowns remain stored on the artifact: 60 seconds for Ascension and 35 seconds for Punishment.

## Validation
- Automated build is running for Minecraft 1.21.11 / Fabric.
- In-game movement, animation presentation, damage, and multiplayer behavior still require a live test.
