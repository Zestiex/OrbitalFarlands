package com.zestiex.orbitalfarlands.gen;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure-Java emulation of Minecraft's legacy {@code BlendedNoise} + {@code Overworld} 32-bit
 * coordinate overflow and 4x8x4 cell trilinear interpolation, ported from UnstableTerrain's
 * {@code LegacyBlendedNoise}, {@code LegacyNoiseCoordinates}, and {@code LegacyOverworldDensity}.
 *
 * <p>Produces authentic Beta 1.7.3 / 1.20+ Far Lands sheer walls up to Y=255 with stretched
 * horizontal Swiss-cheese tunnels, overhangs, and Corner Far Lands lattices on both positive
 * and negative axes.
 */
public final class LegacyFarLandsNoise {
	public static final int CELL_WIDTH = 4;
	public static final int CELL_HEIGHT = 8;
	public static final int MIN_CELL_Y = -64;
	public static final int MAX_CELL_Y = 256;
	public static final int CELL_Y_COUNT = ((MAX_CELL_Y - MIN_CELL_Y) / CELL_HEIGHT) + 1; // 41

	/**
	 * First multiple of 4 past {@code Integer.MAX_VALUE / 171.103 = 12,550,824.05} so that
	 * {@code depth == 0} immediately enters the authentic 32-bit overflow wall regardless of
	 * the configured {@code farLandsStartDistance}.
	 */
	public static final int VIRTUAL_OVERFLOW_START = 12_550_828;

	private static final double OVERWORLD_XZ_SCALE = 0.25;
	private static final double OVERWORLD_Y_SCALE = 0.125;
	private static final double OVERWORLD_XZ_FACTOR = 80.0;
	private static final double OVERWORLD_Y_FACTOR = 160.0;
	private static final double OVERWORLD_SMEAR_SCALE = 8.0;
	private static final double XZ_MULTIPLIER = 684.412 * OVERWORLD_XZ_SCALE; // 171.103
	private static final double Y_MULTIPLIER = 684.412 * OVERWORLD_Y_SCALE;   // 85.5515
	private static final double SMEAR = Y_MULTIPLIER * OVERWORLD_SMEAR_SCALE; // 684.412

	private static final int MAX_CACHED_SAMPLERS = 16;
	private static final ConcurrentHashMap<Long, Sampler> SAMPLERS = new ConcurrentHashMap<>();
	private static final ThreadLocal<CellChunkCache> CHUNK_CACHE = ThreadLocal.withInitial(CellChunkCache::new);

	private LegacyFarLandsNoise() {
	}

	/**
	 * Maps world X to a virtual coordinate that enters authentic 32-bit Far Lands overflow at
	 * {@code depth == 0}, preserving both single-axis walls and two-axis Corner Far Lands.
	 */
	public static int virtualX(int worldX, int worldZ, int depth) {
		long maxAbs = Math.max(Math.abs((long) worldX), Math.abs((long) worldZ));
		long dStart = Math.max(0L, maxAbs - Math.max(0, depth));
		long absX = Math.abs((long) worldX);
		if (absX < dStart) {
			return worldX;
		}
		long shifted = VIRTUAL_OVERFLOW_START + (absX - dStart);
		long clamped = Math.min(Integer.MAX_VALUE - 4L, shifted);
		return worldX >= 0 ? (int) clamped : (int) -clamped;
	}

	/**
	 * Maps world Z to a virtual coordinate that enters authentic 32-bit Far Lands overflow at
	 * {@code depth == 0}, preserving both single-axis walls and two-axis Corner Far Lands.
	 */
	public static int virtualZ(int worldX, int worldZ, int depth) {
		long maxAbs = Math.max(Math.abs((long) worldX), Math.abs((long) worldZ));
		long dStart = Math.max(0L, maxAbs - Math.max(0, depth));
		long absZ = Math.abs((long) worldZ);
		if (absZ < dStart) {
			return worldZ;
		}
		long shifted = VIRTUAL_OVERFLOW_START + (absZ - dStart);
		long clamped = Math.min(Integer.MAX_VALUE - 4L, shifted);
		return worldZ >= 0 ? (int) clamped : (int) -clamped;
	}

