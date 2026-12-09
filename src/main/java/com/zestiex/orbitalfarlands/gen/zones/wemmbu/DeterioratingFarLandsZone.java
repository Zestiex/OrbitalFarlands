package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #12 (13200-14400): Deteriorating Far Lands repeating 16-block pillar strips dissolving
 * via expanding 3D Chebyshev lattice erosion, followed by a suspended Void Water band at Y=60..62.
 */
public class DeterioratingFarLandsZone extends FarLandsZone {
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();
	private static final BlockState SAND = Blocks.SAND.defaultBlockState();
	private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
	private static final BlockState RED_SAND = Blocks.RED_SAND.defaultBlockState();
	private static final BlockState TERRACOTTA = Blocks.TERRACOTTA.defaultBlockState();
	private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
	private static final BlockState MYCELIUM = Blocks.MYCELIUM.defaultBlockState();

	public DeterioratingFarLandsZone() {
		super("deteriorating_farlands", "Deteriorating Far Lands", false, true, 13200, 14400);
	}

	private static boolean isVoidWaterBand(int localDepth, int zoneLength) {
		int cutoff = (int) Math.max(1, Math.round(zoneLength * 0.90));
		return localDepth >= cutoff;
	}

	private static double fadeAlpha(int localDepth, int zoneLength) {
		double cutoff = Math.max(1.0, zoneLength * 0.90);
		return Math.max(0.0, Math.min(1.0, localDepth / cutoff));
	}

	private static long decayHash(int worldZ) {
		return FarLandsNoise.chunkHashPaper(799999, Math.floorDiv(worldZ, 16));
	}

	private static int terrainHeight(int worldX, int worldZ, long hd) {
		int repeatedX = 12799984 + (worldX & 15);
		double tH = (hd & 2147483647L) / 2.147483647E9;
		double pillarTop = 200.0 + tH * 30.0;
		double f1 = (hd & 65535L) / 65535.0;
		double f2 = ((hd >> 16) & 65535L) / 65535.0;
		double f3 = ((hd >> 32) & 65535L) / 65535.0;
		double f4 = ((hd >> 48) & 65535L) / 65535.0;
		double primFreq = 0.04 + f1 * 0.06;
		double primAmp = 4.0 + f2 * 15.0;
		double secFreq = 0.15 + f3 * 0.1;
		double secAmp = 1.0 + f4 * 5.0;
		double ppx = f2 * 100.0;
		double ppz = f3 * 100.0;
		double spx = f4 * 100.0;
		double spz = f1 * 100.0;
		double terrainNoise = primAmp * Math.sin((repeatedX + ppx) * primFreq) * Math.cos((worldZ + ppz) * primFreq)
				+ secAmp * Math.sin((repeatedX + spx) * secFreq) * Math.cos((worldZ + spz) * secFreq);
		int archetype = (int) (f1 * 5.0);
		if (archetype == 0) {
			terrainNoise *= 0.3;
		} else if (archetype == 1) {
			terrainNoise = terrainNoise * 2.5 + 5.0;
		} else if (archetype == 2) {
			terrainNoise = -Math.abs(terrainNoise) * 2.0;
		} else if (archetype == 3) {
			terrainNoise *= 1.2;
		} else {
			double detFreq = 0.4 + f1 * 0.2;
			double detAmp = 3.0 + f2 * 3.0;
			terrainNoise += detAmp * Math.sin((repeatedX + ppx) * detFreq) * Math.cos((worldZ + ppz) * detFreq);
		}
		double h = pillarTop + terrainNoise;
		int czDecay = Math.floorDiv(worldZ, 16);
		int localZ = worldZ - czDecay * 16;
		if (Math.floorMod(czDecay, 3) == 2) {
			h -= (15 - localZ) * 2.5;
		}
		return Math.min(310, (int) Math.floor(h));
	}

	private static BlockState topBlockFor(int biomeIdx) {
		if (biomeIdx == 8) {
			return SAND;
		}
		if (biomeIdx == 9 || biomeIdx == 19) {
			return RED_SAND;
		}
		if (biomeIdx == 5 || biomeIdx == 6) {
			return SNOW_BLOCK;
		}
		if (biomeIdx == 17) {
			return MYCELIUM;
		}
		return GRASS;
	}

	private static BlockState fillBlockFor(int biomeIdx) {
		if (biomeIdx == 8) {
			return SANDSTONE;
		}
		if (biomeIdx == 9 || biomeIdx == 19) {
			return TERRACOTTA;
		}
		return STONE;
	}

