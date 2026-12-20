package com.example.pteroclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.HumanoidArm;

/** Własne ruchy miecza w widoku z 1 osoby: 1 = cięcie z góry, 2 = dźgnięcie do przodu. */
public final class RuchMiecza {
	public static final String[] NAZWY = { "cięcie z góry", "dźgnięcie do przodu" };

	private RuchMiecza() {
	}

	public static int tryb() {
		return Math.max(0, Math.min(1, Konfiguracja.liczba("ruch.miecza", 0)));
	}

	public static void nastepny() {
		Konfiguracja.ustawLiczbe("ruch.miecza", (tryb() + 1) % NAZWY.length);
		Konfiguracja.zapisz();
	}

	/** Zwraca true, jeśli ruch został zastosowany (wtedy zwykła animacja gry jest pomijana). */
	public static boolean zastosuj(PoseStack ps, HumanoidArm arm, float swing) {
		Minecraft mc = Minecraft.getInstance();
		if (!Modul.RUCH_MIECZA.wlaczony() || mc.player == null || !mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			return false;
		}
		float strona = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		float g = (float) Math.sin(Math.sqrt(swing) * Math.PI); // 0 -> 1 -> 0 w czasie machnięcia
		if (tryb() == 0) {
			// Cięcie z góry: ręka najpierw lekko się unosi, potem opada po skosie do środka ekranu.
			float unos = (float) Math.sin(Math.min(1.0F, swing * 3.0F) * Math.PI); // krótkie uniesienie na początku
			float dol = (float) Math.sin(swing * Math.PI);
			ps.translate(strona * -0.15F * dol, 0.20F * unos - 0.10F * dol, -0.10F * dol);
			ps.mulPose(Axis.YP.rotationDegrees(strona * 20.0F * dol));
			ps.mulPose(Axis.ZP.rotationDegrees(strona * -30.0F * dol));
			ps.mulPose(Axis.XP.rotationDegrees(35.0F * unos - 110.0F * dol));
		} else {
			// Dźgnięcie: ręka wysuwa się do przodu w stronę celownika i wraca.
			ps.translate(strona * -0.20F * g, 0.10F * g, -0.75F * g);
			ps.mulPose(Axis.XP.rotationDegrees(-15.0F * g));
			ps.mulPose(Axis.YP.rotationDegrees(strona * 10.0F * g));
		}
		return true;
	}
}
