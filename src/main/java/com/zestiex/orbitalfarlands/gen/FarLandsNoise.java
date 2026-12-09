package com.zestiex.orbitalfarlands.gen;

/**
 * Deterministic, thread-safe noise utilities including a Beta 1.7.3 32-bit signed
 * integer coordinate overflow emulator for Classic Far Lands terrain.
 */
public final class FarLandsNoise {
	private static final double BETA_SCALE = 171.103;

	private FarLandsNoise() {
	}

	public static long hash(long seed, int x, int y, int z) {
		long h = seed * 0x9E3779B97F4A7C15L;
		h ^= (long) x * 0xBF58476D1CE4E5B9L;
		h = Long.rotateLeft(h, 27);
		h ^= (long) y * 0x94D049BB133111EBL;
		h = Long.rotateLeft(h, 31);
		h ^= (long) z * 0xD6E8FEB86659FD93L;
		h ^= h >>> 30;
		h *= 0xBF58476D1CE4E5B9L;
		h ^= h >>> 27;
		h *= 0x94D049BB133111EBL;
		h ^= h >>> 31;
		return h;
	}

	/**
	 * Deterministic pseudo-random double in {@code [0.0, 1.0)}.
	 */
	public static double hash01(long seed, int x, int y, int z) {
		long h = hash(seed, x, y, z) >>> 11;
		return h * 0x1.0p-53;
	}

	/**
	 * Deterministic pseudo-random double in {@code [-1.0, 1.0)}.
	 */
	public static double hashSigned(long seed, int x, int y, int z) {
		return hash01(seed, x, y, z) * 2.0 - 1.0;
	}

	private static double finishHashSigned(long h) {
		h ^= h >>> 30;
		h *= 0xBF58476D1CE4E5B9L;
		h ^= h >>> 27;
		h *= 0x94D049BB133111EBL;
		h ^= h >>> 31;
		return (h >>> 11) * 0x1.0p-52 - 1.0;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
	}

	private static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	/**
	 * Smooth 2D value noise in {@code [-1.0, 1.0]}.
	 */
	public static double noise2D(double x, double z, long seed) {
		int x0 = (int) Math.floor(x);
		int z0 = (int) Math.floor(z);
		double fx = fade(x - x0);
		double fz = fade(z - z0);

		long seedMul = seed * 0x9E3779B97F4A7C15L;
		// y == 0: rotateLeft(rotateLeft(v, 27), 31) == rotateRight(v, 6)
		long bx0 = Long.rotateRight(seedMul ^ ((long) x0 * 0xBF58476D1CE4E5B9L), 6);
		long bx1 = Long.rotateRight(seedMul ^ ((long) (x0 + 1) * 0xBF58476D1CE4E5B9L), 6);
		long z0Mul = (long) z0 * 0xD6E8FEB86659FD93L;
		long z1Mul = (long) (z0 + 1) * 0xD6E8FEB86659FD93L;

		double n00 = finishHashSigned(bx0 ^ z0Mul);
		double n10 = finishHashSigned(bx1 ^ z0Mul);
		double n01 = finishHashSigned(bx0 ^ z1Mul);
		double n11 = finishHashSigned(bx1 ^ z1Mul);

		double nx0 = lerp(n00, n10, fx);
		double nx1 = lerp(n01, n11, fx);
		return lerp(nx0, nx1, fz);
	}

	/**
	 * Smooth 3D value noise in {@code [-1.0, 1.0]}.
	 */
	public static double noise3D(double x, double y, double z, long seed) {
		int x0 = (int) Math.floor(x);
		int y0 = (int) Math.floor(y);
		int z0 = (int) Math.floor(z);
		double fx = fade(x - x0);
		double fy = fade(y - y0);
		double fz = fade(z - z0);

		double n000 = hashSigned(seed, x0, y0, z0);
		double n100 = hashSigned(seed, x0 + 1, y0, z0);
		double n010 = hashSigned(seed, x0, y0 + 1, z0);
		double n110 = hashSigned(seed, x0 + 1, y0 + 1, z0);
		double n001 = hashSigned(seed, x0, y0, z0 + 1);
		double n101 = hashSigned(seed, x0 + 1, y0, z0 + 1);
		double n011 = hashSigned(seed, x0, y0 + 1, z0 + 1);
		double n111 = hashSigned(seed, x0 + 1, y0 + 1, z0 + 1);

		double nx00 = lerp(n000, n100, fx);
		double nx10 = lerp(n010, n110, fx);
		double nx01 = lerp(n001, n101, fx);
		double nx11 = lerp(n011, n111, fx);

		double nxy0 = lerp(nx00, nx10, fy);
		double nxy1 = lerp(nx01, nx11, fy);
		return lerp(nxy0, nxy1, fz);
	}

