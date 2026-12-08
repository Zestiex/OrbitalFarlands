package com.zestiex.orbitalfarlands.core;

import net.minecraft.core.BlockPos;

import java.util.Locale;

/**
 * Cardinal progression axes extending outward from the Far Lands boundary.
 */
public enum Axis {
	POS_X("pos_x", "+X", 1, 0),
	NEG_X("neg_x", "-X", -1, 0),
	POS_Z("pos_z", "+Z", 0, 1),
	NEG_Z("neg_z", "-Z", 0, -1);

	private final String id;
	private final String displayLabel;
	private final int dirX;
	private final int dirZ;

	Axis(String id, String displayLabel, int dirX, int dirZ) {
		this.id = id;
		this.displayLabel = displayLabel;
		this.dirX = dirX;
		this.dirZ = dirZ;
	}

	public String id() {
		return id;
	}

	public String displayLabel() {
		return displayLabel;
	}

	public int dirX() {
		return dirX;
	}

	public int dirZ() {
		return dirZ;
	}

	public boolean isXAxis() {
		return dirX != 0;
	}

	/**
	 * Converts a Far Lands start distance and depth along this axis into world block coordinates
	 * centered on the orthogonal axis (lateral coordinate = 0).
	 */
	public BlockPos toBlockPos(int startDistance, int depth, int y) {
		long dist = (long) startDistance + Math.max(0, depth);
		int x = (int) (dirX * dist);
		int z = (int) (dirZ * dist);
		return new BlockPos(x, y, z);
	}

	/**
	 * Returns the primary progression coordinate for a block along this axis.
	 */
	public int primaryCoord(int worldX, int worldZ) {
		return isXAxis() ? Math.abs(worldX) : Math.abs(worldZ);
	}

	/**
	 * Returns the lateral (perpendicular) coordinate for a block along this axis.
	 */
	public int lateralCoord(int worldX, int worldZ) {
		return isXAxis() ? worldZ : worldX;
	}

	public static Axis fromString(String raw) {
		if (raw == null) {
			return null;
		}
		String normalized = raw.trim().toLowerCase(Locale.ROOT);
		for (Axis axis : values()) {
			if (axis.id.equals(normalized)
					|| axis.name().equalsIgnoreCase(normalized)
					|| axis.displayLabel.equalsIgnoreCase(normalized)) {
				return axis;
			}
		}
		return switch (normalized) {
			case "x", "east" -> POS_X;
			case "west" -> NEG_X;
			case "z", "south" -> POS_Z;
			case "north" -> NEG_Z;
			default -> null;
		};
	}
}
