package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Podgląd motywu na żywo (zakładka Wygląd): przykładowy panel z bieżącymi kolorami, obramowaniem i zaokrągleniem. */
public final class Podglad {
	private Podglad() {
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		int w = 120;
		int h = 56;
		int x = mc.getWindow().getGuiScaledWidth() - w - 8;
		int y = 8;
		Wyglad.panel(g, x, y, w, h, Wyglad.tlo(255));
		g.fill(x + 6, y + 6, x + 9, y + 18, Wyglad.akcent());
		g.text(mc.font, "Podgląd motywu", x + 14, y + 8, 0xFFFFFFFF, true);
		g.text(mc.font, "Przykładowy panel", x + 8, y + 24, 0xFFAAAAAA, true);
		g.fill(x + 8, y + 38, x + w - 8, y + 44, Wyglad.akcent());
		g.text(mc.font, "Akcent", x + 8, y + 45, Wyglad.akcent(), true);
	}
}
