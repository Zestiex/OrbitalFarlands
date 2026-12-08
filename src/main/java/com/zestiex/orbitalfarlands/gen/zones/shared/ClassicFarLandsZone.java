package com.zestiex.orbitalfarlands.gen.zones.shared;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Shared entry zone across all axes: Classic Beta 1.7.3 32-bit overflow Far Lands.
 */
public class ClassicFarLandsZone extends FarLandsZone {
	private static final BlockState SNOWY_GRASS = Blocks.GRASS_BLOCK.defaultBlockState()
			.setValue(BlockStateProperties.SNOWY, true);

	public ClassicFarLandsZone() {
		this(0, 1200);
	}

	public ClassicFarLandsZone(int startDepth, int endDepth) {
		super("classic_farlands", "Classic Far Lands", true, false, startDepth, endDepth);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed);
		double density = col.densityAt(y);
		if (density <= 0.0) {
			return AIR;
		}
		double above = col.densityAt(y + 1);
		if (above <= 0.0 && y >= 50) {
			// Occasional glitched snowy grass without snow on top
			if (FarLandsNoise.hash01(worldSeed ^ 0x5104L, worldX, y, worldZ) < 0.08) {
				return SNOWY_GRASS;
			}
			return GRASS;
		}
		if (y >= 48) {
			double above3 = col.densityAt(y + 3);
			if (above3 <= 0.0) {
				return DIRT;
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
		FarLandsNoise.BetaOverflowColumn col = new FarLandsNoise.BetaOverflowColumn(worldX, worldZ, worldSeed);
		int topClamp = Math.min(Math.min(maxY, 224), col.maxPossibleSolidY());
		int nonNegMinY = Math.max(0, minY);
		boolean prevSolid = false;
		int solidBelowAir = 0;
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
				BlockState state;
				if (!prevSolid && y >= 50) {
					state = FarLandsNoise.hash01(worldSeed ^ 0x5104L, worldX, y, worldZ) < 0.08 ? SNOWY_GRASS : GRASS;
					solidBelowAir = 1;
				} else if (solidBelowAir > 0 && solidBelowAir < 4 && y >= 48) {
					state = DIRT;
					solidBelowAir++;
				} else {
					state = STONE;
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

		if (minY < 0 && minY <= topClamp) {
			setSectionBlock(chunk, lx, minY, lz, BEDROCK);
			fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, topClamp), DEEPSLATE);
		}
	}
}
