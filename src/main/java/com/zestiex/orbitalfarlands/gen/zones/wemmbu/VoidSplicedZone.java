package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #3 (2400-3600): Void-Spliced Far Lands with full-column void cuts, suspended lava,
 * floating mineshafts, and exposed Ancient City ruins over the void.
 */
public class VoidSplicedZone extends FarLandsZone {
	private static final BlockState LAVA = Blocks.LAVA.defaultBlockState();

	public VoidSplicedZone() {
		super("void_spliced", "Void-Spliced Far Lands", false, true, 2400, 3600);
	}

	private static boolean isVoidCut(int worldX, int worldZ) {
		int cx = worldX >> 4;
		int cz = worldZ >> 4;
		if (Math.floorMod(cx * 31 + cz * 17, 5) == 0) {
			return true;
		}
		return (worldX & 15) < 3;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (isVoidCut(worldX, worldZ)) {
			// Suspended lava pocket over the void
			if (y >= 44 && y <= 46 && (worldX & 15) == 7 && (worldZ & 15) == 7) {
				return LAVA;
			}
			return AIR;
		}
		if (y <= -64) {
			return BEDROCK;
		}
		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed ^ 0x333L);
		double density = col.densityAt(y);
		if (density <= 0.0) {
			if (y == 32 && FarLandsNoise.hash01(worldSeed ^ 0x99L, worldX >> 2, 0, worldZ >> 2) < 0.06) {
				return LAVA;
			}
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
		if (isVoidCut(worldX, worldZ)) {
			if ((worldX & 15) == 7 && (worldZ & 15) == 7) {
				fillSolidRange(chunk, lx, lz, Math.max(minY, 44), Math.min(maxY, 46), LAVA);
			}
			return;
		}
		if (maxY < minY) {
			return;
		}

		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed ^ 0x333L);
		int topClamp = Math.min(Math.min(maxY, 215), col.maxPossibleSolidY());
		int nonNegMinY = Math.max(0, minY);
		boolean prevSolid = false;
		boolean lavaAt32 = FarLandsNoise.hash01(worldSeed ^ 0x99L, worldX >> 2, 0, worldZ >> 2) < 0.06;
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
				if (y == 32 && lavaAt32) {
					setSectionBlock(chunk, lx, 32, lz, LAVA);
				}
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
		int baseX = cp.getMinBlockX();
		int baseZ = cp.getMinBlockZ();
		if (Math.floorMod(cp.x() * 31 + cp.z() * 17, 5) == 0) {
			if (random.nextFloat() < 0.35f) {
				CustomFeaturePlacer.placeAncientCityRuins(level, new BlockPos(baseX + 3, 52, baseZ + 3));
			} else if (random.nextFloat() < 0.55f) {
				CustomFeaturePlacer.placeFloatingMineshaft(level, new BlockPos(baseX + 2, 118 + random.nextInt(20), baseZ + 7), true);
			}
		}
	}
}
