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

		double n00 = hashSigned(seed, x0, 0, z0);
		double n10 = hashSigned(seed, x0 + 1, 0, z0);
		double n01 = hashSigned(seed, x0, 0, z0 + 1);
		double n11 = hashSigned(seed, x0 + 1, 0, z0 + 1);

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
		return Math.sin(Math.hypot(x - cx, z - cz) * 0.15);
	}
}
