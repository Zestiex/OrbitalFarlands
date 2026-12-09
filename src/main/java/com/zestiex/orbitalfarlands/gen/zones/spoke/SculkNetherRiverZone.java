package com.zestiex.orbitalfarlands.gen.zones.spoke;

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
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +Z #9 (9600-10800): Warped-nylium and mud forest with subterranean cavities, Nether-Wood trees,
 * and a wide winding Sculk/Mud/Pearlescent-Froglight river at Y=62.
 */
public class SculkNetherRiverZone extends FarLandsZone {
	private static final BlockState WARPED_NYLIUM = Blocks.WARPED_NYLIUM.defaultBlockState();
	private static final BlockState MUD = Blocks.MUD.defaultBlockState();
	private static final BlockState NETHERRACK = Blocks.NETHERRACK.defaultBlockState();
	private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
	private static final BlockState SCULK = Blocks.SCULK.defaultBlockState();
	private static final BlockState SCULK_SENSOR = Blocks.SCULK_SENSOR.defaultBlockState();
	private static final BlockState PEARLESCENT_FROGLIGHT = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();

	public SculkNetherRiverZone() {
		super("sculk_nether_river", "Sculk & Nether-Wood River", true, false, 9600, 10800);
	}

	private static int tangentOf(int worldX, int worldZ) {
		return Math.abs((long) worldX) >= Math.abs((long) worldZ) ? worldZ : worldX;
	}

	private static double riverCenter(long seed, double a) {
		return 168.0 * Math.sin(a / 179.0 + 0.8)
				+ 83.0 * Math.sin(a / 397.0 - 1.1)
				+ 42.0 * FarLandsNoise.seaNoise(seed + 18173L, a, 0.0, 310.0);
	}

	private static double riverWidth(long seed, double a) {
		return 22.0 + 5.0 * FarLandsNoise.seaNoise(seed + 18174L, a, 0.0, 170.0);
	}

	private static double riverDistance(long seed, double a, double b) {
		double q = Math.max(a, 192.0);
		for (int i = 0; i < 5; i++) {
			double c = riverCenter(seed, q);
			double slope = (riverCenter(seed, q + 1.0) - riverCenter(seed, q - 1.0)) * 0.5;
			double step = (q - a + (c - b) * slope) / (1.0 + slope * slope);
			q = Math.max(192.0, Math.max(a - 72.0, Math.min(a + 72.0, q - Math.max(-18.0, Math.min(18.0, step)))));
		}
		return Math.hypot(q - a, riverCenter(seed, q) - b);
	}

	private static boolean isCavity(long seed, double a, int y, double b, int ground) {
		if (y <= 28 || y >= ground - 18) {
			return false;
		}
		double cavity = FarLandsNoise.gradient2D(seed + 18177L, a / 71.0, b / 71.0)
				+ 0.48 * Math.cos((y - 75) / 29.0)
				+ 0.28 * FarLandsNoise.gradient2D(seed + 18178L, (a + y * 0.4) / 32.0, b / 33.0);
		return cavity > 0.34;
	}

