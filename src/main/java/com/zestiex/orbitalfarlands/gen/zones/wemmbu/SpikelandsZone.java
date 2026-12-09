package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #5 (4800-6000): Towering Voronoi elliptical stone/snow spires rising from Y=-60 up to Y=317.
 */
public class SpikelandsZone extends FarLandsZone {
	private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
	private static final int CELL = 23;

	public SpikelandsZone() {
		super("spikelands", "The Spikelands", false, false, 4800, 6000);
	}

	private static double unit(long h, int key) {
		return FarLandsNoise.seaUnit(FarLandsNoise.seaHash(h, key, key + 19L));
	}

	private static double point(long seed, int x, int z, int axis) {
		long h = FarLandsNoise.seaHash(seed, x, z);
		return (axis == 0 ? x : z) * (double) CELL + CELL * 0.5 + CELL * 0.92 * (unit(h, axis + 1) - 0.5);
	}

	private static int spikeFloor(long seed, int x, int z) {
		int v = -60 + (int) Math.round(
				2.8 * FarLandsNoise.seaNoise(seed + 8341L, x, z, 64.0)
						+ 1.2 * FarLandsNoise.seaNoise(seed + 8342L, x, z, 24.0)
		);
		return Math.max(-62, Math.min(-57, v));
	}

	private static int spikeHeight(int x, int z, long seed) {
		int cx = Math.floorDiv(x, CELL);
		int cz = Math.floorDiv(z, CELL);
		double top = spikeFloor(seed, x, z);
		long salt = seed + 833L;

		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				int gx = cx + dx;
				int gz = cz + dz;
				long h = FarLandsNoise.seaHash(salt, gx, gz);
				if (unit(h, 8) < 0.17) {
					continue;
				}
				double px = point(salt, gx, gz, 0);
				double pz = point(salt, gx, gz, 1);
				boolean accepted = true;
				for (int nz = -1; nz <= 1 && accepted; nz++) {
					for (int nx = -1; nx <= 1; nx++) {
						if (nx == 0 && nz == 0) {
							continue;
						}
						long other = FarLandsNoise.seaHash(salt, gx + nx, gz + nz);
						if (unit(other, 8) >= 0.17 && FarLandsNoise.seaUnit(other) < FarLandsNoise.seaUnit(h)) {
							double ox = px - point(salt, gx + nx, gz + nz, 0);
							double oz = pz - point(salt, gx + nx, gz + nz, 1);
							if (Math.hypot(ox, oz) < 17.0) {
								accepted = false;
								break;
							}
						}
					}
				}
				if (!accepted) {
					continue;
				}
				double angle = unit(h, 4) * Math.PI * 2.0;
				double cos = Math.cos(angle);
				double sin = Math.sin(angle);
				double ux = (x - px) * cos + (z - pz) * sin;
				double uz = (z - pz) * cos - (x - px) * sin;
				double width = 5.5 + 5.0 * unit(h, 2);
				double aspect = 0.65 + 0.7 * unit(h, 3);
				double distance = Math.hypot(ux / width, uz / (width * aspect));
				if (distance < 1.0) {
					double amplitude = unit(h, 9) < 0.25
							? 45.0 + 145.0 * unit(h, 10)
							: 330.0 + 57.0 * unit(h, 10);
					double taper = 0.9 + 1.1 * unit(h, 11);
					top = Math.max(top, -60.0 + amplitude * Math.pow(1.0 - distance, taper));
				}
			}
		}

		return Math.min(317, (int) Math.round(top));
	}

	private static boolean isSnowPatch(long seed, int x, int y, int z) {
		if (y <= -60) {
			return false;
		}
		long patch = FarLandsNoise.seaHash(seed + 835L, Math.floorDiv(x, 2) + 47L * Math.floorDiv(y, 3), Math.floorDiv(z, 2));
		return FarLandsNoise.seaUnit(patch) < 0.03;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = spikeHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			return SNOW_BLOCK;
		}
		if (isSnowPatch(worldSeed, worldX, y, worldZ)) {
			return SNOW_BLOCK;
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
		int top = Math.min(maxY, spikeHeight(worldX, worldZ, worldSeed));
		if (top < minY) {
			return;
		}
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-60, top - 1), DEEPSLATE);

		int patchStart = Math.max(-59, minY + 1);
		int patchEnd = top - 1;
		if (patchStart <= patchEnd) {
			int px = Math.floorDiv(worldX, 2);
			int pz = Math.floorDiv(worldZ, 2);
			int sectionsCount = chunk.getSectionsCount();
			int y = patchStart;
			while (y <= patchEnd) {
				int sectionEnd = Math.min(patchEnd, y | 15);
				int secIdx = chunk.getSectionIndex(y);
				if (secIdx >= 0 && secIdx < sectionsCount) {
					LevelChunkSection section = chunk.getSection(secIdx);
					int lastY3 = Integer.MIN_VALUE;
					boolean cachedSnow = false;
					for (int cy = y; cy <= sectionEnd; cy++) {
						int y3 = Math.floorDiv(cy, 3);
						if (y3 != lastY3) {
							lastY3 = y3;
							long patch = FarLandsNoise.seaHash(worldSeed + 835L, px + 47L * y3, pz);
							cachedSnow = FarLandsNoise.seaUnit(patch) < 0.03;
						}
						BlockState state = cachedSnow ? SNOW_BLOCK : (cy < 0 ? DEEPSLATE : STONE);
						section.setBlockState(lx, cy & 15, lz, state, false);
					}
				}
				y = sectionEnd + 1;
			}
		}

		if (top > minY) {
			setSectionBlock(chunk, lx, top, lz, SNOW_BLOCK);
		}
	}
}
