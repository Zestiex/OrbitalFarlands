package com.zestiex.orbitalfarlands.core;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.gen.zones.shared.ClassicFarLandsZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.DripstoneCanyonZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.FloweryPlainsZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.PitchBlackForestZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.RainbowForestZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.RedPlainsZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.SandRavagerZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.SculkNetherRiverZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.TinyArmadilloZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.WavyRingedZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.CherryBlossomZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.DesertMountainsZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.DeterioratingFarLandsZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.FractalGridZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.GiantMountainsZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.GravelLandsZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.MixedBiomeRepeatingZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.PureVoidZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.RepeatingPatternZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.SpikelandsZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.VoidGapZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.VoidSplicedZone;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.WeirdTreeRavineZone;
import com.zestiex.orbitalfarlands.gen.zones.west.GiantMushroomFlowerZone;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Maps world coordinates {@code (x, z)} to the active {@link FarLandsZone} and depth
 * along the configured cardinal axes.
 */
public final class ZoneRegistry {
	public record ZoneEntry(FarLandsZone zone, int startDepth, int endDepth) {
		public int length() {
			return endDepth == Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(1, endDepth - startDepth);
		}
	}

	public record AxisZone(Axis axis, ZoneEntry entry) {
	}

	public record ZoneLookup(
			Axis axis,
			FarLandsZone zone,
			int depth,
			int localDepth,
			int zoneStartDepth,
			int zoneEndDepth
	) {
		public int zoneLength() {
			return zoneEndDepth == Integer.MAX_VALUE
					? Integer.MAX_VALUE
					: Math.max(1, zoneEndDepth - zoneStartDepth);
		}
	}

	public record UniformChunkZone(
			Axis axis,
			FarLandsZone zone,
			int startDepth,
			int endDepth,
			int zoneLength,
			int startDistance
	) {
	}

	private record TrackSnapshot(Map<Axis, List<ZoneEntry>> map, ZoneEntry[][] byOrdinal) {
	}

	private static final Axis[] CANONICAL_AXIS_ORDER = {Axis.POS_X, Axis.POS_Z, Axis.NEG_X, Axis.NEG_Z};

	private static final List<String> ALL_KNOWN_ZONE_IDS = List.of(
			"classic_farlands",
			"repeating_pattern",
			"void_spliced",
			"gravel_lands",
			"spikelands",
			"weird_tree_ravine",
			"cherry_blossom",
			"giant_mountains",
			"desert_mountains",
			"void_gap_farlands",
			"mixed_biome_repeating",
			"deteriorating_farlands",
			"fractal_grass_grid",
			"pure_void_end",
			"flowery_plains",
			"red_plains",
			"wavy_ringed",
			"pitch_black_forest",
			"dripstone_canyon",
			"rainbow_forest",
			"sand_ravager",
			"sculk_nether_river",
			"tiny_armadillo",
			"giant_mushroom_flower"
	);

	private static volatile TrackSnapshot snapshot;

	static {
		rebuild();
	}

	private ZoneRegistry() {
	}

	public static synchronized void rebuild() {
		FarLandsConfig cfg = ConfigManager.get();
		Map<Axis, List<ZoneEntry>> next = new EnumMap<>(Axis.class);
		Axis[] axes = Axis.values();
		ZoneEntry[][] byOrdinal = new ZoneEntry[axes.length][];
		for (Axis axis : axes) {
			String preset = cfg.axisAssignments != null
					? cfg.axisAssignments.getOrDefault(axis.name(), defaultPreset(axis))
					: defaultPreset(axis);
			List<ZoneEntry> built = Collections.unmodifiableList(buildTrack(preset, cfg));
			next.put(axis, built);
			byOrdinal[axis.ordinal()] = built.toArray(ZoneEntry[]::new);
		}
		snapshot = new TrackSnapshot(next, byOrdinal);
	}

	private static String defaultPreset(Axis axis) {
		return switch (axis) {
			case POS_X -> "WEMMBU";
			case POS_Z -> "SPOKE";
			case NEG_X -> "WEST_MUSHROOM";
			case NEG_Z -> "CLASSIC_ONLY";
		};
	}

