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
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

	private static volatile Map<Axis, List<ZoneEntry>> tracks = new EnumMap<>(Axis.class);

	static {
		rebuild();
	}

	private ZoneRegistry() {
	}

	public static synchronized void rebuild() {
		FarLandsConfig cfg = ConfigManager.get();
		Map<Axis, List<ZoneEntry>> next = new EnumMap<>(Axis.class);
		for (Axis axis : Axis.values()) {
			String preset = cfg.axisAssignments != null
					? cfg.axisAssignments.getOrDefault(axis.name(), defaultPreset(axis))
					: defaultPreset(axis);
			next.put(axis, Collections.unmodifiableList(buildTrack(preset, cfg)));
		}
		tracks = next;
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

		List<ZoneEntry> list = tracks.get(axis);
		if (list == null || list.isEmpty()) {
			return null;
		}
		for (ZoneEntry entry : list) {
			if (depth >= entry.startDepth() && depth < entry.endDepth()) {
				return new ZoneLookup(axis, entry.zone(), depth, depth - entry.startDepth(), entry.startDepth(), entry.endDepth());
			}
		}
		ZoneEntry last = list.get(list.size() - 1);
		return new ZoneLookup(axis, last.zone(), depth, Math.max(0, depth - last.startDepth()), last.startDepth(), last.endDepth());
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
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled) {
			return false;
		}
		int dStart = cfg.farLandsStartDistance;
		int maxAbsX = Math.max(Math.abs(chunkPos.getMinBlockX()), Math.abs(chunkPos.getMaxBlockX()));
		int maxAbsZ = Math.max(Math.abs(chunkPos.getMinBlockZ()), Math.abs(chunkPos.getMaxBlockZ()));
		return maxAbsX >= dStart || maxAbsZ >= dStart;
	}

	public static List<ZoneEntry> getZonesForAxis(Axis axis) {
		return tracks.getOrDefault(axis, List.of());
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
}
