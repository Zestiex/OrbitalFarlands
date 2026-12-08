package com.zestiex.orbitalfarlands.mixin;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces vanilla feature decoration with custom Far Lands zone decoration and suppresses
 * vanilla structure placement inside Far Lands chunks.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
	@Inject(method = "applyBiomeDecoration", at = @At("HEAD"), cancellable = true)
	private void orbitalFarlands$applyZoneDecoration(
			WorldGenLevel level,
			ChunkAccess chunk,
			StructureManager structureManager,
			CallbackInfo ci
	) {
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled || level == null) {
			return;
		}
		if (!Level.OVERWORLD.equals(level.getLevel().dimension())) {
			return;
		}
		ChunkPos cp = chunk.getPos();
		if (!ZoneRegistry.isFarLandsChunk(cp, cfg)) {
			return;
		}
		ZoneRegistry.ZoneLookup centerLookup = ZoneRegistry.lookup(cp.getMinBlockX() + 8, cp.getMinBlockZ() + 8);
		if (centerLookup != null) {
			RandomSource random = RandomSource.create(level.getSeed() ^ cp.pack());
			centerLookup.zone().decorateChunk(level, chunk, centerLookup, random, level.getSeed());
		}
		ci.cancel();
	}

	@Inject(method = "createStructures", at = @At("HEAD"), cancellable = true)
	private void orbitalFarlands$suppressVanillaStructures(
			RegistryAccess registryAccess,
			ChunkGeneratorStructureState structureState,
			StructureManager structureManager,
			ChunkAccess chunk,
			StructureTemplateManager templateManager,
			ResourceKey<Level> levelKey,
			CallbackInfo ci
	) {
		FarLandsConfig cfg = ConfigManager.get();
		if (cfg.enabled
				&& cfg.suppressVanillaStructures
				&& Level.OVERWORLD.equals(levelKey)
				&& ZoneRegistry.isFarLandsChunk(chunk.getPos(), cfg)) {
			ci.cancel();
		}
	}

	@Inject(method = "createReferences", at = @At("HEAD"), cancellable = true)
	private void orbitalFarlands$suppressVanillaStructureReferences(
			WorldGenLevel level,
			StructureManager structureManager,
			ChunkAccess chunk,
			CallbackInfo ci
	) {
		FarLandsConfig cfg = ConfigManager.get();
		if (cfg.enabled
				&& cfg.suppressVanillaStructures
				&& level != null
				&& Level.OVERWORLD.equals(level.getLevel().dimension())
				&& ZoneRegistry.isFarLandsChunk(chunk.getPos(), cfg)) {
			ci.cancel();
		}
	}
}
