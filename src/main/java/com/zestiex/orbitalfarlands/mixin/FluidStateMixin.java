package com.zestiex.orbitalfarlands.mixin;

import com.zestiex.orbitalfarlands.mechanics.VoidWaterHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents void-suspended water at Y=62 in Deteriorating Far Lands from flowing into the abyss.
 */
@Mixin(FlowingFluid.class)
public abstract class FluidStateMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void orbitalFarlands$preventVoidWaterTick(
			ServerLevel level,
			BlockPos pos,
			BlockState blockState,
			FluidState fluidState,
			CallbackInfo ci
	) {
		if (VoidWaterHandler.shouldPreventFlow(level, pos, fluidState)) {
			ci.cancel();
		}
	}

	@Inject(method = "spread", at = @At("HEAD"), cancellable = true)
	private void orbitalFarlands$preventVoidWaterSpread(
			ServerLevel level,
			BlockPos pos,
			BlockState blockState,
			FluidState fluidState,
			CallbackInfo ci
	) {
		if (VoidWaterHandler.shouldPreventFlow(level, pos, fluidState)) {
			ci.cancel();
		}
	}
}
