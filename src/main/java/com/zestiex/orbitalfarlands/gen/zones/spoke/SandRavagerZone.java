package com.zestiex.orbitalfarlands.gen.zones.spoke;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.Arrays;

/**
 * +Z #8 (8400-9600): Monumental badlands sandstone piers and soaring curved stone arches
 * rising up to Y=317 above red sand plains, where fireworks are disabled and hyper-speed Ravagers spawn.
 */
public class SandRavagerZone extends FarLandsZone {
	private static final BlockState RED_SAND = Blocks.RED_SAND.defaultBlockState();
	private static final BlockState RED_SANDSTONE = Blocks.RED_SANDSTONE.defaultBlockState();
	private static final BlockState ORANGE_TERRACOTTA = Blocks.DYED_TERRACOTTA.orange().defaultBlockState();

	private static final byte MAT_AIR = 0;
	private static final byte MAT_RED_SAND = 1;
	private static final byte MAT_RED_SANDSTONE = 2;
	private static final byte MAT_ORANGE_TERRACOTTA = 3;

	private static final ThreadLocal<CellCache> CELL_CACHE = ThreadLocal.withInitial(CellCache::new);
	private static final ThreadLocal<ColumnCache> COLUMN_CACHE = ThreadLocal.withInitial(ColumnCache::new);

	public SandRavagerZone() {
		super("sand_ravager", "Sand Ravager Desert", false, false, 8400, 9600);
	}

