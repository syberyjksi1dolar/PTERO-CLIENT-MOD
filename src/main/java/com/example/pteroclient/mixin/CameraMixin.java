package com.example.pteroclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.example.pteroclient.FreeLook;

/** FreeLook: kamera dostaje własne kąty zamiast kątów gracza (tylko gdy FreeLook jest aktywny). */
@Mixin(targets = "net.minecraft.client.Camera")
public abstract class CameraMixin {
	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private float ptero$yaw(float yRot) {
		return FreeLook.aktywny() ? FreeLook.yaw() : yRot;
	}

	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
	private float ptero$pitch(float xRot) {
		return FreeLook.aktywny() ? FreeLook.pitch() : xRot;
	}
}
