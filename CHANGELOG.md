# Changelog

## 0.8.1 — Knockback and Cataclysm combat polish
- Corrected Crimson Pursuit's launch direction by calculating horizontal knockback independently from the vertical dive vector; increased and synchronized the launch.
- Corrected Crimson Cataclysm, GODFORGED release/punch, and Azure collapse/meteor launches to consistently synchronize velocity and reset fall distance.
- Orbital Strike Cannon now starts with three clearly separated, coplanar concentric TNT rings and a central charge, with particle outlines.
- Stab Shot now applies a non-block-breaking explosion first, carves the explicit bedrock-safe shaft second, then launches surviving nearby entities outward/upward. Block entities remain protected by the manual crater routine.
- GODFORGED flight path destruction now preserves block entities/containers.
- GODFORGED Ascension and Heaven's Punishment can no longer overlap.

## 0.8.0 — Cataclysm Gem and Dominion summon fixes
- Added the Cataclysm Gem with Orbital Strike Cannon and bedrock-safe Stab Shot.
- Added Dominion Brute and Warden target filters and protection hooks.
- Added a summoned-Warden guard against the vanilla idle digging/despawn behavior.
