package com.example.pteroclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.example.pteroclient.FreeLook;

/** FreeLook: odległość kamery od gracza (kółko myszy). */
@Mixin(targets = "net.minecraft.client.Camera")
public abstract class CameraDystansMixin {
	@ModifyVariable(method = "getMaxZoom(F)F", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private float ptero$dystans(float maxZoom) {
		return FreeLook.aktywny() ? maxZoom * FreeLook.mnoznikDystansu() : maxZoom;
	}
}
