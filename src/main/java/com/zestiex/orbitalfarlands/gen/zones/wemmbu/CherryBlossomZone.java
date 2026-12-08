package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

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
 * +X #7 (7200-8400): Abrupt chunk-border cutoff into rolling Cherry Blossom hills.
 */
public class CherryBlossomZone extends FarLandsZone {
	public CherryBlossomZone() {
		super("cherry_blossom", "Cherry Blossom Hills", false, false, 7200, 8400);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		double hills = FarLandsNoise.fbm2D(worldX * 0.012, worldZ * 0.012, worldSeed ^ 0x701L, 3, 2.0, 0.5);
		return 74 + (int) Math.round(hills * 24.0);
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

		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				if (random.nextFloat() < 0.28f) {
					int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
					if (y > 58 && y < 220) {
						cursor.set(baseX + lx, y + 1, baseZ + lz);
						CustomFeaturePlacer.placePinkPetals(level, cursor, random);
					}
				}
			}
		}

		int trees = 2 + random.nextInt(3);
		for (int i = 0; i < trees; i++) {
			int lx = 2 + random.nextInt(12);
			int lz = 2 + random.nextInt(12);
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 58 && y < 220) {
				CustomFeaturePlacer.placeCherryTree(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
			}
		}
	}
}
