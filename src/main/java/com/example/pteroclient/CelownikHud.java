package com.example.pteroclient;

import java.awt.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Własny celownik (kolor, rozmiar, styl). Rysowany na środku ekranu; ustawienia w zakładce Celownik. */
public final class CelownikHud {
	public static final String[] KOLORY_NAZWY = { "biały", "czerwony", "zielony", "niebieski", "żółty", "tęczowy" };
	private static final int[] KOLORY = { 0xFFFFFFFF, 0xFFFF3333, 0xFF33FF33, 0xFF3377FF, 0xFFFFEE33, 0 };
	public static final String[] STYLE_NAZWY = { "plus", "kropka", "krzyż X", "okrąg" };

	private CelownikHud() {
	}

	public static int kolorIdx() {
		return Konfiguracja.liczba("celownik.kolor", 0) % KOLORY.length;
	}

	public static int rozmiar() {
		return Math.max(2, Math.min(14, Konfiguracja.liczba("celownik.rozmiar", 6)));
	}

	public static int styl() {
		return Konfiguracja.liczba("celownik.styl", 0) % STYLE_NAZWY.length;
	}

	public static void nastepnyKolor() {
		Konfiguracja.ustawLiczbe("celownik.kolor", (kolorIdx() + 1) % KOLORY.length);
		Konfiguracja.zapisz();
	}

	public static void nastepnyRozmiar() {
		int r = rozmiar() + 1;
		Konfiguracja.ustawLiczbe("celownik.rozmiar", r > 14 ? 2 : r);
		Konfiguracja.zapisz();
	}

	public static void nastepnyStyl() {
		Konfiguracja.ustawLiczbe("celownik.styl", (styl() + 1) % STYLE_NAZWY.length);
		Konfiguracja.zapisz();
	}

	private static int kolor(float faza) {
		int idx = kolorIdx();
		if (KOLORY[idx] != 0) {
			return KOLORY[idx];
		}
		return Color.HSBtoRGB(((System.currentTimeMillis() % 2000) / 2000.0F + faza) % 1.0F, 1.0F, 1.0F) | 0xFF000000;
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		boolean naCelu = Modul.NIEBIESKI_CELOWNIK.wlaczony() && mc.crosshairPickEntity != null;
		if ((!Modul.WLASNY_CELOWNIK.wlaczony() && !naCelu) || mc.screen != null) {
			return;
		}
		int cx = mc.getWindow().getGuiScaledWidth() / 2;
		int cy = mc.getWindow().getGuiScaledHeight() / 2;
		int r = rozmiar();
		int c = naCelu ? 0xFF2D7DFF : kolor(0);
		switch (styl()) {
			case 0 -> { // plus z przerwą pośrodku
				g.fill(cx - r, cy, cx - 2, cy + 1, c);
				g.fill(cx + 2, cy, cx + r + 1, cy + 1, c);
				g.fill(cx, cy - r, cx + 1, cy - 2, c);
				g.fill(cx, cy + 2, cx + 1, cy + r + 1, c);
			}
			case 1 -> g.fill(cx - 1, cy - 1, cx + 2, cy + 2, c);
			case 2 -> {
				for (int i = 2; i <= r; i++) {
					g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, c);
					g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
					g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, c);
					g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
				}
			}
			default -> {
				int seg = 48;
				for (int i = 0; i < seg; i++) {
					double a = 2 * Math.PI * i / seg;
					int x = cx + (int) Math.round(Math.cos(a) * r);
					int y = cy + (int) Math.round(Math.sin(a) * r);
					g.fill(x, y, x + 1, y + 1, naCelu ? c : kolor((float) i / seg));
				}
			}
		}
	}
}
