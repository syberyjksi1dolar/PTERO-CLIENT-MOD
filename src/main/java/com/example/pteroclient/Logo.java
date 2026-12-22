package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Znaczek [ikona] PTERO CLIENT w prawym dolnym rogu każdego ekranu (menu, crafting, ESC itd.). */
public final class Logo {
	private static final String NAPIS = "PTERO CLIENT";

	private Logo() {
	}

	public static void rysuj(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen instanceof ModulyScreen && ModulyScreen.aktualnaZakladka() == Modul.Zakladka.WYGLAD) {
			Podglad.rysuj(g, mc);
		}
		if (SkinEditorScreen.otwarty != null && mc.screen == SkinEditorScreen.otwarty) {
			SkinEditorScreen.otwarty.rysuj(g);
		}
		Dodatki.rysujFade(g, mc);
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		int szerNapisu = mc.font.width(NAPIS);
		int x0 = w - 4 - szerNapisu - 3 - LogoDane.SZEROKOSC;
		int y0 = h - 4 - LogoDane.WYSOKOSC;
		for (int[] s : LogoDane.SERIE) {
			g.fill(x0 + s[0], y0 + s[1], x0 + s[0] + s[2], y0 + s[1] + 1, s[3]);
		}
		g.text(mc.font, NAPIS, w - 4 - szerNapisu, y0 + (LogoDane.WYSOKOSC - 8) / 2, 0xFFFFFFFF, true);
	}
}