	public static Sampler sampler(long seed) {
		Sampler existing = SAMPLERS.get(seed);
		if (existing != null) {
			return existing;
		}
		if (SAMPLERS.size() >= MAX_CACHED_SAMPLERS) {
			SAMPLERS.clear();
		}
		return SAMPLERS.computeIfAbsent(seed, Sampler::new);
	}

	/**
	 * Evaluates 4x8x4 trilinearly interpolated legacy Far Lands density at virtual coordinates
	 * {@code (vx, y, vz)}. Positive values are solid terrain; non-positive values are air.
	 */
	public static double sampleInterpolated(int vx, int y, int vz, long seed) {
		if (y >= MAX_CELL_Y) {
			return -1.0;
		}
		if (y <= -60) {
			return 1.0;
		}
		Sampler sampler = sampler(seed);
		int cellX = Math.floorDiv(vx, CELL_WIDTH);
		int cellZ = Math.floorDiv(vz, CELL_WIDTH);
		int cellYIdx = Math.floorDiv(y - MIN_CELL_Y, CELL_HEIGHT);
		int y0 = MIN_CELL_Y + cellYIdx * CELL_HEIGHT;

		double fx = (vx - cellX * CELL_WIDTH) / (double) CELL_WIDTH;
		double fy = (y - y0) / (double) CELL_HEIGHT;
		double fz = (vz - cellZ * CELL_WIDTH) / (double) CELL_WIDTH;

		int baseCellX = Math.floorDiv(vx, 16) * 4;
		int baseCellZ = Math.floorDiv(vz, 16) * 4;
		int lx = cellX - baseCellX;
		int lz = cellZ - baseCellZ;

		double c000;
		double c100;
		double c010;
		double c110;
		double c001;
		double c101;
		double c011;
		double c111;

		if (lx >= 0 && lx < 4 && lz >= 0 && lz < 4 && cellYIdx >= 0 && cellYIdx + 1 < CELL_Y_COUNT) {
			CellChunkCache cache = CHUNK_CACHE.get();
			cache.ensure(sampler, seed, baseCellX, baseCellZ);
			c000 = cache.get(lx, cellYIdx, lz);
			c100 = cache.get(lx + 1, cellYIdx, lz);
			c010 = cache.get(lx, cellYIdx + 1, lz);
			c110 = cache.get(lx + 1, cellYIdx + 1, lz);
			c001 = cache.get(lx, cellYIdx, lz + 1);
			c101 = cache.get(lx + 1, cellYIdx, lz + 1);
			c011 = cache.get(lx, cellYIdx + 1, lz + 1);
			c111 = cache.get(lx + 1, cellYIdx + 1, lz + 1);
		} else {
			int x0 = cellX * CELL_WIDTH;
			int x1 = x0 + CELL_WIDTH;
			int z0 = cellZ * CELL_WIDTH;
			int z1 = z0 + CELL_WIDTH;
			int y1 = y0 + CELL_HEIGHT;
			c000 = sampler.computeCorner(x0, y0, z0);
			c100 = sampler.computeCorner(x1, y0, z0);
			c010 = sampler.computeCorner(x0, y1, z0);
			c110 = sampler.computeCorner(x1, y1, z0);
			c001 = sampler.computeCorner(x0, y0, z1);
			c101 = sampler.computeCorner(x1, y0, z1);
			c011 = sampler.computeCorner(x0, y1, z1);
			c111 = sampler.computeCorner(x1, y1, z1);
		}

		double nx00 = lerp(fx, c000, c100);
		double nx10 = lerp(fx, c010, c110);
		double nx01 = lerp(fx, c001, c101);
		double nx11 = lerp(fx, c011, c111);
		double nxz0 = lerp(fz, nx00, nx01);
		double nxz1 = lerp(fz, nx10, nx11);
		return lerp(fy, nxz0, nxz1);
	}

