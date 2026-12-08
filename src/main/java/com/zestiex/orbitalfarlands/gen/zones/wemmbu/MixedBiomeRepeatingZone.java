package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +X #11 (12000-13200): Chaotic repeating 8x8 grid mashing together random vanilla biome palettes.
 */
public class MixedBiomeRepeatingZone extends FarLandsZone {
	private static final BlockState TERRACOTTA = Blocks.TERRACOTTA.defaultBlockState();
	private static final BlockState RED_SAND = Blocks.RED_SAND.defaultBlockState();
	private static final BlockState PACKED_ICE = Blocks.PACKED_ICE.defaultBlockState();
	private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
	private static final BlockState MUD = Blocks.MUD.defaultBlockState();
	private static final BlockState MANGROVE_ROOTS = Blocks.MANGROVE_ROOTS.defaultBlockState();
	private static final BlockState MYCELIUM = Blocks.MYCELIUM.defaultBlockState();
	private static final BlockState DRIPSTONE_BLOCK = Blocks.DRIPSTONE_BLOCK.defaultBlockState();

	public MixedBiomeRepeatingZone() {
		super("mixed_biome_repeating", "Mixed-Biome Repeating Grid", false, false, 12000, 13200);
	}

	private static int paletteFor(int worldX, int worldZ, long worldSeed) {
		int cellX = Math.floorMod(Math.floorDiv(worldX, 8), 8);
		int cellZ = Math.floorMod(Math.floorDiv(worldZ, 8), 8);
		return (int) (FarLandsNoise.hash01(worldSeed ^ 0x1101L, cellX, 0, cellZ) * 6.0);
	}

	private static int heightFor(int worldX, int worldZ, int palette, long worldSeed) {
		double n = FarLandsNoise.fbm2D(Math.floorMod(worldX, 32) * 0.1, Math.floorMod(worldZ, 32) * 0.1, worldSeed ^ 0x1109L, 2, 2.0, 0.5);
		int base = switch (palette) {
			case 2 -> 92; // Badlands mesa
			case 3 -> 104; // Ice spikes
			default -> 74;
		};
		return base + (int) Math.round(n * 18.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int palette = paletteFor(worldX, worldZ, worldSeed);
		int top = heightFor(worldX, worldZ, palette, worldSeed);
		if (y > top) {
			return AIR;
		}
		return switch (palette) {
			case 0 -> y == top ? GRASS : (y >= top - 3 ? DIRT : undergroundStone(y, -64)); // Jungle
			case 1 -> y >= top - 4 ? DRIPSTONE_BLOCK : undergroundStone(y, -64); // Dripstone
			case 2 -> y == top ? RED_SAND : (y >= top - 8 ? TERRACOTTA : undergroundStone(y, -64)); // Badlands
			case 3 -> y >= top - 6 ? PACKED_ICE : (y >= top - 10 ? SNOW_BLOCK : undergroundStone(y, -64)); // Ice
			case 4 -> y == top ? MANGROVE_ROOTS : (y >= top - 3 ? MUD : undergroundStone(y, -64)); // Mangrove
			default -> y == top ? MYCELIUM : (y >= top - 3 ? DIRT : undergroundStone(y, -64)); // Mushroom
		};
	}

	@Override
	public void fillColumn(
			ChunkAccess chunk,
			int lx,
			int lz,
			int worldX,
			int worldZ,
			int minY,
			int maxY,
			int depth,
			int localDepth,
			int zoneLength,
			long worldSeed
	) {
		int palette = paletteFor(worldX, worldZ, worldSeed);
		int top = Math.min(maxY, heightFor(worldX, worldZ, palette, worldSeed));
		BlockState topState;
		BlockState subState;
		switch (palette) {
			case 0 -> {
				topState = GRASS;
				subState = DIRT;
			}
			case 1 -> {
				topState = DRIPSTONE_BLOCK;
				subState = DRIPSTONE_BLOCK;
			}
			case 2 -> {
				topState = RED_SAND;
				subState = TERRACOTTA;
			}
			case 3 -> {
				topState = PACKED_ICE;
				subState = SNOW_BLOCK;
			}
			case 4 -> {
				topState = MANGROVE_ROOTS;
				subState = MUD;
			}
			default -> {
				topState = MYCELIUM;
				subState = DIRT;
			}
		}
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, topState, subState);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		int lx = 4 + random.nextInt(8);
		int lz = 4 + random.nextInt(8);
		int worldX = baseX + lx;
		int worldZ = baseZ + lz;
		int palette = paletteFor(worldX, worldZ, worldSeed);
		int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
		if (y > 55 && y < 220) {
			if (palette == 0) {
				CustomFeaturePlacer.placeStandardTree(
						level,
						new BlockPos(worldX, y + 1, worldZ),
						Blocks.JUNGLE_LOG.defaultBlockState(),
						Blocks.JUNGLE_LEAVES.defaultBlockState(),
						7 + random.nextInt(4),
						2
				);
			} else if (palette == 5) {
				CustomFeaturePlacer.placeStandardTree(
						level,
						new BlockPos(worldX, y + 1, worldZ),
						Blocks.MUSHROOM_STEM.defaultBlockState(),
						Blocks.RED_MUSHROOM_BLOCK.defaultBlockState(),
						5,
						2
				);
			}
		}
	}
}
