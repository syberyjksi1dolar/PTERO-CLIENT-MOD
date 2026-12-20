package com.example.pteroclient;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;

/**
 * Po uderzeniu mieczem (widok z 1 osoby) miecz chowa się w dół i wraca do góry.
 * Bez mixinów: chwilowo zmniejszamy "wysokość" ręki w rendererze (to samo pole, którego używa animacja zmiany przedmiotu),
 * a powrót w górę robi sama gra. Jeśli pól nie uda się znaleźć w tej wersji gry, efekt po prostu się nie włącza.
 */
public final class AnimacjaMiecza {
	private static final int TYKI_W_DOL = 4;
	private static int faza = -1; // -1 = nieaktywna, 0..TYKI_W_DOL-1 = chowanie
	private static boolean szukano;
	private static Object renderer;
	private static Field glowna;
	private static Field poprzednia;

	private AnimacjaMiecza() {
	}

	public static void uderzenie(Minecraft mc) {
		if (Modul.ANIMACJA_MIECZA.wlaczony() && mc.player != null && mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
			faza = 0;
		}
	}

	private static void znajdz(Minecraft mc) {
		szukano = true;
		try {
			for (Field f : mc.gameRenderer.getClass().getDeclaredFields()) {
				if (f.getType().getSimpleName().equals("ItemInHandRenderer")) {
					f.setAccessible(true);
					renderer = f.get(mc.gameRenderer);
					break;
				}
			}
			if (renderer == null) {
				for (Field f : mc.getClass().getDeclaredFields()) {
					if (f.getType().getSimpleName().equals("ItemInHandRenderer")) {
						f.setAccessible(true);
						renderer = f.get(mc);
						break;
					}
				}
			}
			if (renderer != null) {
				glowna = renderer.getClass().getDeclaredField("mainHandHeight");
				poprzednia = renderer.getClass().getDeclaredField("oMainHandHeight");
				glowna.setAccessible(true);
				poprzednia.setAccessible(true);
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			renderer = null;
			System.err.println("[PteroClientMod] Animacja miecza niedostępna w tej wersji: " + e);
		}
	}

	public static void tick(Minecraft mc) {
		if (faza < 0) {
			return;
		}
		if (!Modul.ANIMACJA_MIECZA.wlaczony() || mc.player == null) {
			faza = -1;
			return;
		}
		if (!szukano) {
			znajdz(mc);
		}
		if (renderer == null || glowna == null || poprzednia == null) {
			faza = -1;
			return;
		}
		try {
			float wysokosc = Math.max(0.0F, 1.0F - 0.3F * (faza + 1)); // 0.7, 0.4, 0.1, 0.0 - ręka z mieczem schodzi w dół
			glowna.setFloat(renderer, wysokosc);
			poprzednia.setFloat(renderer, wysokosc);
		} catch (ReflectiveOperationException | RuntimeException e) {
			faza = -1;
			return;
		}
		faza++;
		if (faza >= TYKI_W_DOL) {
			faza = -1; // dalej gra sama podnosi rękę z powrotem
		}
	}
}
