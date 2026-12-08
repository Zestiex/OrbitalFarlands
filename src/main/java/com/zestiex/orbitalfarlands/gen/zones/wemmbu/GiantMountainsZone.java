package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +X #8 (8400-9600): Extreme amplified towering mountains reaching Y=260..310.
 */
public class GiantMountainsZone extends FarLandsZone {
	private static final BlockState CALCITE = Blocks.CALCITE.defaultBlockState();
	private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();

	public GiantMountainsZone() {
		super("giant_mountains", "Giant Mountains", false, false, 8400, 9600);
	}

	private static int mountainHeight(int worldX, int worldZ, long worldSeed) {
		double fbm = FarLandsNoise.fbm2D(worldX * 0.009, worldZ * 0.009, worldSeed ^ 0x801L, 4, 2.0, 0.52);
		double ridge = FarLandsNoise.ridged2D(worldX * 0.014, worldZ * 0.014, worldSeed ^ 0x809L, 3);
		return 110 + (int) Math.round(Math.max(0.0, fbm + 0.5) * 85.0 + ridge * 135.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = Math.min(314, mountainHeight(worldX, worldZ, worldSeed));
		if (y > top) {
			return AIR;
		}
		if (y >= 245 && y >= top - 4) {
			return SNOW_BLOCK;
		}
		if (y >= 190 && y < 245 && FarLandsNoise.noise3D(worldX * 0.07, y * 0.09, worldZ * 0.07, worldSeed ^ 0x811L) > 0.25) {
			return CALCITE;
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
		int top = Math.min(Math.min(maxY, 314), mountainHeight(worldX, worldZ, worldSeed));
		for (int y = minY; y <= top; y++) {
			BlockState state;
			if (y == minY) {
				state = BEDROCK;
			} else if (y >= 245 && y >= top - 4) {
				state = SNOW_BLOCK;
			} else if (y >= 190 && y < 245 && FarLandsNoise.noise3D(worldX * 0.07, y * 0.09, worldZ * 0.07, worldSeed ^ 0x811L) > 0.25) {
				state = CALCITE;
			} else {
				state = y < 0 ? DEEPSLATE : STONE;
			}
			setSectionBlock(chunk, lx, y, lz, state);
		}
	}
}
