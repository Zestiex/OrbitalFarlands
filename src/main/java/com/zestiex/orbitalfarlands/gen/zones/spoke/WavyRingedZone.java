package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +Z #4 (3600-4800): Flat grass base at Y=62 beneath dual offset lattices of interlocking
 * East-West and North-South floating sinusoidal grass ribbons up to Y=300 ("Waveylands").
 */
public class WavyRingedZone extends FarLandsZone {
	private static final double SY = 32.0;
	private static final double SZ = 48.0;
	private static final double SX = 48.0;

	public WavyRingedZone() {
		super("wavy_ringed", "Wavy Ringed Plains", true, false, 3600, 4800);
	}

	private static boolean isRibbon(int x, int y, int z) {
		if (y < 63 || y > 300) {
			return false;
		}
		double closestY_A = Math.round(y / SY) * SY;
		double closestZ_A = Math.round(z / SZ) * SZ;
		double closestX_A = Math.round(x / SX) * SX;
		double waveY_EW_A = closestY_A + Math.sin(x * 0.05) * 12.0;
		double waveY_NS_A = closestY_A + Math.sin(z * 0.05) * 12.0;
		if ((Math.abs(z - closestZ_A) <= 7.0 && y == Math.round(waveY_EW_A))
				|| (Math.abs(x - closestX_A) <= 7.0 && y == Math.round(waveY_NS_A))) {
			return true;
		}
		double closestY_B = Math.round((y - 16) / SY) * SY + 16.0;
		double closestZ_B = Math.round((z - 24) / SZ) * SZ + 24.0;
		double closestX_B = Math.round((x - 24) / SX) * SX + 24.0;
		double waveY_EW_B = closestY_B + Math.sin(x * 0.05 + Math.PI) * 12.0;
		double waveY_NS_B = closestY_B + Math.sin(z * 0.05 + Math.PI) * 12.0;
		return (Math.abs(z - closestZ_B) <= 7.0 && y == Math.round(waveY_EW_B))
				|| (Math.abs(x - closestX_B) <= 7.0 && y == Math.round(waveY_NS_B));
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (y <= 62) {
			if (y == 62) {
				return GRASS;
			}
			if (y >= 59) {
				return DIRT;
			}
			return y < 0 ? DEEPSLATE : STONE;
		}
		return isRibbon(worldX, y, worldZ) ? GRASS : AIR;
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
		fillHeightColumn(chunk, lx, lz, minY, maxY, 62, GRASS, DIRT);

		int ribbonStart = Math.max(63, minY);
		int ribbonEnd = Math.min(300, maxY);
		if (ribbonStart > ribbonEnd) {
			return;
		}
		double closestZ_A = Math.round(worldZ / SZ) * SZ;
		double closestX_A = Math.round(worldX / SX) * SX;
		boolean inEW_A = Math.abs(worldZ - closestZ_A) <= 7.0;
		boolean inNS_A = Math.abs(worldX - closestX_A) <= 7.0;
		double closestZ_B = Math.round((worldZ - 24) / SZ) * SZ + 24.0;
		double closestX_B = Math.round((worldX - 24) / SX) * SX + 24.0;
		boolean inEW_B = Math.abs(worldZ - closestZ_B) <= 7.0;
		boolean inNS_B = Math.abs(worldX - closestX_B) <= 7.0;

		if (!inEW_A && !inNS_A && !inEW_B && !inNS_B) {
			return;
		}

		double sinX_A = Math.sin(worldX * 0.05) * 12.0;
		double sinZ_A = Math.sin(worldZ * 0.05) * 12.0;
		double sinX_B = Math.sin(worldX * 0.05 + Math.PI) * 12.0;
		double sinZ_B = Math.sin(worldZ * 0.05 + Math.PI) * 12.0;

		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;

		for (int y = ribbonStart; y <= ribbonEnd; y++) {
			boolean hit = false;
			if (inEW_A || inNS_A) {
				double cyA = Math.round(y / SY) * SY;
				if ((inEW_A && y == Math.round(cyA + sinX_A)) || (inNS_A && y == Math.round(cyA + sinZ_A))) {
					hit = true;
				}
			}
			if (!hit && (inEW_B || inNS_B)) {
				double cyB = Math.round((y - 16) / SY) * SY + 16.0;
				if ((inEW_B && y == Math.round(cyB + sinX_B)) || (inNS_B && y == Math.round(cyB + sinZ_B))) {
					hit = true;
				}
			}
			if (hit) {
				int secY = y >> 4;
				if (secY != cachedSecY) {
					cachedSecY = secY;
					int secIdx = chunk.getSectionIndex(y);
					cachedSec = (secIdx >= 0 && secIdx < sectionsCount) ? chunk.getSection(secIdx) : null;
				}
				if (cachedSec != null) {
					cachedSec.setBlockState(lx, y & 15, lz, GRASS, false);
				}
			}
		}
	}
}
