package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import com.zestiex.orbitalfarlands.gen.LegacyFarLandsNoise;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #2 (1200-2400): Repeating 16-block Far Lands wall corridors using legacy overflow noise
 * sampled on a modulo depth slice and mirrored tangent coordinate.
 */
public class RepeatingPatternZone extends FarLandsZone {
	private static final ThreadLocal<double[]> COLUMN_BUFFER = ThreadLocal.withInitial(() -> new double[320]);

	public RepeatingPatternZone() {
		super("repeating_pattern", "Repeating Pattern Far Lands", false, false, 1200, 2400);
	}

	private static int repeatingVx(int depth) {
		return LegacyFarLandsNoise.VIRTUAL_OVERFLOW_START + Math.floorMod(depth, 16);
	}

	private static int mirroredVz(int worldX, int worldZ) {
		int tangent = Math.abs((long) worldX) >= Math.abs((long) worldZ) ? worldZ : worldX;
		return FarLandsNoise.mirror(tangent + 64, 128);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (y <= -60) {
			return DEEPSLATE;
		}
		if (y >= LegacyFarLandsNoise.MAX_CELL_Y) {
			return AIR;
		}
		int vx = repeatingVx(depth);
		int vz = mirroredVz(worldX, worldZ);
		double density = LegacyFarLandsNoise.sampleInterpolated(vx, y, vz, worldSeed);
		if (density <= 0.0) {
			return AIR;
		}
		if (y >= 48 && LegacyFarLandsNoise.sampleInterpolated(vx, y + 1, vz, worldSeed) <= 0.0) {
			return GRASS;
		}
		if (y >= 45) {
			for (int dy = 1; dy <= 3; dy++) {
				int checkY = y + dy;
				if (checkY - 1 >= 48 && LegacyFarLandsNoise.sampleInterpolated(vx, checkY, vz, worldSeed) <= 0.0) {
					return DIRT;
				}
				if (dy < 3 && checkY < LegacyFarLandsNoise.MAX_CELL_Y && LegacyFarLandsNoise.sampleInterpolated(vx, checkY, vz, worldSeed) <= 0.0) {
					break;
				}
			}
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
		if (maxY < minY) {
			return;
		}
		int vx = repeatingVx(depth);
		int vz = mirroredVz(worldX, worldZ);
		double[] densities = COLUMN_BUFFER.get();
		LegacyFarLandsNoise.sampleColumn(vx, vz, worldSeed, densities);

		int topClamp = Math.min(maxY, 255);
		int loopFloor = Math.max(-59, minY + 1);
		boolean prevSolid = false;
		int solidBelowAir = 0;
		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;

		for (int y = topClamp; y >= loopFloor; y--) {
			double density = densities[y + 64];
			if (density > 0.0) {
				BlockState state;
				if (!prevSolid && y >= 48) {
					state = GRASS;
					solidBelowAir = 1;
				} else if (solidBelowAir > 0 && solidBelowAir < 4 && y >= 45) {
					state = DIRT;
					solidBelowAir++;
				} else {
					state = y < 0 ? DEEPSLATE : STONE;
					solidBelowAir = 0;
				}
				int secY = y >> 4;
				if (secY != cachedSecY) {
					cachedSecY = secY;
					int secIdx = chunk.getSectionIndex(y);
					cachedSec = (secIdx >= 0 && secIdx < sectionsCount) ? chunk.getSection(secIdx) : null;
				}
				if (cachedSec != null) {
					cachedSec.setBlockState(lx, y & 15, lz, state, false);
				}
				prevSolid = true;
			} else {
				prevSolid = false;
				solidBelowAir = 0;
			}
		}

		if (minY <= -60) {
			setSectionBlock(chunk, lx, minY, lz, BEDROCK);
			fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-60, maxY), DEEPSLATE);
		} else {
			setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		}
	}
}
