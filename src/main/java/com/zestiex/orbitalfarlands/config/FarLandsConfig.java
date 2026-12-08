package com.zestiex.orbitalfarlands.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Configuration POJO persisted to {@code config/orbital_farlands.json}.
 */
public class FarLandsConfig {
	public static final int DEFAULT_START_DISTANCE = 12_550_821;

	public boolean enabled = true;
	public int farLandsStartDistance = DEFAULT_START_DISTANCE;
	public double zoneLengthMultiplier = 1.0;
	public boolean suppressVanillaStructures = true;
	public boolean enableFastRavagers = true;
	public boolean enableTinyArmadillos = true;
	public boolean enablePitchBlackDarkness = true;
	public boolean disableFireworksInDeepZones = true;
	public Map<String, String> axisAssignments = defaultAxisAssignments();

	public static Map<String, String> defaultAxisAssignments() {
		Map<String, String> map = new LinkedHashMap<>();
		map.put("POS_X", "WEMMBU");
		map.put("POS_Z", "SPOKE");
		map.put("NEG_X", "WEST_MUSHROOM");
		map.put("NEG_Z", "CLASSIC_ONLY");
		return map;
	}

	/**
	 * Clamps invalid numbers and restores missing axis assignment keys.
	 */
	public void sanitize() {
		if (farLandsStartDistance < 16) {
			farLandsStartDistance = 16;
		}
		if (!Double.isFinite(zoneLengthMultiplier) || zoneLengthMultiplier <= 0.0) {
			zoneLengthMultiplier = 1.0;
		}
		if (axisAssignments == null) {
			axisAssignments = defaultAxisAssignments();
		} else {
			for (Map.Entry<String, String> entry : defaultAxisAssignments().entrySet()) {
				axisAssignments.putIfAbsent(entry.getKey(), entry.getValue());
			}
		}
	}
}
