package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +X #6 (6000-7200): Vertically stacked 20-block repeating forest shelves up to Y=256,
 * bisected at its midpoint by "The Great Divide" ravine cutting down to Y=-60.
 */
public class WeirdTreeRavineZone extends FarLandsZone {
	private static final int SHELF_TOP = 256;

	public WeirdTreeRavineZone() {
		super("weird_tree_ravine", "Weird Tree Land & The Great Divide", false, false, 6000, 7200);
	}

	private static boolean inGreatDivide(int localDepth, int zoneLength, int worldZ) {
		int center = zoneLength / 2;
		int curve = (int) Math.round(Math.sin(worldZ * 0.015) * 14.0);
		return Math.abs(localDepth - (center + curve)) <= 26;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (inGreatDivide(localDepth, zoneLength, worldZ)) {
			return y <= -60 ? DEEPSLATE : AIR;
		}
		if (y > SHELF_TOP) {
			return AIR;
		}
		int cycle = (SHELF_TOP - y) % 20;
		if (cycle == 0) {
			return GRASS;
		}
		if (cycle == 1 || cycle == 2) {
			return DIRT;
		}
		if (cycle == 3 || cycle == 4) {
			return STONE;
		}
		return AIR;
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
		if (inGreatDivide(localDepth, zoneLength, worldZ)) {
			int cap = Math.min(-60, maxY);
			if (minY <= cap) {
				setSectionBlock(chunk, lx, minY, lz, BEDROCK);
				fillSolidRange(chunk, lx, lz, minY + 1, cap, DEEPSLATE);
			}
			return;
		}

		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		int startY = Math.max(minY + 1, -63);
		int endY = Math.min(maxY, SHELF_TOP);
		int sectionsCount = chunk.getSectionsCount();
		int y = startY;
		while (y <= endY) {
			int sectionEnd = Math.min(endY, y | 15);
			int secIdx = chunk.getSectionIndex(y);
			if (secIdx >= 0 && secIdx < sectionsCount) {
				LevelChunkSection section = chunk.getSection(secIdx);
				for (int cy = y; cy <= sectionEnd; cy++) {
					int cycle = (SHELF_TOP - cy) % 20;
					if (cycle == 0) {
						section.setBlockState(lx, cy & 15, lz, GRASS, false);
					} else if (cycle <= 2) {
						section.setBlockState(lx, cy & 15, lz, DIRT, false);
					} else if (cycle <= 4) {
						section.setBlockState(lx, cy & 15, lz, STONE, false);
					}
				}
			}
			y = sectionEnd + 1;
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		for (int i = 0; i < 3; i++) {
			int lx = 2 + random.nextInt(12);
			int lz = 2 + random.nextInt(12);
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 55 && y < 270) {
				CustomFeaturePlacer.placeTwistedWeirdTree(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
			}
		}
	}
}
