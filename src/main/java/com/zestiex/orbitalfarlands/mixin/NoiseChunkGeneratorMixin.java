package com.zestiex.orbitalfarlands.mixin;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.Axis;
import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Intercepts {@link NoiseBasedChunkGenerator#buildTerrain} for Overworld chunks crossing the
 * Far Lands threshold and delegates column generation directly to {@link ZoneRegistry}.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseChunkGeneratorMixin {
	private static final Set<Heightmap.Types> PRIME_HEIGHTMAPS = Set.of(
			Heightmap.Types.OCEAN_FLOOR_WG,
			Heightmap.Types.WORLD_SURFACE_WG,
			Heightmap.Types.MOTION_BLOCKING,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
	);

	@Inject(method = "buildTerrain", at = @At("HEAD"), cancellable = true)
	private void orbitalFarlands$buildFarLandsTerrain(
			ChunkAccess chunk,
			Blender blender,
			RandomState randomState,
			StructureManager structureManager,
			BiomeManager biomeManager,
			WorldGenRegion region,
			Set<Holder<Biome>> biomes,
			CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
	) {
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled || region == null) {
			return;
		}
		if (!Level.OVERWORLD.equals(region.getLevel().dimension())) {
			return;
		}
		ChunkPos chunkPos = chunk.getPos();
		if (!ZoneRegistry.isFarLandsChunk(chunkPos, cfg)) {
			return;
		}

		int minY = chunk.getMinY();
		int maxY = chunk.getMaxY();
		int baseX = chunkPos.getMinBlockX();
		int baseZ = chunkPos.getMinBlockZ();
		long seed = region.getSeed();

		ZoneRegistry.UniformChunkZone uniform = ZoneRegistry.lookupUniformChunk(chunkPos, cfg);
		if (uniform != null) {
			FarLandsZone zone = uniform.zone();
			int startDepth = uniform.startDepth();
			int zoneLength = uniform.zoneLength();
			int dStart = uniform.startDistance();
			Axis axis = uniform.axis();

			if (axis == Axis.POS_X || axis == Axis.NEG_X) {
				boolean pos = axis == Axis.POS_X;
				for (int lx = 0; lx < 16; lx++) {
					int worldX = baseX + lx;
					int depth = (int) Math.min(Integer.MAX_VALUE, (pos ? (long) worldX : -(long) worldX) - dStart);
					int localDepth = Math.max(0, depth - startDepth);
					for (int lz = 0; lz < 16; lz++) {
						zone.fillColumn(chunk, lx, lz, worldX, baseZ + lz, minY, maxY, depth, localDepth, zoneLength, seed);
					}
				}
			} else {
				boolean pos = axis == Axis.POS_Z;
				for (int lz = 0; lz < 16; lz++) {
					int worldZ = baseZ + lz;
					int depth = (int) Math.min(Integer.MAX_VALUE, (pos ? (long) worldZ : -(long) worldZ) - dStart);
					int localDepth = Math.max(0, depth - startDepth);
					for (int lx = 0; lx < 16; lx++) {
						zone.fillColumn(chunk, lx, lz, baseX + lx, worldZ, minY, maxY, depth, localDepth, zoneLength, seed);
					}
				}
			}
		} else {
			BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
			BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();
			BlockState stone = Blocks.STONE.defaultBlockState();
			BlockState dirt = Blocks.DIRT.defaultBlockState();
			BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
			int baselineTop = Math.min(63, maxY);
			int sectionsCount = chunk.getSectionsCount();

			for (int lx = 0; lx < 16; lx++) {
				int worldX = baseX + lx;
				for (int lz = 0; lz < 16; lz++) {
					int worldZ = baseZ + lz;
					ZoneRegistry.ZoneLookup lookup = ZoneRegistry.lookup(worldX, worldZ);
					if (lookup != null) {
						lookup.zone().fillColumn(
								chunk,
								lx,
								lz,
								worldX,
								worldZ,
								minY,
								maxY,
								lookup.depth(),
								lookup.localDepth(),
								lookup.zoneLength(),
								seed
						);
					} else {
						// Boundary chunk column just inside normal Overworld: fill clean baseline so
						// straddling chunks never leave empty void seams.
						int y = minY;
						while (y <= baselineTop) {
							int sectionEnd = Math.min(baselineTop, y | 15);
							int sectionIdx = chunk.getSectionIndex(y);
							if (sectionIdx >= 0 && sectionIdx < sectionsCount) {
								LevelChunkSection section = chunk.getSection(sectionIdx);
								for (int cy = y; cy <= sectionEnd; cy++) {
									BlockState state = cy == minY ? bedrock : (cy == 63 ? grass : (cy >= 60 ? dirt : (cy < 0 ? deepslate : stone)));
									section.setBlockState(lx, cy & 15, lz, state, false);
								}
							}
							y = sectionEnd + 1;
						}
					}
				}
			}
		}

		Heightmap.primeHeightmaps(chunk, PRIME_HEIGHTMAPS);

		cir.setReturnValue(CompletableFuture.completedFuture(chunk));
	}
}
