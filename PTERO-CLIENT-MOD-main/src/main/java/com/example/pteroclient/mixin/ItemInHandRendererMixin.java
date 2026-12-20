package com.example.pteroclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.pteroclient.RuchMiecza;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.world.entity.HumanoidArm;

/** Podmienia animację uderzenia ręki w widoku z 1 osoby (cięcie z góry / dźgnięcie), gdy trzymasz miecz. */
@Mixin(targets = "net.minecraft.client.renderer.ItemInHandRenderer")
public abstract class ItemInHandRendererMixin {
	@Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true, require = 0)
	private void ptero$ruchMiecza(PoseStack poseStack, HumanoidArm arm, float swing, CallbackInfo ci) {
		try {
			if (RuchMiecza.zastosuj(poseStack, arm, swing)) {
				ci.cancel();
			}
		} catch (RuntimeException e) {
			// w razie błędu zostaje zwykła animacja gry
		}
	}
}