	public static double fbm2D(double x, double z, long seed, int octaves, double lacunarity, double gain) {
		double sum = 0.0;
		double amp = 1.0;
		double freq = 1.0;
		double norm = 0.0;
		for (int i = 0; i < octaves; i++) {
			sum += noise2D(x * freq, z * freq, seed + i * 1013L) * amp;
			norm += amp;
			amp *= gain;
			freq *= lacunarity;
		}
		return norm == 0.0 ? 0.0 : sum / norm;
	}

	public static double fbm3D(double x, double y, double z, long seed, int octaves, double lacunarity, double gain) {
		double sum = 0.0;
		double amp = 1.0;
		double freq = 1.0;
		double norm = 0.0;
		for (int i = 0; i < octaves; i++) {
			sum += noise3D(x * freq, y * freq, z * freq, seed + i * 1619L) * amp;
			norm += amp;
			amp *= gain;
			freq *= lacunarity;
		}
		return norm == 0.0 ? 0.0 : sum / norm;
	}

	/**
	 * Ridged multifractal helper: {@code (1.0 - |n|)^4}.
	 */
	public static double ridged2D(double x, double z, long seed, int octaves) {
		double sum = 0.0;
		double amp = 1.0;
		double freq = 1.0;
		double norm = 0.0;
		for (int i = 0; i < octaves; i++) {
			double n = noise2D(x * freq, z * freq, seed + i * 2749L);
			double ridge = 1.0 - Math.abs(n);
			double sharp = ridge * ridge * ridge * ridge;
			sum += sharp * amp;
			norm += amp;
			amp *= 0.5;
			freq *= 2.1;
		}
		return norm == 0.0 ? 0.0 : sum / norm;
	}

	/**
	 * Emulates the classic Beta 1.7.3 32-bit signed integer noise coordinate overflow
	 * ({@code (int)(coord * 171.103)} clamping/wrapping near {@link Integer#MAX_VALUE}),
	 * creating sheer vertical Far Lands walls up to Y=128..220 with stretched horizontal
	 * Swiss-cheese tunnels, overhangs, and stacked caves.
	 *
	 * @return positive density for solid terrain, negative for carved tunnels/sky
	 */
	public static double betaOverflowDensity(int worldX, int y, int worldZ, long seed) {
		// Simulate 32-bit signed integer overflow on scaled Far Lands coordinates
		int ox = overflowCoord(worldX, 0.03125);
		int oz = overflowCoord(worldZ, 0.03125);

		// Stretched horizontal bands typical of the Far Lands "Swiss-cheese" wall
		double bandA = noise3D(ox * 0.045, y * 0.075, oz * 0.045, seed ^ 0x41C64E6DL);
		double bandB = noise3D(ox * 0.095, y * 0.042, oz * 0.095, seed ^ 0x6C078965L);
		double macroWall = fbm2D(worldX * 0.014, worldZ * 0.014, seed ^ 0x12345678L, 3, 2.0, 0.5);

		// Wall height envelope varies cleanly between ~136 and ~218
		double topHeight = 168.0 + macroWall * 44.0;
		double verticalBias;
		if (y < 0) {
			verticalBias = 0.45 + (-y) * 0.01;
		} else if (y > topHeight) {
			verticalBias = -(y - topHeight) * 0.09;
		} else {
			verticalBias = 0.24 - (y / topHeight) * 0.14;
		}

		// Stacked horizontal tunnel carving
		double tunnelCarve = Math.abs(bandA * 0.65 + bandB * 0.35);
		double swissCheese = (tunnelCarve - 0.22) * 1.45;
		return verticalBias + swissCheese;
	}

