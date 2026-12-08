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
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +Z #6 (6000-7200): Deep narrow Dripstone Canyons (Y=10..120) with elevated bridges,
 * glitched village houses at canyon floors, and floating sky blocks at Y=150..200.
 */
public class DripstoneCanyonZone extends FarLandsZone {
	private static final BlockState DRIPSTONE_BLOCK = Blocks.DRIPSTONE_BLOCK.defaultBlockState();
	private static final BlockState POINTED_DRIPSTONE_UP = Blocks.POINTED_DRIPSTONE.defaultBlockState()
			.setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP);

	public DripstoneCanyonZone() {
		super("dripstone_canyon", "Dripstone Canyon", true, false, 6000, 7200);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		double canyonWave = Math.abs(FarLandsNoise.noise2D(worldX * 0.025, worldZ * 0.012, worldSeed ^ 0xA601L));
		if (canyonWave < 0.22) {
			return 10 + (int) Math.round((canyonWave / 0.22) * 14.0);
		}
		double ridge = FarLandsNoise.fbm2D(worldX * 0.018, worldZ * 0.018, worldSeed ^ 0xA605L, 2, 2.0, 0.5);
		return 108 + (int) Math.round(ridge * 18.0);
	}

	private static boolean isFloatingSkyBlock(int worldX, int y, int worldZ) {
		return y >= 150 && y <= 200
				&& Math.floorMod(worldX, 17) == 0
				&& Math.floorMod(worldZ, 17) == 0
				&& Math.floorMod(y, 13) == 0;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (isFloatingSkyBlock(worldX, y, worldZ)) {
			return DRIPSTONE_BLOCK;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (top <= 24) {
			return y >= top - 4 ? DRIPSTONE_BLOCK : (y < 0 ? DEEPSLATE : STONE);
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
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (top <= 24) {
			fillHeightColumn(chunk, lx, lz, minY, maxY, top, DRIPSTONE_BLOCK, DRIPSTONE_BLOCK);
		} else {
			fillHeightColumn(chunk, lx, lz, minY, maxY, top, GRASS, DIRT);
		}
		if (Math.floorMod(worldX, 17) == 0 && Math.floorMod(worldZ, 17) == 0) {
			int skyCap = Math.min(200, maxY);
			for (int y = 156; y <= skyCap; y += 13) {
				if (y >= minY) {
					setSectionBlock(chunk, lx, y, lz, DRIPSTONE_BLOCK);
				}
			}
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		int floorSamples = 0;

		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
				if (y >= 8 && y <= 26) {
					floorSamples++;
					if (random.nextFloat() < 0.16f) {
						cursor.set(baseX + lx, y + 1, baseZ + lz);
						CustomFeaturePlacer.setBlockSafe(level, cursor, POINTED_DRIPSTONE_UP);
					}
				}
			}
		}

		if (floorSamples > 40) {
			if (random.nextFloat() < 0.35f) {
				CustomFeaturePlacer.placeGlitchedVillageHouse(level, new BlockPos(baseX + 5, 12, baseZ + 5), random);
			}
			if (random.nextFloat() < 0.45f) {
				CustomFeaturePlacer.placeCanyonBridge(level, new BlockPos(baseX + 1, 96 + random.nextInt(14), baseZ + 7), true);
			}
		}
	}
}
