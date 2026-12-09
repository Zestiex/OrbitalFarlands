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
 * +X #9 (9600-10800): Sweeping Voronoi asymmetric linear sand dunes up to Y=157 over sandstone,
 * with rare Diamond Trees.
 */
public class DesertMountainsZone extends FarLandsZone {
	private static final BlockState SAND = Blocks.SAND.defaultBlockState();
	private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
	private static final int CELL = 72;

	public DesertMountainsZone() {
		super("desert_mountains", "Desert Mountains", false, false, 9600, 10800);
	}

	private static double unit(long h, int key) {
		return FarLandsNoise.seaUnit(FarLandsNoise.seaHash(h, key, key + 19L));
	}

	private static double point(long seed, int x, int z, int axis) {
		long h = FarLandsNoise.seaHash(seed, x, z);
		return (axis == 0 ? x : z) * (double) CELL + CELL * 0.5 + CELL * 0.92 * (unit(h, axis + 1) - 0.5);
	}

	private static int duneHeight(int x, int z, long seed) {
		int cx = Math.floorDiv(x, CELL);
		int cz = Math.floorDiv(z, CELL);
		double base = -21.0 + 4.0 * FarLandsNoise.seaNoise(seed + 8317L, x, z, 230.0);
		double relief = 0.0;

		for (int dz = -2; dz <= 2; dz++) {
			for (int dx = -2; dx <= 2; dx++) {
				int gx = cx + dx;
				int gz = cz + dz;
				long h = FarLandsNoise.seaHash(seed + 831L, gx, gz);
				if (unit(h, 8) < 0.07) {
					continue;
				}
				double px = point(seed + 831L, gx, gz, 0);
				double pz = point(seed + 831L, gx, gz, 1);
				double angle = 0.85 * FarLandsNoise.seaNoise(seed + 8318L, px, pz, 460.0) + (unit(h, 4) - 0.5) * 2.7;
				double cos = Math.cos(angle);
				double sin = Math.sin(angle);
				double wx = x - px + 7.0 * FarLandsNoise.seaNoise(seed + 8319L, x, z, 115.0);
				double wz = z - pz + 7.0 * FarLandsNoise.seaNoise(seed + 8320L, x, z, 115.0);
				double ux = wx * cos + wz * sin;
				double uz = wz * cos - wx * sin;
				double halfCrest = 36.0 + 47.0 * unit(h, 2);
				double endSlope = 24.0 + 35.0 * unit(h, 7);
				double width = 41.0 + 31.0 * unit(h, 3);
				width *= uz > 0.0 ? 0.7 + 0.28 * unit(h, 5) : 1.03 + 0.36 * unit(h, 6);
				double along = Math.max(0.0, (Math.abs(ux) - halfCrest) / endSlope);
				double distance = Math.max(along, Math.abs(uz) / width);
				if (distance < 1.0) {
					double amplitude = 92.0 + 86.0 * unit(h, 10);
					double crestTilt = 1.0 + (unit(h, 11) - 0.5) * 0.2 * ux / (halfCrest + endSlope);
					relief = Math.max(relief, amplitude * (1.0 - distance) * crestTilt);
				}
			}
		}

		return Math.max(-25, Math.min(157, (int) Math.round(base + relief)));
	}

	private static int sandThickness(int worldX, int worldZ, long worldSeed) {
		double cap = FarLandsNoise.seaUnit(FarLandsNoise.seaHash(worldSeed + 8381L, worldX, worldZ));
		return cap < 0.205 ? 1 : (cap < 0.85 ? 2 : 3);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = duneHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		int thickness = sandThickness(worldX, worldZ, worldSeed);
		if (y > top - thickness) {
			return SAND;
		}
		return y < 0 ? DEEPSLATE : SANDSTONE;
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
		int top = Math.min(maxY, duneHeight(worldX, worldZ, worldSeed));
		if (top < minY) {
			return;
		}
		int sandStart = top - sandThickness(worldX, worldZ, worldSeed) + 1;
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, sandStart - 1), DEEPSLATE);
		fillSolidRange(chunk, lx, lz, Math.max(0, minY + 1), sandStart - 1, SANDSTONE);
		fillSolidRange(chunk, lx, lz, Math.max(sandStart, minY + 1), top, SAND);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		if (random.nextFloat() < 0.22f) {
			int lx = 3 + random.nextInt(10);
			int lz = 3 + random.nextInt(10);
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 20 && y < 240) {
				CustomFeaturePlacer.placeDiamondTree(
						level,
						new BlockPos(chunk.getPos().getMinBlockX() + lx, y + 1, chunk.getPos().getMinBlockZ() + lz),
						random
				);
			}
		}
	}
}
