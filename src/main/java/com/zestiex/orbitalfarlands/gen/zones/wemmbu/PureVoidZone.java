package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +X #14 (15600+): A lone 3x3 grass island with a single Oak Tree at the boundary, followed by
 * 100% pure air/void forever.
 */
public class PureVoidZone extends FarLandsZone {
	public PureVoidZone() {
		super("pure_void_end", "Lone Tree & Pure Void", false, true, 15600, Integer.MAX_VALUE);
	}

	private static boolean isLoneIslandColumn(int localDepth, int worldZ) {
		return localDepth >= 0 && localDepth <= 2 && Math.abs(worldZ) <= 1;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (isLoneIslandColumn(localDepth, worldZ)) {
			if (y == 64) {
				return GRASS;
			}
			if (y == 62 || y == 63) {
				return DIRT;
			}
		}
		return AIR;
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
		if (isLoneIslandColumn(localDepth, worldZ)) {
			setSectionBlock(chunk, lx, 62, lz, DIRT);
			setSectionBlock(chunk, lx, 63, lz, DIRT);
			setSectionBlock(chunk, lx, 64, lz, GRASS);
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int minX = chunk.getPos().getMinBlockX();
		int maxX = chunk.getPos().getMaxBlockX();
		int minZ = chunk.getPos().getMinBlockZ();
		int maxZ = chunk.getPos().getMaxBlockZ();
		if (minZ <= 0 && maxZ >= 0 && centerLookup.localDepth() <= 16) {
			for (int wx = minX; wx <= maxX; wx++) {
				ZoneRegistry.ZoneLookup lookup = ZoneRegistry.lookup(wx, 0);
				if (lookup != null && lookup.zone() == this && lookup.localDepth() == 1) {
					CustomFeaturePlacer.placeOakTree(level, new BlockPos(wx, 65, 0), random);
					break;
				}
			}
		}
	}
}
