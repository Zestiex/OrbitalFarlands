package com.zestiex.orbitalfarlands.mechanics;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.zones.spoke.SandRavagerZone;
import com.zestiex.orbitalfarlands.gen.zones.spoke.TinyArmadilloZone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Spawns zone-specific vanilla entities with custom attribute modifiers:
 * Hyper-Speed Ravagers in {@link SandRavagerZone} and Tiny Armadillos in {@link TinyArmadilloZone}.
 */
public final class ZoneMobSpawner {
	private static final int TICK_INTERVAL = 40;
	private static final double SEARCH_RADIUS = 48.0;
	private static final int MAX_RAVAGERS_NEARBY = 6;
	private static final int MAX_ARMADILLOS_NEARBY = 8;

	private ZoneMobSpawner() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(ZoneMobSpawner::onEndLevelTick);
	}

	private static void onEndLevelTick(ServerLevel level) {
		if (!Level.OVERWORLD.equals(level.dimension())) {
			return;
		}
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled || level.getGameTime() % TICK_INTERVAL != 0) {
			return;
		}
		if (!cfg.enableFastRavagers && !cfg.enableTinyArmadillos) {
			return;
		}

		RandomSource random = level.getRandom();
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator()) {
				continue;
			}
			FarLandsZone zone = ZoneRegistry.getZone(player.getBlockX(), player.getBlockZ());
			if (zone == null) {
				continue;
			}
			if (cfg.enableFastRavagers && zone instanceof SandRavagerZone) {
				trySpawnFastRavager(level, player, random);
			} else if (cfg.enableTinyArmadillos && zone instanceof TinyArmadilloZone) {
				trySpawnTinyArmadillo(level, player, random);
			}
		}
	}

	private static void trySpawnFastRavager(ServerLevel level, ServerPlayer player, RandomSource random) {
		AABB box = player.getBoundingBox().inflate(SEARCH_RADIUS);
		List<Ravager> nearby = level.getEntitiesOfClass(Ravager.class, box);
		if (nearby.size() >= MAX_RAVAGERS_NEARBY) {
			return;
		}
		BlockPos spawnPos = pickSurfaceNear(level, player, random, 18, 36);
		if (spawnPos == null) {
			return;
		}
		Ravager ravager = EntityTypes.RAVAGER.create(level, EntitySpawnReason.NATURAL);
		if (ravager == null) {
			return;
		}
		ravager.setPos(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
		ravager.setYRot(random.nextFloat() * 360.0f);
		setBaseAttribute(ravager.getAttribute(Attributes.MOVEMENT_SPEED), 0.62);
		setBaseAttribute(ravager.getAttribute(Attributes.FOLLOW_RANGE), 64.0);
		setBaseAttribute(ravager.getAttribute(Attributes.ATTACK_DAMAGE), 16.0);
		level.addFreshEntity(ravager);
	}

	private static void trySpawnTinyArmadillo(ServerLevel level, ServerPlayer player, RandomSource random) {
		AABB box = player.getBoundingBox().inflate(SEARCH_RADIUS);
		List<Armadillo> nearby = level.getEntitiesOfClass(Armadillo.class, box);
		if (nearby.size() >= MAX_ARMADILLOS_NEARBY) {
			return;
		}
		BlockPos spawnPos = pickSurfaceNear(level, player, random, 10, 28);
		if (spawnPos == null) {
			return;
		}
		Armadillo armadillo = EntityTypes.ARMADILLO.create(level, EntitySpawnReason.NATURAL);
		if (armadillo == null) {
			return;
		}
		armadillo.setPos(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
		armadillo.setYRot(random.nextFloat() * 360.0f);
		setBaseAttribute(armadillo.getAttribute(Attributes.SCALE), 0.25);
		level.addFreshEntity(armadillo);
	}

	private static void setBaseAttribute(AttributeInstance instance, double value) {
		if (instance != null) {
			instance.setBaseValue(value);
		}
	}

	private static BlockPos pickSurfaceNear(
			ServerLevel level,
			ServerPlayer player,
			RandomSource random,
			int minRadius,
			int maxRadius
	) {
		for (int attempt = 0; attempt < 6; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double dist = minRadius + random.nextDouble() * (maxRadius - minRadius);
			int x = (int) Math.round(player.getX() + Math.cos(angle) * dist);
			int z = (int) Math.round(player.getZ() + Math.sin(angle) * dist);
			BlockPos probe = new BlockPos(x, 64, z);
			if (!level.isLoaded(probe)) {
				continue;
			}
			int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (surfaceY <= level.getMinY() + 1 || surfaceY >= level.getMaxY() - 2) {
				continue;
			}
			BlockPos pos = new BlockPos(x, surfaceY, z);
			if (level.getBlockState(pos).isAir()
					&& level.getBlockState(pos.above()).isAir()
					&& !level.getBlockState(pos.below()).isAir()) {
				return pos;
			}
		}
		return null;
	}
}
