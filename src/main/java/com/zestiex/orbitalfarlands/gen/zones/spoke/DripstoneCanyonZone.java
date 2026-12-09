package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * +Z #6 (6000-7200): Deep canyon floor around Y=-50 filled with colossal Voronoi Jungle-wood
 * and Moss pillars connected by sagging Spruce-plank suspension bridges, dripstone stalagmites,
 * and glitched village houses.
 */
public class DripstoneCanyonZone extends FarLandsZone {
	private static final BlockState MOSS_BLOCK = Blocks.MOSS_BLOCK.defaultBlockState();
	private static final BlockState JUNGLE_PLANKS = Blocks.JUNGLE_PLANKS.defaultBlockState();
	private static final BlockState STRIPPED_JUNGLE_WOOD = Blocks.STRIPPED_JUNGLE_WOOD.defaultBlockState();
	private static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
	private static final BlockState POINTED_DRIPSTONE_BASE = Blocks.POINTED_DRIPSTONE.defaultBlockState()
			.setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP)
			.setValue(BlockStateProperties.SPELEOTHEM_THICKNESS, SpeleothemThickness.BASE);
	private static final BlockState POINTED_DRIPSTONE_MIDDLE = Blocks.POINTED_DRIPSTONE.defaultBlockState()
			.setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP)
			.setValue(BlockStateProperties.SPELEOTHEM_THICKNESS, SpeleothemThickness.MIDDLE);
	private static final BlockState POINTED_DRIPSTONE_FRUSTUM = Blocks.POINTED_DRIPSTONE.defaultBlockState()
			.setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP)
			.setValue(BlockStateProperties.SPELEOTHEM_THICKNESS, SpeleothemThickness.FRUSTUM);
	private static final BlockState POINTED_DRIPSTONE_TIP = Blocks.POINTED_DRIPSTONE.defaultBlockState()
			.setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP)
			.setValue(BlockStateProperties.SPELEOTHEM_THICKNESS, SpeleothemThickness.TIP);

	private static final double CELL_SIZE = 45.0;
	private static final int COLUMN_CACHE_CAPACITY = 1024;
	private static final ThreadLocal<SeededCache> COLUMN_CACHE = ThreadLocal.withInitial(SeededCache::new);

	public DripstoneCanyonZone() {
		super("dripstone_canyon", "Dripstone Canyon", true, false, 6000, 7200);
	}

	private static int hash(int x, int z, long seed) {
		long h = seed;
		h ^= x * -7046029254386353131L;
		h ^= z * 7809847782465536322L;
		h = (h ^ h >>> 30) * -4658895280553007687L;
		h = (h ^ h >>> 27) * -7723592293110705685L;
		return (int) (h ^ h >>> 31);
	}

	private static int getFloorY(int gx, int gz, long worldSeed) {
		double smoothBulge = FarLandsNoise.gradient2D(worldSeed ^ 11111L, gx * 0.025, gz * 0.025) * 3.0;
		double stepNoise = FarLandsNoise.gradient2D(worldSeed ^ 22222L, gx * 0.05, gz * 0.05) * 0.6;
		int step = (int) Math.floor(stepNoise * 2.5) * 3;
		return -50 + (int) Math.round(smoothBulge) + step;
	}

	private static double getPillarHeight(int seedHash) {
		return Math.abs(seedHash) % 100 < 35 ? 120.0 : 80.0 + Math.abs(seedHash / 10) % 25;
	}

	private static VoronoiResult getVoronoi(double x, double z, long seed) {
		int xi = (int) Math.floor(x / CELL_SIZE);
		int zi = (int) Math.floor(z / CELL_SIZE);
		double closestDistance = Double.MAX_VALUE;
		int closestHash = 0;
		double closestCx = 0.0;
		double closestCz = 0.0;

		for (int xo = -1; xo <= 1; xo++) {
			for (int zo = -1; zo <= 1; zo++) {
				int cx = xi + xo;
				int cz = zi + zo;
				int h = hash(cx, cz, seed);
				double rx = (Math.abs(h) % 1000) / 1000.0;
				double rz = (Math.abs(hash(cx, cz, seed ^ 74565L)) % 1000) / 1000.0;
				double crx = (cx + rx) * CELL_SIZE;
				double crz = (cz + rz) * CELL_SIZE;
				double dx = crx - x;
				double dz = crz - z;
				double dist = Math.sqrt(dx * dx + dz * dz);
				if (dist < closestDistance) {
					closestDistance = dist;
					closestHash = h;
					closestCx = crx;
					closestCz = crz;
				}
			}
		}
		return new VoronoiResult(closestDistance, closestHash, closestCx, closestCz);
	}

	private static BridgeResult getBridge(double gx, double gz, long seed) {
		int xi = (int) Math.floor(gx / CELL_SIZE);
		int zi = (int) Math.floor(gz / CELL_SIZE);
		double[] cx = new double[9];
		double[] cz = new double[9];
		int[] ch = new int[9];
		int[] cXi = new int[9];
		int[] cZi = new int[9];
		int count = 0;

		for (int xo = -1; xo <= 1; xo++) {
			for (int zo = -1; zo <= 1; zo++) {
				int cxInt = xi + xo;
				int czInt = zi + zo;
				int h = hash(cxInt, czInt, seed);
				double rx = (Math.abs(h) % 1000) / 1000.0;
				double rz = (Math.abs(hash(cxInt, czInt, seed ^ 74565L)) % 1000) / 1000.0;
				cx[count] = (cxInt + rx) * CELL_SIZE;
				cz[count] = (czInt + rz) * CELL_SIZE;
				ch[count] = h;
				cXi[count] = cxInt;
				cZi[count] = czInt;
				count++;
			}
		}

		boolean onBridge = false;
		int bridgeYTop = 0;
		double distToEdge = Double.MAX_VALUE;
		double bridgeWidth = 4.0;

		for (int i = 0; i < count; i++) {
			for (int j = i + 1; j < count; j++) {
				if (Math.abs(cXi[i] - cXi[j]) + Math.abs(cZi[i] - cZi[j]) != 1) {
					continue;
				}
				double dx = cx[j] - cx[i];
				double dz = cz[j] - cz[i];
				double lengthSq = dx * dx + dz * dz;
				double length = Math.sqrt(lengthSq);
				double h1 = getPillarHeight(ch[i]);
				double h2 = getPillarHeight(ch[j]);
				double endRadius = 8.0;
				double effectiveLength = length - 2.0 * endRadius;
				double heightDiff = Math.abs(h1 - h2);
				if (effectiveLength <= 4.0 || 1.5 * heightDiff > effectiveLength * 0.8) {
					continue;
				}
				double perpX = -dz / length;
				double perpZ = dx / length;
				double t = Math.max(0.0, Math.min(1.0, ((gx - cx[i]) * dx + (gz - cz[i]) * dz) / lengthSq));
				double bend = Math.sin(t * Math.PI) * 4.0;
				double px = cx[i] + t * dx - perpX * bend;
				double pz = cz[i] + t * dz - perpZ * bend;
				double dist = Math.sqrt((gx - px) * (gx - px) + (gz - pz) * (gz - pz));
				if (dist < bridgeWidth && dist < distToEdge) {
					onBridge = true;
					distToEdge = dist;
					double distFromStart = t * length;
					double effT = distFromStart > endRadius
							? Math.max(0.0, Math.min(1.0, (distFromStart - endRadius) / effectiveLength))
							: 0.0;
					double smoothT = effT * effT * (3.0 - 2.0 * effT);
					double maxSafeSag = (effectiveLength - 1.5 * heightDiff) / 3.15;
					double actualSag = Math.min(10.0, Math.max(0.0, maxSafeSag));
					double sag = Math.sin(effT * Math.PI) * actualSag;
					bridgeYTop = (int) Math.round(h1 + smoothT * (h2 - h1) - sag);
				}
			}
		}

		return new BridgeResult(onBridge, bridgeYTop, distToEdge);
	}

	private static boolean isInsideRoundedRect(double gx, double gz, double cx, double cz, double width, double depth, double cornerRadius) {
		double dx = Math.abs(Math.floor(gx) + 0.5 - cx);
		double dz = Math.abs(Math.floor(gz) + 0.5 - cz);
		if (dx >= width || dz >= depth) {
			return false;
		}
		double innerW = Math.max(0.0, width - cornerRadius);
		double innerD = Math.max(0.0, depth - cornerRadius);
		if (dx > innerW && dz > innerD) {
			double cdx = dx - innerW;
			double cdz = dz - innerD;
			return cdx * cdx + cdz * cdz <= cornerRadius * cornerRadius;
		}
		return true;
	}

	private static void populatePillarCache(double gx, double gz, ColumnState state) {
		VoronoiResult v = state.v;
		int floorY = state.floorY;
		int seedHash = v.closestHash;
		double cx = Math.floor(v.cx) + 0.5;
		double cz = Math.floor(v.cz) + 0.5;
		double mainHeight = getPillarHeight(seedHash);

		for (int i = 0; i < state.topHeightCache.length; i++) {
			state.topHeightCache[i] = -9999.0;
		}

		double distSq = (gx - cx) * (gx - cx) + (gz - cz) * (gz - cz);
		if (distSq > 1600.0) {
			return;
		}
		double baseCoreW = 5.0 + Math.abs(hash(seedHash, 1, 111L)) % 3;
		double baseCoreD = 5.0 + Math.abs(hash(seedHash, 2, 222L)) % 3;
		int startY = Math.max(-64, floorY);
		int endY = 319;
		int coreEndY = Math.min(endY, (int) Math.ceil(mainHeight));

		for (int y = startY; y <= coreEndY; y++) {
			double cw = baseCoreW;
			double cd = baseCoreD;
			double corner = Math.min(cw, cd) * 0.6;
			if (y > mainHeight - 15.0) {
				double bp = (y - (mainHeight - 15.0)) / 15.0;
				cw += bp * 3.5;
				cd += bp * 3.5;
				corner = Math.min(cw, cd);
			}
			if (isInsideRoundedRect(gx, gz, cx, cz, cw, cd, corner)) {
				int idx = y + 64;
				state.inPillarCache[idx] = true;
				state.topHeightCache[idx] = Math.max(state.topHeightCache[idx], mainHeight);
			}
		}

		int numBundles = 50 + Math.abs(seedHash) % 30;
		for (int b = 0; b < numBundles; b++) {
			int bHash = hash(seedHash, b, 333L);
			double bBot = floorY;
			if (Math.abs(hash(bHash, 4, 777L)) % 100 < 80) {
				bBot = floorY + 10 + Math.abs(hash(bHash, 5, 888L)) % 150;
			}
			double bTop = Math.min(mainHeight - 2.0, bBot + 5.0 + Math.abs(hash(bHash, 6, 999L)) % 30);
			int lStart = Math.max(startY, (int) Math.floor(bBot));
			int lEnd = Math.min(endY, (int) Math.ceil(bTop));
			if (lStart > lEnd) {
				continue;
			}
			double angle = (Math.abs(bHash) % 360) / 360.0 * Math.PI * 2.0;
			double baseBW = 2.5 + Math.abs(hash(bHash, 2, 555L)) % 4;
			double baseBD = 2.5 + Math.abs(hash(bHash, 3, 666L)) % 4;
			double extraDist = Math.abs(hash(bHash, 1, 444L)) % 3;
			double distCore = Math.max(baseCoreW, baseCoreD) * 0.5 + extraDist;
			double bCXBase = Math.floor(cx + Math.cos(angle) * distCore) + 0.5;
			double bCZBase = Math.floor(cz + Math.sin(angle) * distCore) + 0.5;
			double dxFast = gx - bCXBase;
			double dzFast = gz - bCZBase;
			double maxReach = baseBW + baseBD + 2.0;
			if (dxFast * dxFast + dzFast * dzFast > maxReach * maxReach) {
				continue;
			}
			for (int y = lStart; y <= lEnd; y++) {
				double cw = baseCoreW;
				double cd = baseCoreD;
				if (y > mainHeight - 15.0) {
					double bp = (y - (mainHeight - 15.0)) / 15.0;
					cw += bp * 3.5;
					cd += bp * 3.5;
				}
				double dist = Math.max(cw, cd) * 0.5 + extraDist;
				double bCX = Math.floor(cx + Math.cos(angle) * dist) + 0.5;
				double bCZ = Math.floor(cz + Math.sin(angle) * dist) + 0.5;
				double bw = baseBW;
				double bd = baseBD;
				double drop = y - bBot;
				if (drop >= 0.0 && drop < 5.0) {
					double shrink = (5.0 - drop) * 0.7;
					bw = Math.max(0.5, bw - shrink);
					bd = Math.max(0.5, bd - shrink);
				}
				double corner = Math.min(bw, bd) * 0.5;
				if (isInsideRoundedRect(gx, gz, bCX, bCZ, bw, bd, corner)) {
					int idx = y + 64;
					state.inPillarCache[idx] = true;
					state.topHeightCache[idx] = Math.max(state.topHeightCache[idx], bTop);
				}
			}
		}
	}

	private static ColumnState getColumnState(int gx, int gz, long worldSeed) {
		SeededCache seeded = COLUMN_CACHE.get();
		if (seeded.seed != worldSeed) {
			seeded.seed = worldSeed;
			seeded.map.clear();
		}
		long key = ((long) gx << 32) | (gz & 0xFFFFFFFFL);
		return seeded.map.computeIfAbsent(key, k -> {
			ColumnState state = new ColumnState();
			long bridgeSeed = 999L ^ worldSeed;
			state.floorY = getFloorY(gx, gz, worldSeed);
			state.v = getVoronoi(gx, gz, bridgeSeed);
			state.bridge = getBridge(gx, gz, bridgeSeed);
			state.mossDrip = 1;
			if (Math.abs(hash(gx, gz, 111L ^ worldSeed)) % 100 < 60) {
				state.mossDrip += Math.abs(hash(gx, gz, 222L ^ worldSeed)) % 4;
			}
			state.strippedDrip = state.mossDrip;
			if (Math.abs(hash(gx, gz, 333L ^ worldSeed)) % 100 < 70) {
				state.strippedDrip += Math.abs(hash(gx, gz, 444L ^ worldSeed)) % 6;
			}
			populatePillarCache(gx, gz, state);
			return state;
		});
	}

	private static BlockState blockAt(int gx, int y, int gz, ColumnState state, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (y <= state.floorY) {
			return y < 0 ? DEEPSLATE : STONE;
		}
		int idx = y + 64;
		boolean inPillar = idx >= 0 && idx < state.inPillarCache.length && state.inPillarCache[idx];
		if (inPillar) {
			boolean inPillarAbove = idx + 1 >= 0 && idx + 1 < state.inPillarCache.length && state.inPillarCache[idx + 1];
			if (!inPillarAbove) {
				return MOSS_BLOCK;
			}
			double distFromTop = state.topHeightCache[idx] - y;
			if (distFromTop < state.mossDrip) {
				return MOSS_BLOCK;
			}
			if (distFromTop < state.strippedDrip) {
				return STRIPPED_JUNGLE_WOOD;
			}
			if (Math.abs(hash(gx, gz, (555L ^ worldSeed) + (y >> 2))) % 100 < 15) {
				return STRIPPED_JUNGLE_WOOD;
			}
			return JUNGLE_PLANKS;
		}
		BridgeResult bridge = state.bridge;
		if (bridge.onBridge && y >= bridge.bridgeYTop - 1 && y <= bridge.bridgeYTop) {
			if (y == bridge.bridgeYTop || bridge.distToEdge <= 2.5) {
				return SPRUCE_PLANKS;
			}
		}
		return AIR;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (y > 319) {
			return AIR;
		}
		return blockAt(worldX, y, worldZ, getColumnState(worldX, worldZ, worldSeed), worldSeed);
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
		ColumnState state = getColumnState(worldX, worldZ, worldSeed);
		int floorClamp = Math.min(maxY, state.floorY);
		if (floorClamp >= minY) {
			setSectionBlock(chunk, lx, minY, lz, BEDROCK);
			fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, floorClamp), DEEPSLATE);
			fillSolidRange(chunk, lx, lz, Math.max(0, minY + 1), floorClamp, STONE);
		}
		int aboveStart = Math.max(minY + 1, state.floorY + 1);
		int topClamp = Math.min(maxY, 319);
		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;
		for (int y = aboveStart; y <= topClamp; y++) {
			BlockState bs = blockAt(worldX, y, worldZ, state, worldSeed);
			if (!bs.isAir()) {
				int secY = y >> 4;
				if (secY != cachedSecY) {
					cachedSecY = secY;
					int secIdx = chunk.getSectionIndex(y);
					cachedSec = (secIdx >= 0 && secIdx < sectionsCount) ? chunk.getSection(secIdx) : null;
				}
				if (cachedSec != null) {
					cachedSec.setBlockState(lx, y & 15, lz, bs, false);
				}
			}
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int clearFloorCount = 0;

		for (int lx = 0; lx < 16; lx++) {
			int gx = baseX + lx;
			for (int lz = 0; lz < 16; lz++) {
				int gz = baseZ + lz;
				int floorY = getFloorY(gx, gz, worldSeed);
				cursor.set(gx, floorY + 1, gz);
				if (level.getBlockState(cursor).isAir() && level.getBlockState(cursor.set(gx, floorY, gz)).is(Blocks.STONE)) {
					clearFloorCount++;
					int dripHash = hash(gx, gz, 9999L ^ worldSeed);
					if (Math.abs(dripHash) % 100 < 15) {
						int dripHeight = 1 + Math.abs(dripHash / 100) % 7;
						boolean canPlace = true;
						for (int dy = 1; dy <= dripHeight; dy++) {
							cursor.set(gx, floorY + dy, gz);
							if (!level.getBlockState(cursor).isAir()) {
								canPlace = false;
								break;
							}
						}
						if (canPlace) {
							for (int dy = 0; dy < dripHeight; dy++) {
								BlockState state;
								if (dy == dripHeight - 1) {
									state = POINTED_DRIPSTONE_TIP;
								} else if (dy == dripHeight - 2) {
									state = POINTED_DRIPSTONE_FRUSTUM;
								} else if (dy == 0) {
									state = POINTED_DRIPSTONE_BASE;
								} else {
									state = POINTED_DRIPSTONE_MIDDLE;
								}
								cursor.set(gx, floorY + 1 + dy, gz);
								CustomFeaturePlacer.setBlockSafe(level, cursor, state);
							}
						}
					}
				}
			}
		}

		if (clearFloorCount > 40 && random.nextFloat() < 0.35f) {
			int floorY = getFloorY(baseX + 5, baseZ + 5, worldSeed);
			CustomFeaturePlacer.placeGlitchedVillageHouse(level, new BlockPos(baseX + 5, floorY + 1, baseZ + 5), random);
		}
	}

	private record VoronoiResult(double d1, int closestHash, double cx, double cz) {
	}

	private record BridgeResult(boolean onBridge, int bridgeYTop, double distToEdge) {
	}

	private static final class ColumnState {
		int floorY;
		VoronoiResult v;
		BridgeResult bridge;
		int mossDrip;
		int strippedDrip;
		final boolean[] inPillarCache = new boolean[384];
		final double[] topHeightCache = new double[384];
	}

	private static final class SeededCache {
		long seed = Long.MIN_VALUE;
		final Map<Long, ColumnState> map = new LinkedHashMap<>(COLUMN_CACHE_CAPACITY, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<Long, ColumnState> eldest) {
				return size() > COLUMN_CACHE_CAPACITY;
			}
		};
	}
}
