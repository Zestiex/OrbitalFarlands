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
		int cx = Math.floorDiv(worldX, 16);
		int cz = Math.floorDiv(worldZ, 16);
		if (Math.floorMod(cx * 31 + cz * 17, 5) == 0) {
			return true;
		}
		return Math.floorMod(worldX, 16) < 3;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (isVoidCut(worldX, worldZ)) {
			// Suspended lava pocket over the void
			if (y >= 44 && y <= 46 && Math.floorMod(worldX, 16) == 7 && Math.floorMod(worldZ, 16) == 7) {
				return LAVA;
			}
			return AIR;
		}
		if (y <= -64) {
			return BEDROCK;
		}
		double density = FarLandsNoise.betaOverflowDensity(worldX, y, worldZ, worldSeed ^ 0x333L);
		if (density <= 0.0) {
			if (y == 32 && FarLandsNoise.hash01(worldSeed ^ 0x99L, worldX >> 2, 0, worldZ >> 2) < 0.06) {
				return LAVA;
			}
			return AIR;
		}
		double above = FarLandsNoise.betaOverflowDensity(worldX, y + 1, worldZ, worldSeed ^ 0x333L);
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
			if (Math.floorMod(worldX, 16) == 7 && Math.floorMod(worldZ, 16) == 7) {
				for (int y = 44; y <= 46; y++) {
					setSectionBlock(chunk, lx, y, lz, LAVA);
				}
			}
			return;
		}

		int topClamp = Math.min(maxY, 215);
		boolean prevSolid = false;
		for (int y = topClamp; y >= minY; y--) {
			if (y == minY) {
				setSectionBlock(chunk, lx, y, lz, BEDROCK);
				continue;
			}
			double density = FarLandsNoise.betaOverflowDensity(worldX, y, worldZ, worldSeed ^ 0x333L);
			if (density > 0.0) {
				BlockState state = (!prevSolid && y >= 50) ? GRASS : (y < 0 ? DEEPSLATE : STONE);
				setSectionBlock(chunk, lx, y, lz, state);
				prevSolid = true;
			} else {
				if (y == 32 && FarLandsNoise.hash01(worldSeed ^ 0x99L, worldX >> 2, 0, worldZ >> 2) < 0.06) {
					setSectionBlock(chunk, lx, y, lz, LAVA);
				}
				prevSolid = false;
			}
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
