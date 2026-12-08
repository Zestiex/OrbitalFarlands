package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +Z #4 (3600-4800): Sinusoidal wavy hills, giant concentric rings, winding dirt path trails,
 * and flat-topped plateaus at Y=100.
 */
public class WavyRingedZone extends FarLandsZone {
	private static final BlockState DIRT_PATH = Blocks.DIRT_PATH.defaultBlockState();

	public WavyRingedZone() {
		super("wavy_ringed", "Wavy Ringed Plains", true, false, 3600, 4800);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		double waves = Math.sin(worldX * 0.05) * Math.cos(worldZ * 0.05) * 14.0;

		// Repeating ring centers every 256 blocks
		int rx = Math.floorDiv(worldX + 128, 256) * 256;
		int rz = Math.floorDiv(worldZ + 128, 256) * 256;
		double ring = FarLandsNoise.concentricRing(worldX, worldZ, rx, rz) * 10.0;

		double plateauNoise = FarLandsNoise.noise2D(worldX * 0.008, worldZ * 0.008, worldSeed ^ 0xA401L);
		if (plateauNoise > 0.42) {
			return 100;
		}
		return 74 + (int) Math.round(waves + ring);
	}

	private static boolean isTrail(int worldX, int worldZ) {
		double trail = Math.sin(worldZ * 0.025) * 24.0;
		return Math.abs(worldX - trail) <= 2.2;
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
			return isTrail(worldX, worldZ) ? DIRT_PATH : GRASS;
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
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		BlockState topBlock = isTrail(worldX, worldZ) ? DIRT_PATH : GRASS;
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, topBlock, DIRT);
	}
}
