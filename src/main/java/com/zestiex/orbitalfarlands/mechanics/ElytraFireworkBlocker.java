package com.zestiex.orbitalfarlands.mechanics;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Blocks Elytra firework boosting in deep Far Lands anomalies where fireworks are disabled.
 */
public final class ElytraFireworkBlocker {
	private ElytraFireworkBlocker() {
	}

	public static boolean shouldBlock(Level level, Player player) {
		if (level.isClientSide() || !Level.OVERWORLD.equals(level.dimension())) {
			return false;
		}
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled || !cfg.disableFireworksInDeepZones) {
			return false;
		}
		if (!player.isFallFlying()) {
			return false;
		}
		FarLandsZone zone = ZoneRegistry.getZone(player.getBlockX(), player.getBlockZ());
		if (zone == null || zone.allowsFireworks()) {
			return false;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendSystemMessage(
					Component.literal("Fireworks fail to ignite in this anomaly...").withStyle(ChatFormatting.RED),
					true
			);
		}
		return true;
	}
}
