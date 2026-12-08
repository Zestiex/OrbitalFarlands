package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +Z #2 (1200-2400): Open Flowery Plains (85%+ flower density) bordered at the end by a
 * mountain ridge with a carved shortcut cave into Red Plains.
 */
public class FloweryPlainsZone extends FarLandsZone {
	public FloweryPlainsZone() {
		super("flowery_plains", "Flowery Plains", true, false, 1200, 2400);
	}

	private static int surfaceHeight(int worldX, int worldZ, int localDepth, int zoneLength, long worldSeed) {
		int ridgeStart = Math.max(100, zoneLength - 200);
		double base = 69.0 + FarLandsNoise.fbm2D(worldX * 0.015, worldZ * 0.015, worldSeed ^ 0xA201L, 3, 2.0, 0.5) * 6.0;
		if (localDepth >= ridgeStart) {
			double t = (double) (localDepth - ridgeStart) / Math.max(1, zoneLength - ridgeStart);
			double mountain = Math.sin(Math.min(1.0, t) * Math.PI) * 58.0;
			double rugged = FarLandsNoise.ridged2D(worldX * 0.03, worldZ * 0.03, worldSeed ^ 0xA205L, 2) * 28.0;
			return (int) Math.round(base + mountain + rugged);
		}
		return (int) Math.round(base);
	}

	private static boolean inShortcutCaveColumn(int worldX, int localDepth, int zoneLength) {
		int ridgeStart = Math.max(100, zoneLength - 200);
		if (localDepth < ridgeStart) {
			return false;
		}
		int centerOffset = (int) Math.round(Math.sin(localDepth * 0.04) * 5.0);
		return Math.abs(worldX - centerOffset) <= 4;
	}

	private static boolean inShortcutCave(int worldX, int y, int localDepth, int zoneLength) {
		return y >= 66 && y <= 74 && inShortcutCaveColumn(worldX, localDepth, zoneLength);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (inShortcutCave(worldX, y, localDepth, zoneLength)) {
			return AIR;
		}
		int top = surfaceHeight(worldX, worldZ, localDepth, zoneLength, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			return top >= 105 ? STONE : GRASS;
		}
		if (y >= top - 3 && top < 105) {
			return DIRT;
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
		int top = Math.min(maxY, surfaceHeight(worldX, worldZ, localDepth, zoneLength, worldSeed));
		if (top < minY) {
			return;
		}
		boolean rocky = top >= 105;
		if (!inShortcutCaveColumn(worldX, localDepth, zoneLength)) {
			fillHeightColumn(chunk, lx, lz, minY, maxY, top, rocky ? STONE : GRASS, rocky ? STONE : DIRT);
			return;
		}
		int sectionsCount = chunk.getSectionsCount();
		int y = minY;
		while (y <= top) {
			int sectionEnd = Math.min(top, y | 15);
			int secIdx = chunk.getSectionIndex(y);
			if (secIdx >= 0 && secIdx < sectionsCount) {
				LevelChunkSection section = chunk.getSection(secIdx);
				for (int cy = y; cy <= sectionEnd; cy++) {
					if (cy == minY) {
						section.setBlockState(lx, cy & 15, lz, BEDROCK, false);
					} else if (cy < 66 || cy > 74) {
						BlockState state;
						if (cy == top) {
							state = rocky ? STONE : GRASS;
						} else if (cy >= top - 3 && !rocky) {
							state = DIRT;
						} else {
							state = cy < 0 ? DEEPSLATE : STONE;
						}
						section.setBlockState(lx, cy & 15, lz, state, false);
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
		int ridgeStart = Math.max(100, (centerLookup.zoneEndDepth() - centerLookup.zoneStartDepth()) - 200);
		if (centerLookup.localDepth() >= ridgeStart) {
			return;
		}
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				if (random.nextFloat() < 0.87f) {
					int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
					if (y >= 60 && y <= 95) {
						cursor.set(baseX + lx, y + 1, baseZ + lz);
						CustomFeaturePlacer.placeFlower(level, cursor, random);
					}
				}
			}
		}
	}
}
