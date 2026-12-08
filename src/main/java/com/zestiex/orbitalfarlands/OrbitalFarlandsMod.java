package com.zestiex.orbitalfarlands;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OrbitalFarlandsMod implements DedicatedServerModInitializer {
	public static final String MOD_ID = "orbital_farlands";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeServer() {
		LOGGER.info("Initializing {} (dedicated server)", MOD_ID);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
