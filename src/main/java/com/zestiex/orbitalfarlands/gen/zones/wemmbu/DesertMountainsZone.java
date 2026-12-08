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
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +X #9 (9600-10800): Desert Mountains with sand/sandstone/red sandstone walls and rare Diamond Trees.
 */
public class DesertMountainsZone extends FarLandsZone {
	private static final BlockState SAND = Blocks.SAND.defaultBlockState();
	private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
	private static final BlockState RED_SANDSTONE = Blocks.RED_SANDSTONE.defaultBlockState();

	public DesertMountainsZone() {
		super("desert_mountains", "Desert Mountains", false, false, 9600, 10800);
	}

	private static int heightAt(int worldX, int worldZ, long worldSeed) {
		double fbm = FarLandsNoise.fbm2D(worldX * 0.012, worldZ * 0.012, worldSeed ^ 0x901L, 3, 2.0, 0.5);
		double ridge = FarLandsNoise.ridged2D(worldX * 0.02, worldZ * 0.02, worldSeed ^ 0x905L, 2);
		return 88 + (int) Math.round(fbm * 42.0 + ridge * 90.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = heightAt(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y >= top - 2) {
			return SAND;
		}
		if (y >= 0) {
			return (y & 7) < 2 ? RED_SANDSTONE : SANDSTONE;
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
		int top = Math.min(maxY, heightAt(worldX, worldZ, worldSeed));
		if (top < minY) {
			return;
		}
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		int sandStart = top - 2;
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, sandStart - 1), DEEPSLATE);

		int ssStart = Math.max(0, minY + 1);
		int ssEnd = sandStart - 1;
		if (ssStart <= ssEnd) {
			int sectionsCount = chunk.getSectionsCount();
			int y = ssStart;
			while (y <= ssEnd) {
				int sectionEnd = Math.min(ssEnd, y | 15);
				int secIdx = chunk.getSectionIndex(y);
				if (secIdx >= 0 && secIdx < sectionsCount) {
					LevelChunkSection section = chunk.getSection(secIdx);
					for (int cy = y; cy <= sectionEnd; cy++) {
						section.setBlockState(lx, cy & 15, lz, (cy & 7) < 2 ? RED_SANDSTONE : SANDSTONE, false);
					}
				}
				y = sectionEnd + 1;
			}
		}

		fillSolidRange(chunk, lx, lz, Math.max(sandStart, minY + 1), top, SAND);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		// Rare Diamond Trees
		if (random.nextFloat() < 0.22f) {
			int lx = 3 + random.nextInt(10);
			int lz = 3 + random.nextInt(10);
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 60 && y < 240) {
				CustomFeaturePlacer.placeDiamondTree(
						level,
						new BlockPos(chunk.getPos().getMinBlockX() + lx, y + 1, chunk.getPos().getMinBlockZ() + lz),
						random
				);
			}
		}
	}
}
