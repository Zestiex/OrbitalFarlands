package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

/**
 * +X #13 (14400-15600): Pure void interrupted by a progressively widening 3D skygrid
 * of suspended grass blocks fading smoothly into pure void.
 */
public class FractalGridZone extends FarLandsZone {
	private record SkygridSchedule(int width, int[] planes, int[] spacings) {
	}

	private static final ConcurrentHashMap<Integer, SkygridSchedule> SCHEDULES = new ConcurrentHashMap<>();

	public FractalGridZone() {
		super("fractal_grass_grid", "Fractal Grass Grid", false, true, 14400, 15600);
	}

	private static SkygridSchedule scheduleFor(int zoneLength) {
		int width = Math.max(16, zoneLength);
		SkygridSchedule existing = SCHEDULES.get(width);
		if (existing != null) {
			return existing;
		}
		if (SCHEDULES.size() >= 16) {
			SCHEDULES.clear();
		}
		ArrayList<Integer> planes = new ArrayList<>();
		ArrayList<Integer> spacings = new ArrayList<>();
		int offset = 0;
		int limit = (int) Math.ceil(width * 0.9);
		while (offset < limit) {
			double u = Math.max(0.0, ((double) offset / width - 0.04) / 0.86);
			int spacing = 6 + (int) Math.round(122.0 * Math.pow(u, 1.6));
			planes.add(offset);
			spacings.add(spacing);
			offset += spacing;
		}
		SkygridSchedule built = new SkygridSchedule(
				width,
				planes.stream().mapToInt(Integer::intValue).toArray(),
				spacings.stream().mapToInt(Integer::intValue).toArray()
		);
		SCHEDULES.put(width, built);
		return built;
	}

	private static int spacingAt(int localDepth, int zoneLength) {
		SkygridSchedule grid = scheduleFor(zoneLength);
		if (localDepth < 0 || localDepth >= Math.ceil(grid.width() * 0.9)) {
			return 0;
		}
		int idx = Arrays.binarySearch(grid.planes(), localDepth);
		return idx < 0 ? 0 : grid.spacings()[idx];
	}

	private static double retentionAt(int localDepth, int zoneLength) {
		double p = (double) localDepth / Math.max(1, zoneLength);
		return 1.0 - FarLandsNoise.seaSmooth(Math.max(0.0, Math.min(1.0, (p - 0.04) / 0.86)));
	}

	private static int tangentOf(int worldX, int worldZ) {
		return Math.abs((long) worldX) >= Math.abs((long) worldZ) ? worldZ : worldX;
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y < -64 || y > 319) {
			return AIR;
		}
		int spacing = spacingAt(localDepth, zoneLength);
		if (spacing == 0 || Math.floorMod(y, spacing) != 0) {
			return AIR;
		}
		int tangent = tangentOf(worldX, worldZ);
		if (Math.floorMod(tangent, spacing) != 0) {
			return AIR;
		}
		long rank = FarLandsNoise.seaHash(worldSeed + 816L, depth + 104729L * Math.floorDiv(y, spacing), Math.floorDiv(tangent, spacing));
		return FarLandsNoise.seaUnit(rank) < retentionAt(localDepth, zoneLength) ? GRASS : AIR;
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
		int spacing = spacingAt(localDepth, zoneLength);
		if (spacing == 0) {
			return;
		}
		int tangent = tangentOf(worldX, worldZ);
		if (Math.floorMod(tangent, spacing) != 0) {
			return;
		}
		double retention = retentionAt(localDepth, zoneLength);
		if (retention <= 0.0) {
			return;
		}
		int tz = Math.floorDiv(tangent, spacing);
		int firstY = Math.floorDiv(minY + spacing - 1, spacing) * spacing;
		int topClamp = Math.min(maxY, 319);
		int sectionsCount = chunk.getSectionsCount();
		for (int y = firstY; y <= topClamp; y += spacing) {
			long rank = FarLandsNoise.seaHash(worldSeed + 816L, depth + 104729L * Math.floorDiv(y, spacing), tz);
			if (FarLandsNoise.seaUnit(rank) < retention) {
				int secIdx = chunk.getSectionIndex(y);
				if (secIdx >= 0 && secIdx < sectionsCount) {
					LevelChunkSection section = chunk.getSection(secIdx);
					section.setBlockState(lx, y & 15, lz, GRASS, false);
				}
			}
		}
	}
}
