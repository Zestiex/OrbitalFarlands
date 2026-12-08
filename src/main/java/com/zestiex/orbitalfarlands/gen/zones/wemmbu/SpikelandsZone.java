package com.zestiex.orbitalfarlands.gen.zones.wemmbu;

import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.gen.FarLandsNoise;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * +X #5 (4800-6000): Jagged ice/snow Spikelands built from ridged multifractal noise.
 */
public class SpikelandsZone extends FarLandsZone {
	private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
	private static final BlockState PACKED_ICE = Blocks.PACKED_ICE.defaultBlockState();
	private static final BlockState BLUE_ICE = Blocks.BLUE_ICE.defaultBlockState();

	public SpikelandsZone() {
		super("spikelands", "The Spikelands", false, false, 4800, 6000);
	}

	private static int spikeHeight(int worldX, int worldZ, long worldSeed) {
		double ridge = FarLandsNoise.ridged2D(worldX * 0.025, worldZ * 0.025, worldSeed ^ 0x501L, 3);
		double base = FarLandsNoise.fbm2D(worldX * 0.015, worldZ * 0.015, worldSeed ^ 0x509L, 2, 2.0, 0.5);
		return 72 + (int) Math.round(base * 22.0 + ridge * 175.0);
	}

	@Override
	public BlockState getBlockState(int worldX, int y, int worldZ, int depth, int localDepth, int zoneLength, long worldSeed) {
		if (y <= -64) {
			return BEDROCK;
		}
		int top = spikeHeight(worldX, worldZ, worldSeed);
		if (y > top) {
			return AIR;
		}
		if (y >= 175) {
			return (y & 3) == 0 ? BLUE_ICE : SNOW_BLOCK;
		}
		if (y >= 115) {
			return PACKED_ICE;
		}
		if (y >= top - 4 && y >= 64) {
			return SNOW_BLOCK;
		}
		return y < 0 ? DEEPSLATE : STONE;
	}

	@Override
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
		int top = Math.min(maxY, spikeHeight(worldX, worldZ, worldSeed));
		if (top < minY) {
			return;
		}
		setSectionBlock(chunk, lx, minY, lz, BEDROCK);
		fillSolidRange(chunk, lx, lz, minY + 1, Math.min(-1, top), DEEPSLATE);

		int stoneEnd = Math.min(Math.min(114, top), Math.max(63, top - 5));
		fillSolidRange(chunk, lx, lz, Math.max(0, minY + 1), stoneEnd, STONE);
		fillSolidRange(chunk, lx, lz, Math.max(Math.max(64, top - 4), minY + 1), Math.min(114, top), SNOW_BLOCK);
		fillSolidRange(chunk, lx, lz, Math.max(115, minY + 1), Math.min(174, top), PACKED_ICE);

		int iceTopStart = Math.max(175, minY + 1);
		if (iceTopStart <= top) {
			int sectionsCount = chunk.getSectionsCount();
			int y = iceTopStart;
			while (y <= top) {
				int sectionEnd = Math.min(top, y | 15);
				int secIdx = chunk.getSectionIndex(y);
				if (secIdx >= 0 && secIdx < sectionsCount) {
					LevelChunkSection section = chunk.getSection(secIdx);
					for (int cy = y; cy <= sectionEnd; cy++) {
						section.setBlockState(lx, cy & 15, lz, (cy & 3) == 0 ? BLUE_ICE : SNOW_BLOCK, false);
					}
				}
				y = sectionEnd + 1;
			}
		}
	}
}