	private static boolean survivesDecay(int worldX, int y, int worldZ, int cellSize, double steepness) {
		int modX = Math.floorMod(worldX, cellSize);
		int modZ = Math.floorMod(worldZ, cellSize);
		int modY = Math.floorMod(y, cellSize);
		int distX = Math.min(modX, cellSize - modX);
		int distZ = Math.min(modZ, cellSize - modZ);
		int distY = Math.min(modY, cellSize - modY);
		int chebDist = Math.max(distX, Math.max(distY, distZ));
		double survivalProb = Math.max(0.0, 1.0 - chebDist * steepness);
		long bh = worldX * 73856093L ^ y * 19349663L ^ worldZ * 83492791L;
		bh ^= bh >>> 16;
		bh *= 2246822507L;
		bh ^= bh >>> 13;
		bh *= 3266489909L;
		bh ^= bh >>> 16;
		double roll = (bh & 2147483647L) / 2.147483647E9;
		return roll < survivalProb;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (isVoidWaterBand(localDepth, zoneLength)) {
			return (y >= 60 && y <= 62) ? WATER : AIR;
		}
		double alpha = fadeAlpha(localDepth, zoneLength);
		int cellSize = Math.max(1, (int) Math.pow(32.0, alpha));
		double steepness = alpha * alpha * 2.5;
		long hd = decayHash(worldZ);
		int top = terrainHeight(worldX, worldZ, hd);
		if (y > top) {
			return AIR;
		}
		if (!survivesDecay(worldX, y, worldZ, cellSize, steepness)) {
			return AIR;
		}
		if (y <= -64) {
			return BEDROCK;
		}
		int biomeIdx = (int) (Math.abs(hd) % 20L);
		boolean aboveSolid = (y + 1 <= top) && survivesDecay(worldX, y + 1, worldZ, cellSize, steepness);
		if (!aboveSolid) {
			return topBlockFor(biomeIdx);
		}
		return fillBlockFor(biomeIdx);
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
		if (isVoidWaterBand(localDepth, zoneLength)) {
			fillSolidRange(chunk, lx, lz, Math.max(minY, 60), Math.min(maxY, 62), WATER);
			return;
		}
		double alpha = fadeAlpha(localDepth, zoneLength);
		int cellSize = Math.max(1, (int) Math.pow(32.0, alpha));
		double steepness = alpha * alpha * 2.5;
		long hd = decayHash(worldZ);
		int top = Math.min(maxY, terrainHeight(worldX, worldZ, hd));
		if (top < minY) {
			return;
		}
		int biomeIdx = (int) (Math.abs(hd) % 20L);
		BlockState topState = topBlockFor(biomeIdx);
		BlockState fillState = fillBlockFor(biomeIdx);

		int modX = Math.floorMod(worldX, cellSize);
		int modZ = Math.floorMod(worldZ, cellSize);
		int distXZ = Math.max(Math.min(modX, cellSize - modX), Math.min(modZ, cellSize - modZ));

		boolean prevSolid = false;
		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;

		for (int y = top; y >= minY; y--) {
			int modY = Math.floorMod(y, cellSize);
			int chebDist = Math.max(distXZ, Math.min(modY, cellSize - modY));
			double survivalProb = Math.max(0.0, 1.0 - chebDist * steepness);
			boolean survived;
			if (survivalProb <= 0.0) {
				survived = false;
			} else if (survivalProb >= 1.0) {
				survived = true;
			} else {
				long bh = worldX * 73856093L ^ y * 19349663L ^ worldZ * 83492791L;
				bh ^= bh >>> 16;
				bh *= 2246822507L;
				bh ^= bh >>> 13;
				bh *= 3266489909L;
				bh ^= bh >>> 16;
				survived = ((bh & 2147483647L) / 2.147483647E9) < survivalProb;
			}
			if (survived) {
				BlockState state = y == minY ? BEDROCK : (!prevSolid ? topState : fillState);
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
			}
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		if (Math.floorMod(chunk.getPos().x() + chunk.getPos().z() * 3, 6) == 0) {
			CustomFeaturePlacer.placeDungeonRoom(
					level,
					new BlockPos(chunk.getPos().getMinBlockX() + 4, 24 + random.nextInt(40), chunk.getPos().getMinBlockZ() + 4),
					random
			);
		}
	}
}