	private static Pier pier(long seed, int a, int b) {
		long h = FarLandsNoise.seaHash(seed + 18165L, a, b);
		return new Pier(
				a * 180.0 + 24.0 + 132.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(h, 1L, 2L)),
				b * 180.0 + 24.0 + 132.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(h, 2L, 1L)),
				17.0 + 14.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(h, 3L, 4L)),
				235 + (int) (82.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(h, 4L, 3L))),
				h
		);
	}

	private static CellCache cell(long seed, int a, int b) {
		CellCache c = CELL_CACHE.get();
		if (c.valid && c.seed == seed && c.a == a && c.b == b) {
			return c;
		}
		c.valid = true;
		c.seed = seed;
		c.a = a;
		c.b = b;
		c.spanCount = 0;
		Pier[][] grid = new Pier[5][5];
		for (int i = 0; i < 5; i++) {
			for (int j = 0; j < 5; j++) {
				grid[i][j] = pier(seed, a + i - 2, b + j - 2);
			}
		}
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				c.piers[i * 3 + j] = grid[i + 1][j + 1];
			}
		}
		for (int i = 0; i < 4; i++) {
			for (int j = 0; j < 4; j++) {
				Pier one = grid[i][j];
				for (int axis = 0; axis < 3; axis++) {
					if (FarLandsNoise.seaUnit(FarLandsNoise.seaHash(one.hash, axis, 19L)) >= (axis == 2 ? 0.94 : 0.49)) {
						Pier two = grid[i + (axis != 1 ? 1 : 0)][j + (axis != 0 ? 1 : 0)];
						double dx = two.a - one.a;
						double dz = two.b - one.b;
						c.spans[c.spanCount++] = new Span(
								one,
								two,
								dx,
								dz,
								dx * dx + dz * dz,
								27.0 + 17.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(one.hash, axis, 29L)),
								(one.hash & 7L) * 0.7,
								0.55 + 0.45 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(one.hash, axis, 31L)),
								68.0 + 20.0 * FarLandsNoise.seaUnit(FarLandsNoise.seaHash(one.hash, axis, 32L))
						);
					}
				}
			}
		}
		return c;
	}

	private static byte[] columnBlocks(int worldX, int worldZ, long worldSeed) {
		ColumnCache col = COLUMN_CACHE.get();
		if (col.valid && col.seed == worldSeed && col.x == worldX && col.z == worldZ) {
			return col.blocks;
		}
		col.valid = true;
		col.seed = worldSeed;
		col.x = worldX;
		col.z = worldZ;
		byte[] blocks = col.blocks;
		Arrays.fill(blocks, MAT_AIR);

		int baseFloor = (int) Math.floor(
				143.0
						+ 5.0 * FarLandsNoise.seaNoise(worldSeed + 18161L, worldX, worldZ, 310.0)
						+ 1.8 * FarLandsNoise.seaNoise(worldSeed + 18162L, worldX, worldZ, 65.0)
		);
		double a = worldX + 34.0 * FarLandsNoise.seaNoise(worldSeed + 18163L, worldX, worldZ, 170.0)
				+ 5.0 * FarLandsNoise.seaNoise(worldSeed + 18168L, worldX, worldZ, 28.0);
		double b = worldZ + 34.0 * FarLandsNoise.seaNoise(worldSeed + 18164L, worldX, worldZ, 170.0)
				+ 5.0 * FarLandsNoise.seaNoise(worldSeed + 18169L, worldX, worldZ, 28.0);

		CellCache c = cell(worldSeed, (int) Math.floor(a / 180.0), (int) Math.floor(b / 180.0));
		double highestFoot = baseFloor;
		double footSlope = 0.0;

		for (Pier p : c.piers) {
			double dist = Math.hypot(a - p.a, b - p.b);
			double extent = p.radius + 80.0;
			double u = Math.max(0.0, 1.0 - dist / extent);
			double height = baseFloor + 48.0 * u * u;
			if (height > highestFoot) {
				highestFoot = height;
				footSlope = 96.0 * u / extent;
			}
		}

		int foot = (int) Math.floor(highestFoot);
		boolean stonyFoot = footSlope > 0.3;

		int footCap = Math.min(319, foot);
		for (int y = 0; y <= footCap; y++) {
			blocks[y + 64] = (y == foot && !stonyFoot) ? MAT_RED_SAND : MAT_RED_SANDSTONE;
		}

		double patch = FarLandsNoise.gradient2D(worldSeed + 18167L, a / 42.0, b / 43.0)
				+ 0.18 * FarLandsNoise.gradient2D(worldSeed + 18176L, a / 17.0, b / 17.0);
		double patchPhase = a / 420.0 + b / 390.0;
		for (int y = Math.max(0, foot + 1); y < 320; y++) {
			c.colors[y + 64] = (patch + 0.12 * Math.sin((y - baseFloor) / 80.0 + patchPhase) > -0.08)
					? MAT_ORANGE_TERRACOTTA
					: MAT_RED_SANDSTONE;
		}

		for (Pier p : c.piers) {
			double da = a - p.a;
			double db = b - p.b;
			double dist = Math.hypot(da, db);
			if (dist > p.radius * 1.9 + 36.0) {
				continue;
			}
			double angle = Math.atan2(db, da);
			double phase = p.hash & 31L;
			double lobes = 1.0 + 0.13 * Math.sin(angle * 3.0 + phase) + 0.06 * Math.sin(angle * 5.0 + phase * 0.7);
			boolean pinnacle = FarLandsNoise.seaUnit(FarLandsNoise.seaHash(p.hash, 51L, 17L)) < 0.43;
			int startY = Math.max(foot + 1, baseFloor + 1);
			int endY = Math.min(319, p.top);
			for (int y = startY; y <= endY; y++) {
				double dy = y - baseFloor;
				double t = dy / Math.max(1, p.top - baseFloor);
				double width = p.radius * (pinnacle ? 1.65 * Math.pow(1.0 - t, 0.7) + 0.08 : 0.5 + 1.3 * t * t * t)
						+ 29.0 * Math.exp(-dy / 30.0);
				double cap = Math.max(0.0, (y - (p.top - 30)) / 30.0);
				width *= Math.sqrt(Math.max(0.0, 1.0 - cap * cap)) * lobes;
				double shiftA = 4.0 * Math.sin(dy / 70.0 + phase);
				double shiftB = 3.0 * Math.sin(dy / 90.0 + phase * 0.7);
				if (Math.hypot(da - shiftA, db - shiftB) <= width) {
					blocks[y + 64] = c.colors[y + 64];
				}
			}
		}

		double rough = 3.0 * FarLandsNoise.seaNoise(worldSeed + 18170L, a, b, 32.0)
				+ 1.2 * FarLandsNoise.seaNoise(worldSeed + 18166L, a, b, 11.0);
		for (int i = 0; i < c.spanCount; i++) {
			Span span = c.spans[i];
			double t = ((a - span.one.a) * span.dx + (b - span.one.b) * span.dz) / span.lengthSquared;
			if (t < 0.0 || t > 1.0) {
				continue;
			}
			double dist = Math.hypot(a - span.one.a - t * span.dx, b - span.one.b - t * span.dz);
			double width = span.width * (1.0 + 0.1 * Math.sin(t * Math.PI * 2.0 + span.phase));
			if (dist >= width) {
				continue;
			}
			double cross = dist / width;
			double curve = Math.pow(Math.sin(Math.PI * t), span.curveExponent);
			double top = FarLandsNoise.seaLerp(span.one.top, span.two.top, t) - 5.0 + 12.0 * curve - 29.0 * Math.pow(cross, 1.4) + rough;
			if (top > 305.0) {
				top = 305.0 + (top - 305.0) / (1.0 + (top - 305.0) / 12.0);
			}
			double bottom = Math.min(top - 28.0, baseFloor + 42.0 + span.opening * curve + 18.0 * cross * cross + rough);
			double middle = (top + bottom) * 0.5;
			double half = (top - bottom) * 0.5 * Math.sqrt(Math.max(0.0, 1.0 - cross * cross));
			int low = Math.max(foot + 1, (int) Math.ceil(middle - half));
			int high = Math.min(319, (int) Math.floor(middle + half));
			for (int y = Math.max(0, low); y <= high; y++) {
				blocks[y + 64] = c.colors[y + 64];
			}
		}

		for (int i = 383; i > 64; i--) {
			if (blocks[i] != MAT_AIR && (i == 383 || blocks[i + 1] == MAT_AIR) && (i != foot + 64 || !stonyFoot)) {
				blocks[i] = blocks[i - 1] != MAT_AIR ? MAT_RED_SAND : MAT_RED_SANDSTONE;
			}
		}

		return blocks;
	}

	private static BlockState toState(byte mat) {
		return switch (mat) {
			case MAT_RED_SAND -> RED_SAND;
			case MAT_RED_SANDSTONE -> RED_SANDSTONE;
			case MAT_ORANGE_TERRACOTTA -> ORANGE_TERRACOTTA;
			default -> AIR;
		};
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		if (y < 0) {
			return DEEPSLATE;
		}
		if (y > 319) {
			return AIR;
		}
		return toState(columnBlocks(worldX, worldZ, worldSeed)[y + 64]);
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
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, maxY), DEEPSLATE);

		byte[] blocks = columnBlocks(worldX, worldZ, worldSeed);
		int startY = Math.max(0, minY + 1);
		int endY = Math.min(319, maxY);
		int sectionsCount = chunk.getSectionsCount();
		int cachedSecY = Integer.MIN_VALUE;
		LevelChunkSection cachedSec = null;

		for (int y = startY; y <= endY; y++) {
			byte mat = blocks[y + 64];
			if (mat != MAT_AIR) {
				int secY = y >> 4;
				if (secY != cachedSecY) {
					cachedSecY = secY;
					int secIdx = chunk.getSectionIndex(y);
					cachedSec = (secIdx >= 0 && secIdx < sectionsCount) ? chunk.getSection(secIdx) : null;
				}
				if (cachedSec != null) {
					cachedSec.setBlockState(lx, y & 15, lz, toState(mat), false);
				}
			}
		}
	}

	private record Pier(double a, double b, double radius, int top, long hash) {
	}

	private record Span(
			Pier one,
			Pier two,
			double dx,
			double dz,
			double lengthSquared,
			double width,
			double phase,
			double curveExponent,
			double opening
	) {
	}

	private static final class CellCache {
		long seed = Long.MIN_VALUE;
		int a = Integer.MIN_VALUE;
		int b = Integer.MIN_VALUE;
		boolean valid;
		final Pier[] piers = new Pier[9];
		final Span[] spans = new Span[48];
		int spanCount;
		final byte[] colors = new byte[384];
	}

	private static final class ColumnCache {
		long seed = Long.MIN_VALUE;
		int x = Integer.MIN_VALUE;
		int z = Integer.MIN_VALUE;
		boolean valid;
		final byte[] blocks = new byte[384];
	}
}
