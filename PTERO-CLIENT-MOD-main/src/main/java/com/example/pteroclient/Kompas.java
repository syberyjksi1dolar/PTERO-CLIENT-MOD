package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** Kompas na górze ekranu: pasek z kierunkami świata (N, E, S, W i pośrednie) i aktualnym kierunkiem w stopniach. */
public final class Kompas {
	private static final String[] NAZWY = { "S", "SW", "W", "NW", "N", "NE", "E", "SE" }; // yaw 0 = południe, rośnie w stronę zachodu
	private static final int POLOWA = 90; // pasek pokazuje +-90 stopni

	private Kompas() {
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Modul.KOMPAS.wlaczony() || mc.player == null || mc.screen != null) {
			return;
		}
		int cx = mc.getWindow().getGuiScaledWidth() / 2;
		int y = 6;
		float yaw = Mth.wrapDegrees(mc.player.getYRot());
		int szer = POLOWA * 2 * 2; // 2 px na stopień
		Wyglad.panel(g, cx - szer / 2, y, szer, 16, Wyglad.tlo(170));
		for (int i = 0; i < NAZWY.length; i++) {
			float kier = i * 45.0F;
			float roznica = Mth.wrapDegrees(kier - yaw);
			if (Math.abs(roznica) > POLOWA - 8) {
				continue;
			}
			int x = cx + Math.round(roznica * 2.0F);
			boolean glowny = i % 2 == 0;
			String t = NAZWY[i];
			g.text(mc.font, t, x - mc.font.width(t) / 2, y + 4, glowny ? 0xFFFFFFFF : 0xFFAAAAAA, true);
		}
		g.fill(cx, y + 14, cx + 1, y + 18, Wyglad.akcent());
		int kurs = ((Math.round(yaw + 180.0F) % 360) + 360) % 360; // 0 = północ
		String st = kurs + "\u00B0";
		g.text(mc.font, st, cx - mc.font.width(st) / 2, y + 19, 0xFFFFFFFF, true);
	}
}
