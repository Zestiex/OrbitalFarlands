package com.zestiex.orbitalfarlands.mixin;

import com.zestiex.orbitalfarlands.mechanics.ElytraFireworkBlocker;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cancels Elytra firework boosts when inside no-firework Far Lands zones.
 */
@Mixin(FireworkRocketItem.class)
public abstract class FireworkRocketItemMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void orbitalFarlands$blockElytraFireworks(
			Level level,
			Player player,
			InteractionHand hand,
			CallbackInfoReturnable<InteractionResult> cir
	) {
		if (ElytraFireworkBlocker.shouldBlock(level, player)) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
