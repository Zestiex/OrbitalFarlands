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
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #10 (10800-12000): Dense Far Lands wall perforated by vertical void chasms with exposed Trial Chamber rooms.
 */
public class VoidGapZone extends FarLandsZone {
	public VoidGapZone() {
		super("void_gap_farlands", "Void-Gap Far Lands", false, true, 10800, 12000);
	}

	private static boolean isVoidChasm(int worldX, int worldZ, long worldSeed) {
		if (Math.floorMod(worldX, 24) < 5) {
			return true;
		}
		double gap = FarLandsNoise.noise2D(worldX * 0.04, worldZ * 0.04, worldSeed ^ 0x1001L);
		return gap > 0.22;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (isVoidChasm(worldX, worldZ, worldSeed)) {
			return AIR;
		}
		if (y <= -64) {
			return BEDROCK;
		}
		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed ^ 0x1009L);
		double density = col.densityAt(y);
		if (density <= 0.0) {
			return AIR;
		}
		double above = col.densityAt(y + 1);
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
		if (maxY < minY || isVoidChasm(worldX, worldZ, worldSeed)) {
			return;
		}
		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed ^ 0x1009L);
		int topClamp = Math.min(Math.min(maxY, 215), col.maxPossibleSolidY());
		int nonNegMinY = Math.max(0, minY);
		boolean prevSolid = false;
		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;

		for (int y = topClamp; y >= nonNegMinY; y--) {
			if (y == minY) {
				setSectionBlock(chunk, lx, y, lz, BEDROCK);
				continue;
			}
			double density = col.densityAt(y);
			if (density > 0.0) {
				BlockState state = (!prevSolid && y >= 50) ? GRASS : STONE;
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
			}
		}

		if (minY < 0 && minY <= topClamp) {
			setSectionBlock(chunk, lx, minY, lz, BEDROCK);
			fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, topClamp), DEEPSLATE);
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