	/**
	 * Fills {@code outDensities[0..319]} for {@code y = -64..255} at fixed {@code (vx, vz)},
	 * producing bit-identical results to calling {@link #sampleInterpolated(int, int, int, long)}
	 * at each {@code y}.
	 */
	public static void sampleColumn(int vx, int vz, long seed, double[] outDensities) {
		Sampler sampler = sampler(seed);
		int cellX = Math.floorDiv(vx, CELL_WIDTH);
		int cellZ = Math.floorDiv(vz, CELL_WIDTH);
		double fx = (vx - cellX * CELL_WIDTH) / (double) CELL_WIDTH;
		double fz = (vz - cellZ * CELL_WIDTH) / (double) CELL_WIDTH;

		int baseCellX = Math.floorDiv(vx, 16) * 4;
		int baseCellZ = Math.floorDiv(vz, 16) * 4;
		CellChunkCache cache = CHUNK_CACHE.get();
		cache.ensure(sampler, seed, baseCellX, baseCellZ);
		int lx = cellX - baseCellX;
		int lz = cellZ - baseCellZ;

		// Y = -64..-60 is unconditionally solid
		for (int y = -64; y <= -60; y++) {
			outDensities[y + 64] = 1.0;
		}

		for (int cy = 0; cy < CELL_Y_COUNT - 1; cy++) {
			int yStart = MIN_CELL_Y + cy * CELL_HEIGHT;
			int yEnd = Math.min(255, yStart + CELL_HEIGHT - 1);
			if (yEnd < -59) {
				continue;
			}
			double nx00 = lerp(fx, cache.get(lx, cy, lz), cache.get(lx + 1, cy, lz));
			double nx10 = lerp(fx, cache.get(lx, cy + 1, lz), cache.get(lx + 1, cy + 1, lz));
			double nx01 = lerp(fx, cache.get(lx, cy, lz + 1), cache.get(lx + 1, cy, lz + 1));
			double nx11 = lerp(fx, cache.get(lx, cy + 1, lz + 1), cache.get(lx + 1, cy + 1, lz + 1));
			double nxy0 = lerp(fz, nx00, nx01);
			double nxy1 = lerp(fz, nx10, nx11);
			int fromY = Math.max(-59, yStart);
			for (int y = fromY; y <= yEnd; y++) {
				double fy = (y - yStart) / (double) CELL_HEIGHT;
				outDensities[y + 64] = lerp(fy, nxy0, nxy1);
			}
		}
	}

	private static double legacyWrap(double value) {
		return value < -2.147483647E9 ? -value : value;
	}

	private static int legacyFloor(double value) {
		int i = (int) value;
		return value < (double) i ? i - 1 : i;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
	}

	private static double lerp(double t, double a, double b) {
		return a + t * (b - a);
	}

	private static double clampedLerp(double t, double a, double b) {
		if (t < 0.0) {
			return a;
		}
		if (t > 1.0) {
			return b;
		}
		return a + t * (b - a);
	}

	private static double sanitize(double v) {
		if (Double.isNaN(v)) {
			return 0.0;
		}
		if (v > 1.0e12) {
			return 1.0e12;
		}
		if (v < -1.0e12) {
			return -1.0e12;
		}
		return v;
	}

	public static final class Sampler {
		private final LegacyImprovedNoise[] minLimitNoise = new LegacyImprovedNoise[16];
		private final LegacyImprovedNoise[] maxLimitNoise = new LegacyImprovedNoise[16];
		private final LegacyImprovedNoise[] mainNoise = new LegacyImprovedNoise[8];

		private Sampler(long seed) {
			SplitMix rng = new SplitMix(seed ^ 0x4C4547414359464CL);
			for (int i = 0; i < 16; i++) {
				minLimitNoise[i] = new LegacyImprovedNoise(rng);
			}
			for (int i = 0; i < 16; i++) {
				maxLimitNoise[i] = new LegacyImprovedNoise(rng);
			}
			for (int i = 0; i < 8; i++) {
				mainNoise[i] = new LegacyImprovedNoise(rng);
			}
		}

