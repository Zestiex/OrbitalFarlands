package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +X #4 (3600-4800): Alternating 32-block grass/dirt and gravel plateau strips at Y=172..173.
 */
public class GravelLandsZone extends FarLandsZone {
	private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();

	public GravelLandsZone() {
		super("gravel_lands", "The Gravel Lands", false, false, 3600, 4800);
	}

	private static int laneOf(int worldX, int worldZ) {
		int tangent = Math.abs((long) worldX) >= Math.abs((long) worldZ) ? worldZ : worldX;
		return Math.floorMod(tangent, 32);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int lane = laneOf(worldX, worldZ);
		int top = lane < 14 ? 173 : 172;
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			return lane < 14 ? GRASS : GRAVEL;
		}
		if (y > top - 4) {
			return lane < 14 ? DIRT : GRAVEL;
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
		int lane = laneOf(worldX, worldZ);
		boolean grassLane = lane < 14;
		int top = grassLane ? 173 : 172;
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, grassLane ? GRASS : GRAVEL, grassLane ? DIRT : GRAVEL);
	}
}
