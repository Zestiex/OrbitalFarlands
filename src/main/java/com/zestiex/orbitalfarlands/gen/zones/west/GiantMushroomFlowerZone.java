package com.zestiex.orbitalfarlands.gen.zones.west;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * -X #2 (1200+): Dense flower border opening into Giant Mushrooms (15-35 blocks tall),
 * Giant Custom Flowers, and ambient butterfly particle clusters.
 */
public class GiantMushroomFlowerZone extends FarLandsZone {
	public GiantMushroomFlowerZone() {
		super("giant_mushroom_flower", "Giant Mushroom & Flower Forest", true, false, 1200, Integer.MAX_VALUE);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		double hills = FarLandsNoise.fbm2D(worldX * 0.011, worldZ * 0.011, worldSeed ^ 0xE01L, 3, 2.0, 0.5);
		return 72 + (int) Math.round(hills * 18.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			return GRASS;
		}
		if (y >= top - 3) {
			return DIRT;
		}
		return y < 0 ? DEEPSLATE : STONE;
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
		fillHeightColumn(chunk, lx, lz, minY, maxY, surfaceHeight(worldX, worldZ, worldSeed), GRASS, DIRT);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		int localDepth = centerLookup.localDepth();

		float flowerChance = localDepth < 200 ? 0.65f : 0.25f;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				if (random.nextFloat() < flowerChance) {
					int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
					if (y > 55 && y < 220) {
						cursor.set(baseX + lx, y + 1, baseZ + lz);
						CustomFeaturePlacer.placeFlower(level, cursor, random);
					}
				}
			}
		}

		if (localDepth >= 160) {
			if (random.nextFloat() < 0.45f) {
				int lx = 5 + random.nextInt(6);
				int lz = 5 + random.nextInt(6);
				int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
				if (y > 55 && y < 220) {
					CustomFeaturePlacer.placeGiantMushroom(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
				}
			}
			if (random.nextFloat() < 0.50f) {
				int lx = 4 + random.nextInt(8);
				int lz = 4 + random.nextInt(8);
				int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
				if (y > 55 && y < 220) {
					CustomFeaturePlacer.placeGiantFlower(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
				}
			}
		}
	}
}
