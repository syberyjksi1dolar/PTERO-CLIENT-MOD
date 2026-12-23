package com.example.pteroclient;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;

/**
 * FreeLook: po przytrzymaniu klawisza kamera obraca się wokół gracza (360°), a gracz patrzy dalej tam, gdzie patrzył.
 * Działa tylko, gdy zadziałały mixiny (kamera + obrót); status widać w menu (zakładka Świat) i w logu.
 */
public final class FreeLook {
	private static volatile boolean aktywny;
	private static float yaw;
	private static float pitch;
	private static double dystans = 1.0;
	private static Object poprzedniaKamera;

	private FreeLook() {
	}

	public static boolean aktywny() {
		return aktywny;
	}

	public static float yaw() {
		return yaw;
	}

	public static float pitch() {
		return pitch;
	}

	public static float mnoznikDystansu() {
		return (float) dystans;
	}

	public static void obroc(double dYaw, double dPitch) {
		yaw += (float) (dYaw * 0.15);
		pitch = Math.max(-90.0F, Math.min(90.0F, pitch + (float) (dPitch * 0.15)));
	}

	public static void zmienDystans(double scroll) {
		dystans = Math.max(0.3, Math.min(4.0, dystans * (scroll > 0 ? 0.9 : 1.1)));
	}

	public static int klawisz() {
		return Konfiguracja.liczba("freelook.klawisz", 86); // V
	}

	public static boolean mixinyKamery() {
		return "1".equals(System.getProperty("pteroclient.freelook.camera")) && "1".equals(System.getProperty("pteroclient.freelook.turn"));
	}

	public static String status() {
		if (!mixinyKamery()) {
			return "FreeLook niedostępny: mixiny nie pasują do tej wersji gry (szczegóły w logu i pteroclient_dump.txt)";
		}
		return "FreeLook: mixiny aktywne" + ("1".equals(System.getProperty("pteroclient.freelook.dystans")) ? "" : " (bez regulacji odległości)");
	}

	public static void tick(Minecraft mc) {
		boolean wcisniety = Modul.FREELOOK.wlaczony() && mixinyKamery() && mc.screen == null && mc.player != null
				&& InputConstants.isKeyDown(mc.getWindow(), klawisz());
		if (wcisniety && !aktywny) {
			yaw = mc.player.getYRot();
			pitch = mc.player.getXRot();
			poprzedniaKamera = Swiat.refl(mc.options, "getCameraType");
			Object tryb = null;
			if (poprzedniaKamera != null && poprzedniaKamera.getClass().getEnumConstants() != null) {
				for (Object c : poprzedniaKamera.getClass().getEnumConstants()) {
					if (c.toString().equals("THIRD_PERSON_BACK")) {
						tryb = c;
					}
				}
			}
			if (tryb != null) {
				Swiat.refl(mc.options, "setCameraType", tryb);
			}
			aktywny = true;
		} else if (!wcisniety && aktywny) {
			aktywny = false;
			if (poprzedniaKamera != null) {
				Swiat.refl(mc.options, "setCameraType", poprzedniaKamera);
			}
		}
	}
}
