package com.zestiex.orbitalfarlands.mixin;

import com.zestiex.orbitalfarlands.config.ConfigManager;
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

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Intercepts {@link NoiseBasedChunkGenerator#buildTerrain} for Overworld chunks crossing the
 * Far Lands threshold and delegates column generation directly to {@link ZoneRegistry}.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseChunkGeneratorMixin {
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
		if (!ConfigManager.get().enabled || region == null) {
			return;
		}
		if (!Level.OVERWORLD.equals(region.getLevel().dimension())) {
			return;
		}
		ChunkPos chunkPos = chunk.getPos();
		if (!ZoneRegistry.isFarLandsChunk(chunkPos)) {
			return;
		}

		int minY = chunk.getMinY();
		int maxY = chunk.getMaxY();
		int baseX = chunkPos.getMinBlockX();
		int baseZ = chunkPos.getMinBlockZ();
		long seed = region.getSeed();

		BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
		BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();
		BlockState stone = Blocks.STONE.defaultBlockState();
		BlockState dirt = Blocks.DIRT.defaultBlockState();
		BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();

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
					for (int y = minY; y <= Math.min(63, maxY); y++) {
						BlockState state = y == minY ? bedrock : (y == 63 ? grass : (y >= 60 ? dirt : (y < 0 ? deepslate : stone)));
						int sectionIdx = chunk.getSectionIndex(y);
						if (sectionIdx >= 0 && sectionIdx < chunk.getSectionsCount()) {
							LevelChunkSection section = chunk.getSection(sectionIdx);
							section.setBlockState(lx, y & 15, lz, state, false);
						}
					}
				}
			}
		}

		Heightmap.primeHeightmaps(
				chunk,
				EnumSet.of(
						Heightmap.Types.OCEAN_FLOOR_WG,
						Heightmap.Types.WORLD_SURFACE_WG,
						Heightmap.Types.MOTION_BLOCKING,
						Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
				)
		);

		cir.setReturnValue(CompletableFuture.completedFuture(chunk));
	}
}
