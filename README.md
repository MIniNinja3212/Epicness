# Advancement Multiplier (NeoForge 1.21.1) v1.1.0

- Every player has their own multiplier: starts at x1, doubles every 2 advancements, capped at x1024.
- A boss bar at the top of the screen shows your multiplier and advancement count.
- The multiplier applies to block drops, mob drops and mob XP (when you do the kill).
- Block and mob drops despawn after 10 seconds (a dead player's items are never affected).
- Eating food enchants a random inventory item with a random enchantment at level = multiplier. Levels stack (max 255 per enchantment, a Minecraft limit).

## Build the jar
Upload this folder to GitHub and run the "Build mod" action, or install JDK 21 + Gradle 8.10+ and run `gradle build`. Jar is in build/libs/.
