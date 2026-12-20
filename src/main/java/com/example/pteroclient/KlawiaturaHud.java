package com.example.pteroclient;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Klawiatura na ekranie: czarne tło, klawisze widoczne z odstępami; wciśnięty klawisz świeci na niebiesko. */
public final class KlawiaturaHud {
	private static final String[] RZEDY = { "1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM" };
	private static final int[] PRZESUNIECIE = { 0, 5, 12, 19 }; // jak na prawdziwej klawiaturze
	private static final int KLAWISZ = 14;
	private static final int ODSTEP = 2;
	public static final int SZEROKOSC = 10 * (KLAWISZ + ODSTEP) + 24 + ODSTEP * 2;
	public static final int WYSOKOSC = 5 * (KLAWISZ + ODSTEP) + ODSTEP * 2;
	private static final int TLO = 0xFF000000;
	private static final int KLAWISZ_KOLOR = 0xFF202020;
	private static final int WCISNIETY = 0xFF2D7DFF;

	private KlawiaturaHud() {
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Modul.KLAWIATURA.wlaczony()) {
			return;
		}
		int krok = KLAWISZ + ODSTEP;
		int szerokosc = SZEROKOSC;
		int wysokosc = WYSOKOSC;
		float skala = Pozycje.skala(Pozycje.Element.KLAWIATURA);
		int[] poz = Pozycje.pobierz(mc, Pozycje.Element.KLAWIATURA, Math.round(szerokosc * skala), Math.round(wysokosc * skala));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) poz[0], (float) poz[1]);
			g.pose().scale(skala, skala);
			rysujWnetrze(g, mc, krok, szerokosc, wysokosc);
		} finally {
			g.pose().popMatrix();
		}
	}

	private static void rysujWnetrze(GuiGraphicsExtractor g, Minecraft mc, int krok, int szerokosc, int wysokosc) {
		int x0 = 0;
		int y0 = 0;
		Wyglad.panel(g, x0, y0, szerokosc, wysokosc, Wyglad.tlo(255));
		for (int r = 0; r < RZEDY.length; r++) {
			String rzad = RZEDY[r];
			for (int i = 0; i < rzad.length(); i++) {
				int x = x0 + ODSTEP + PRZESUNIECIE[r] + i * krok;
				int y = y0 + ODSTEP + r * krok;
				klawisz(g, mc, x, y, KLAWISZ, KLAWISZ, rzad.substring(i, i + 1), rzad.charAt(i));
			}
		}
		// spacja
		klawisz(g, mc, x0 + ODSTEP + 19, y0 + ODSTEP + 4 * krok, 7 * krok - ODSTEP, KLAWISZ, "", 32);
	}

	private static void klawisz(GuiGraphicsExtractor g, Minecraft mc, int x, int y, int w, int h, String napis, int glfw) {
		boolean wcisniety = InputConstants.isKeyDown(mc.getWindow(), glfw);
		g.fill(x, y, x + w, y + h, wcisniety ? Wyglad.akcent() : KLAWISZ_KOLOR);
		if (!napis.isEmpty()) {
			int tx = x + (w - mc.font.width(napis)) / 2;
			g.text(mc.font, napis, tx, y + (h - 8) / 2, 0xFFFFFFFF, false);
		}
	}
}
