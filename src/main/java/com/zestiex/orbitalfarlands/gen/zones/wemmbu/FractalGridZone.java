package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +X #13 (14400-15600): Pure void interrupted by widening grids of 1x1 and 2x2 dirt/grass pillars.
 */
public class FractalGridZone extends FarLandsZone {
	public FractalGridZone() {
		super("fractal_grass_grid", "Fractal Grass Grid", false, true, 14400, 15600);
	}

	private static boolean isPillar(int worldX, int worldZ, int localDepth) {
		int step = Math.max(2, 2 + localDepth / 150);
		int mx = Math.floorMod(worldX, step);
		int mz = Math.floorMod(worldZ, step);
		if (mx > 1 || mz > 1) {
			return false;
		}
		if (mx == 0 && mz == 0) {
			return true;
		}
		// Alternate between 1x1 and 2x2 pillars
		return Math.floorMod(Math.floorDiv(worldX, step) + Math.floorDiv(worldZ, step), 3) == 0;
	}

	private static int topHeight(int worldX, int worldZ, long worldSeed) {
		return 64 + (int) Math.floor(FarLandsNoise.hash01(worldSeed ^ 0x1301L, worldX >> 1, 0, worldZ >> 1) * 7.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (!isPillar(worldX, worldZ, localDepth)) {
			return AIR;
		}
		int top = topHeight(worldX, worldZ, worldSeed);
		if (y > top || y < 0) {
			return AIR;
		}
		return y == top ? GRASS : DIRT;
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
		if (!isPillar(worldX, worldZ, localDepth)) {
			return;
		}
		int startY = Math.max(0, minY);
		int top = Math.min(maxY, topHeight(worldX, worldZ, worldSeed));
		if (top < startY) {
			return;
		}
		fillSolidRange(chunk, lx, lz, startY, top - 1, DIRT);
		setSectionBlock(chunk, lx, top, lz, GRASS);
	}
}
