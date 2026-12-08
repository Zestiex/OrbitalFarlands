package com.zestiex.orbitalfarlands.gen.zones.spoke;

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
 * +Z #5 (4800-6000): Blackened border plains dropping via a cliff to Y=40 into an
 * oppressive Dark Oak / Spruce forest that applies Darkness/Blindness to players.
 */
public class PitchBlackForestZone extends FarLandsZone {
	private static final BlockState BLACK_CONCRETE = Blocks.CONCRETE.black().defaultBlockState();
	private static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();

	public PitchBlackForestZone() {
		super("pitch_black_forest", "Pitch-Black Forest", true, false, 4800, 6000);
	}

	private static int borderWidth(int zoneLength) {
		return Math.max(40, zoneLength / 6);
	}

	private static int surfaceHeight(int worldX, int worldZ, int localDepth, int zoneLength, long worldSeed) {
		int border = borderWidth(zoneLength);
		double n = FarLandsNoise.fbm2D(worldX * 0.015, worldZ * 0.015, worldSeed ^ 0xA501L, 3, 2.0, 0.5);
		if (localDepth < border) {
			return 70 + (int) Math.round(n * 4.0);
		}
		return 40 + (int) Math.round(n * 6.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = surfaceHeight(worldX, worldZ, localDepth, zoneLength, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y == top) {
			double patch = FarLandsNoise.noise2D(worldX * 0.09, worldZ * 0.09, worldSeed ^ 0xA509L);
			if (patch > 0.35) {
				return OBSIDIAN;
			}
			if (patch > 0.0) {
				return BLACK_CONCRETE;
			}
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
		int top = surfaceHeight(worldX, worldZ, localDepth, zoneLength, worldSeed);
		double patch = FarLandsNoise.noise2D(worldX * 0.09, worldZ * 0.09, worldSeed ^ 0xA509L);
		BlockState topState = patch > 0.35 ? OBSIDIAN : (patch > 0.0 ? BLACK_CONCRETE : GRASS);
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, topState, DIRT);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		int zoneLength = Math.max(1, centerLookup.zoneEndDepth() - centerLookup.zoneStartDepth());
		if (centerLookup.localDepth() < borderWidth(zoneLength)) {
			return;
		}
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
