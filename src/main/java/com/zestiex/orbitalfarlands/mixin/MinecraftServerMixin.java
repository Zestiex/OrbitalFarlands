package com.zestiex.orbitalfarlands.mixin;

import com.zestiex.orbitalfarlands.OrbitalFarlandsMod;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public class MinecraftServerMixin {
	@Inject(at = @At("HEAD"), method = "loadLevel")
	private void orbitalFarlands$onLoadLevel(CallbackInfo info) {
		OrbitalFarlandsMod.LOGGER.debug("Server is loading world level");
	}
}