	private static int overflowCoord(int coord, double freq) {
		double scaled = Math.abs((double) coord) * BETA_SCALE * freq;
		// Emulate Java's (int) double saturation & modulo wrap around Integer.MAX_VALUE
		int clamped = scaled >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) scaled;
		int jitter = (clamped & 0x3FFF) - 8192;
		return coord >= 0 ? jitter : -jitter;
	}

	/**
	 * Concentric ring wave helper for Wavy Ringed plains.
	 */
	public static double concentricRing(int x, int z, int cx, int cz) {
		double dx = x - cx;
		double dz = z - cz;
		return Math.sin(Math.sqrt(dx * dx + dz * dz) * 0.15);
	}

	public static long seaHash(long seed, long x, long z) {
		long v = seed ^ x * -7046029254386353131L ^ z * -4417276706812531889L;
		v = (v ^ v >>> 30) * -4658895280553007687L;
		v = (v ^ v >>> 27) * -7723592293110705685L;
		return v ^ v >>> 31;
	}

	public static double seaUnit(long hash) {
		return (hash >>> 11) * 0x1.0p-53;
	}

	public static double seaSmooth(double t) {
		double clamped = Math.max(0.0, Math.min(1.0, t));
		return clamped * clamped * clamped * (clamped * (clamped * 6.0 - 15.0) + 10.0);
	}

	public static double seaLerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	public static double seaNoise(long seed, double x, double z, double scale) {
		double sx = x / scale;
		double sz = z / scale;
		long ix = (long) Math.floor(sx);
		long iz = (long) Math.floor(sz);
		double tx = seaSmooth(sx - ix);
		double tz = seaSmooth(sz - iz);
		double a = seaLerp(seaUnit(seaHash(seed, ix, iz)), seaUnit(seaHash(seed, ix + 1L, iz)), tx);
		double b = seaLerp(seaUnit(seaHash(seed, ix, iz + 1L)), seaUnit(seaHash(seed, ix + 1L, iz + 1L)), tx);
		return seaLerp(a, b, tz) * 2.0 - 1.0;
	}

	public static double gradient2D(long seed, double x, double y) {
		long ix = (long) Math.floor(x);
		long iy = (long) Math.floor(y);
		double u = x - ix;
		double v = y - iy;
		double su = seaSmooth(u);
		double sv = seaSmooth(v);
		return 1.7 * seaLerp(
				seaLerp(gradDot2D(seed, ix, iy, u, v), gradDot2D(seed, ix + 1L, iy, u - 1.0, v), su),
				seaLerp(gradDot2D(seed, ix, iy + 1L, u, v - 1.0), gradDot2D(seed, ix + 1L, iy + 1L, u - 1.0, v - 1.0), su),
				sv
		);
	}

	private static double gradDot2D(long seed, long x, long y, double u, double v) {
		return switch ((int) (seaHash(seed, x, y) & 7L)) {
			case 0 -> u;
			case 1 -> -u;
			case 2 -> v;
			case 3 -> -v;
			case 4 -> (u + v) * 0.7071067811865476;
			case 5 -> (u - v) * 0.7071067811865476;
			case 6 -> (-u + v) * 0.7071067811865476;
			default -> (-u - v) * 0.7071067811865476;
		};
	}

	public static int mirror(int n, int size) {
		int p = Math.floorMod(n, 2 * size);
		return p < size ? p : 2 * size - 1 - p;
	}

	public static long chunkHashPaper(int cx, int cz) {
		long h = cx * 2654435761L ^ cz * 2246822519L;
		h ^= h >>> 17;
		h *= -4658895280553007687L;
		h ^= h >>> 31;
		h *= -7723592293110705685L;
		return h ^ (h >>> 33);
	}

	/**
	 * Vertical-column 3D value noise sampler at fixed {@code (x, z)}.
	 * Slides cached horizontal slices across consecutive {@code y} steps for bit-identical
	 * results to {@link #noise3D(double, double, double, long)} with far fewer hashes.
	 */
	public static final class ColumnNoise3D {
		private final double fx;
		private final double fz;
		private final double yScale;
		private final long baseX0;
		private final long baseX1;
		private final long z0Mul;
		private final long z1Mul;

		private int cachedY0 = Integer.MIN_VALUE + 2;
		private double nx00;
		private double nx01;
		private double nx10;
		private double nx11;

		public ColumnNoise3D(double x, double z, double yScale, long seed) {
			int x0 = (int) Math.floor(x);
			int z0 = (int) Math.floor(z);
			this.fx = fade(x - x0);
			this.fz = fade(z - z0);
			this.yScale = yScale;
			long seedMul = seed * 0x9E3779B97F4A7C15L;
			this.baseX0 = Long.rotateLeft(seedMul ^ ((long) x0 * 0xBF58476D1CE4E5B9L), 27);
			this.baseX1 = Long.rotateLeft(seedMul ^ ((long) (x0 + 1) * 0xBF58476D1CE4E5B9L), 27);
			this.z0Mul = (long) z0 * 0xD6E8FEB86659FD93L;
			this.z1Mul = (long) (z0 + 1) * 0xD6E8FEB86659FD93L;
		}

		public double sample(int y) {
			double sy = y * yScale;
			int y0 = (int) Math.floor(sy);
			if (y0 != cachedY0) {
				if (y0 == cachedY0 + 1) {
					nx00 = nx10;
					nx01 = nx11;
					evalSliceUpper(y0 + 1);
				} else if (y0 == cachedY0 - 1) {
					nx10 = nx00;
					nx11 = nx01;
					evalSliceLower(y0);
				} else {
					evalSliceLower(y0);
					evalSliceUpper(y0 + 1);
				}
				cachedY0 = y0;
			}
			double fy = fade(sy - y0);
			double nxy0 = lerp(nx00, nx10, fy);
			double nxy1 = lerp(nx01, nx11, fy);
			return lerp(nxy0, nxy1, fz);
		}

		private void evalSliceLower(int yInt) {
			long yMul = (long) yInt * 0x94D049BB133111EBL;
			long h0 = Long.rotateLeft(baseX0 ^ yMul, 31);
			long h1 = Long.rotateLeft(baseX1 ^ yMul, 31);
			nx00 = lerp(finishHashSigned(h0 ^ z0Mul), finishHashSigned(h1 ^ z0Mul), fx);
			nx01 = lerp(finishHashSigned(h0 ^ z1Mul), finishHashSigned(h1 ^ z1Mul), fx);
		}

		private void evalSliceUpper(int yInt) {
			long yMul = (long) yInt * 0x94D049BB133111EBL;
			long h0 = Long.rotateLeft(baseX0 ^ yMul, 31);
			long h1 = Long.rotateLeft(baseX1 ^ yMul, 31);
			nx10 = lerp(finishHashSigned(h0 ^ z0Mul), finishHashSigned(h1 ^ z0Mul), fx);
			nx11 = lerp(finishHashSigned(h0 ^ z1Mul), finishHashSigned(h1 ^ z1Mul), fx);
		}
	}

	/**
	 * Vertical-column Beta 1.7.3 overflow density evaluator at fixed {@code (worldX, worldZ)}.
	 * Precomputes 2D wall envelope and reuses {@link ColumnNoise3D} slices across {@code y}.
	 */
	public static final class BetaOverflowColumn {
		private final ColumnNoise3D bandA;
		private final ColumnNoise3D bandB;
		private final double topHeight;

		public BetaOverflowColumn(int worldX, int worldZ, long seed) {
			int ox = overflowCoord(worldX, 0.03125);
			int oz = overflowCoord(worldZ, 0.03125);
			this.bandA = new ColumnNoise3D(ox * 0.045, oz * 0.045, 0.075, seed ^ 0x41C64E6DL);
			this.bandB = new ColumnNoise3D(ox * 0.095, oz * 0.095, 0.042, seed ^ 0x6C078965L);
			double macroWall = fbm2D(worldX * 0.014, worldZ * 0.014, seed ^ 0x12345678L, 3, 2.0, 0.5);
			this.topHeight = 168.0 + macroWall * 44.0;
		}

		public double densityAt(int y) {
			double a = bandA.sample(y);
			double b = bandB.sample(y);

			double verticalBias;
			if (y < 0) {
				verticalBias = 0.45 + (-y) * 0.01;
			} else if (y > topHeight) {
				verticalBias = -(y - topHeight) * 0.09;
			} else {
				verticalBias = 0.24 - (y / topHeight) * 0.14;
			}

			double tunnelCarve = Math.abs(a * 0.65 + b * 0.35);
			double swissCheese = (tunnelCarve - 0.22) * 1.45;
			return verticalBias + swissCheese;
		}

		/**
		 * Upper bound on {@code y} above which {@link #densityAt(int)} is guaranteed {@code <= 0.0}.
		 */
		public int maxPossibleSolidY() {
			return (int) Math.floor(topHeight + 13.0);
		}

		/**
		 * Upper bound on negative {@code y} at or below which {@code densityAt(y) - penalty > 0.0}
		 * holds unconditionally for all columns.
		 */
		public static int guaranteedSolidYMax(double penalty) {
			if (penalty <= 0.0) {
				return -1;
			}
			double needed = (penalty - 0.131) * 100.0;
			return needed <= 0.0 ? -1 : -((int) Math.floor(needed) + 2);
		}
	}
}
