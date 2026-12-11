# GODFORGED — Technical Design

## Platform
- Minecraft Java 1.21.11
- Fabric Loader 0.20.1
- Fabric API 0.141.4+1.21.11
- Java 21
- Mod ID: godforged

## Artifact and powers
- One operator-issued artifact per world, tracked by a persistent token.
- The token and totem recharge timestamp travel with the item stack.
- Powers apply while the authorized item is held in either hand.
- Speed II, Strength II, Resistance III, ambient particles, fire/fall/drowning immunity, fire clearing, air replenishment, and Wither removal.

## Divine Reincarnation
- Intercepts one lethal event while the authorized item is held.
- Restores full health, grants short Regeneration and Absorption, then starts a five-minute recharge.
- Recharge timestamp is stored on the item and measured with Overworld game time.

## Controls
- G: Divine Ascension.
- H: Heaven's Punishment.
- Client sends only an ability index; server validates possession and owns all gameplay decisions.

## Still to implement
- Ascension flight, swept collision, terrain destruction, entity capture, continuous damage, release fling.
- Heaven's Punishment multi-hit aerial attack.
- Persistent ability cooldowns and polished animations/sounds.
- Full dedicated-server and multiplayer testing.
