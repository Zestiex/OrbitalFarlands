package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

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
 * +X #8 (8400-9600): Extreme rotated domain-warped towering green mountains reaching Y=311.
 */
public class GiantMountainsZone extends FarLandsZone {
	private static final BlockState POPPY = Blocks.POPPY.defaultBlockState();
	private static final BlockState DANDELION = Blocks.DANDELION.defaultBlockState();

	public GiantMountainsZone() {
		super("giant_mountains", "Giant Mountains", false, false, 8400, 9600);
	}

	private static double rotatedNoise(long seed, double x, double z, double scale, double cosine, double sine) {
		double a = (cosine * x + sine * z) / scale;
		double b = (cosine * z - sine * x) / scale;
		long ix = (long) Math.floor(a);
		long iz = (long) Math.floor(b);
		double fa = a - ix;
		double fb = b - iz;
		double u = FarLandsNoise.seaSmooth(fa);
		double v = FarLandsNoise.seaSmooth(fb);
		double north = FarLandsNoise.seaLerp(grad(seed, ix, iz, fa, fb), grad(seed, ix + 1L, iz, fa - 1.0, fb), u);
		double south = FarLandsNoise.seaLerp(grad(seed, ix, iz + 1L, fa, fb - 1.0), grad(seed, ix + 1L, iz + 1L, fa - 1.0, fb - 1.0), u);
		return 1.5 * FarLandsNoise.seaLerp(north, south, v);
	}

	private static double grad(long seed, long x, long z, double a, double b) {
		int dir = (int) (FarLandsNoise.seaHash(seed, x, z) & 7L);
		return switch (dir) {
			case 0 -> a;
			case 1 -> -a;
			case 2 -> b;
			case 3 -> -b;
			case 4 -> (a + b) * 0.7071067811865476;
			case 5 -> (a - b) * 0.7071067811865476;
			case 6 -> (-a + b) * 0.7071067811865476;
			default -> (-a - b) * 0.7071067811865476;
		};
	}

	private static int mountainHeight(int x, int z, long seed) {
		double wx = x + 8.0 * rotatedNoise(seed + 8591L, x, z, 170.0, 0.955336489125606, 0.29552020666134);
		double wz = z + 8.0 * rotatedNoise(seed + 8592L, x, z, 170.0, 0.453596121425577, 0.891207360061435);
		double relief = 0.76 * rotatedNoise(seed + 8593L, wx, wz, 54.0, 0.819648017845479, 0.572867460100481)
				+ 0.23 * rotatedNoise(seed + 8594L, wx, wz, 27.54, 0.371659872260533, 0.928368967249167)
				+ 0.075 * rotatedNoise(seed + 8595L, wx, wz, 13.77, 0.935896823677935, -0.35227423327509);
		double detail = 2.2 * rotatedNoise(seed + 8596L, wx, wz, 8.0, 0.573519986072457, 0.819191568300998)
				+ 6.0 * rotatedNoise(seed + 8597L, x, z, 210.0, 0.955336489125606, -0.29552020666134);
		int top = (int) Math.round(173.0 + 137.0 * Math.tanh(2.6 * relief) + detail);
		return Math.max(30, Math.min(311, top));
	}

	private static int soilDepth(int worldX, int worldZ, long worldSeed) {
		double cap = FarLandsNoise.seaUnit(FarLandsNoise.seaHash(worldSeed + 8382L, worldX, worldZ));
		return cap < 0.038 ? 0 : (cap < 0.8235 ? 1 : 2);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = mountainHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			return GRASS;
		}
		int soil = soilDepth(worldX, worldZ, worldSeed);
		if (soil > 0 && y >= top - soil) {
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
		int top = Math.min(maxY, mountainHeight(worldX, worldZ, worldSeed));
		if (top < minY) {
			return;
		}
		int soil = soilDepth(worldX, worldZ, worldSeed);
		int soilStart = Math.max(minY + 1, top - soil);
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, soilStart - 1), DEEPSLATE);
		fillSolidRange(chunk, lx, lz, Math.max(0, minY + 1), soilStart - 1, STONE);
		if (soil > 0) {
			fillSolidRange(chunk, lx, lz, soilStart, top - 1, DIRT);
		}
		if (top > minY) {
			setSectionBlock(chunk, lx, top, lz, GRASS);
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
				double plant = FarLandsNoise.seaUnit(FarLandsNoise.seaHash(worldSeed + 837L, wx, wz));
				if (plant < 0.075) {
					int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
					if (y >= 30 && y < 312) {
						cursor.set(wx, y + 1, wz);
						CustomFeaturePlacer.setBlockIfAir(level, cursor, plant < 0.035 ? POPPY : DANDELION);
					}
				}
			}
		}
	}
}
