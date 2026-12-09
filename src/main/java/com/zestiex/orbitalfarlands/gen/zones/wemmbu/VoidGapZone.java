package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import com.zestiex.orbitalfarlands.gen.LegacyFarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #10 (10800-12000): Corrupted Far Lands wall perforated by missing whole chunks and
 * sliced chunk void chasms, with exposed Trial Chamber rooms.
 */
public class VoidGapZone extends FarLandsZone {
	private static final ThreadLocal<double[]> COLUMN_BUFFER = ThreadLocal.withInitial(() -> new double[320]);

	public VoidGapZone() {
		super("void_gap_farlands", "Void-Gap Far Lands", false, true, 10800, 12000);
	}

	private static boolean isVoidCut(int worldX, int worldZ, int localDepth, int zoneLength, long worldSeed) {
		int cx = Math.floorDiv(worldX, 16);
		int cz = Math.floorDiv(worldZ, 16);
		double progress = Math.max(0.0, Math.min(1.0, (double) localDepth / Math.max(1, zoneLength)));
		double missingChance = 0.16 + 0.30 * progress;
		if (FarLandsNoise.seaUnit(FarLandsNoise.seaHash(worldSeed + 810L, cx, cz)) < missingChance) {
			return true;
		}
		long h = FarLandsNoise.chunkHashPaper(cx, cz);
		double r1 = (h & 65535L) / 65535.0;
		double r2 = ((h >> 16) & 65535L) / 65535.0;
		int gapX = 4 + (int) (r1 * 3.0);
		int gapZ = 4 + (int) (r2 * 3.0);
		int lx = worldX - cx * 16;
		int lz = worldZ - cz * 16;
		if (r1 > 0.5 && lx >= 16 - gapX) {
			return true;
		}
		return r2 > 0.5 && lz >= 16 - gapZ;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (isVoidCut(worldX, worldZ, localDepth, zoneLength, worldSeed)) {
			return AIR;
		}
		if (y <= -64) {
			return BEDROCK;
		}
		if (y <= -60) {
			return DEEPSLATE;
		}
		if (y >= LegacyFarLandsNoise.MAX_CELL_Y) {
			return AIR;
		}
		int vx = LegacyFarLandsNoise.virtualX(worldX, worldZ, depth);
		int vz = LegacyFarLandsNoise.virtualZ(worldX, worldZ, depth);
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
		if (maxY < minY || isVoidCut(worldX, worldZ, localDepth, zoneLength, worldSeed)) {
			return;
		}
		int vx = LegacyFarLandsNoise.virtualX(worldX, worldZ, depth);
		int vz = LegacyFarLandsNoise.virtualZ(worldX, worldZ, depth);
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
