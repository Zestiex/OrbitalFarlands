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
 * +Z #2 (1200-2400): Domain-warped Flower Hills carpeted in moss, dense wildflowers,
 * exposed mossy cobblestone/andesite cliff faces, flanked by mountain ridges, with a
 * shortcut cave into Red Plains.
 */
public class FloweryPlainsZone extends FarLandsZone {
	private static final BlockState MOSS_BLOCK = Blocks.MOSS_BLOCK.defaultBlockState();
	private static final BlockState MOSSY_COBBLESTONE = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
	private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
	private static final BlockState SMOOTH_STONE = Blocks.SMOOTH_STONE.defaultBlockState();
	private static final BlockState OXEYE_DAISY = Blocks.OXEYE_DAISY.defaultBlockState();
	private static final BlockState ALLIUM = Blocks.ALLIUM.defaultBlockState();
	private static final BlockState DANDELION = Blocks.DANDELION.defaultBlockState();

	public FloweryPlainsZone() {
		super("flowery_plains", "Flowery Plains", true, false, 1200, 2400);
	}

	private static double flowerElevation(long seed, int x, int z) {
		double wa = x + 22.0 * FarLandsNoise.seaNoise(seed + 18107L, x, z, 155.0);
		double wb = z + 22.0 * FarLandsNoise.seaNoise(seed + 18108L, x, z, 155.0);
		double rolling = FarLandsNoise.seaNoise(seed + 18101L, wa, wb, 112.0);
		double dunes = 1.0 - Math.abs(2.0 * FarLandsNoise.seaNoise(seed + 18102L, wa, wb, 57.0));
		double detail = FarLandsNoise.seaNoise(seed + 18103L, wa, wb, 24.0);
		double relief = 20.0 + 25.0 * rolling + 12.0 * (dunes - 0.65) + 2.0 * detail;
		double base = 74.0 + Math.max(0.0, Math.min(40.0, relief));

		double absX = Math.abs((double) x);
		if (absX > 150.0) {
			double dist = absX - 220.0;
			double shape = Math.exp(-Math.pow(dist / 35.0, 2.0));
			double mountainNoise = Math.sin(x * 0.03) * Math.cos(z * 0.03) * 25.0
					+ Math.cos(x * 0.07) * Math.sin(z * 0.07) * 10.0;
			base += Math.max(0.0, shape * 110.0 + mountainNoise * shape);
		}
		return base;
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		return (int) Math.floor(flowerElevation(worldSeed, worldX, worldZ));
	}

	private static boolean inShortcutCaveColumn(int worldX, int localDepth, int zoneLength) {
		int ridgeStart = Math.max(100, zoneLength - 200);
		if (localDepth < ridgeStart) {
			return false;
		}
		int centerOffset = (int) Math.round(Math.sin(localDepth * 0.04) * 5.0);
		return Math.abs(worldX - centerOffset) <= 4;
	}