	private static BlockState riverBedBlock(long seed, double a, double b) {
		long spot = FarLandsNoise.seaHash(seed + 18194L, (int) Math.floor(a / 8.0), (int) Math.floor(b / 8.0));
		boolean light = FarLandsNoise.seaUnit(FarLandsNoise.seaHash(spot, 0L, 0L)) < 0.4
				&& Math.floorMod((int) Math.floor(a), 8) == 1 + (int) (6.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(spot, 1L, 0L)))
				&& Math.floorMod((int) Math.floor(b), 8) == 1 + (int) (6.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(spot, 0L, 1L)));
		if (light) {
			return PEARLESCENT_FROGLIGHT;
		}
		double patch = 0.72 * FarLandsNoise.gradient2D(seed + 18196L, a / 15.0, b / 15.0)
				+ 0.28 * FarLandsNoise.gradient2D(seed + 18197L, a / 5.0, b / 5.0);
		return patch > -0.1 ? MUD : SCULK;
	}

	private static BlockState drySurfaceBlock(long seed, double a, double b) {
		return FarLandsNoise.gradient2D(seed + 14401L, a / 13.0, b / 13.0) > 0.12 ? MUD : WARPED_NYLIUM;
	}

	private static ColumnProfile profileAt(int worldX, int worldZ, int localDepth, long worldSeed) {
		double a = localDepth;
		double b = tangentOf(worldX, worldZ);
		double baseFloor = 64.0
				+ 2.0 * FarLandsNoise.seaNoise(worldSeed + 18171L, a, b, 260.0)
				+ FarLandsNoise.seaNoise(worldSeed + 18172L, a, b, 47.0);
		double relief = (8.0 * FarLandsNoise.seaNoise(worldSeed + 18175L, a, b, 90.0)
				+ 3.0 * FarLandsNoise.seaNoise(worldSeed + 18176L, a, b, 30.0))
				* FarLandsNoise.seaSmooth(Math.max(0.0, Math.min(1.0, a / 256.0)));
		double distance = riverDistance(worldSeed, a, b);
		double width = riverWidth(worldSeed, a);
		double bank = Math.max(0.0, Math.min(1.0, (distance - width) / 6.0));
		int ground = (int) Math.round(FarLandsNoise.seaLerp(63.0, Math.max(63.0, baseFloor + relief), FarLandsNoise.seaSmooth(bank)));
		boolean wet = distance < width;
		if (wet) {
			ground = 60;
		}
		BlockState topState = wet ? riverBedBlock(worldSeed, a, b) : drySurfaceBlock(worldSeed, a, b);
		return new ColumnProfile(a, b, ground, wet, topState);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		ColumnProfile p = profileAt(worldX, worldZ, localDepth, worldSeed);
		if (y > p.ground) {
			return (p.wet && y <= 62) ? WATER : AIR;
		}
		if (isCavity(worldSeed, p.a, y, p.b, p.ground)) {
			return AIR;
		}
		if (y == p.ground) {
			return p.topState;
		}
		if (y > p.ground - 3) {
			return NETHERRACK;
		}
		if (y < 0) {
			return DEEPSLATE;
		}
		return FarLandsNoise.seaNoise(worldSeed + 18179L, p.a + y * 0.2, p.b, 19.0) > 0.12 ? ANDESITE : STONE;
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
		ColumnProfile p = profileAt(worldX, worldZ, localDepth, worldSeed);
		int groundClamp = Math.min(maxY, p.ground);
		if (groundClamp >= minY) {
			setSectionBlock(chunk, lx, minY, lz, BEDROCK);
			fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, groundClamp), DEEPSLATE);

			int cavLow = Math.max(0, minY + 1);
			int cavHigh = Math.min(28, groundClamp - 3);
			fillSolidRange(chunk, lx, lz, cavLow, cavHigh, STONE);

			int startY = Math.max(0, minY + 1);
			int sectionsCount = chunk.getSectionsCount();
			int cachedSecY = Integer.MIN_VALUE;
			LevelChunkSection cachedSec = null;

			for (int y = startY; y <= groundClamp; y++) {
				if (y <= 28 && y <= groundClamp - 3) {
					continue;
				}
				if (isCavity(worldSeed, p.a, y, p.b, p.ground)) {
					continue;
				}
				BlockState state;
				if (y == p.ground) {
					state = p.topState;
				} else if (y > p.ground - 3) {
					state = NETHERRACK;
				} else {
					state = FarLandsNoise.seaNoise(worldSeed + 18179L, p.a + y * 0.2, p.b, 19.0) > 0.12 ? ANDESITE : STONE;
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
			}
		}

		if (p.wet) {
			fillSolidRange(chunk, lx, lz, Math.max(minY, p.ground + 1), Math.min(62, maxY), WATER);
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				if (random.nextFloat() < 0.04f) {
					int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
					if (y > 63 && level.getBlockState(cursor.set(baseX + lx, y, baseZ + lz)).is(Blocks.SCULK)) {
						cursor.setY(y + 1);
						CustomFeaturePlacer.setBlockIfAir(level, cursor, SCULK_SENSOR);
					}
				}
			}
		}

		int trees = 2 + random.nextInt(2);
		for (int i = 0; i < trees; i++) {
			int lx = 3 + random.nextInt(10);
			int lz = 3 + random.nextInt(10);
			int wx = baseX + lx;
			int wz = baseZ + lz;
			double localA = centerLookup.axis().isXAxis()
					? centerLookup.localDepth() + (wx - (baseX + 8)) * centerLookup.axis().dirX()
					: centerLookup.localDepth() + (wz - (baseZ + 8)) * centerLookup.axis().dirZ();
			double b = tangentOf(wx, wz);
			if (riverDistance(worldSeed, localA, b) <= riverWidth(worldSeed, localA) + 4.0) {
				continue;
			}
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 63 && y < 220) {
				CustomFeaturePlacer.placeNetherWoodTree(level, new BlockPos(wx, y + 1, wz), random);
			}
		}
	}

	private record ColumnProfile(double a, double b, int ground, boolean wet, BlockState topState) {
	}
}
