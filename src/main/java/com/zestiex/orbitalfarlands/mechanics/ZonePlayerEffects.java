package com.zestiex.orbitalfarlands.mechanics;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.zones.spoke.PitchBlackForestZone;
import com.zestiex.orbitalfarlands.gen.zones.west.GiantMushroomFlowerZone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

/**
 * Applies zone-specific player status effects and ambient server-side particles:
 * Pitch-Black Forest darkness/blindness and Giant Mushroom ambient butterfly particle clusters.
 */
public final class ZonePlayerEffects {
	private static final int TICK_INTERVAL = 20;

	private ZonePlayerEffects() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(ZonePlayerEffects::onEndLevelTick);
	}

	private static void onEndLevelTick(ServerLevel level) {
		if (!Level.OVERWORLD.equals(level.dimension())) {
			return;
		}
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled || level.getGameTime() % TICK_INTERVAL != 0) {
			return;
		}

		RandomSource random = level.getRandom();
		for (ServerPlayer player : level.players()) {
			ZoneRegistry.ZoneLookup lookup = ZoneRegistry.lookup(player.getBlockX(), player.getBlockZ());
			if (lookup == null) {
				continue;
			}

			if (cfg.enablePitchBlackDarkness && lookup.zone() instanceof PitchBlackForestZone) {
				int zoneLength = Math.max(1, lookup.zoneLength());
				int border = Math.max(40, zoneLength / 6);
				if (lookup.localDepth() >= border) {
					player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false, false));
					if (lookup.localDepth() >= border * 2) {
						player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0, true, false, false));
					}
				}
			} else if (lookup.zone() instanceof GiantMushroomFlowerZone) {
				spawnButterflyParticles(level, player, random);
			}
		}
	}

	private static void spawnButterflyParticles(ServerLevel level, ServerPlayer player, RandomSource random) {
		for (int i = 0; i < 4; i++) {
			double px = player.getX() + (random.nextDouble() - 0.5) * 18.0;
			double py = player.getY() + 1.0 + random.nextDouble() * 4.5;
			double pz = player.getZ() + (random.nextDouble() - 0.5) * 18.0;
			level.sendParticles(ParticleTypes.CHERRY_LEAVES, px, py, pz, 2, 0.35, 0.25, 0.35, 0.02);
			level.sendParticles(ParticleTypes.GLOW, px, py, pz, 1, 0.2, 0.2, 0.2, 0.01);
		}
	}
}
