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
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +Z #9 (9600-10800): Sculk-patched forest with Nether-wood trees and a wide winding river at Y=62.
 */
public class SculkNetherRiverZone extends FarLandsZone {
	private static final BlockState SCULK = Blocks.SCULK.defaultBlockState();
	private static final BlockState SCULK_SENSOR = Blocks.SCULK_SENSOR.defaultBlockState();
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();

	public SculkNetherRiverZone() {
		super("sculk_nether_river", "Sculk & Nether-Wood River", true, false, 9600, 10800);
	}

	private static boolean inRiverChannel(int worldX, int worldZ) {
		double riverCenter = Math.sin(worldZ * 0.015) * 32.0;
		return Math.abs(worldX - riverCenter) <= 10.0;
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		double riverCenter = Math.sin(worldZ * 0.015) * 32.0;
		double dist = Math.abs(worldX - riverCenter);
		if (dist <= 10.0) {
			double t = dist / 10.0;
			return 54 + (int) Math.round(t * t * 8.0);
		}
		double hills = FarLandsNoise.fbm2D(worldX * 0.015, worldZ * 0.015, worldSeed ^ 0xA901L, 3, 2.0, 0.5);
		return 68 + (int) Math.round(hills * 12.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return (y <= 62 && inRiverChannel(worldX, worldZ)) ? WATER : AIR;
		}
		if (y == top) {
			boolean sculk = FarLandsNoise.noise2D(worldX * 0.08, worldZ * 0.08, worldSeed ^ 0xA909L) > 0.1;
			return sculk ? SCULK : GRASS;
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
		double riverCenter = Math.sin(worldZ * 0.015) * 32.0;
		double dist = Math.abs(worldX - riverCenter);
		boolean inRiver = dist <= 10.0;
		int top;
		if (inRiver) {
			double t = dist / 10.0;
			top = 54 + (int) Math.round(t * t * 8.0);
		} else {
			double hills = FarLandsNoise.fbm2D(worldX * 0.015, worldZ * 0.015, worldSeed ^ 0xA901L, 3, 2.0, 0.5);
			top = 68 + (int) Math.round(hills * 12.0);
		}
		boolean sculk = FarLandsNoise.noise2D(worldX * 0.08, worldZ * 0.08, worldSeed ^ 0xA909L) > 0.1;
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, sculk ? SCULK : GRASS, DIRT);
		if (inRiver) {
			fillSolidRange(chunk, lx, lz, Math.max(minY, top + 1), Math.min(62, maxY), WATER);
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
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 63 && y < 220) {
				CustomFeaturePlacer.placeNetherWoodTree(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
			}
		}
	}
}
