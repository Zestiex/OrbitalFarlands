package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +X #4 (3600-4800): Repeating Gravel Lands suspended over hollow cavities without neighbor updates.
 */
public class GravelLandsZone extends FarLandsZone {
	private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();

	public GravelLandsZone() {
		super("gravel_lands", "The Gravel Lands", false, false, 3600, 4800);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		int px = Math.floorMod(worldX, 24);
		int pz = Math.floorMod(worldZ, 24);
		double n = FarLandsNoise.fbm2D(px * 0.14, pz * 0.14, worldSeed ^ 0x401L, 3, 2.0, 0.5);
		return 74 + (int) Math.round(n * 14.0);
	}

	private static boolean isSuspendedCave(int worldX, int y, int worldZ, long worldSeed) {
		if (y <= 4 || y >= 58) {
			return false;
		}
		return FarLandsNoise.noise3D(worldX * 0.08, y * 0.11, worldZ * 0.08, worldSeed ^ 0x409L) > 0.32;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top || isSuspendedCave(worldX, y, worldZ, worldSeed)) {
			return AIR;
		}
		if (y == top && FarLandsNoise.noise2D(worldX * 0.09, worldZ * 0.09, worldSeed ^ 0x411L) > 0.25) {
			return GRASS;
		}
		if (y >= 0) {
			return GRAVEL;
		}
		return DEEPSLATE;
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
		int top = Math.min(maxY, surfaceHeight(worldX, worldZ, worldSeed));
		boolean grassPatch = FarLandsNoise.noise2D(worldX * 0.09, worldZ * 0.09, worldSeed ^ 0x411L) > 0.25;
		for (int y = minY; y <= top; y++) {
			if (y == minY) {
				setSectionBlock(chunk, lx, y, lz, BEDROCK);
			} else if (isSuspendedCave(worldX, y, worldZ, worldSeed)) {
				continue;
			} else if (y == top && grassPatch) {
				setSectionBlock(chunk, lx, y, lz, GRASS);
			} else if (y >= 0) {
				setSectionBlock(chunk, lx, y, lz, GRAVEL);
			} else {
				setSectionBlock(chunk, lx, y, lz, DEEPSLATE);
			}
		}
	}
}
