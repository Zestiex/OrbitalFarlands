package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #12 (13200-14400): Deteriorating Far Lands with thinning solid strips, holes in bedrock,
 * repeating cobblestone spawner dungeons, and suspended Void Water at Y=62.
 */
public class DeterioratingFarLandsZone extends FarLandsZone {
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();

	public DeterioratingFarLandsZone() {
		super("deteriorating_farlands", "Deteriorating Far Lands", false, true, 13200, 14400);
	}

	private static double decayProgress(int localDepth, int zoneLength) {
		return Math.min(1.0, Math.max(0.0, (double) localDepth / Math.max(1, zoneLength)));
	}

	private static boolean isSolidStrip(int worldX, int localDepth, int zoneLength) {
		double p = decayProgress(localDepth, zoneLength);
		int mod = p < 0.35 ? 2 : (p < 0.7 ? 4 : 6);
		return Math.floorMod(worldX, mod) == 0;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		double p = decayProgress(localDepth, zoneLength);
		if (y <= -64) {
			return FarLandsNoise.hash01(worldSeed ^ 0x1201L, worldX, y, worldZ) > p * 0.85 ? BEDROCK : AIR;
		}
		if (!isSolidStrip(worldX, localDepth, zoneLength)) {
			return y == 62 ? WATER : AIR;
		}
		double penalty = p * 0.28;
		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed ^ 0x1205L);
		double density = col.densityAt(y) - penalty;
		if (density <= 0.0) {
			return y == 62 ? WATER : AIR;
		}
		double above = col.densityAt(y + 1) - penalty;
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
		double p = decayProgress(localDepth, zoneLength);
		if (FarLandsNoise.hash01(worldSeed ^ 0x1201L, worldX, minY, worldZ) > p * 0.85) {
			setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		}
		if (!isSolidStrip(worldX, localDepth, zoneLength)) {
			setSectionBlock(chunk, lx, 62, lz, WATER);
			return;
		}
		double penalty = p * 0.28;
		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed ^ 0x1205L);
		int topClamp = Math.min(Math.min(maxY, 196), col.maxPossibleSolidY());
		int solidYMax = FarLandsNoise.BetaOverflowColumn.guaranteedSolidYMax(penalty);
		int loopFloor = Math.max(solidYMax + 1, minY + 1);
		boolean prevSolid = false;
		boolean placedAt62 = false;
		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;

		for (int y = topClamp; y >= loopFloor; y--) {
			double density = col.densityAt(y) - penalty;
			if (density > 0.0) {
				BlockState state = (!prevSolid && y >= 50) ? GRASS : (y < 0 ? DEEPSLATE : STONE);
				int secY = y >> 4;
				if (secY != cachedSecY) {
					cachedSecY = secY;
					int secIdx = chunk.getSectionIndex(y);
					cachedSec = (secIdx >= 0 && secIdx < sectionsCount) ? chunk.getSection(secIdx) : null;
				}
				if (cachedSec != null) {
					cachedSec.setBlockState(lx, y & 15, lz, state, false);
				}
				if (y == 62) {
					placedAt62 = true;
				}
				prevSolid = true;
			} else {
				prevSolid = false;
			}
		}

		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(solidYMax, topClamp), DEEPSLATE);

		if (!placedAt62) {
			setSectionBlock(chunk, lx, 62, lz, WATER);
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		if (Math.floorMod(chunk.getPos().x() + chunk.getPos().z() * 3, 6) == 0) {
			CustomFeaturePlacer.placeDungeonRoom(
					level,
					new BlockPos(chunk.getPos().getMinBlockX() + 4, 24 + random.nextInt(40), chunk.getPos().getMinBlockZ() + 4),
					random
			);
		}
	}
}
