package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #3 (2400-3600): Floating void islands over pure void (no bedrock floor below Y=-50),
 * decorated with floating mineshafts and exposed Ancient City ruins.
 */
public class VoidSplicedZone extends FarLandsZone {
	public VoidSplicedZone() {
		super("void_spliced", "Void-Spliced Far Lands", false, true, 2400, 3600);
	}

	private static double terrainHeight(int worldX, int worldZ, long worldSeed) {
		double broad = FarLandsNoise.seaNoise(9999L ^ worldSeed, worldX * 0.004, worldZ * 0.004, 1.0);
		double detail = FarLandsNoise.seaNoise(8888L ^ worldSeed, worldX * 0.015, worldZ * 0.015, 1.0);
		return 80.0 + broad * 60.0 + detail * 15.0;
	}

	private static double horizontalMask(int worldX, int worldZ, long worldSeed) {
		return FarLandsNoise.seaNoise(7777L ^ worldSeed, worldX * 0.01, worldZ * 0.01, 1.0);
	}

	private static boolean isIslandSolid(int worldX, int y, int worldZ, double maxH, double hMask, long worldSeed) {
		if (y <= -50 || y > maxH) {
			return false;
		}
		double xMask = FarLandsNoise.seaNoise(6666L ^ worldSeed, worldX * 0.02, y * 0.05, 1.0);
		double zMask = FarLandsNoise.seaNoise(5555L ^ worldSeed, worldZ * 0.02, y * 0.05, 1.0);
		return hMask + xMask + zMask > 0.4;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -50) {
			return AIR;
		}
		double maxH = terrainHeight(worldX, worldZ, worldSeed);
		if (y > maxH) {
			return AIR;
		}
		double hMask = horizontalMask(worldX, worldZ, worldSeed);
		if (!isIslandSolid(worldX, y, worldZ, maxH, hMask, worldSeed)) {
			return AIR;
		}
		if (y > -45) {
			if (!isIslandSolid(worldX, y + 1, worldZ, maxH, hMask, worldSeed)) {
				return GRASS;
			}
			for (int dy = 1; dy <= 3; dy++) {
				int checkY = y + dy;
				if (checkY - 1 > -45 && !isIslandSolid(worldX, checkY, worldZ, maxH, hMask, worldSeed)) {
					return DIRT;
				}
				if (dy < 3 && !isIslandSolid(worldX, checkY, worldZ, maxH, hMask, worldSeed)) {
					break;
				}
			}
		}
		return STONE;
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
		double maxH = terrainHeight(worldX, worldZ, worldSeed);
		int topClamp = Math.min(maxY, (int) Math.floor(maxH));
		int bottomClamp = Math.max(minY, -49);
		if (topClamp < bottomClamp) {
			return;
		}
		double hMask = horizontalMask(worldX, worldZ, worldSeed);
		boolean prevSolid = false;
		int solidBelowAir = 0;
		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;

		for (int y = topClamp; y >= bottomClamp; y--) {
			if (isIslandSolid(worldX, y, worldZ, maxH, hMask, worldSeed)) {
				BlockState state;
				if (y > -45) {
					if (!prevSolid) {
						state = GRASS;
						solidBelowAir = 1;
					} else if (solidBelowAir > 0 && solidBelowAir < 4) {
						state = DIRT;
						solidBelowAir++;
					} else {
						state = STONE;
						solidBelowAir = 0;
					}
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