	private static BlockState rockAt(long seed, int x, int y, int z) {
		double mineral = FarLandsNoise.seaNoise(seed + 18110L, x + y * 0.23, z, 11.0);
		double moss = FarLandsNoise.seaNoise(seed + 18108L, x + y * 0.4, z, 17.0);
		if (moss > 0.12) {
			return MOSSY_COBBLESTONE;
		}
		if (mineral > 0.23) {
			return ANDESITE;
		}
		if (mineral < -0.14) {
			return SMOOTH_STONE;
		}
		return STONE;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (y >= 66 && y <= 74 && inShortcutCaveColumn(worldX, localDepth, zoneLength)) {
			return AIR;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			return MOSS_BLOCK;
		}
		int soilCeiling = Math.min(
				Math.min(surfaceHeight(worldX - 1, worldZ, worldSeed), surfaceHeight(worldX + 1, worldZ, worldSeed)),
				Math.min(surfaceHeight(worldX, worldZ - 1, worldSeed), surfaceHeight(worldX, worldZ + 1, worldSeed))
		);
		if (y > soilCeiling) {
			double slope = Math.max(
					Math.abs(flowerElevation(worldSeed, worldX + 1, worldZ) - flowerElevation(worldSeed, worldX - 1, worldZ)),
					Math.abs(flowerElevation(worldSeed, worldX, worldZ + 1) - flowerElevation(worldSeed, worldX, worldZ - 1))
			) * 0.5;
			double cliffPatch = FarLandsNoise.seaNoise(worldSeed + 18109L, worldX, worldZ, 29.0);
			boolean cliff = slope > 0.32 && cliffPatch > -0.05;
			return cliff ? rockAt(worldSeed, worldX, y, worldZ) : MOSS_BLOCK;
		}
		if (y > top - 3) {
			return DIRT;
		}
		return y < 0 ? DEEPSLATE : rockAt(worldSeed, worldX, y, worldZ);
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
		double elev = flowerElevation(worldSeed, worldX, worldZ);
		int top = Math.min(maxY, (int) Math.floor(elev));
		if (top < minY) {
			return;
		}
		int soilCeiling = Math.min(
				Math.min(surfaceHeight(worldX - 1, worldZ, worldSeed), surfaceHeight(worldX + 1, worldZ, worldSeed)),
				Math.min(surfaceHeight(worldX, worldZ - 1, worldSeed), surfaceHeight(worldX, worldZ + 1, worldSeed))
		);
		double slope = Math.max(
				Math.abs(flowerElevation(worldSeed, worldX + 1, worldZ) - flowerElevation(worldSeed, worldX - 1, worldZ)),
				Math.abs(flowerElevation(worldSeed, worldX, worldZ + 1) - flowerElevation(worldSeed, worldX, worldZ - 1))
		) * 0.5;
		double cliffPatch = FarLandsNoise.seaNoise(worldSeed + 18109L, worldX, worldZ, 29.0);
		boolean cliff = slope > 0.32 && cliffPatch > -0.05;
		boolean caveCol = inShortcutCaveColumn(worldX, localDepth, zoneLength);

		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, top - 1), DEEPSLATE);

		int sectionsCount = chunk.getSectionsCount();
		int startY = Math.max(0, minY + 1);
		int y = startY;
		while (y <= top) {
			int sectionEnd = Math.min(top, y | 15);
			int secIdx = chunk.getSectionIndex(y);
			if (secIdx >= 0 && secIdx < sectionsCount) {
				LevelChunkSection section = chunk.getSection(secIdx);
				for (int cy = y; cy <= sectionEnd; cy++) {
					if (caveCol && cy >= 66 && cy <= 74) {
						continue;
					}
					BlockState state;
					if (cy == top) {
						state = MOSS_BLOCK;
					} else if (cy > soilCeiling) {
						state = cliff ? rockAt(worldSeed, worldX, cy, worldZ) : MOSS_BLOCK;
					} else if (cy > top - 3) {
						state = DIRT;
					} else {
						state = rockAt(worldSeed, worldX, cy, worldZ);
					}
					section.setBlockState(lx, cy & 15, lz, state, false);
				}
			}
			y = sectionEnd + 1;
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int lx = 0; lx < 16; lx++) {
			int wx = baseX + lx;
			for (int lz = 0; lz < 16; lz++) {
				int wz = baseZ + lz;
				int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
				if (y >= 60 && y <= 122) {
					double flowerRoll = FarLandsNoise.seaUnit(FarLandsNoise.seaHash(worldSeed + 18119L, wx, wz));
					if (flowerRoll < 0.75) {
						cursor.set(wx, y + 1, wz);
						BlockState flower = flowerRoll < 0.25 ? OXEYE_DAISY : (flowerRoll < 0.50 ? ALLIUM : DANDELION);
						CustomFeaturePlacer.setBlockIfAir(level, cursor, flower);
					} else if (random.nextFloat() < 0.35f) {
						cursor.set(wx, y + 1, wz);
						CustomFeaturePlacer.placeFlower(level, cursor, random);
					}
				}
			}
		}
	}
}
