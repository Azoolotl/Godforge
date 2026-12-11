# GODFORGED — Technical Design

## Platform
- Minecraft Java 1.21.11
- Fabric Loader 0.20.1
- Fabric API 0.141.4+1.21.11
- Java 21
- Mod ID: godforged

## Artifact and passive powers
- One operator-issued artifact per world, tracked by a persistent token.
- The token, divine ability cooldowns, and resurrection recharge timestamp travel with the item stack.
- Powers apply while the authorized item is held in either hand.
- Speed II, Strength II, Resistance III, divine aura particles, fire/fall/drowning immunity, fire clearing, air replenishment, and Wither removal.

## Divine Reincarnation
- Intercepts one lethal event while the authorized item is held.
- Restores full health, grants short Regeneration and Absorption, then starts a five-minute recharge.

## Divine Ascension — G
- 7-second camera-steered, no-clip flight at high speed.
- Destructible blocks in a wide corridor ahead are permanently replaced with air; blocks with negative destroy speed (such as bedrock) remain unbroken.
- Living entities touched by the flight are gathered behind the wielder, take repeated magic damage, and are thrown away when the flight ends.
- 60-second cooldown stored on the artifact.

## Heaven's Punishment — H
- Acquires living entities within an 18-block radius.
- Holds targets aloft for 2.5 seconds, striking them repeatedly with invisible-force magic damage.
- Launches targets away from the wielder at the end.
- 35-second cooldown stored on the artifact.

## Multiplayer and validation
- Keybinds send only an ability index; all cooldown, target, movement, damage, and block decisions are server-side.
- Abilities stop if the artifact is no longer held, the user dies, or the user changes dimension.
- Full dedicated-server and multiplayer testing is still required.
