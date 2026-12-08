package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * +X #2 (1200-2400): Modulo-repeating terrain with shifting periods and striped palettes.
 */
public class RepeatingPatternZone extends FarLandsZone {
	private static final int[] PERIODS = {16, 12, 8, 24};
	private static final BlockState POLISHED_ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
	private static final BlockState TERRACOTTA = Blocks.TERRACOTTA.defaultBlockState();
	private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();

	public RepeatingPatternZone() {
		super("repeating_pattern", "Repeating Pattern Far Lands", false, false, 1200, 2400);
	}

	private int periodFor(int localDepth, int zoneLength) {
		int slice = Math.max(1, zoneLength / PERIODS.length);
		int idx = Math.min(PERIODS.length - 1, Math.max(0, localDepth / slice));
		return PERIODS[idx];
	}

	private int surfaceY(int worldX, int worldZ, int period, long worldSeed) {
		int px = Math.floorMod(worldX, period);
		int pz = Math.floorMod(worldZ, period);
		double wave = FarLandsNoise.fbm2D(px * 0.22, pz * 0.22, worldSeed ^ 0x201L, 3, 2.0, 0.5);
		int ridge = ((px + pz) % period < period / 2) ? 28 : 0;
		return 74 + ridge + (int) Math.round(wave * 56.0) + (px == 0 || pz == 0 ? 18 : 0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int period = periodFor(localDepth, zoneLength);
		int surface = surfaceY(worldX, worldZ, period, worldSeed);
		if (y > surface) {
			return AIR;
		}
		if (y == surface) {
			return Math.floorMod(worldX, period) == 0 ? POLISHED_ANDESITE : GRASS;
		}
		int stripe = Math.floorMod(worldX + y, 4);
		if (y >= surface - 4) {
			return switch (stripe) {
				case 0 -> TERRACOTTA;
				case 1 -> SANDSTONE;
				default -> DIRT;
			};
		}
		return y < 0 ? DEEPSLATE : (stripe == 0 ? POLISHED_ANDESITE : STONE);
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
		int period = periodFor(localDepth, zoneLength);
		int surface = Math.min(maxY, surfaceY(worldX, worldZ, period, worldSeed));
		boolean isBorder = Math.floorMod(worldX, period) == 0;
		for (int y = minY; y <= surface; y++) {
			BlockState state;
			if (y == minY) {
				state = BEDROCK;
			} else if (y == surface) {
				state = isBorder ? POLISHED_ANDESITE : GRASS;
			} else {
				int stripe = Math.floorMod(worldX + y, 4);
				if (y >= surface - 4) {
					state = stripe == 0 ? TERRACOTTA : (stripe == 1 ? SANDSTONE : DIRT);
				} else {
					state = y < 0 ? DEEPSLATE : (stripe == 0 ? POLISHED_ANDESITE : STONE);
				}
			}
			setSectionBlock(chunk, lx, y, lz, state);
		}
	}
}
