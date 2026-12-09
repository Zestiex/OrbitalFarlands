package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +Z #5 (4800-6000): Smooth rolling Dark Forest hills covered in dense Dark Oak and Spruce
 * trees that applies Darkness/Blindness to players.
 */
public class PitchBlackForestZone extends FarLandsZone {
	public PitchBlackForestZone() {
		super("pitch_black_forest", "Pitch-Black Forest", true, false, 4800, 6000);
	}

	private static int surfaceHeight(int worldX, int worldZ) {
		double largeHills = Math.sin(worldX * 0.015) * Math.sin(worldZ * 0.015) * 8.0;
		double mediumHills = Math.sin(worldX * 0.04) * Math.cos(worldZ * 0.04) * 4.0;
		double smallHills = Math.cos(worldX * 0.08) * Math.sin(worldZ * 0.08) * 1.5;
		return (int) Math.round(62.0 + largeHills + mediumHills + smallHills);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ);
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
		fillHeightColumn(chunk, lx, lz, minY, maxY, surfaceHeight(worldX, worldZ), GRASS, DIRT);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		int trees = 3 + random.nextInt(3);
		for (int i = 0; i < trees; i++) {
			int lx = 2 + random.nextInt(12);
			int lz = 2 + random.nextInt(12);
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 20 && y < 120) {
				BlockPos pos = new BlockPos(baseX + lx, y + 1, baseZ + lz);
				if (random.nextFloat() < 0.65f) {
					CustomFeaturePlacer.placeDarkOakTree(level, pos, random, true);
				} else {
					CustomFeaturePlacer.placeStandardTree(
							level,
							pos,
							Blocks.SPRUCE_LOG.defaultBlockState(),
							Blocks.SPRUCE_LEAVES.defaultBlockState(),
							7 + random.nextInt(4),
							2
					);
				}
			}
		}
	}
}
