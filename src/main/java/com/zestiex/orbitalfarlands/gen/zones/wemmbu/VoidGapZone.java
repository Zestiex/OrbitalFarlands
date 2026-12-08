package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +X #10 (10800-12000): Dense Far Lands wall perforated by vertical void chasms with exposed Trial Chamber rooms.
 */
public class VoidGapZone extends FarLandsZone {
	public VoidGapZone() {
		super("void_gap_farlands", "Void-Gap Far Lands", false, true, 10800, 12000);
	}

	private static boolean isVoidChasm(int worldX, int worldZ, long worldSeed) {
		double gap = FarLandsNoise.noise2D(worldX * 0.04, worldZ * 0.04, worldSeed ^ 0x1001L);
		return gap > 0.22 || Math.floorMod(worldX, 24) < 5;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (isVoidChasm(worldX, worldZ, worldSeed)) {
			return AIR;
		}
		if (y <= -64) {
			return BEDROCK;
		}
		double density = FarLandsNoise.betaOverflowDensity(worldX, y, worldZ, worldSeed ^ 0x1009L);
		if (density <= 0.0) {
			return AIR;
		}
		double above = FarLandsNoise.betaOverflowDensity(worldX, y + 1, worldZ, worldSeed ^ 0x1009L);
		if (above <= 0.0 && y >= 50) {
			return GRASS;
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
		if (isVoidChasm(worldX, worldZ, worldSeed)) {
			return;
		}
		int topClamp = Math.min(maxY, 215);
		boolean prevSolid = false;
		for (int y = topClamp; y >= minY; y--) {
			if (y == minY) {
				setSectionBlock(chunk, lx, y, lz, BEDROCK);
				continue;
			}
			double density = FarLandsNoise.betaOverflowDensity(worldX, y, worldZ, worldSeed ^ 0x1009L);
			if (density > 0.0) {
				setSectionBlock(chunk, lx, y, lz, (!prevSolid && y >= 50) ? GRASS : (y < 0 ? DEEPSLATE : STONE));
				prevSolid = true;
			} else {
				prevSolid = false;
			}
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		ChunkPos cp = chunk.getPos();
		if (Math.floorMod(cp.x() * 13 + cp.z() * 7, 7) == 0) {
			CustomFeaturePlacer.placeTrialChamberRoom(
					level,
					new BlockPos(cp.getMinBlockX() + 4, 24 + random.nextInt(40), cp.getMinBlockZ() + 4)
			);
		}
	}
}
