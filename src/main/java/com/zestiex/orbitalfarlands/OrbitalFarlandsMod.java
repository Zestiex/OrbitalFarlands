package com.zestiex.orbitalfarlands;

import com.zestiex.orbitalfarlands.commands.FarLandsCommand;
import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.mechanics.ZoneMobSpawner;
import com.zestiex.orbitalfarlands.mechanics.ZonePlayerEffects;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dedicated server entrypoint for OrbitalFarlands (Minecraft 26.3).
 */
public class OrbitalFarlandsMod implements DedicatedServerModInitializer {
	public static final String MOD_ID = "orbital_farlands";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeServer() {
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
