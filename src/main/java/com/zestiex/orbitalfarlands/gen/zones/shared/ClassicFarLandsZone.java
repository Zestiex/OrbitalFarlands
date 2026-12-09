package com.zestiex.orbitalfarlands.gen.zones.shared;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import com.zestiex.orbitalfarlands.gen.LegacyFarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Shared entry zone across all axes: Classic 32-bit overflow Far Lands using legacy
 * {@code BlendedNoise} + 4x8x4 cell interpolation.
 */
public class ClassicFarLandsZone extends FarLandsZone {
	private static final BlockState SNOWY_GRASS = Blocks.GRASS_BLOCK.defaultBlockState()
			.setValue(BlockStateProperties.SNOWY, true);
	private static final ThreadLocal<double[]> COLUMN_BUFFER = ThreadLocal.withInitial(() -> new double[320]);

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
			if (FarLandsNoise.hash01(worldSeed ^ 0x5104L, worldX, y, worldZ) < 0.06) {
				return SNOWY_GRASS;
			}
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
					state = FarLandsNoise.hash01(worldSeed ^ 0x5104L, worldX, y, worldZ) < 0.06 ? SNOWY_GRASS : GRASS;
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
