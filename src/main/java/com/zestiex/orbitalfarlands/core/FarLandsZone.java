package com.zestiex.orbitalfarlands.core;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Base class for all Far Lands progression zones.
 *
 * <p>Zones determine block states per column during terrain generation and may optionally
 * decorate chunks with vanilla-compatible custom trees, structures, and anomalies.
 */
public abstract class FarLandsZone {
	protected static final BlockState AIR = Blocks.AIR.defaultBlockState();
	protected static final BlockState STONE = Blocks.STONE.defaultBlockState();
	protected static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
	protected static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
	protected static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
	protected static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();

	private final String id;
	private final String displayName;
	private final boolean allowsFireworks;
	private final boolean voidZone;
	private final int baseStartDepth;
	private final int baseEndDepth;

	protected FarLandsZone(
			String id,
			String displayName,
			boolean allowsFireworks,
			boolean voidZone,
			int baseStartDepth,
			int baseEndDepth
	) {
		this.id = id;
		this.displayName = displayName;
		this.allowsFireworks = allowsFireworks;
		this.voidZone = voidZone;
		this.baseStartDepth = baseStartDepth;
		this.baseEndDepth = baseEndDepth;
	}

	public String id() {
		return id;
	}

	public String displayName() {
		return displayName;
	}

	public boolean allowsFireworks() {
		return allowsFireworks;
	}

	public boolean isVoidZone() {
		return voidZone;
	}

	public int baseStartDepth() {
		return baseStartDepth;
	}

	public int baseEndDepth() {
		return baseEndDepth;
	}

	/**
	 * Computes the terrain block state at the given world coordinate.
	 */
	public abstract BlockState getBlockState(
			int worldX,
			int y,
			int worldZ,
			int depth,
			int localDepth,
			int zoneLength,
			long worldSeed
	);

	/**
	 * Fills a single 1x1 vertical column in {@code chunk}. Subclasses with 2D heightmaps can
	 * override this to evaluate 2D noise once per column instead of once per block.
	 */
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
		for (int y = minY; y <= maxY; y++) {
			BlockState state = getBlockState(worldX, y, worldZ, depth, localDepth, zoneLength, worldSeed);
			if (!state.isAir()) {
				setSectionBlock(chunk, lx, y, lz, state);
			}
		}
	}

	/**
	 * Optional per-chunk decoration phase (trees, flowers, bridges, mineshafts, structures).
	 * Called instead of vanilla {@code applyBiomeDecoration}.
	 */
	public void decorateChunk(
			WorldGenLevel level,
			ChunkAccess chunk,
			ZoneRegistry.ZoneLookup centerLookup,
			RandomSource random,
			long worldSeed
	) {
		// Default: no extra decoration
	}

	/**
	 * Writes a block directly into a {@link LevelChunkSection} without triggering neighbor updates.
	 */
	protected static void setSectionBlock(ChunkAccess chunk, int lx, int y, int lz, BlockState state) {
		int sectionIndex = chunk.getSectionIndex(y);
		if (sectionIndex < 0 || sectionIndex >= chunk.getSectionsCount()) {
			return;
		}
		LevelChunkSection section = chunk.getSection(sectionIndex);
		section.setBlockState(lx, y & 15, lz, state, false);
	}

	/**
	 * Standard stone/deepslate/bedrock fill helper for solid underground layers.
	 */
	protected static BlockState undergroundStone(int y, int minY) {
		if (y <= minY) {
			return BEDROCK;
		}
		return y < 0 ? DEEPSLATE : STONE;
	}

	/**
	 * Deterministic surface-following column filler for heightmap-based zones.
	 */
	protected static void fillHeightColumn(
			ChunkAccess chunk,
			int lx,
			int lz,
			int minY,
			int maxY,
			int surfaceY,
			BlockState topBlock,
			BlockState subBlock
	) {
		int clampedTop = Math.min(surfaceY, maxY);
		if (clampedTop < minY) {
			return;
		}
		for (int y = minY; y <= clampedTop; y++) {
			BlockState state;
			if (y == minY) {
				state = BEDROCK;
			} else if (y == clampedTop) {
				state = topBlock;
			} else if (y >= clampedTop - 3) {
				state = subBlock;
			} else if (y < 0) {
				state = DEEPSLATE;
			} else {
				state = STONE;
			}
			setSectionBlock(chunk, lx, y, lz, state);
		}
	}
}
