package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +Z #10 (10800-12000): Savanna/badlands-style Far Lands plains that spawns Tiny Armadillos.
 */
public class TinyArmadilloZone extends FarLandsZone {
	private static final BlockState COARSE_DIRT = Blocks.COARSE_DIRT.defaultBlockState();
	private static final BlockState TERRACOTTA = Blocks.TERRACOTTA.defaultBlockState();

	public TinyArmadilloZone() {
		super("tiny_armadillo", "Tiny Armadillo Plains", true, false, 10800, 12000);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		double hills = FarLandsNoise.fbm2D(worldX * 0.013, worldZ * 0.013, worldSeed ^ 0xAA01L, 3, 2.0, 0.5);
		return 72 + (int) Math.round(hills * 12.0);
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
			double n = FarLandsNoise.noise2D(worldX * 0.07, worldZ * 0.07, worldSeed ^ 0xAA09L);
			return n > 0.25 ? TERRACOTTA : (n < -0.15 ? COARSE_DIRT : GRASS);
		}
		if (y >= top - 4) {
			return TERRACOTTA;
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
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		double n = FarLandsNoise.noise2D(worldX * 0.07, worldZ * 0.07, worldSeed ^ 0xAA09L);
		BlockState topState = n > 0.25 ? TERRACOTTA : (n < -0.15 ? COARSE_DIRT : GRASS);
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, topState, TERRACOTTA);
	}
}
