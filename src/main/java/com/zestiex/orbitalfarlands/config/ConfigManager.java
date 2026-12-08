package com.zestiex.orbitalfarlands.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.zestiex.orbitalfarlands.OrbitalFarlandsMod;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Handles reading, writing, and reloading {@code config/orbital_farlands.json}.
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String CONFIG_FILE_NAME = "orbital_farlands.json";

	private static volatile FarLandsConfig config = new FarLandsConfig();
	private static volatile Path configPath;

	private ConfigManager() {
	}

	public static FarLandsConfig get() {
		return config;
	}

	public static Path getConfigPath() {
		if (configPath == null) {
			configPath = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE_NAME);
		}
		return configPath;
	}

	public static synchronized FarLandsConfig load() {
		return load(getConfigPath());
	}

	/**
	 * Loads configuration from an explicit path (useful for unit testing).
	 */
	public static synchronized FarLandsConfig load(Path path) {
		configPath = path;
		FarLandsConfig loaded = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				loaded = GSON.fromJson(reader, FarLandsConfig.class);
			} catch (IOException | JsonParseException e) {
				OrbitalFarlandsMod.LOGGER.error("Failed to read config from {}, using defaults", path, e);
			}
		}

		if (loaded == null) {
			loaded = new FarLandsConfig();
		}
		loaded.sanitize();
		config = loaded;
		save(path, loaded);
		return config;
	}

	public static synchronized void save() {
		save(getConfigPath(), config);
	}

	public static synchronized void save(Path path, FarLandsConfig cfg) {
		try {
			Path parent = path.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(cfg, writer);
			}
		} catch (IOException e) {
			OrbitalFarlandsMod.LOGGER.error("Failed to save config to {}", path, e);
		}
	}

	public static synchronized FarLandsConfig reload() {
		FarLandsConfig reloaded = load(getConfigPath());
		ZoneRegistry.rebuild();
		return reloaded;
	}

	/**
	 * Applies a mutation to the active config, sanitizes it, persists to disk, and rebuilds zones.
	 */
	public static synchronized FarLandsConfig updateAndSave(Consumer<FarLandsConfig> mutator) {
		mutator.accept(config);
		config.sanitize();
		save(getConfigPath(), config);
		ZoneRegistry.rebuild();
		return config;
	}

	/**
	 * Resets configuration back to default values, persists to disk, and rebuilds zones.
	 */
	public static synchronized FarLandsConfig reset() {
		FarLandsConfig fresh = new FarLandsConfig();
		fresh.sanitize();
		config = fresh;
		save(getConfigPath(), fresh);
		ZoneRegistry.rebuild();
		return fresh;
	}

	/**
	 * Sets an in-memory config directly and rebuilds zones (intended for tests).
	 */
	public static synchronized void setForTesting(FarLandsConfig testConfig) {
		testConfig.sanitize();
		config = testConfig;
		ZoneRegistry.rebuild();
	}
}
