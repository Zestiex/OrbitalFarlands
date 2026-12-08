# OrbitalFarlands

100% **server-side** Fabric mod for **Minecraft 26.3** implementing Unstable SMP-style Far Lands across all four cardinal axes using strictly vanilla blocks, entities, attributes, status effects, and particles — vanilla clients can join without installing any mod or resource pack.

## Progression Axes

- **`+X` (Wemmbu's Progression / The Fartherlands):** `classic_farlands` -> `repeating_pattern` -> `void_spliced` (Ancient City + floating mineshafts) -> `gravel_lands` -> `spikelands` -> `weird_tree_ravine` (The Great Divide) -> `cherry_blossom` -> `giant_mountains` -> `desert_mountains` (Diamond Trees) -> `void_gap_farlands` (Trial Chambers) -> `mixed_biome_repeating` -> `deteriorating_farlands` (Spawner Dungeons + Void Water) -> `fractal_grass_grid` -> `pure_void_end` (Lone Oak Tree + Pure Void).
- **`+Z` (Spoke's Progression / The Spokelands):** `classic_farlands` -> `flowery_plains` (ridge + shortcut cave) -> `red_plains` (Andesite/Red trees + sky mineshafts + jutted chunks) -> `wavy_ringed` -> `pitch_black_forest` (Darkness/Blindness) -> `dripstone_canyon` (bridges + glitched houses + sky blocks) -> `rainbow_forest` -> `sand_ravager` (Hyper-Speed Ravagers, no fireworks) -> `sculk_nether_river` -> `tiny_armadillo` (Tiny Armadillos).
- **`-X` (Western Far Lands):** `classic_farlands` -> `giant_mushroom_flower` (15–35 block mushrooms, giant flowers, ambient butterfly particles).
- **`-Z` (Northern Far Lands):** Configurable fallback (`CLASSIC_ONLY` by default).

## Commands (OP Level 2)

- `/farlands info` — Show your current axis, zone ID, depth, and firework status.
- `/farlands tp <axis> <zone_id>` — Safely teleport to any registered zone (generates a temporary stone platform in void zones).
- `/farlands list` — List all registered zones and coordinate depth ranges per axis.
- `/farlands reload` — Reload `config/orbital_farlands.json`.

## Configuration (`config/orbital_farlands.json`)

Default `farLandsStartDistance` is `12550821` with `zoneLengthMultiplier` `1.0`. Lower `farLandsStartDistance` (e.g. `1000`) and `zoneLengthMultiplier` (e.g. `0.2`) for quick walking tests, or use `/farlands tp` directly.

## Building & Testing

Requires **Java 25** (Gradle 9.8.2 wrapper included):

```powershell
.\gradlew.bat test build
.\gradlew.bat runServer
```
