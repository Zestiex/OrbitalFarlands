package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #2 (1200-2400): Modulo-repeating terrain with shifting periods and striped palettes.
 */
public class RepeatingPatternZone extends FarLandsZone {
	private static final int[] PERIODS = {16, 12, 8, 24};
	private static final BlockState POLISHED_ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
	private static final BlockState TERRACOTTA = Blocks.TERRACOTTA.defaultBlockState();
	private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();

	public RepeatingPatternZone() {
		super("repeating_pattern", "Repeating Pattern Far Lands", false, false, 1200, 2400);
	}

	private int periodFor(int localDepth, int zoneLength) {
		int slice = Math.max(1, zoneLength / PERIODS.length);
		int idx = Math.min(PERIODS.length - 1, Math.max(0, localDepth / slice));
		return PERIODS[idx];
	}

	private int surfaceY(int worldX, int worldZ, int period, long worldSeed) {
		int px = Math.floorMod(worldX, period);
		int pz = Math.floorMod(worldZ, period);
		double wave = FarLandsNoise.fbm2D(px * 0.22, pz * 0.22, worldSeed ^ 0x201L, 3, 2.0, 0.5);
		int ridge = ((px + pz) % period < period / 2) ? 28 : 0;
		return 74 + ridge + (int) Math.round(wave * 56.0) + (px == 0 || pz == 0 ? 18 : 0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int period = periodFor(localDepth, zoneLength);
		int surface = surfaceY(worldX, worldZ, period, worldSeed);
		if (y > surface) {
			return AIR;
		}
		if (y == surface) {
			return Math.floorMod(worldX, period) == 0 ? POLISHED_ANDESITE : GRASS;
		}
		int stripe = (worldX + y) & 3;
		if (y >= surface - 4) {
			return switch (stripe) {
				case 0 -> TERRACOTTA;
				case 1 -> SANDSTONE;
				default -> DIRT;
			};
		}
		return y < 0 ? DEEPSLATE : (stripe == 0 ? POLISHED_ANDESITE : STONE);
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
		int period = periodFor(localDepth, zoneLength);
		int surface = Math.min(maxY, surfaceY(worldX, worldZ, period, worldSeed));
		if (surface < minY) {
			return;
		}
		boolean isBorder = Math.floorMod(worldX, period) == 0;
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);

		int subStart = surface - 4;
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, subStart - 1), DEEPSLATE);

		int sectionsCount = chunk.getSectionsCount();
		int stoneStart = Math.max(0, minY + 1);
		int stoneEnd = subStart - 1;
		int y = stoneStart;
		while (y <= stoneEnd) {
			int sectionEnd = Math.min(stoneEnd, y | 15);
			int secIdx = chunk.getSectionIndex(y);
			if (secIdx >= 0 && secIdx < sectionsCount) {
				LevelChunkSection section = chunk.getSection(secIdx);
				for (int cy = y; cy <= sectionEnd; cy++) {
					BlockState state = ((worldX + cy) & 3) == 0 ? POLISHED_ANDESITE : STONE;
					section.setBlockState(lx, cy & 15, lz, state, false);
				}
			}
			y = sectionEnd + 1;
		}

		int midStart = Math.max(minY + 1, subStart);
		int midEnd = surface - 1;
		y = midStart;
		while (y <= midEnd) {
			int sectionEnd = Math.min(midEnd, y | 15);
			int secIdx = chunk.getSectionIndex(y);
			if (secIdx >= 0 && secIdx < sectionsCount) {
				LevelChunkSection section = chunk.getSection(secIdx);
				for (int cy = y; cy <= sectionEnd; cy++) {
					int stripe = (worldX + cy) & 3;
					BlockState state = stripe == 0 ? TERRACOTTA : (stripe == 1 ? SANDSTONE : DIRT);
					section.setBlockState(lx, cy & 15, lz, state, false);
				}
			}
			y = sectionEnd + 1;
		}

		if (surface > minY) {
			setSectionBlock(chunk, lx, surface, lz, isBorder ? POLISHED_ANDESITE : GRASS);
		}
	}
}
