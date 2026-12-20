package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Mysz na ekranie (obok klawiatury): wciśnięty przycisk (LPM, PPM, środkowy) świeci na niebiesko. */
public final class MyszHud {
	public static final int SZEROKOSC = 40;
	public static final int WYSOKOSC = 60;
	private static final int TLO = 0xFF000000;
	private static final int PRZYCISK = 0xFF202020;
	private static final int WCISNIETY = 0xFF2D7DFF;

	private MyszHud() {
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Modul.MYSZ.wlaczony()) {
			return;
		}
		int w = 40;
		int h = 60;
		float skala = Pozycje.skala(Pozycje.Element.MYSZ);
		int[] poz = Pozycje.pobierz(mc, Pozycje.Element.MYSZ, Math.round(w * skala), Math.round(h * skala));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) poz[0], (float) poz[1]);
			g.pose().scale(skala, skala);
			rysujWnetrze(g, mc, w, h);
		} finally {
			g.pose().popMatrix();
		}
	}

	private static void rysujWnetrze(GuiGraphicsExtractor g, Minecraft mc, int w, int h) {
		int x0 = 0;
		int y0 = 0;
		Wyglad.panel(g, x0, y0, w, h, Wyglad.tlo(255));
		boolean lewy = mc.mouseHandler.isLeftPressed();
		boolean prawy = mc.mouseHandler.isRightPressed();
		boolean srodek = mc.mouseHandler.isMiddlePressed();
		// korpus
		g.fill(x0 + 4, y0 + 4, x0 + w - 4, y0 + h - 4, PRZYCISK);
		// lewy i prawy przycisk (z przerwą pośrodku)
		g.fill(x0 + 4, y0 + 4, x0 + w / 2 - 2, y0 + 26, lewy ? Wyglad.akcent() : PRZYCISK);
		g.fill(x0 + w / 2 + 2, y0 + 4, x0 + w - 4, y0 + 26, prawy ? Wyglad.akcent() : PRZYCISK);
		// kółko
		g.fill(x0 + w / 2 - 2, y0 + 8, x0 + w / 2 + 2, y0 + 20, srodek ? Wyglad.akcent() : 0xFF404040);
		// przerwy między przyciskami a korpusem (czarne linie)
		g.fill(x0 + 4, y0 + 26, x0 + w - 4, y0 + 28, TLO);
	}
}