		public double computeRaw(int vx, int y, int vz) {
			double x = vx * XZ_MULTIPLIER;
			double yd = y * Y_MULTIPLIER;
			double z = vz * XZ_MULTIPLIER;

			double mainX = x / OVERWORLD_XZ_FACTOR;
			double mainY = yd / OVERWORLD_Y_FACTOR;
			double mainZ = z / OVERWORLD_XZ_FACTOR;
			double mainSmear = SMEAR / OVERWORLD_Y_FACTOR;

			double blendDensity = 0.0;
			double frequency = 1.0;
			for (int octave = 0; octave < 8; octave++) {
				blendDensity += mainNoise[octave].noise(
						legacyWrap(mainX * frequency),
						legacyWrap(mainY * frequency),
						legacyWrap(mainZ * frequency),
						mainSmear * frequency,
						mainY * frequency
				) / frequency;
				frequency *= 0.5;
			}

			double blend = (blendDensity / 10.0 + 1.0) * 0.5;
			boolean skipMin = blend >= 1.0;
			boolean skipMax = blend <= 0.0;

			double minDensity = 0.0;
			double maxDensity = 0.0;
			frequency = 1.0;
			for (int octave = 0; octave < 16; octave++) {
				double sx = legacyWrap(x * frequency);
				double sy = legacyWrap(yd * frequency);
				double sz = legacyWrap(z * frequency);
				double sSmear = SMEAR * frequency;
				double yRaw = yd * frequency;
				if (!skipMin) {
					minDensity += minLimitNoise[octave].noise(sx, sy, sz, sSmear, yRaw) / frequency;
				}
				if (!skipMax) {
					maxDensity += maxLimitNoise[octave].noise(sx, sy, sz, sSmear, yRaw) / frequency;
				}
				frequency *= 0.5;
			}

			return sanitize(clampedLerp(blend, minDensity / 512.0, maxDensity / 512.0) / 128.0);
		}

		public double computeCorner(int vx, int y, int vz) {
			if (y >= MAX_CELL_Y) {
				return -0.078125;
			}
			if (y <= MIN_CELL_Y) {
				return 0.1171875;
			}
			double val = computeRaw(vx, y, vz);
			if (y > 240) {
				double t = (256.0 - y) / 16.0;
				val = -0.078125 + t * (val + 0.078125);
			} else if (y < -40) {
				double t = (y + 64.0) / 24.0;
				val = 0.1171875 + t * (val - 0.1171875);
			}
			return val;
		}
	}

	private static final class CellChunkCache {
		long seed = Long.MIN_VALUE;
		int baseCellX = Integer.MIN_VALUE;
		int baseCellZ = Integer.MIN_VALUE;
		boolean valid = false;
		// 5 * 41 * 5 = 1025 doubles per aligned 16x16 chunk
		final double[] corners = new double[5 * CELL_Y_COUNT * 5];

		void ensure(Sampler sampler, long seed, int baseCellX, int baseCellZ) {
			if (this.valid && this.seed == seed && this.baseCellX == baseCellX && this.baseCellZ == baseCellZ) {
				return;
			}
			this.valid = true;
			this.seed = seed;
			this.baseCellX = baseCellX;
			this.baseCellZ = baseCellZ;
			for (int lx = 0; lx < 5; lx++) {
				int wx = (baseCellX + lx) * CELL_WIDTH;
				for (int lz = 0; lz < 5; lz++) {
					int wz = (baseCellZ + lz) * CELL_WIDTH;
					int baseIdx = (lx * 5 + lz) * CELL_Y_COUNT;
					for (int cy = 0; cy < CELL_Y_COUNT; cy++) {
						int wy = MIN_CELL_Y + cy * CELL_HEIGHT;
						corners[baseIdx + cy] = sampler.computeCorner(wx, wy, wz);
					}
				}
			}
		}

