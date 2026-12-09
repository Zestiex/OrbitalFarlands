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
 * +X #11 (12000-13200): 16x16 elevated chunk pillars at Y=200..255 with 5 terrain archetypes
 * and randomized per-chunk biome surface palettes (Grass, Sand, Red Sand/Terracotta, Snow, Mycelium).
 */
public class MixedBiomeRepeatingZone extends FarLandsZone {
	private static final BlockState SAND = Blocks.SAND.defaultBlockState();
	private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
	private static final BlockState RED_SAND = Blocks.RED_SAND.defaultBlockState();
	private static final BlockState TERRACOTTA = Blocks.TERRACOTTA.defaultBlockState();
	private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
	private static final BlockState MYCELIUM = Blocks.MYCELIUM.defaultBlockState();

	public MixedBiomeRepeatingZone() {
		super("mixed_biome_repeating", "Mixed-Biome Repeating Grid", false, false, 12000, 13200);
	}

	private static long chunkHash(int worldX, int worldZ) {
		return FarLandsNoise.chunkHashPaper(Math.floorDiv(worldX, 16), Math.floorDiv(worldZ, 16));
	}

	private static int biomeIndex(long h) {
		return (int) (Math.abs(h) % 20L);
	}

	private static int heightFor(int x, int z, long h) {
		double t = (h & 2147483647L) / 2.147483647E9;
		double pillarTop = 200.0 + t * 30.0;
		double f1 = (h & 65535L) / 65535.0;
		double f2 = ((h >> 16) & 65535L) / 65535.0;
		double f3 = ((h >> 32) & 65535L) / 65535.0;
		double f4 = ((h >> 48) & 65535L) / 65535.0;
		double primFreq = 0.04 + f1 * 0.06;
		double primAmp = 4.0 + f2 * 15.0;
		double secFreq = 0.15 + f3 * 0.1;
		double secAmp = 1.0 + f4 * 5.0;
		double ppx = f2 * 100.0;
		double ppz = f3 * 100.0;
		double spx = f4 * 100.0;
		double spz = f1 * 100.0;
		double noise = primAmp * Math.sin((x + ppx) * primFreq) * Math.cos((z + ppz) * primFreq)
				+ secAmp * Math.sin((x + spx) * secFreq) * Math.cos((z + spz) * secFreq);
		int archetype = (int) (f1 * 5.0);
		switch (archetype) {
			case 0 -> noise *= 0.3;
			case 1 -> noise = noise * 2.5 + 5.0;
			case 2 -> noise = -Math.abs(noise) * 2.0;
			case 3 -> noise *= 1.2;
			default -> {
				double detFreq = 0.4 + f1 * 0.2;
				double detAmp = 3.0 + f2 * 3.0;
				noise += detAmp * Math.sin((x + ppx) * detFreq) * Math.cos((z + ppz) * detFreq);
			}
		}
		return Math.max(40, Math.min(310, (int) Math.floor(pillarTop + noise)));
	}

	private static BlockState topBlockFor(int biomeIdx) {
		if (biomeIdx == 8) {
			return SAND;
		}
		if (biomeIdx == 9 || biomeIdx == 19) {
			return RED_SAND;
		}
		if (biomeIdx == 5 || biomeIdx == 6) {
			return SNOW_BLOCK;
		}
		if (biomeIdx == 17) {
			return MYCELIUM;
		}
		return GRASS;
	}

	private static BlockState underBlockFor(int biomeIdx) {
		if (biomeIdx == 8) {
			return SANDSTONE;
		}
		if (biomeIdx == 9 || biomeIdx == 19) {
			return TERRACOTTA;
		}
		return DIRT;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		long h = chunkHash(worldX, worldZ);
		int top = heightFor(worldX, worldZ, h);
		if (y > top) {
			return AIR;
		}
		int biomeIdx = biomeIndex(h);
		if (y == top) {
			return topBlockFor(biomeIdx);
		}
		if (y >= top - 2) {
			return underBlockFor(biomeIdx);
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
		long h = chunkHash(worldX, worldZ);
		int top = Math.min(maxY, heightFor(worldX, worldZ, h));
		if (top < minY) {
			return;
		}
		int biomeIdx = biomeIndex(h);
		BlockState topState = topBlockFor(biomeIdx);
		BlockState underState = underBlockFor(biomeIdx);

		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		int subStart = top - 2;
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, subStart - 1), DEEPSLATE);
		fillSolidRange(chunk, lx, lz, Math.max(0, minY + 1), subStart - 1, STONE);
		fillSolidRange(chunk, lx, lz, Math.max(subStart, minY + 1), top - 1, underState);
		if (top > minY) {
			setSectionBlock(chunk, lx, top, lz, topState);
		}
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		int lx = 4 + random.nextInt(8);
		int lz = 4 + random.nextInt(8);
		int worldX = baseX + lx;
		int worldZ = baseZ + lz;
		int biomeIdx = biomeIndex(chunkHash(worldX, worldZ));
		int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
		if (y > 55 && y < 260) {
			if (biomeIdx < 4) {
				CustomFeaturePlacer.placeStandardTree(
						level,
						new BlockPos(worldX, y + 1, worldZ),
						Blocks.JUNGLE_LOG.defaultBlockState(),
						Blocks.JUNGLE_LEAVES.defaultBlockState(),
						7 + random.nextInt(4),
						2
				);
			} else if (biomeIdx == 17) {
				CustomFeaturePlacer.placeStandardTree(
						level,
						new BlockPos(worldX, y + 1, worldZ),
						Blocks.MUSHROOM_STEM.defaultBlockState(),
						Blocks.RED_MUSHROOM_BLOCK.defaultBlockState(),
						5,
						2
				);
			}
		}
	}
}
