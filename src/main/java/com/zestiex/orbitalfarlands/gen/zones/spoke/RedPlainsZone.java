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
 * +Z #3 (2400-3600): Rolling Red Plains ("Wartsfield") with Crimson Nylium, Netherrack
 * patches, Crimson Roots, Andesite/Red trees, floating mineshafts, and abruptly jutted chunks.
 */
public class RedPlainsZone extends FarLandsZone {
	private static final BlockState NETHERRACK = Blocks.NETHERRACK.defaultBlockState();
	private static final BlockState CRIMSON_NYLIUM = Blocks.CRIMSON_NYLIUM.defaultBlockState();
	private static final BlockState CRIMSON_ROOTS = Blocks.CRIMSON_ROOTS.defaultBlockState();

	public RedPlainsZone() {
		super("red_plains", "The Red Plains", true, false, 2400, 3600);
	}

	private static int surfaceHeight(int worldX, int worldZ, int localDepth, int zoneLength, long worldSeed) {
		double largeHills = Math.sin(worldX * 0.01) * Math.sin(worldZ * 0.01) * 20.0;
		double mediumHills = Math.sin(worldX * 0.03 + 1.0) * Math.cos(worldZ * 0.03 + 2.0) * 10.0;
		double smallHills = Math.cos(worldX * 0.06) * Math.sin(worldZ * 0.06) * 5.0;
		double ridges = Math.sin(worldX * 0.1) * Math.cos(worldZ * 0.1) * 2.0;
		int h = (int) Math.round(75.0 + largeHills + mediumHills + smallHills + ridges);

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

	private static BlockState topBlockFor(int worldX, int worldZ) {
		return Math.sin(worldX * 0.1) * Math.sin(worldZ * 0.1) > 0.4 ? NETHERRACK : CRIMSON_NYLIUM;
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
			return topBlockFor(worldX, worldZ);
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
		fillHeightColumn(chunk, lx, lz, minY, maxY, top, topBlockFor(worldX, worldZ), NETHERRACK);
	}

	@Override
	public void decorateChunk(WorldGenLevel level, ChunkAccess chunk, ZoneRegistry.ZoneLookup centerLookup, RandomSource random, long worldSeed) {
		ChunkPos cp = chunk.getPos();
		int baseX = cp.getMinBlockX();
		int baseZ = cp.getMinBlockZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int lx = 0; lx < 16; lx++) {
			int wx = baseX + lx;
			for (int lz = 0; lz < 16; lz++) {
				int wz = baseZ + lz;
				int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
				if (y > 40 && y < 220 && level.getBlockState(cursor.set(wx, y, wz)).is(Blocks.CRIMSON_NYLIUM)) {
					if (FarLandsNoise.seaUnit(FarLandsNoise.seaHash(worldSeed + 18116L, wx, wz)) < 0.60) {
						cursor.setY(y + 1);
						CustomFeaturePlacer.setBlockIfAir(level, cursor, CRIMSON_ROOTS);
					}
				}
			}
		}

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
