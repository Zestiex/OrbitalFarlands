package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #4 (3600-4800): Repeating Gravel Lands suspended over hollow cavities without neighbor updates.
 */
public class GravelLandsZone extends FarLandsZone {
	private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();

	public GravelLandsZone() {
		super("gravel_lands", "The Gravel Lands", false, false, 3600, 4800);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		int px = Math.floorMod(worldX, 24);
		int pz = Math.floorMod(worldZ, 24);
		double n = FarLandsNoise.fbm2D(px * 0.14, pz * 0.14, worldSeed ^ 0x401L, 3, 2.0, 0.5);
		return 74 + (int) Math.round(n * 14.0);
	}

	private static boolean isSuspendedCave(int worldX, int y, int worldZ, long worldSeed) {
		if (y <= 4 || y >= 58) {
			return false;
		}
		return FarLandsNoise.noise3D(worldX * 0.08, y * 0.11, worldZ * 0.08, worldSeed ^ 0x409L) > 0.32;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top || isSuspendedCave(worldX, y, worldZ, worldSeed)) {
			return AIR;
		}
		if (y == top && FarLandsNoise.noise2D(worldX * 0.09, worldZ * 0.09, worldSeed ^ 0x411L) > 0.25) {
			return GRASS;
		}
		if (y >= 0) {
			return GRAVEL;
		}
		return DEEPSLATE;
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
		int top = Math.min(maxY, surfaceHeight(worldX, worldZ, worldSeed));
		if (top < minY) {
			return;
		}
		boolean grassPatch = FarLandsNoise.noise2D(worldX * 0.09, worldZ * 0.09, worldSeed ^ 0x411L) > 0.25;
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);

		int nonTopCap = grassPatch ? top - 1 : top;
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, nonTopCap), DEEPSLATE);
		fillSolidRange(chunk, lx, lz, Math.max(0, minY + 1), Math.min(4, nonTopCap), GRAVEL);
		if (top <= 4 && top > minY && grassPatch) {
			setSectionBlock(chunk, lx, top, lz, GRASS);
		}

		int caveStart = Math.max(5, minY + 1);
		int caveEnd = Math.min(57, top);
		if (caveStart <= caveEnd) {
			FarLandsNoise.ColumnNoise3D caveNoise = new FarLandsNoise.ColumnNoise3D(
					worldX * 0.08, worldZ * 0.08, 0.11, worldSeed ^ 0x409L
			);
			int sectionsCount = chunk.getSectionsCount();
			int y = caveStart;
			while (y <= caveEnd) {
				int sectionEnd = Math.min(caveEnd, y | 15);
				int secIdx = chunk.getSectionIndex(y);
				if (secIdx >= 0 && secIdx < sectionsCount) {
					LevelChunkSection section = chunk.getSection(secIdx);
					for (int cy = y; cy <= sectionEnd; cy++) {
						if (caveNoise.sample(cy) <= 0.32) {
							section.setBlockState(lx, cy & 15, lz, (cy == top && grassPatch) ? GRASS : GRAVEL, false);
						}
					}
				}
				y = sectionEnd + 1;
			}
		}

		if (top >= 58) {
			fillSolidRange(chunk, lx, lz, Math.max(58, minY + 1), top - 1, GRAVEL);
			if (top > minY) {
				setSectionBlock(chunk, lx, top, lz, grassPatch ? GRASS : GRAVEL);
			}
		}
	}
}
