package com.zestiex.orbitalfarlands.mechanics;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import com.zestiex.orbitalfarlands.gen.zones.wemmbu.DeterioratingFarLandsZone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

/**
 * Keeps the 1-block-thick Void Water sheet at Y=62 in {@link DeterioratingFarLandsZone}
 * suspended over pure void without flowing downward.
 */
public final class VoidWaterHandler {
	private VoidWaterHandler() {
	}

	public static boolean shouldPreventFlow(ServerLevel level, BlockPos pos, FluidState fluidState) {
		if (!ConfigManager.get().enabled || !Level.OVERWORLD.equals(level.dimension())) {
			return false;
		}
		if (pos.getY() != 62 || !fluidState.is(FluidTags.WATER)) {
			return false;
		}
		FarLandsZone zone = ZoneRegistry.getZone(pos.getX(), pos.getZ());
		if (!(zone instanceof DeterioratingFarLandsZone)) {
			return false;
		}
		return level.getBlockState(pos.below()).isAir();
	}
}
