package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +X #7 (7200-8400): Domain-warped 6-block terraced Cherry Blossom hills rising steeply
 * across the zone.
 */
public class CherryBlossomZone extends FarLandsZone {
	public CherryBlossomZone() {
		super("cherry_blossom", "Cherry Blossom Hills", false, false, 7200, 8400);
	}

	private static int surfaceHeight(int worldX, int worldZ, int localDepth, int zoneLength) {
		double warp1X = Math.sin(worldZ * 0.07) * 9.0 + Math.cos(worldZ * 0.031) * 5.0;
		double warp1Z = Math.cos(worldX * 0.07) * 9.0 + Math.sin(worldX * 0.031) * 5.0;
		double warp2X = Math.sin((worldZ + warp1Z) * 0.19) * 4.5;
		double warp2Z = Math.cos((worldX + warp1X) * 0.19) * 4.5;
		double dx = worldX + warp1X + warp2X;
		double dz = worldZ + warp1Z + warp2Z;
		double cellX = Math.floor(dx / 5.0) * 5.0;
		double cellZ = Math.floor(dz / 5.0) * 5.0;
		double nx = cellX * 0.018;
		double nz = cellZ * 0.018;
		double e = (Math.sin(nx) * Math.cos(nz)
				+ 0.6 * Math.sin(nx * 2.3 + 1.7) * Math.cos(nz * 2.3 + 1.7)
				+ 0.35 * Math.sin(nx * 5.1 + 0.9) * Math.cos(nz * 5.1 + 0.9)
				+ 0.2 * Math.sin(nx * 9.7 + 2.3) * Math.cos(nz * 9.7 + 2.3)) / 2.15;
		double progress = Math.max(0.0, Math.min(1.0, (double) localDepth / Math.max(1, zoneLength)));
		double height = 82.0 + e * 45.0 + progress * 130.0;
		int terraced = (int) (Math.floor(height / 6.0) * 6.0);
		return Math.max(30, Math.min(310, terraced));
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ, localDepth, zoneLength);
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
		fillHeightColumn(chunk, lx, lz, minY, maxY, surfaceHeight(worldX, worldZ, localDepth, zoneLength), GRASS, DIRT);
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
					if (y > 58 && y < 305) {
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
			if (y > 58 && y < 305) {
				CustomFeaturePlacer.placeCherryTree(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
			}
		}
	}
}
