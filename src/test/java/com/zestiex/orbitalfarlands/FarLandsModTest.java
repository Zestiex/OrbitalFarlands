package com.zestiex.orbitalfarlands;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.Axis;
import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FarLandsModTest {
	@BeforeAll
	static void bootstrapMinecraft() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@BeforeEach
	void resetDefaultConfig() {
		ConfigManager.setForTesting(new FarLandsConfig());
	}

	@Test
	void configSaveLoadAndSanitize(@TempDir Path tempDir) {
		Path cfgFile = tempDir.resolve("orbital_farlands.json");
		FarLandsConfig loaded = ConfigManager.load(cfgFile);
		assertTrue(Files.exists(cfgFile));
		assertTrue(loaded.enabled);
		assertEquals(12_550_821, loaded.farLandsStartDistance);
		assertEquals(1.0, loaded.zoneLengthMultiplier);
		assertEquals("WEMMBU", loaded.axisAssignments.get("POS_X"));
		assertEquals("SPOKE", loaded.axisAssignments.get("POS_Z"));
		assertEquals("WEST_MUSHROOM", loaded.axisAssignments.get("NEG_X"));
		assertEquals("CLASSIC_ONLY", loaded.axisAssignments.get("NEG_Z"));

		loaded.farLandsStartDistance = -50;
		loaded.zoneLengthMultiplier = -2.0;
		loaded.sanitize();
		assertEquals(16, loaded.farLandsStartDistance);
		assertEquals(1.0, loaded.zoneLengthMultiplier);

		ConfigManager.updateAndSave(cfg -> {
			cfg.farLandsStartDistance = 2000;
			cfg.zoneLengthMultiplier = 0.25;
		});
		assertEquals(2000, ConfigManager.get().farLandsStartDistance);
		assertEquals(0.25, ConfigManager.get().zoneLengthMultiplier);

		FarLandsConfig reset = ConfigManager.reset();
		assertEquals(12_550_821, reset.farLandsStartDistance);
		assertEquals(1.0, reset.zoneLengthMultiplier);

		Path repoConfig = Path.of("config", "orbital_farlands.json");
		assertTrue(Files.exists(repoConfig));
		FarLandsConfig repoLoaded = ConfigManager.load(repoConfig);
		assertEquals(12_550_821, repoLoaded.farLandsStartDistance);
	}

	@Test
	void normalWorldAndBoundaryDetection() {
		assertNull(ZoneRegistry.lookup(0, 0));
		assertNull(ZoneRegistry.lookup(12_550_820, 12_550_820));
		assertNull(ZoneRegistry.lookup(-12_550_820, -12_550_820));
		assertFalse(ZoneRegistry.isFarLandsChunk(new ChunkPos(0, 0)));

		ZoneRegistry.ZoneLookup posXStart = ZoneRegistry.lookup(12_550_821, 0);
		assertNotNull(posXStart);
		assertEquals(Axis.POS_X, posXStart.axis());
		assertEquals("classic_farlands", posXStart.zone().id());
		assertEquals(0, posXStart.depth());
		assertTrue(ZoneRegistry.isFarLandsChunk(new ChunkPos(12_550_821 >> 4, 0)));
	}

	@Test
	void allAxisTracksMatchSpecification() {
		List<ZoneRegistry.ZoneEntry> posX = ZoneRegistry.getZonesForAxis(Axis.POS_X);
		assertEquals(14, posX.size());
		assertEquals("classic_farlands", posX.get(0).zone().id());
		assertTrue(posX.get(0).zone().allowsFireworks());
		assertEquals("repeating_pattern", posX.get(1).zone().id());
		assertFalse(posX.get(1).zone().allowsFireworks());
		assertEquals("pure_void_end", posX.get(13).zone().id());
		assertTrue(posX.get(13).zone().isVoidZone());

		List<ZoneRegistry.ZoneEntry> posZ = ZoneRegistry.getZonesForAxis(Axis.POS_Z);
		assertEquals(10, posZ.size());
		assertEquals("flowery_plains", posZ.get(1).zone().id());
		assertTrue(posZ.get(1).zone().allowsFireworks());
		assertEquals("sand_ravager", posZ.get(7).zone().id());
		assertFalse(posZ.get(7).zone().allowsFireworks());
		assertEquals("tiny_armadillo", posZ.get(9).zone().id());

		List<ZoneRegistry.ZoneEntry> negX = ZoneRegistry.getZonesForAxis(Axis.NEG_X);
		assertEquals(2, negX.size());
		assertEquals("giant_mushroom_flower", negX.get(1).zone().id());

		List<ZoneRegistry.ZoneEntry> negZ = ZoneRegistry.getZonesForAxis(Axis.NEG_Z);
		assertEquals(1, negZ.size());
		assertEquals("classic_farlands", negZ.get(0).zone().id());
	}

	@Test
	void zoneScalingAndLookupAccuracy() {
		FarLandsConfig cfg = new FarLandsConfig();
		cfg.farLandsStartDistance = 1000;
		cfg.zoneLengthMultiplier = 0.5;
		ConfigManager.setForTesting(cfg);

		ZoneRegistry.ZoneLookup l1 = ZoneRegistry.lookup(1600, 0);
		assertNotNull(l1);
		assertEquals("repeating_pattern", l1.zone().id());

		ZoneRegistry.ZoneLookup l2 = ZoneRegistry.lookup(0, 4800);
		assertNotNull(l2);
		assertEquals(Axis.POS_Z, l2.axis());
		assertEquals("rainbow_forest", l2.zone().id());

		ZoneRegistry.ZoneLookup l3 = ZoneRegistry.lookup(-2000, 100);
		assertNotNull(l3);
		assertEquals(Axis.NEG_X, l3.axis());
		assertEquals("giant_mushroom_flower", l3.zone().id());
	}

	@Test
	void noiseDeterminismAndBounds() {
		double a = FarLandsNoise.betaOverflowDensity(12_551_000, 90, 42, 12345L);
		double b = FarLandsNoise.betaOverflowDensity(12_551_000, 90, 42, 12345L);
		assertEquals(a, b);
		assertTrue(Double.isFinite(a));

		double ridge = FarLandsNoise.ridged2D(123.4, -567.8, 999L, 3);
		assertTrue(ridge >= 0.0 && ridge <= 1.0);
	}

	@Test
	void everyZoneGeneratesValidBlockStates() {
		int[] sampleYs = {-64, -1, 10, 62, 64, 90, 160, 250};
		for (Axis axis : Axis.values()) {
			for (ZoneRegistry.ZoneEntry entry : ZoneRegistry.getZonesForAxis(axis)) {
				FarLandsZone zone = entry.zone();
				for (int y : sampleYs) {
					BlockState state = zone.getBlockState(12_552_000, y, 5, entry.startDepth() + 10, 10, 1200, 42L);
					assertNotNull(state, "Null state in zone " + zone.id() + " at y=" + y);
				}
			}
		}

		// Verify Pure Void lone island at localDepth 0..2 and pure air after localDepth 10
		ZoneRegistry.ZoneEntry pureVoid = ZoneRegistry.findZone(Axis.POS_X, "pure_void_end");
		assertNotNull(pureVoid);
		assertEquals(Blocks.GRASS_BLOCK.defaultBlockState(), pureVoid.zone().getBlockState(12_566_422, 64, 0, 15601, 1, Integer.MAX_VALUE, 1L));
		assertEquals(Blocks.AIR.defaultBlockState(), pureVoid.zone().getBlockState(12_566_450, 64, 0, 15650, 50, Integer.MAX_VALUE, 1L));
	}

	@Test
	void columnNoiseAndBetaOverflowMatchPointEvaluation() {
		int[] xs = {0, 1, -1, 17, -43, 12_551_000, -12_553_210};
		int[] zs = {0, -17, 42, -999};
		double[] yScales = {0.075, 0.042, 0.09, 0.11};
		long[] seeds = {1L, 42L, 12345L};
		double[] penalties = {0.0, 0.14, 0.28};

		for (long seed : seeds) {
			for (int x : xs) {
				for (int z : zs) {
					for (double yScale : yScales) {
						double sx = x * 0.08;
						double sz = z * 0.08;
						FarLandsNoise.ColumnNoise3D asc = new FarLandsNoise.ColumnNoise3D(sx, sz, yScale, seed);
						for (int y = -64; y <= 319; y++) {
							double expected = FarLandsNoise.noise3D(sx, y * yScale, sz, seed);
							assertEquals(Double.doubleToLongBits(expected), Double.doubleToLongBits(asc.sample(y)),
									"Ascending ColumnNoise3D mismatch at y=" + y);
						}
						FarLandsNoise.ColumnNoise3D desc = new FarLandsNoise.ColumnNoise3D(sx, sz, yScale, seed);
						for (int y = 319; y >= -64; y--) {
							double expected = FarLandsNoise.noise3D(sx, y * yScale, sz, seed);
							assertEquals(Double.doubleToLongBits(expected), Double.doubleToLongBits(desc.sample(y)),
									"Descending ColumnNoise3D mismatch at y=" + y);
						}
					}

					FarLandsNoise.BetaOverflowColumn beta = new FarLandsNoise.BetaOverflowColumn(x, z, seed);
					int maxSolid = beta.maxPossibleSolidY();
					for (int y = 319; y >= -64; y--) {
						double expected = FarLandsNoise.betaOverflowDensity(x, y, z, seed);
						double actual = beta.densityAt(y);
						assertEquals(Double.doubleToLongBits(expected), Double.doubleToLongBits(actual),
								"BetaOverflowColumn mismatch at (" + x + "," + y + "," + z + ")");
						if (y > maxSolid) {
							assertTrue(actual <= 0.0, "Expected non-solid above maxPossibleSolidY at y=" + y);
						}
						for (double penalty : penalties) {
							if (y <= FarLandsNoise.BetaOverflowColumn.guaranteedSolidYMax(penalty)) {
								assertTrue(actual - penalty > 0.0,
										"Expected solid below guaranteedSolidYMax(" + penalty + ") at y=" + y);
							}
						}
					}
				}
			}
		}
	}

	@Test
	void uniformChunkLookupMatchesPerBlockLookup() {
		FarLandsConfig cfg = new FarLandsConfig();
		cfg.farLandsStartDistance = 1005;
		cfg.zoneLengthMultiplier = 0.5;
		ConfigManager.setForTesting(cfg);

		assertNull(ZoneRegistry.lookupUniformChunk(new ChunkPos(0, 0), cfg));
		assertNull(ZoneRegistry.lookupUniformChunk(new ChunkPos(1005 >> 4, 0), cfg)); // Overworld/FarLands boundary
		assertNull(ZoneRegistry.lookupUniformChunk(new ChunkPos(-1005 >> 4, 0), cfg));
		assertNull(ZoneRegistry.lookupUniformChunk(new ChunkPos(1605 >> 4, 0), cfg)); // Zone transition boundary
		assertNull(ZoneRegistry.lookupUniformChunk(new ChunkPos(100, 100), cfg)); // Diagonal |x| == |z| straddle

		ChunkPos[] uniformCandidates = {
				new ChunkPos(80, 0),
				new ChunkPos(120, 5),
				new ChunkPos(-80, 0),
				new ChunkPos(-120, -10),
				new ChunkPos(0, 80),
				new ChunkPos(10, 150),
				new ChunkPos(0, -80),
				new ChunkPos(-5, -200),
				new ChunkPos(1200, 3)
		};

		for (ChunkPos cp : uniformCandidates) {
			ZoneRegistry.UniformChunkZone uniform = ZoneRegistry.lookupUniformChunk(cp, cfg);
			assertNotNull(uniform, "Expected uniform chunk for " + cp);
			int baseX = cp.getMinBlockX();
			int baseZ = cp.getMinBlockZ();
			for (int lx = 0; lx < 16; lx++) {
				for (int lz = 0; lz < 16; lz++) {
					int wx = baseX + lx;
					int wz = baseZ + lz;
					ZoneRegistry.ZoneLookup perBlock = ZoneRegistry.lookup(wx, wz);
					assertNotNull(perBlock);
					assertEquals(uniform.axis(), perBlock.axis());
					assertSame(uniform.zone(), perBlock.zone());
					assertEquals(uniform.zoneLength(), perBlock.zoneLength());
					long coord = (uniform.axis() == Axis.POS_X || uniform.axis() == Axis.NEG_X) ? wx : wz;
					int expectedDepth = (int) Math.min(Integer.MAX_VALUE, Math.abs(coord) - uniform.startDistance());
					assertEquals(expectedDepth, perBlock.depth());
					assertEquals(Math.max(0, expectedDepth - uniform.startDepth()), perBlock.localDepth());
				}
			}
		}
	}
}
