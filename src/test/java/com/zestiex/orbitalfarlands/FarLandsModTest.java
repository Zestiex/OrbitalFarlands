package com.zestiex.orbitalfarlands;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.zestiex.orbitalfarlands.commands.FarLandsCommand;
import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.Axis;
import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import com.zestiex.orbitalfarlands.gen.LegacyFarLandsNoise;
import net.fabricmc.api.ModInitializer;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.StreamSupport;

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

	@Test
	void supportsDedicatedServerAndSingleplayerMetadata() throws Exception {
		assertTrue(ModInitializer.class.isAssignableFrom(OrbitalFarlandsMod.class));

		JsonObject modJson = JsonParser.parseString(
				Files.readString(Path.of("src", "main", "resources", "fabric.mod.json"), StandardCharsets.UTF_8)
		).getAsJsonObject();
		assertEquals("*", modJson.get("environment").getAsString());

		JsonObject entrypoints = modJson.getAsJsonObject("entrypoints");
		assertFalse(entrypoints.has("server"), "fabric.mod.json should not restrict entrypoint to dedicated server");
		assertTrue(entrypoints.has("main"), "fabric.mod.json must declare a main entrypoint for server + singleplayer");
		JsonArray mainEntrypoints = entrypoints.getAsJsonArray("main");
		List<String> mainClasses = StreamSupport.stream(mainEntrypoints.spliterator(), false)
				.map(e -> e.getAsString())
				.toList();
		assertTrue(mainClasses.contains("com.zestiex.orbitalfarlands.OrbitalFarlandsMod"));

		JsonObject mixinsJson = JsonParser.parseString(
				Files.readString(Path.of("src", "main", "resources", "orbital_farlands.mixins.json"), StandardCharsets.UTF_8)
		).getAsJsonObject();
		assertFalse(mixinsJson.has("server"), "mixins should live under 'mixins' so singleplayer integrated server runs them");
		JsonArray mixins = mixinsJson.getAsJsonArray("mixins");
		List<String> mixinNames = StreamSupport.stream(mixins.spliterator(), false)
				.map(e -> e.getAsString())
				.toList();
		assertTrue(mixinNames.containsAll(List.of(
				"NoiseChunkGeneratorMixin",
				"ChunkGeneratorMixin",
				"FireworkRocketItemMixin",
				"FluidStateMixin"
		)));
	}

	@Test
	void everyFarLandsVariationHasTeleportAndLocateCommands() {
		CommandDispatcher<CommandSourceStack> defaultDispatcher = new CommandDispatcher<>();
		FarLandsCommand.registerCommands(defaultDispatcher);
		var expectedPermission = Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
		assertNotNull(defaultDispatcher.getRoot().getChild("farlands"));
		assertNotNull(defaultDispatcher.getRoot().getChild("fltp"));
		assertEquals(expectedPermission, defaultDispatcher.getRoot().getChild("farlands").getRequirement());
		assertEquals(expectedPermission, defaultDispatcher.getRoot().getChild("fltp").getRequirement());

		CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
		FarLandsCommand.registerCommands(dispatcher, source -> true);

		List<String> variationIds = ZoneRegistry.allKnownZoneIds();
		assertEquals(24, variationIds.size());

		for (String zoneId : variationIds) {
			assertNotNull(ZoneRegistry.findZoneAnyAxis(zoneId), "Missing active axis mapping for " + zoneId);
			assertParses(dispatcher, "farlands tp " + zoneId);
			assertParses(dispatcher, "fltp " + zoneId);
			assertParses(dispatcher, "farlands locate " + zoneId);
		}

		assertParses(dispatcher, "farlands tp classic_farlands neg_z");
		assertParses(dispatcher, "fltp classic_farlands pos_z");
		assertParses(dispatcher, "farlands tp pos_x spikelands");
		assertParses(dispatcher, "farlands tp east spikelands");
		assertParses(dispatcher, "fltp neg_x giant_mushroom_flower");
		assertParses(dispatcher, "farlands tp next");
		assertParses(dispatcher, "farlands tp prev");
		assertParses(dispatcher, "fltp next");
		assertParses(dispatcher, "fltp prev");
		assertParses(dispatcher, "farlands locate pos_z rainbow_forest");
	}

	private static void assertParses(CommandDispatcher<CommandSourceStack> dispatcher, String command) {
		ParseResults<CommandSourceStack> parsed = dispatcher.parse(command, null);
		assertTrue(parsed.getExceptions().isEmpty(), "Unexpected parse error for '" + command + "': " + parsed.getExceptions());
		assertNotNull(parsed.getContext().getCommand(), "Expected executable command node for '" + command + "'");
	}

	@Test
	void adjacentZoneTourCoversAllUniqueVariationsAndTeleportOffsetsStayInBounds() {
		FarLandsConfig cfg = new FarLandsConfig();
		ConfigManager.setForTesting(cfg);

		List<ZoneRegistry.AxisZone> uniqueZones = ZoneRegistry.getUniqueActiveZones();
		assertEquals(24, uniqueZones.size());

		int x = 0;
		int z = 0;
		Set<String> visited = new HashSet<>();
		for (int i = 0; i < uniqueZones.size(); i++) {
			ZoneRegistry.AxisZone next = ZoneRegistry.getAdjacentZone(x, z, 1);
			assertNotNull(next);
			if (i == 0) {
				assertEquals("classic_farlands", next.entry().zone().id());
				assertEquals(Axis.POS_X, next.axis());
			}
			assertEquals(uniqueZones.get(i).entry().zone().id(), next.entry().zone().id());
			assertTrue(visited.add(next.entry().zone().id()), "Duplicate zone in tour: " + next.entry().zone().id());
			var pos = next.axis().toBlockPos(
					cfg.farLandsStartDistance,
					next.entry().startDepth() + FarLandsCommand.computeTeleportOffset(next.entry()),
					72
			);
			x = pos.getX();
			z = pos.getZ();
		}
		assertEquals(24, visited.size());

		ZoneRegistry.AxisZone wrapped = ZoneRegistry.getAdjacentZone(x, z, 1);
		assertNotNull(wrapped);
		assertEquals("classic_farlands", wrapped.entry().zone().id());

		ZoneRegistry.AxisZone backwardFromOverworld = ZoneRegistry.getAdjacentZone(0, 0, -1);
		assertNotNull(backwardFromOverworld);
		assertEquals("giant_mushroom_flower", backwardFromOverworld.entry().zone().id());
		assertEquals(Axis.NEG_X, backwardFromOverworld.axis());

		ZoneRegistry.AxisZone nextFromPosZClassic = ZoneRegistry.getAdjacentZone(0, cfg.farLandsStartDistance + 10, 1);
		assertNotNull(nextFromPosZClassic);
		assertEquals("flowery_plains", nextFromPosZClassic.entry().zone().id());
		assertEquals(Axis.POS_Z, nextFromPosZClassic.axis());

		cfg.zoneLengthMultiplier = 0.01;
		ConfigManager.setForTesting(cfg);
		for (Axis axis : Axis.values()) {
			for (ZoneRegistry.ZoneEntry entry : ZoneRegistry.getZonesForAxis(axis)) {
				int offset = FarLandsCommand.computeTeleportOffset(entry);
				assertTrue(offset >= 0, "Negative teleport offset for " + entry.zone().id());
				if (entry.endDepth() != Integer.MAX_VALUE) {
					assertTrue(offset < entry.length(),
							"Teleport offset " + offset + " exceeds scaled length " + entry.length() + " for " + entry.zone().id());
				}
			}
		}
	}

	@Test
	void legacyFarLandsOverflowAndStructure() {
		long seed = 42L;
		int[][] coords = {
				{12_550_821, 0, 0},
				{12_551_321, 17, 500},
				{12_551_000, 12_551_000, 179},
				{-12_551_000, -42, 179},
				{1000, 5, 0}
		};
		for (int[] c : coords) {
			int vx = LegacyFarLandsNoise.virtualX(c[0], c[1], c[2]);
			int vz = LegacyFarLandsNoise.virtualZ(c[0], c[1], c[2]);
			double[] col = new double[320];
			LegacyFarLandsNoise.sampleColumn(vx, vz, seed, col);
			for (int y = -64; y < 256; y++) {
				double point = LegacyFarLandsNoise.sampleInterpolated(vx, y, vz, seed);
				assertTrue(Double.isFinite(point), "Non-finite density at y=" + y);
				assertEquals(Double.doubleToLongBits(point), Double.doubleToLongBits(col[y + 64]),
						"sampleColumn mismatch at y=" + y);
			}
			assertTrue(LegacyFarLandsNoise.sampleInterpolated(vx, 256, vz, seed) <= 0.0);
			assertTrue(LegacyFarLandsNoise.sampleInterpolated(vx, -60, vz, seed) > 0.0);
		}

		// Verify ClassicFarLandsZone forms high sheer walls with tunnels and bedrock floor
		FarLandsZone classic = ZoneRegistry.findZone(Axis.POS_X, "classic_farlands").zone();
		boolean foundHighSolid = false;
		boolean foundTunnelAir = false;
		for (int z = -128; z <= 128; z += 4) {
			assertEquals(Blocks.BEDROCK.defaultBlockState(), classic.getBlockState(12_550_900, -64, z, 79, 79, 1200, seed));
			assertEquals(Blocks.AIR.defaultBlockState(), classic.getBlockState(12_550_900, 256, z, 79, 79, 1200, seed));
			if (!classic.getBlockState(12_550_900, 190, z, 79, 79, 1200, seed).isAir()) {
				foundHighSolid = true;
			}
			if (classic.getBlockState(12_550_900, 120, z, 79, 79, 1200, seed).isAir()) {
				foundTunnelAir = true;
			}
		}
		assertTrue(foundHighSolid, "Expected sheer Far Lands wall above Y=180");
		assertTrue(foundTunnelAir, "Expected Swiss-cheese tunnel voids inside Far Lands wall");
	}
}