		double get(int lx, int cy, int lz) {
			return corners[(lx * 5 + lz) * CELL_Y_COUNT + cy];
		}
	}

	private static final class LegacyImprovedNoise {
		private final double xo;
		private final double yo;
		private final double zo;
		private final byte[] p = new byte[256];

		LegacyImprovedNoise(SplitMix rng) {
			this.xo = rng.nextDouble() * 256.0;
			this.yo = rng.nextDouble() * 256.0;
			this.zo = rng.nextDouble() * 256.0;
			for (int i = 0; i < 256; i++) {
				p[i] = (byte) i;
			}
			for (int i = 0; i < 256; i++) {
				int j = rng.nextInt(256 - i);
				byte tmp = p[i];
				p[i] = p[i + j];
				p[i + j] = tmp;
			}
		}

		double noise(double x, double y, double z, double yScale, double yMax) {
			double x2 = x + xo;
			double y2 = y + yo;
			double z2 = z + zo;
			int i = legacyFloor(x2);
			int j = legacyFloor(y2);
			int k = legacyFloor(z2);
			double d = x2 - i;
			double e = y2 - j;
			double f = z2 - k;
			double g;
			if (yScale != 0.0) {
				double m = (yMax >= 0.0 && yMax < e) ? yMax : e;
				g = Math.floor(m / yScale + 1.0E-7) * yScale;
			} else {
				g = 0.0;
			}
			return sampleAndLerp(i, j, k, d, e - g, f, e);
		}

		private int perm(int index) {
			return p[index & 255] & 255;
		}

		private double sampleAndLerp(int x, int y, int z, double rx, double ry, double rz, double ryFade) {
			int px0 = perm(x);
			int px1 = perm(x + 1);
			int pxy00 = perm(px0 + y);
			int pxy01 = perm(px0 + y + 1);
			int pxy10 = perm(px1 + y);
			int pxy11 = perm(px1 + y + 1);

			double g000 = gradDot(perm(pxy00 + z), rx, ry, rz);
			double g100 = gradDot(perm(pxy10 + z), rx - 1.0, ry, rz);
			double g010 = gradDot(perm(pxy01 + z), rx, ry - 1.0, rz);
			double g110 = gradDot(perm(pxy11 + z), rx - 1.0, ry - 1.0, rz);
			double g001 = gradDot(perm(pxy00 + z + 1), rx, ry, rz - 1.0);
			double g101 = gradDot(perm(pxy10 + z + 1), rx - 1.0, ry, rz - 1.0);
			double g011 = gradDot(perm(pxy01 + z + 1), rx, ry - 1.0, rz - 1.0);
			double g111 = gradDot(perm(pxy11 + z + 1), rx - 1.0, ry - 1.0, rz - 1.0);

			double u = fade(rx);
			double v = fade(ryFade);
			double w = fade(rz);

			double nx00 = lerp(u, g000, g100);
			double nx10 = lerp(u, g010, g110);
			double nx01 = lerp(u, g001, g101);
			double nx11 = lerp(u, g011, g111);

			double nxy0 = lerp(v, nx00, nx10);
			double nxy1 = lerp(v, nx01, nx11);
			return lerp(w, nxy0, nxy1);
		}

		private static double gradDot(int hash, double x, double y, double z) {
			int h = hash & 15;
			double u = h < 8 ? x : y;
			double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
			return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
		}
	}

	private static final class SplitMix {
		private long state;

		SplitMix(long seed) {
			this.state = seed;
		}

		long nextLong() {
			long z = (state += 0x9E3779B97F4A7C15L);
			z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
			z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
			return z ^ (z >>> 31);
		}

		double nextDouble() {
			return (nextLong() >>> 11) * 0x1.0p-53;
		}

		int nextInt(int bound) {
			return (int) Math.floorMod(nextLong(), bound);
		}
	}
}
