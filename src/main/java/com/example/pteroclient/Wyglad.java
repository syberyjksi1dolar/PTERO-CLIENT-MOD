package com.example.pteroclient;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Wygląd paneli HUD: kolor motywu, kolor akcentu, przezroczystość i zaokrąglenie rogów (ustawiane w zakładce Wygląd). */
public final class Wyglad {
	public static final String[] MOTYWY_NAZWY = { "czarny", "granatowy", "ciemnozielony", "fioletowy", "ciemnoczerwony", "szary" };
	private static final int[] MOTYWY = { 0x000000, 0x0A1633, 0x0A2A14, 0x23103A, 0x3A0A0A, 0x2A2A2A };
	public static final String[] AKCENTY_NAZWY = { "niebieski", "zielony", "czerwony", "fioletowy", "żółty", "różowy" };
	private static final int[] AKCENTY = { 0x2D7DFF, 0x33DD55, 0xFF4444, 0xAA55FF, 0xFFDD33, 0xFF66BB };
	public static final int[] PRZEZROCZYSTOSC = { 25, 50, 75, 100 };
	public static final int[] ZAOKRAGLENIA = { 0, 2, 4, 6 };

	private Wyglad() {
	}

	public static int motyw() {
		return Math.max(0, Math.min(MOTYWY.length - 1, Konfiguracja.liczba("wyglad.motyw", 0)));
	}

	public static final String[] ZESTAWY_NAZWY = { "Nocny", "Neon", "Las", "Krew", "Ocean" };
	// {motyw, akcent RGB, zaokrąglenie}
	private static final int[][] ZESTAWY = { { 0, 0x2D7DFF, 0 }, { 3, 0xFF66BB, 4 }, { 2, 0x33DD55, 2 }, { 4, 0xFF4444, 2 }, { 1, 0x33CCFF, 4 } };

	public static int zestaw() {
		return Math.max(0, Math.min(ZESTAWY.length - 1, Konfiguracja.liczba("wyglad.zestaw", 0)));
	}

	/** Kolejny gotowy zestaw motywu (kolor tła, akcent i zaokrąglenie jednym kliknięciem). */
	public static void nastepnyZestaw() {
		int z = (Konfiguracja.ma("wyglad.zestaw") ? zestaw() + 1 : 0) % ZESTAWY.length;
		Konfiguracja.ustawLiczbe("wyglad.zestaw", z);
		Konfiguracja.ustawLiczbe("wyglad.motyw", ZESTAWY[z][0]);
		Konfiguracja.ustawLiczbe("wyglad.akcentRGB", ZESTAWY[z][1]);
		Konfiguracja.ustawLiczbe("wyglad.zaokr", ZESTAWY[z][2]);
		Konfiguracja.zapisz();
	}

	/** Własny kolor akcentu (RGB) z suwaków; -1 = użyj koloru z listy. */
	public static int akcentRgb() {
		return Konfiguracja.ma("wyglad.akcentRGB") ? (Konfiguracja.liczba("wyglad.akcentRGB", 0x2D7DFF) & 0xFFFFFF) : -1;
	}

	public static int akcentSkladowa(int numer) { // 0 = R, 1 = G, 2 = B
		int c = akcentRgb() >= 0 ? akcentRgb() : AKCENTY[akcentIdx()];
		return (c >> (16 - 8 * numer)) & 255;
	}

	public static void ustawSkladowa(int numer, int wartosc) {
		int c = akcentRgb() >= 0 ? akcentRgb() : AKCENTY[akcentIdx()];
		int maska = 255 << (16 - 8 * numer);
		c = (c & ~maska) | (Math.max(0, Math.min(255, wartosc)) << (16 - 8 * numer));
		Konfiguracja.ustawLiczbe("wyglad.akcentRGB", c);
		Konfiguracja.zapisz();
	}

	public static int akcentIdx() {
		return Math.max(0, Math.min(AKCENTY.length - 1, Konfiguracja.liczba("wyglad.akcent", 0)));
	}

	public static int przezroczystosc() {
		return Konfiguracja.liczba("wyglad.przezr", 100);
	}

	public static int zaokraglenie() {
		return Konfiguracja.liczba("wyglad.zaokr", 0);
	}

	public static void nastepnyMotyw() {
		Konfiguracja.ustawLiczbe("wyglad.motyw", (motyw() + 1) % MOTYWY.length);
		Konfiguracja.zapisz();
	}

	public static void nastepnyAkcent() {
		Konfiguracja.usun("wyglad.akcentRGB"); // wybór z listy wyłącza własny kolor
		Konfiguracja.ustawLiczbe("wyglad.akcent", (akcentIdx() + 1) % AKCENTY.length);
		Konfiguracja.zapisz();
	}

	public static void nastepnaPrzezroczystosc() {
		int i = 0;
		for (int k = 0; k < PRZEZROCZYSTOSC.length; k++) {
			if (PRZEZROCZYSTOSC[k] == przezroczystosc()) {
				i = k;
			}
		}
		Konfiguracja.ustawLiczbe("wyglad.przezr", PRZEZROCZYSTOSC[(i + 1) % PRZEZROCZYSTOSC.length]);
		Konfiguracja.zapisz();
	}

	public static void nastepneZaokraglenie() {
		int i = 0;
		for (int k = 0; k < ZAOKRAGLENIA.length; k++) {
			if (ZAOKRAGLENIA[k] == zaokraglenie()) {
				i = k;
			}
		}
		Konfiguracja.ustawLiczbe("wyglad.zaokr", ZAOKRAGLENIA[(i + 1) % ZAOKRAGLENIA.length]);
		Konfiguracja.zapisz();
	}

	/** Kolor akcentu (np. wciśnięty klawisz, pasek powiadomienia) z pełną nieprzezroczystością. */
	public static int akcent() {
		return 0xFF000000 | (akcentRgb() >= 0 ? akcentRgb() : AKCENTY[akcentIdx()]);
	}

	/** Kolor tła panelu; bazowaAlfa to nieprzezroczystość panelu przy 100% (255 = pełny, 170 = lekko przezroczysty). */
	public static int tlo(int bazowaAlfa) {
		int a = Math.max(0, Math.min(255, bazowaAlfa * przezroczystosc() / 100));
		return (a << 24) | MOTYWY[motyw()];
	}

	/** Prostokąt z zaokrąglonymi rogami (zaokrąglenie z ustawień). */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
		int r = Math.min(zaokraglenie(), Math.min(w, h) / 2);
		if (r <= 0) {
			g.fill(x, y, x + w, y + h, argb);
			return;
		}
		for (int i = 0; i < r; i++) {
			double d = r - i - 0.5;
			int wciecie = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - d * d)));
			g.fill(x + wciecie, y + i, x + w - wciecie, y + i + 1, argb);
			g.fill(x + wciecie, y + h - i - 1, x + w - wciecie, y + h - i, argb);
		}
		g.fill(x, y + r, x + w, y + h - r, argb);
	}
}
