package com.zestiex.orbitalfarlands.gen.zones.shared;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;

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
		double density = FarLandsNoise.betaOverflowDensity(worldX, y, worldZ, worldSeed);
		if (density <= 0.0) {
			return AIR;
		}
		double above = FarLandsNoise.betaOverflowDensity(worldX, y + 1, worldZ, worldSeed);
		if (above <= 0.0 && y >= 50) {
			// Occasional glitched snowy grass without snow on top
			if (FarLandsNoise.hash01(worldSeed ^ 0x5104L, worldX, y, worldZ) < 0.08) {
				return SNOWY_GRASS;
			}
			return GRASS;
		}
		if (y >= 48) {
			double above3 = FarLandsNoise.betaOverflowDensity(worldX, y + 3, worldZ, worldSeed);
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
		int topClamp = Math.min(maxY, 224);
		boolean prevSolid = false;
		int solidBelowAir = 0;

		for (int y = topClamp; y >= minY; y--) {
			if (y == minY) {
				setSectionBlock(chunk, lx, y, lz, BEDROCK);
				continue;
			}
			double density = FarLandsNoise.betaOverflowDensity(worldX, y, worldZ, worldSeed);
			if (density > 0.0) {
				BlockState state;
				if (!prevSolid && y >= 50) {
					state = FarLandsNoise.hash01(worldSeed ^ 0x5104L, worldX, y, worldZ) < 0.08 ? SNOWY_GRASS : GRASS;
					solidBelowAir = 1;
				} else if (solidBelowAir > 0 && solidBelowAir < 4 && y >= 48) {
					state = DIRT;
					solidBelowAir++;
				} else {
					state = y < 0 ? DEEPSLATE : STONE;
					solidBelowAir = 0;
				}
				setSectionBlock(chunk, lx, y, lz, state);
				prevSolid = true;
			} else {
				prevSolid = false;
				solidBelowAir = 0;
			}
		}
	}
}
