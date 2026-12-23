package com.example.pteroclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.pteroclient.FreeLook;

/** FreeLook: ruch myszą obraca kamerę, a nie gracza (gracz zachowuje kierunek patrzenia). */
@Mixin(targets = "net.minecraft.world.entity.Entity")
public abstract class EntityMixin {
	@Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void ptero$obrot(double yRot, double xRot, CallbackInfo ci) {
		try {
			if (FreeLook.aktywny() && (Object) this instanceof net.minecraft.client.player.LocalPlayer) {
				FreeLook.obroc(yRot, xRot);
				ci.cancel();
			}
		} catch (RuntimeException e) {
			// w razie błędu zostaje zwykły obrót
		}
	}
}