	private static List<ZoneEntry> buildTrack(String preset, FarLandsConfig cfg) {
		String key = preset == null ? "CLASSIC_ONLY" : preset.trim().toUpperCase(Locale.ROOT);
		double mult = Math.max(0.01, cfg.zoneLengthMultiplier);
		List<FarLandsZone> zones = switch (key) {
			case "WEMMBU" -> List.of(
					new ClassicFarLandsZone(),
					new RepeatingPatternZone(),
					new VoidSplicedZone(),
					new GravelLandsZone(),
					new SpikelandsZone(),
					new WeirdTreeRavineZone(),
					new CherryBlossomZone(),
					new GiantMountainsZone(),
					new DesertMountainsZone(),
					new VoidGapZone(),
					new MixedBiomeRepeatingZone(),
					new DeterioratingFarLandsZone(),
					new FractalGridZone(),
					new PureVoidZone()
			);
			case "SPOKE" -> {
				List<FarLandsZone> list = new ArrayList<>();
				list.add(new ClassicFarLandsZone());
				list.add(new FloweryPlainsZone());
				list.add(new RedPlainsZone());
				list.add(new WavyRingedZone());
				list.add(new PitchBlackForestZone());
				list.add(new DripstoneCanyonZone());
				list.add(new RainbowForestZone());
				list.add(new SandRavagerZone());
				list.add(new SculkNetherRiverZone());
				if (cfg.enableTinyArmadillos) {
					list.add(new TinyArmadilloZone());
				}
				yield list;
			}
			case "WEST_MUSHROOM" -> List.of(
					new ClassicFarLandsZone(),
					new GiantMushroomFlowerZone()
			);
			default -> List.of(
					new ClassicFarLandsZone(0, Integer.MAX_VALUE)
			);
		};

		List<ZoneEntry> entries = new ArrayList<>(zones.size());
		for (int i = 0; i < zones.size(); i++) {
			FarLandsZone zone = zones.get(i);
			int scaledStart = (int) Math.round(zone.baseStartDepth() * mult);
			int scaledEnd = zone.baseEndDepth() == Integer.MAX_VALUE
					? Integer.MAX_VALUE
					: Math.max(scaledStart + 1, (int) Math.round(zone.baseEndDepth() * mult));
			// Ensure contiguous boundaries even when rounding
			if (i > 0) {
				scaledStart = entries.get(i - 1).endDepth();
				if (scaledEnd != Integer.MAX_VALUE && scaledEnd <= scaledStart) {
					scaledEnd = scaledStart + 1;
				}
			}
			entries.add(new ZoneEntry(zone, scaledStart, scaledEnd));
		}
		return entries;
	}

	/**
	 * Looks up the Far Lands zone at world coordinates {@code (worldX, worldZ)}, or returns
	 * {@code null} if inside the normal Overworld.
	 */
	public static ZoneLookup lookup(int worldX, int worldZ) {
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled) {
			return null;
		}
		int dStart = cfg.farLandsStartDistance;
		long absX = Math.abs((long) worldX);
		long absZ = Math.abs((long) worldZ);

		Axis axis;
		int depth;
		if (absX >= dStart && absX >= absZ) {
			axis = worldX > 0 ? Axis.POS_X : Axis.NEG_X;
			depth = (int) Math.min(Integer.MAX_VALUE, absX - dStart);
		} else if (absZ >= dStart) {
			axis = worldZ > 0 ? Axis.POS_Z : Axis.NEG_Z;
			depth = (int) Math.min(Integer.MAX_VALUE, absZ - dStart);
		} else {
			return null;
		}

