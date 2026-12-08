package com.zestiex.orbitalfarlands;

import com.zestiex.orbitalfarlands.commands.FarLandsCommand;
import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.mechanics.ZoneMobSpawner;
import com.zestiex.orbitalfarlands.mechanics.ZonePlayerEffects;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main mod entrypoint for OrbitalFarlands (Minecraft 26.3), initializing on both
 * dedicated servers (vanilla-client compatible) and singleplayer / LAN integrated servers.
 */
public class OrbitalFarlandsMod implements ModInitializer {
	public static final String MOD_ID = "orbital_farlands";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ConfigManager.load();
		ZoneRegistry.rebuild();
		FarLandsCommand.register();
		ZoneMobSpawner.register();
		ZonePlayerEffects.register();
		LOGGER.info(
				"OrbitalFarlands initialized (startDistance={}, zoneLengthMultiplier={})",
				ConfigManager.get().farLandsStartDistance,
				ConfigManager.get().zoneLengthMultiplier
		);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
