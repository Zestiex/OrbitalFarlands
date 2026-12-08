package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.CustomFeaturePlacer;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * +Z #3 (2400-3600): Red Plains with netherrack/crimson nylium surface, Andesite/Red trees,
 * floating mineshafts at Y=120..150, and abruptly jutted chunks at the far end.
 */
public class RedPlainsZone extends FarLandsZone {
	private static final BlockState NETHERRACK = Blocks.NETHERRACK.defaultBlockState();
	private static final BlockState CRIMSON_NYLIUM = Blocks.CRIMSON_NYLIUM.defaultBlockState();

	public RedPlainsZone() {
		super("red_plains", "The Red Plains", true, false, 2400, 3600);
	}

	private static int surfaceHeight(int worldX, int worldZ, int localDepth, int zoneLength, long worldSeed) {
		double hills = FarLandsNoise.fbm2D(worldX * 0.013, worldZ * 0.013, worldSeed ^ 0xA301L, 3, 2.0, 0.5);
		int h = 72 + (int) Math.round(hills * 16.0);
		int jutStart = Math.max(100, zoneLength - 100);
		if (localDepth >= jutStart) {
			int cx = Math.floorDiv(worldX, 16);
			int cz = Math.floorDiv(worldZ, 16);
			if (FarLandsNoise.hash01(worldSeed ^ 0xA309L, cx, 0, cz) < 0.65) {
				h += 20 + (int) Math.floor(FarLandsNoise.hash01(worldSeed ^ 0xA311L, cx, 1, cz) * 21.0);
			}
		}
		return h;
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
			return FarLandsNoise.noise2D(worldX * 0.06, worldZ * 0.06, worldSeed ^ 0xA315L) > 0.15
					? CRIMSON_NYLIUM
					: NETHERRACK;
		}
		if (y >= top - 3) {
			return NETHERRACK;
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
		BlockState topState = FarLandsNoise.noise2D(worldX * 0.06, worldZ * 0.06, worldSeed ^ 0xA315L) > 0.15
				? CRIMSON_NYLIUM
				: NETHERRACK;
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, topState, NETHERRACK);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		ChunkPos cp = chunk.getPos();
		int baseX = cp.getMinBlockX();
		int baseZ = cp.getMinBlockZ();

		int trees = 1 + random.nextInt(2);
		for (int i = 0; i < trees; i++) {
			int lx = 3 + random.nextInt(10);
			int lz = 3 + random.nextInt(10);
			int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
			if (y > 55 && y < 220) {
				CustomFeaturePlacer.placeAndesiteRedTree(level, new BlockPos(baseX + lx, y + 1, baseZ + lz), random);
			}
		}

		if (random.nextFloat() < 0.25f) {
			int skyY = 122 + random.nextInt(26);
			CustomFeaturePlacer.placeFloatingMineshaft(level, new BlockPos(baseX + 2, skyY, baseZ + 7), random.nextBoolean());
		}
	}
}