		ZoneEntry[] entries = snapshot.byOrdinal()[axis.ordinal()];
		ZoneEntry entry = findEntry(entries, depth);
		if (entry == null) {
			return null;
		}
		return new ZoneLookup(axis, entry.zone(), depth, Math.max(0, depth - entry.startDepth()), entry.startDepth(), entry.endDepth());
	}

	private static ZoneEntry findEntry(ZoneEntry[] entries, int depth) {
		int len = entries.length;
		if (len == 0) {
			return null;
		}
		if (len == 1) {
			return entries[0];
		}
		int lo = 0;
		int hi = len - 1;
		while (lo <= hi) {
			int mid = (lo + hi) >>> 1;
			ZoneEntry e = entries[mid];
			if (depth < e.startDepth()) {
				hi = mid - 1;
			} else if (depth >= e.endDepth()) {
				lo = mid + 1;
			} else {
				return e;
			}
		}
		return entries[len - 1];
	}

	/**
	 * Fast-path check for whether every column in {@code chunkPos} belongs to the same
	 * cardinal axis and {@link FarLandsZone}. Returns {@code null} for straddling chunks.
	 */
	public static UniformChunkZone lookupUniformChunk(ChunkPos chunkPos) {
		return lookupUniformChunk(chunkPos, ConfigManager.get());
	}

	public static UniformChunkZone lookupUniformChunk(ChunkPos chunkPos, FarLandsConfig cfg) {
		if (!cfg.enabled || cfg.farLandsStartDistance < 1) {
			return null;
		}
		int dStart = cfg.farLandsStartDistance;
		int minX = chunkPos.getMinBlockX();
		int maxX = chunkPos.getMaxBlockX();
		int minZ = chunkPos.getMinBlockZ();
		int maxZ = chunkPos.getMaxBlockZ();
		long maxAbsX = Math.max(Math.abs((long) minX), Math.abs((long) maxX));
		long maxAbsZ = Math.max(Math.abs((long) minZ), Math.abs((long) maxZ));

		Axis axis;
		long minDepth;
		long maxDepth;
		if (minX >= dStart && minX >= maxAbsZ) {
			axis = Axis.POS_X;
			minDepth = (long) minX - dStart;
			maxDepth = (long) maxX - dStart;
		} else if (maxX <= -dStart && -(long) maxX >= maxAbsZ) {
			axis = Axis.NEG_X;
			minDepth = -(long) maxX - dStart;
			maxDepth = -(long) minX - dStart;
		} else if (minZ >= dStart && minZ > maxAbsX) {
			axis = Axis.POS_Z;
			minDepth = (long) minZ - dStart;
			maxDepth = (long) maxZ - dStart;
		} else if (maxZ <= -dStart && -(long) maxZ > maxAbsX) {
			axis = Axis.NEG_Z;
			minDepth = -(long) maxZ - dStart;
			maxDepth = -(long) minZ - dStart;
		} else {
			return null;
		}

		ZoneEntry[] entries = snapshot.byOrdinal()[axis.ordinal()];
		ZoneEntry entry = findEntry(entries, (int) Math.min(Integer.MAX_VALUE, minDepth));
		if (entry == null) {
			return null;
		}
		boolean uniform = maxDepth < entry.endDepth() || entry == entries[entries.length - 1];
		if (!uniform) {
			return null;
		}
		return new UniformChunkZone(axis, entry.zone(), entry.startDepth(), entry.endDepth(), entry.length(), dStart);
	}

	/**
	 * Convenience method returning only the active {@link FarLandsZone}, or {@code null}.
	 */
	public static FarLandsZone getZone(int worldX, int worldZ) {
		ZoneLookup lookup = lookup(worldX, worldZ);
		return lookup == null ? null : lookup.zone();
	}

	/**
	 * Returns true if any block inside {@code chunkPos} crosses the Far Lands boundary.
	 */
	public static boolean isFarLandsChunk(ChunkPos chunkPos) {
		return isFarLandsChunk(chunkPos, ConfigManager.get());
	}

	public static boolean isFarLandsChunk(ChunkPos chunkPos, FarLandsConfig cfg) {
		if (!cfg.enabled) {
			return false;
		}
		int dStart = cfg.farLandsStartDistance;
		int maxAbsX = Math.max(Math.abs(chunkPos.getMinBlockX()), Math.abs(chunkPos.getMaxBlockX()));
		int maxAbsZ = Math.max(Math.abs(chunkPos.getMinBlockZ()), Math.abs(chunkPos.getMaxBlockZ()));
		return maxAbsX >= dStart || maxAbsZ >= dStart;
	}

	public static List<ZoneEntry> getZonesForAxis(Axis axis) {
		return snapshot.map().getOrDefault(axis, List.of());
	}

	public static ZoneEntry findZone(Axis axis, String zoneId) {
		if (axis == null || zoneId == null) {
			return null;
		}
		for (ZoneEntry entry : getZonesForAxis(axis)) {
			if (entry.zone().id().equalsIgnoreCase(zoneId)) {
				return entry;
			}
		}
		return null;
	}

	public static List<String> allKnownZoneIds() {
		return ALL_KNOWN_ZONE_IDS;
	}

	public static AxisZone findZoneAnyAxis(String zoneId) {
		if (zoneId == null) {
			return null;
		}
		for (Axis axis : CANONICAL_AXIS_ORDER) {
			ZoneEntry entry = findZone(axis, zoneId);
			if (entry != null) {
				return new AxisZone(axis, entry);
			}
		}
		return null;
	}

	public static List<AxisZone> getUniqueActiveZones() {
		List<AxisZone> result = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (Axis axis : CANONICAL_AXIS_ORDER) {
			for (ZoneEntry entry : getZonesForAxis(axis)) {
				String key = entry.zone().id().toLowerCase(Locale.ROOT);
				if (seen.add(key)) {
					result.add(new AxisZone(axis, entry));
				}
			}
		}
		return Collections.unmodifiableList(result);
	}

	public static AxisZone getAdjacentZone(int worldX, int worldZ, int step) {
		List<AxisZone> tour = getUniqueActiveZones();
		if (tour.isEmpty()) {
			return null;
		}
		ZoneLookup current = lookup(worldX, worldZ);
		if (current == null) {
			return step >= 0 ? tour.get(0) : tour.get(tour.size() - 1);
		}
		int tourIdx = -1;
		for (int i = 0; i < tour.size(); i++) {
			if (tour.get(i).entry().zone().id().equalsIgnoreCase(current.zone().id())) {
				tourIdx = i;
				break;
			}
		}
		if (tourIdx < 0) {
			return step >= 0 ? tour.get(0) : tour.get(tour.size() - 1);
		}
		if (step > 0 && current.axis() != tour.get(tourIdx).axis()) {
			List<ZoneEntry> axisZones = getZonesForAxis(current.axis());
			for (int i = 0; i < axisZones.size() - 1; i++) {
				if (axisZones.get(i).zone().id().equalsIgnoreCase(current.zone().id())) {
					return new AxisZone(current.axis(), axisZones.get(i + 1));
				}
			}
		}
		return tour.get(Math.floorMod(tourIdx + step, tour.size()));
	}
}
