package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +Z #8 (8400-9600): Rolling sand desert where fireworks are disabled and hyper-speed Ravagers spawn.
 */
public class SandRavagerZone extends FarLandsZone {
	private static final BlockState SAND = Blocks.SAND.defaultBlockState();
	private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();

	public SandRavagerZone() {
		super("sand_ravager", "Sand Ravager Desert", false, false, 8400, 9600);
	}

	private static int surfaceHeight(int worldX, int worldZ, long worldSeed) {
		double dunes = FarLandsNoise.fbm2D(worldX * 0.014, worldZ * 0.014, worldSeed ^ 0xA801L, 3, 2.0, 0.5);
		return 70 + (int) Math.round(dunes * 14.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y >= top - 3) {
			return SAND;
		}
		if (y >= 0) {
			return y >= top - 10 ? SANDSTONE : STONE;
		}
		return DEEPSLATE;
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
		fillHeightColumn(chunk, lx, lz, minY, maxY, surfaceHeight(worldX, worldZ, worldSeed), SAND, SANDSTONE);
	}
}
