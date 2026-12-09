# OrbitalFarlands

A **Fabric mod for Minecraft 26.3** supporting **both dedicated servers and singleplayer / Open-to-LAN**, implementing Unstable SMP-style Far Lands progression across all four cardinal axes.  
On dedicated servers, it remains **100% server-side** so vanilla clients can join directly with **zero client-side mods or resource packs** — every custom terrain formation, tree, structure, mob, status effect, and particle effect is constructed strictly from vanilla Minecraft 26.3 blocks, entities, attributes, and particles. For singleplayer or LAN worlds, simply drop the JAR into your Fabric client's `mods/` folder.

---

## Table of Contents

1. [Core Features & Gameplay Mechanics](#core-features--gameplay-mechanics)
2. [Progression Axes & Biomes / Zones](#progression-axes--biomes--zones)
   - [Shared Entry Zone (All Axes)](#shared-entry-zone-all-axes)
   - [`+X` Axis — Wemmbu's Progression (The Fartherlands)](#x-axis--wemmbus-progression-the-fartherlands)
   - [`+Z` Axis — Spoke's Progression (The Spokelands)](#z-axis--spokes-progression-the-spokelands)
   - [`-X` Axis — Western Far Lands](#-x-axis--western-far-lands)
   - [`-Z` Axis — Northern Far Lands](#-z-axis--northern-far-lands)
3. [Commands (`/farlands`)](#commands-farlands)
4. [Configuration (`config/orbital_farlands.json`)](#configuration-configorbital_farlandsjson)
5. [Technical Architecture](#technical-architecture)
   - [Toolchain & Dependencies](#toolchain--dependencies)
   - [Coordinate System & Axis Routing](#coordinate-system--axis-routing)
   - [Worldgen Interception & Mixins](#worldgen-interception--mixins)
   - [Safety & Performance Guarantees](#safety--performance-guarantees)
   - [Project Package Layout](#project-package-layout)
6. [Building, Testing & Running](#building-testing--running)
7. [Releasing](#releasing)

---

## Core Features & Gameplay Mechanics

| Feature | Implementation Class | Behavior |
|---|---|---|
| **Zero Client Requirements** | All classes | Uses only vanilla blocks, `EntityTypes`, `Attributes`, `MobEffects`, and `ParticleTypes`. No custom registries or packets. |
| **Overworld-Only Isolation** | Mixins & Tick Handlers | Nether, End, and normal Overworld (`\|x\| < D_start` and `\|z\| < D_start`) are completely untouched. |
| **Elytra Firework Blocker** | `ElytraFireworkBlocker` + `FireworkRocketItemMixin` | Cancels `FireworkRocketItem#use` while gliding (`isFallFlying()`) in restricted zones (most `+X` zones beyond Classic and `+Z` `sand_ravager`), displaying a red action-bar warning. |
| **Void Water Suspension** | `VoidWaterHandler` + `FluidStateMixin` | Keeps the 1-block-thick `minecraft:water` sheet at `Y = 62` in `deteriorating_farlands` suspended over pure void by canceling `FlowingFluid#tick` and `FlowingFluid#spread` when air is beneath it. |
| **Suspended Gravel Cascades** | `GravelLandsZone` + `FarLandsZone` | Writes `minecraft:gravel` directly into `LevelChunkSection` without neighbor updates so massive gravel sheets remain suspended over caves until a player updates a block. |
| **Hyper-Speed Ravagers** | `ZoneMobSpawner` | Every 40 ticks, maintains up to 6 `EntityTypes.RAVAGER` near players in `sand_ravager` with `MOVEMENT_SPEED = 0.62`, `FOLLOW_RANGE = 64.0`, and `ATTACK_DAMAGE = 16.0`. |
| **Tiny Armadillos** | `ZoneMobSpawner` | Every 40 ticks, maintains up to 8 `EntityTypes.ARMADILLO` near players in `tiny_armadillo` with `Attributes.SCALE = 0.25`. |
| **Pitch-Black Darkness** | `ZonePlayerEffects` | Every 20 ticks past the initial flat border of `pitch_black_forest`, applies `MobEffects.DARKNESS` (and `MobEffects.BLINDNESS` deeper inside). |
| **Ambient Butterfly Particles** | `ZonePlayerEffects` | Emits lightweight server-side `ParticleTypes.CHERRY_LEAVES` and `ParticleTypes.GLOW` clusters around players inside `giant_mushroom_flower`. |
| **Vanilla Structure Suppression** | `ChunkGeneratorMixin` | Cancels `ChunkGenerator#createStructures` and `createReferences` inside Far Lands chunks when `suppressVanillaStructures` is `true` so vanilla villages/strongholds do not overwrite anomalies. |

---

## Progression Axes & Biomes / Zones

All default depth ranges below assume `farLandsStartDistance = 12550821` and `zoneLengthMultiplier = 1.0`. Every range scales proportionally when `zoneLengthMultiplier` is changed.

### Shared Entry Zone (All Axes)

| Zone ID | Display Name | Depth Range | Fireworks | Terrain, Blocks & Features |
|---|---|---|---|---|
| `classic_farlands` | Classic Far Lands | `0 – 1,200` | Allowed | Uses `LegacyFarLandsNoise` (`BlendedNoise` + 32-bit coordinate overflow with 4×8×4 cell trilinear interpolation), generating sheer walls up to `Y = 255` carved with stretched horizontal Swiss-cheese tunnels, overhangs, and Corner Far Lands lattices. Built from `stone`, `deepslate` (`y < 0`), `bedrock` (`y = -64`), `dirt`, and `grass_block` (including occasional glitched `snowy=true` grass). |

---

### `+X` Axis — Wemmbu's Progression (The Fartherlands)

| # | Zone ID | Display Name | Depth Range | Fireworks | Terrain, Blocks & Special Features |
|---|---|---|---|---|---|
| 1 | `classic_farlands` | Classic Far Lands | `0 – 1,200` | Allowed | Shared Beta 1.7.3 overflow Far Lands wall. |
| 2 | `repeating_pattern` | Repeating Pattern Far Lands | `1,200 – 2,400` | **Blocked** | Modulo-repeating terrain (`x % P`, `z % P`) where period `P` shifts every quarter-zone (`16, 12, 8, 24`) with `polished_andesite`, `terracotta`, `sandstone`, and `grass_block` stripes. |
| 3 | `void_spliced` | Void-Spliced Far Lands | `2,400 – 3,600` | **Blocked** | Classic Far Lands sliced down to void (`(cx * 31 + cz * 17) % 5 == 0` and vertical slices) with no bedrock in cuts, suspended `lava` pockets, floating mineshafts (`oak_planks`, `oak_fence`, `rail`), and exposed Ancient City ruins (`deepslate_bricks`, `sculk`, `reinforced_deepslate`). |
| 4 | `gravel_lands` | The Gravel Lands | `3,600 – 4,800` | **Blocked** | Repeating hills (`Y ~ 60–88`) composed primarily of `gravel` down to `Y = 0` with `grass_block` patches and hollow cavities underneath. Gravel sits suspended without neighbor updates until disturbed. |
| 5 | `spikelands` | The Spikelands | `4,800 – 6,000` | **Blocked** | Sharp jagged spires up to `Y ~ 260` shaped via ridged multifractal noise (`(1 - \|n\|)^4`) with `snow_block`, `packed_ice`, `blue_ice`, and `stone`. |
| 6 | `weird_tree_ravine` | Weird Tree Land & The Great Divide | `6,000 – 7,200` | **Blocked** | Repeating terrain populated with twisted oak/birch trunks and mismatched leaves (`spruce`, `acacia`, `azalea`, `jungle`, `cherry`), bisected around midpoint (`depth ~ 6,600`) by **The Great Divide** ravine cutting down to `Y = -60`. |
| 7 | `cherry_blossom` | Cherry Blossom Hills | `7,200 – 8,400` | **Blocked** | Abrupt transition into rolling hills carpeted in `grass_block`, `pink_petals`, and custom `cherry_log` / `cherry_leaves` trees. |
| 8 | `giant_mountains` | Giant Mountains | `8,400 – 9,600` | **Blocked** | Amplified towering mountains reaching `Y = 260–314` with `stone`, `calcite` bands, and `snow_block` peaks. |
| 9 | `desert_mountains` | Desert Mountains | `9,600 – 10,800` | **Blocked** | Towering `sand`, `sandstone`, and `red_sandstone` peaks featuring rare **Diamond Trees** (`oak_log` / `birch_log` trunks with `diamond_block` and `diamond_ore` canopies). |
| 10 | `void_gap_farlands` | Void-Gap Far Lands | `10,800 – 12,000` | **Blocked** | Dense Far Lands perforated by vertical void chasms with embedded Trial Chamber rooms (`tuff_bricks`, `copper_block`, `oxidized_copper`, `trial_spawner`). |
| 11 | `mixed_biome_repeating` | Mixed-Biome Repeating Grid | `12,000 – 13,200` | **Blocked** | Repeating `8x8` cells picking from 6 vanilla biome palettes (Jungle with trees, Dripstone, Badlands `red_sand`/`terracotta`, Ice `packed_ice`/`snow_block`, Mangrove `mud`/`mangrove_roots`, Mushroom `mycelium`). |
| 12 | `deteriorating_farlands` | Deteriorating Far Lands | `13,200 – 14,400` | **Blocked** | Progressively decaying terrain strips (`mod 2 -> 4 -> 6`), bedrock developing holes, cobblestone/mossy-cobblestone `spawner` dungeon rooms (`Zombie` / `Skeleton`), and a 1-block-thick **Void Water** sheet suspended at `Y = 62`. |
| 13 | `fractal_grass_grid` | Fractal Grass Grid | `14,400 – 15,600` | **Blocked** | Pure void except for floating `1x1` and `2x2` vertical `dirt`/`grass_block` pillars (`Y = 64–70`) whose spacing widens linearly with depth (`step = 2 + localDepth / 150`). |
| 14 | `pure_void_end` | Lone Tree & Pure Void | `15,600+` | **Blocked** | Generates a single `3x3` grass island (`Y = 62–64`) topped with one lone Oak Tree at `localDepth = 1, z = 0`, followed by 100% pure air/void forever. |

---

### `+Z` Axis — Spoke's Progression (The Spokelands)

| # | Zone ID | Display Name | Depth Range | Fireworks | Terrain, Blocks & Special Features |
|---|---|---|---|---|---|
| 1 | `classic_farlands` | Classic Far Lands | `0 – 1,200` | Allowed | Shared Beta 1.7.3 overflow Far Lands wall. |
| 2 | `flowery_plains` | Flowery Plains | `1,200 – 2,400` | Allowed | Open valley (`Y = 64–75`) carpeted at 85%+ density with small and tall vanilla flowers (`poppy`, `dandelion`, `allium`, `azure_bluet`, `red_tulip`, `cornflower`, `lily_of_the_valley`, `sunflower`, `rose_bush`, `peony`). Ends with a mountain ridge containing a carved shortcut cave into Red Plains. |
| 3 | `red_plains` | The Red Plains | `2,400 – 3,600` | Allowed | Terrain surfaced with `netherrack` and `crimson_nylium`, custom Andesite/Red trees (`andesite` / `polished_andesite` trunks with `nether_wart_block` / `red_concrete` canopies), floating mineshafts at `Y = 122–147`, and abruptly raised `16x16` chunks (`+20` to `+40` blocks) near the end. |
| 4 | `wavy_ringed` | Wavy Ringed Plains | `3,600 – 4,800` | Allowed | Sinusoidal rolling grass hills (`sin(x * 0.05) * cos(z * 0.05)`), repeating giant concentric rings, winding `dirt_path` trails, and flat-topped `Y = 100` plateaus. |
| 5 | `pitch_black_forest` | Pitch-Black Forest | `4,800 – 6,000` | Allowed | Flat border plains accented with `black_concrete` and `obsidian`, dropping abruptly via a cliff to `Y = 40` into a dense Dark Oak / Spruce forest with `black_wool` canopy accents. Inflicts continuous `DARKNESS` (and `BLINDNESS` deeper inside). |
| 6 | `dripstone_canyon` | Dripstone Canyon | `6,000 – 7,200` | Allowed | Deep canyons dropping from `Y ~ 108` down to `Y = 10–24` lined with `dripstone_block` and `pointed_dripstone`, elevated `Y = 96–109` bridges, glitched cobblestone/plank village houses on the canyon floor, and floating sky blocks at `Y = 150–200`. |
| 7 | `rainbow_forest` | Rainbow Forest | `7,200 – 8,400` | Allowed | Dense flower floor and tall branching custom trees built from rainbow `dyed_terracotta`, `wool`, `concrete`, and `stained_glass`. |
| 8 | `sand_ravager` | Sand Ravager Desert | `8,400 – 9,600` | **Blocked** | Rolling `sand` and `sandstone` desert where Elytra fireworks fail and Hyper-Speed Ravagers spawn continuously around players. |
| 9 | `sculk_nether_river` | Sculk & Nether-Wood River | `9,600 – 10,800` | Allowed | `grass_block` mixed with `sculk` patches and `sculk_sensor`s, `warped_stem` / `crimson_stem` Nether-wood trees, and a wide winding `Y = 62` river running lengthwise. |
| 10 | `tiny_armadillo` | Tiny Armadillo Plains | `10,800 – 12,000` | Allowed | Savanna/badlands-style `coarse_dirt`, `terracotta`, and `grass_block` plains continuously spawning Tiny Armadillos (`scale = 0.25`). (Can be toggled off via `enableTinyArmadillos`.) |

---

### `-X` Axis — Western Far Lands

| # | Zone ID | Display Name | Depth Range | Fireworks | Terrain, Blocks & Special Features |
|---|---|---|---|---|---|
| 1 | `classic_farlands` | Classic Far Lands | `0 – 1,200` | Allowed | Shared Beta 1.7.3 overflow Far Lands wall. |
| 2 | `giant_mushroom_flower` | Giant Mushroom & Flower Forest | `1,200+` | Allowed | Opens with a dense flower field (`localDepth < 200`), then transitions into 15–35 block tall giant red/brown mushrooms, giant custom flowers (some topped with `lightning_rod`), and ambient butterfly particle clusters. |

---

### `-Z` Axis — Northern Far Lands

| # | Zone ID | Display Name | Depth Range | Fireworks | Behavior |
|---|---|---|---|---|---|
| 1 | `classic_farlands` | Classic Far Lands | `0+` | Allowed | Configurable fallback (`CLASSIC_ONLY` preset by default). |

---

## Commands (`/farlands`)

On dedicated servers, all subcommands (and the top-level `/fltp` alias) require **OP Level 2** (`Commands.LEVEL_GAMEMASTERS`). In **singleplayer / Open-to-LAN**, enable **Allow Commands** (cheats) when creating or opening the world.  
Tab-completion is provided for all 24 Far Lands variations, `next`/`prev`, `<axis>` (`pos_x`, `neg_x`, `pos_z`, `neg_z`), and `<zone_id>` arguments.

| Command | Description |
|---|---|
| `/farlands info` | Displays your current Axis, Zone name & ID, total depth, local depth within the zone, and whether Elytra fireworks are allowed. |
| `/farlands list` | Lists every axis and its registered zones with scaled `[start..end]` depth ranges. |
| `/farlands tp <variation> [axis]` | Directly teleports you to any of the 24 Far Lands variations (e.g., `/farlands tp spikelands`, `/farlands tp rainbow_forest`, `/farlands tp giant_mushroom_flower`) without needing to remember its axis. Pass optional `[axis]` when targeting shared zones like `classic_farlands`. Forces the chunk to load, builds a `3x3` `stone` safety platform at `Y = 72` over void/fluid, and lands safely inside the zone. |
| `/fltp <variation> [axis]` | Short top-level alias for `/farlands tp` supporting `<variation> [axis]`, `next`, `prev`, and `<axis> <zone_id>`. |
| `/farlands tp next` / `prev` (or `/fltp next` / `prev`) | Tours forward or backward across every active unique Far Lands variation in sequence. |
| `/farlands tp <axis> <zone_id>` | Teleports you to a specific `<zone_id>` on an explicit `<axis>` (`pos_x`, `neg_x`, `pos_z`, `neg_z`, or `east`/`west`/`north`/`south`). |
| `/farlands locate <variation> [axis]` | Prints the Overworld start coordinates `(x, ~, z)`, depth range, and firework status for any variation (also supports `/farlands locate <axis> <zone_id>`). |
| `/farlands reload` | Reloads `config/orbital_farlands.json` from disk and rebuilds `ZoneRegistry` live without restarting the server. |
| `/farlands config` | Displays all active configuration fields and axis assignments. |
| `/farlands config enabled <true\|false>` | Enables or disables Far Lands generation and mechanics globally and saves config. |
| `/farlands config start_distance <blocks>` | Updates `farLandsStartDistance` (minimum `16`), saves config, and rebuilds zones. |
| `/farlands config zone_multiplier <double>` | Updates `zoneLengthMultiplier` (minimum `0.01`), saves config, and rebuilds zones. |
| `/farlands config fireworks_block <true\|false>` | Toggles `disableFireworksInDeepZones` and saves config. |
| `/farlands config fast_ravagers <true\|false>` | Toggles `enableFastRavagers` and saves config. |
| `/farlands config tiny_armadillos <true\|false>` | Toggles `enableTinyArmadillos`, saves config, and rebuilds `+Z` zones. |
| `/farlands config pitch_black_darkness <true\|false>` | Toggles `enablePitchBlackDarkness` and saves config. |
| `/farlands config suppress_structures <true\|false>` | Toggles `suppressVanillaStructures` and saves config. |
| `/farlands config reset` | Resets `config/orbital_farlands.json` back to all default values and rebuilds zones. |

**All 24 Far Lands Variation IDs (usable directly with `/farlands tp <variation>` or `/fltp <variation>`):**  
`classic_farlands`, `repeating_pattern`, `void_spliced`, `gravel_lands`, `spikelands`, `weird_tree_ravine`, `cherry_blossom`, `giant_mountains`, `desert_mountains`, `void_gap_farlands`, `mixed_biome_repeating`, `deteriorating_farlands`, `fractal_grass_grid`, `pure_void_end`, `flowery_plains`, `red_plains`, `wavy_ringed`, `pitch_black_forest`, `dripstone_canyon`, `rainbow_forest`, `sand_ravager`, `sculk_nether_river`, `tiny_armadillo`, `giant_mushroom_flower`.

---

## Configuration (`config/orbital_farlands.json`)

A default template is tracked in the repository at [config/orbital_farlands.json](file:///c:/Users/1128char/OneDrive%20-%20J%C3%B6nk%C3%B6pings%20kommun/Dokument/OrbitalFarlands/config/orbital_farlands.json) and is automatically created/loaded in your server's `config/orbital_farlands.json` directory at startup:

```json
{
  "enabled": true,
  "farLandsStartDistance": 12550821,
  "zoneLengthMultiplier": 1.0,
  "suppressVanillaStructures": true,
  "enableFastRavagers": true,
  "enableTinyArmadillos": true,
  "enablePitchBlackDarkness": true,
  "disableFireworksInDeepZones": true,
  "axisAssignments": {
    "POS_X": "WEMMBU",
    "POS_Z": "SPOKE",
    "NEG_X": "WEST_MUSHROOM",
    "NEG_Z": "CLASSIC_ONLY"
  }
}
```

### Configuration Fields

| Key | Default | Description |
|---|---|---|
| `enabled` | `true` | Master toggle for Far Lands worldgen, mixins, and tick handlers. |
| `farLandsStartDistance` | `12550821` | Distance from `(0, 0)` along `\|x\|` or `\|z\|` where Far Lands begin (clamped to `>= 16`). |
| `zoneLengthMultiplier` | `1.0` | Multiplier applied to every zone's base depth width (must be `> 0.0`; e.g., `0.2` shrinks 1,200-block zones to 240 blocks). |
| `suppressVanillaStructures` | `true` | Prevents vanilla Overworld structures (villages, strongholds, etc.) from spawning in Far Lands chunks. |
| `enableFastRavagers` | `true` | Enables Hyper-Speed Ravager spawning in `sand_ravager`. |
| `enableTinyArmadillos` | `true` | Enables the `tiny_armadillo` bonus zone on `SPOKE` and Tiny Armadillo spawning. |
| `enablePitchBlackDarkness` | `true` | Enables `DARKNESS` / `BLINDNESS` effects inside `pitch_black_forest`. |
| `disableFireworksInDeepZones` | `true` | Enables Elytra firework blocking in zones with `allowsFireworks == false`. |
| `axisAssignments` | `{POS_X: "WEMMBU", ...}` | Assigns progression presets per axis. Supported presets: `WEMMBU`, `SPOKE`, `WEST_MUSHROOM`, `CLASSIC_ONLY`. |

> **Tip for Local Testing:** Either use `/farlands tp <variation>` (or `/fltp <variation>` / `/farlands tp next`) directly, or set `farLandsStartDistance` to `1000` and `zoneLengthMultiplier` to `0.2` (via `/farlands config` or `config/orbital_farlands.json` + `/farlands reload`) so you can walk through every zone within a few thousand blocks.

---

## Technical Architecture

### Toolchain & Dependencies

| Component | Version / Setting |
|---|---|
| **Minecraft** | `26.3` (unobfuscated) |
| **Java** | `25` (`JavaLanguageVersion.of(25)`, `JAVA_25` mixin compatibility) |
| **Gradle Wrapper** | `9.8.2` (`gradle/gradle-daemon-jvm.properties` pinned to JVM `25`) |
| **Fabric Loom** | `1.19-SNAPSHOT` (`net.fabricmc.fabric-loom`) |
| **Fabric Loader** | `0.20.1` (`>=0.20.1`) |
| **Fabric API** | `0.169.0+26.3` |
| **Mod Metadata** | `id: orbital_farlands`, `environment: *` (dedicated server + singleplayer/LAN; vanilla-client compatible), `entrypoints.main: com.zestiex.orbitalfarlands.OrbitalFarlandsMod` |

### Coordinate System & Axis Routing

For any Overworld block `(worldX, worldZ)`:
1. Let `dStart = config.farLandsStartDistance`, `absX = |worldX|`, `absZ = |worldZ|`.
2. If `absX >= dStart && absX >= absZ`:
   - `axis = worldX > 0 ? POS_X : NEG_X`, `depth = absX - dStart`.
3. Else if `absZ >= dStart`:
   - `axis = worldZ > 0 ? POS_Z : NEG_Z`, `depth = absZ - dStart`.
4. Otherwise, `ZoneRegistry.lookup(worldX, worldZ)` returns `null` and vanilla Overworld generation runs untouched.

### Worldgen Interception & Mixins

Defined in [orbital_farlands.mixins.json](file:///c:/Users/1128char/OneDrive%20-%20J%C3%B6nk%C3%B6pings%20kommun/Dokument/OrbitalFarlands/src/main/resources/orbital_farlands.mixins.json):

- **[NoiseChunkGeneratorMixin](file:///c:/Users/1128char/OneDrive%20-%20J%C3%B6nk%C3%B6pings%20kommun/Dokument/OrbitalFarlands/src/main/java/com/zestiex/orbitalfarlands/mixin/NoiseChunkGeneratorMixin.java)** (`NoiseBasedChunkGenerator#buildTerrain`):
  - Intercepts terrain generation in Minecraft 26.3 (`buildTerrain` replaces legacy `fillFromNoise` + `buildSurface` + `generateCarvers`).
  - Fills each `(lx, lz)` column via `FarLandsZone#fillColumn`, primes heightmaps (`OCEAN_FLOOR_WG`, `WORLD_SURFACE_WG`, `MOTION_BLOCKING`, `MOTION_BLOCKING_NO_LEAVES`), and returns `CompletableFuture.completedFuture(chunk)`.
- **[ChunkGeneratorMixin](file:///c:/Users/1128char/OneDrive%20-%20J%C3%B6nk%C3%B6pings%20kommun/Dokument/OrbitalFarlands/src/main/java/com/zestiex/orbitalfarlands/mixin/ChunkGeneratorMixin.java)** (`ChunkGenerator#applyBiomeDecoration`, `createStructures`, `createReferences`):
  - Delegates Overworld Far Lands chunk decoration to `FarLandsZone#decorateChunk` and cancels vanilla biome decoration.
  - Cancels vanilla structure generation and references when `suppressVanillaStructures` is enabled.
- **[FireworkRocketItemMixin](file:///c:/Users/1128char/OneDrive%20-%20J%C3%B6nk%C3%B6pings%20kommun/Dokument/OrbitalFarlands/src/main/java/com/zestiex/orbitalfarlands/mixin/FireworkRocketItemMixin.java)** (`FireworkRocketItem#use`):
  - Delegates to `ElytraFireworkBlocker.shouldBlock(level, player)` and returns `InteractionResult.FAIL` in restricted zones.
- **[FluidStateMixin](file:///c:/Users/1128char/OneDrive%20-%20J%C3%B6nk%C3%B6pings%20kommun/Dokument/OrbitalFarlands/src/main/java/com/zestiex/orbitalfarlands/mixin/FluidStateMixin.java)** (`FlowingFluid#tick`, `FlowingFluid#spread`):
  - Cancels water flow ticks/spreads at `Y = 62` in `DeterioratingFarLandsZone` when air is beneath.

### Safety & Performance Guarantees

- **Column-First & Section-Batched Generation:** Heightmap-driven zones override `FarLandsZone#fillColumn` so 2D noise is evaluated once per `(x, z)` column, and solid vertical spans write via `FarLandsZone#fillSolidRange` / cached `LevelChunkSection` lookups once per 16-block section instead of per block.
- **Vertical 3D & Beta Noise Slice Caching:** `FarLandsNoise.ColumnNoise3D` and `BetaOverflowColumn` precompute horizontal corner hashes and slide cached vertical slices across consecutive `Y` steps, skipping guaranteed-air sky heights and guaranteed-solid deep bedrock/deepslate layers with bit-identical output.
- **Uniform-Chunk & Binary-Search Zone Routing:** `NoiseChunkGeneratorMixin` uses `ZoneRegistry.lookupUniformChunk` to resolve axis/zone once per non-straddling chunk (and binary-searches sorted `ZoneEntry[]` arrays per column on straddling chunks).
- **Low-Allocation Decoration:** `CustomFeaturePlacer` caches `BlockState` / `BlockState[]` constants and reuses `BlockPos.MutableBlockPos` cursors across trees, petals/flowers, and structures.
- **No Cascading Chunk Loads:** `CustomFeaturePlacer.setBlockSafe` always checks `level.ensureCanWrite(pos)` and vertical bounds before writing, using `Block.UPDATE_KNOWN_SHAPE` without neighbor updates.
- **Negative-Coordinate Safe Modulo:** Periodic patterns and slice checks use `Math.floorMod` and `Math.floorDiv` so `-X` and negative lateral coordinates behave identically to positive ones.
- **26.3 Block Collections:** Dyed and weathering blocks use Minecraft 26.3's `ColorCollection` (`Blocks.WOOL`, `Blocks.CONCRETE`, `Blocks.DYED_TERRACOTTA`, `Blocks.STAINED_GLASS`) and `WeatheringCopperCollection` (`Blocks.COPPER_BLOCK`, `Blocks.LIGHTNING_ROD`) APIs.

### Project Package Layout

```text
config/
└── orbital_farlands.json             // Tracked default configuration template
src/main/java/com/zestiex/orbitalfarlands/
├── OrbitalFarlandsMod.java           // ModInitializer entrypoint (dedicated server + singleplayer)
├── commands/
│   └── FarLandsCommand.java          // /farlands & /fltp commands (tp, next/prev, locate, info, list, config)
├── config/
│   ├── ConfigManager.java            // GSON load/save/reload/updateAndSave/reset
│   └── FarLandsConfig.java           // Config POJO & validation
├── core/
│   ├── Axis.java                     // POS_X, NEG_X, POS_Z, NEG_Z coordinate helpers
│   ├── FarLandsZone.java             // Base zone contract & fast section helpers
│   └── ZoneRegistry.java             // Coordinate -> active zone & axis track builder
├── gen/
│   ├── CustomFeaturePlacer.java      // Vanilla-block trees, mushrooms, flowers, structures
│   ├── FarLandsNoise.java            // Noise utilities, FBM, ridged, concentric rings, column cache
│   ├── LegacyFarLandsNoise.java      // Legacy BlendedNoise + 32-bit overflow & 4x8x4 cell sampler
│   └── zones/
│       ├── shared/                   // ClassicFarLandsZone
│       ├── wemmbu/                   // 13 +X progression zones (14 total with Classic)
│       ├── spoke/                    // 9 +Z progression zones (10 total with Classic)
│       └── west/                     // GiantMushroomFlowerZone (-X)
├── mechanics/
│   ├── ElytraFireworkBlocker.java
│   ├── VoidWaterHandler.java
│   ├── ZoneMobSpawner.java
│   └── ZonePlayerEffects.java
└── mixin/
    ├── ChunkGeneratorMixin.java
    ├── FireworkRocketItemMixin.java
    ├── FluidStateMixin.java
    └── NoiseChunkGeneratorMixin.java
src/main/resources/
├── fabric.mod.json
└── orbital_farlands.mixins.json
src/test/java/com/zestiex/orbitalfarlands/
├── FarLandsModTest.java              // JUnit 5 registry, noise, and zone verification tests
└── preview/
    └── FarLandsPreviewRenderer.java  // Offline PNG preview generator (renderPreviews)
```

---

## Building, Testing & Running

Requires **Java 25** (`JAVA_HOME` set to JDK 25):

```powershell
# Run unit tests (JUnit 5 + bootstrapped Minecraft registries) and package mod JARs
.\gradlew.bat clean test build

# Launch a local Fabric 26.3 singleplayer test client
.\gradlew.bat runClient

# Launch a local Fabric 26.3 dedicated test server (outputs built JARs to build/libs/)
.\gradlew.bat runServer

# Render offline top-down & vertical cross-section PNG previews for every zone (outputs to build/previews/)
.\gradlew.bat renderPreviews
```

---

## Releasing

Automated GitHub Releases are handled by [.github/workflows/release.yml](.github/workflows/release.yml). On every release trigger, GitHub Actions builds the mod with Java 25, runs the JUnit 5 test suite (`./gradlew --no-daemon clean test build`), verifies that `orbital_farlands-<version>.jar` and `orbital_farlands-<version>-sources.jar` exist, and publishes a GitHub Release with the built JARs attached, compatibility and installation notes, and auto-generated changelog notes.

### Option 1: Push a Version Tag (`v*`)

1. Update `version` in `gradle.properties`, commit, and push to `main`.
2. Create and push a version tag starting with `v` followed by a digit (e.g., `v0.1.0`):

```bash
git tag v0.1.0
git push origin v0.1.0
```

### Option 2: Manual Trigger (`workflow_dispatch`)

1. Open **Actions → Release → Run workflow** on GitHub.
2. Select the branch you want to release from.
3. Optionally enter a **`tag`** override (defaults to `v<version>` read from `gradle.properties`; must start with `v` followed by a digit, such as `v0.1.0`).
4. Optionally check **`prerelease`** (`false` by default) to mark the GitHub Release as a prerelease.
5. Click **Run workflow**.
