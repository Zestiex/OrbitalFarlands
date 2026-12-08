package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +X #6 (6000-7200): Repeating terrain with non-standard twisted trees, bisected at its
 * midpoint by "The Great Divide" ravine cutting down to Y = -60.
 */
public class WeirdTreeRavineZone extends FarLandsZone {
	public WeirdTreeRavineZone() {
		super("weird_tree_ravine", "Weird Tree Land & The Great Divide", false, false, 6000, 7200);
	}

	private static boolean inGreatDivide(int localDepth, int zoneLength, int worldZ) {
		int center = zoneLength / 2;
		int curve = (int) Math.round(Math.sin(worldZ * 0.015) * 14.0);
		return Math.abs(localDepth - (center + curve)) <= 26;
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		int px = Math.floorMod(worldX, 20);
		int pz = Math.floorMod(worldZ, 20);
		double n = FarLandsNoise.fbm2D(px * 0.16, pz * 0.16, worldSeed ^ 0x601L, 3, 2.0, 0.5);
		return 76 + (int) Math.round(n * 24.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (inGreatDivide(localDepth, zoneLength, worldZ)) {
			return y <= -60 ? DEEPSLATE : AIR;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			return GRASS;
		}
		if (y >= top - 3) {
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
		if (inGreatDivide(localDepth, zoneLength, worldZ)) {
			int cap = Math.min(-60, maxY);
			if (minY <= cap) {
				setSectionBlock(chunk, lx, minY, lz, BEDROCK);
				fillSolidRange(chunk, lx, lz, minY + 1, cap, DEEPSLATE);
			}
			return;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, GRASS, DIRT);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		for (int i = 0; i < 3; i++) {
			int lx = 2 + random.nextInt(12);
			int lz = 2 + random.nextInt(12);
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 55 && y < 220) {
				CustomFeaturePlacer.placeTwistedWeirdTree(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
			}
		}
	}
}
