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
		Konfiguracja.usun("wyglad.tloRGB");
		Konfiguracja.ustawLiczbe("wyglad.motyw", ZESTAWY[z][0]);
		Konfiguracja.ustawLiczbe("wyglad.akcentRGB", ZESTAWY[z][1]);
		Konfiguracja.ustawLiczbe("wyglad.zaokr", ZESTAWY[z][2]);
		Konfiguracja.zapisz();
	}

	/** Własny kolor akcentu (RGB) z suwaków; -1 = użyj koloru z listy. */
	public static boolean teczowy() {
		return Konfiguracja.liczba("wyglad.teczowy", 0) != 0;
	}

	public static void przelaczTeczowy() {
		Konfiguracja.ustawLiczbe("wyglad.teczowy", teczowy() ? 0 : 1);
		Konfiguracja.zapisz();
	}

	// --- Własne zestawy motywów zapisane pod nazwą (do 6) ---
	public static final int MAX_ZESTAWOW = 6;

	public static int liczbaZestawow() {
		return Math.max(0, Math.min(MAX_ZESTAWOW, Konfiguracja.liczba("zestawy.n", 0)));
	}

	public static String nazwaZestawu(int i) {
		return Konfiguracja.tekst("zestaw." + i + ".nazwa", "?");
	}

	public static void zapiszZestaw(String nazwa) {
		String n = nazwa == null || nazwa.isBlank() ? "Zestaw " + (liczbaZestawow() + 1) : nazwa.trim();
		int ile = liczbaZestawow();
		int i = ile;
		for (int k = 0; k < ile; k++) { // ta sama nazwa nadpisuje istniejący zestaw
			if (nazwaZestawu(k).equalsIgnoreCase(n)) {
				i = k;
			}
		}
		if (i >= MAX_ZESTAWOW) {
			return; // brak miejsca
		}
		Konfiguracja.ustawTekst("zestaw." + i + ".nazwa", n);
		Konfiguracja.ustawLiczbe("zestaw." + i + ".motyw", motyw());
		Konfiguracja.ustawLiczbe("zestaw." + i + ".rgb", akcentRgb() >= 0 ? akcentRgb() : AKCENTY[akcentIdx()]);
		Konfiguracja.ustawLiczbe("zestaw." + i + ".tlo", tloRgb());
		Konfiguracja.ustawLiczbe("zestaw." + i + ".zaokr", zaokraglenie());
		Konfiguracja.ustawLiczbe("zestaw." + i + ".przezr", przezroczystosc());
		Konfiguracja.ustawLiczbe("zestaw." + i + ".teczowy", teczowy() ? 1 : 0);
		if (i == ile) {
			Konfiguracja.ustawLiczbe("zestawy.n", ile + 1);
		}
		Konfiguracja.zapisz();
	}

	public static void wczytajZestaw(int i) {
		if (i < 0 || i >= liczbaZestawow()) {
			return;
		}
		Konfiguracja.ustawLiczbe("wyglad.motyw", Konfiguracja.liczba("zestaw." + i + ".motyw", 0));
		Konfiguracja.ustawLiczbe("wyglad.akcentRGB", Konfiguracja.liczba("zestaw." + i + ".rgb", 0x2D7DFF));
		int tlo = Konfiguracja.liczba("zestaw." + i + ".tlo", -1);
		if (tlo >= 0) {
			Konfiguracja.ustawLiczbe("wyglad.tloRGB", tlo);
		} else {
			Konfiguracja.usun("wyglad.tloRGB");
		}
		Konfiguracja.ustawLiczbe("wyglad.zaokr", Konfiguracja.liczba("zestaw." + i + ".zaokr", 0));
		Konfiguracja.ustawLiczbe("wyglad.przezr", Konfiguracja.liczba("zestaw." + i + ".przezr", 100));
		Konfiguracja.ustawLiczbe("wyglad.teczowy", Konfiguracja.liczba("zestaw." + i + ".teczowy", 0));
		Konfiguracja.zapisz();
	}

	public static void usunZestaw(int i) {
		int ile = liczbaZestawow();
		if (i < 0 || i >= ile) {
			return;
		}
		for (int k = i; k < ile - 1; k++) { // przesuwamy kolejne zestawy w górę
			for (String pole : new String[] { "motyw", "rgb", "tlo", "zaokr", "przezr", "teczowy" }) {
				Konfiguracja.ustawLiczbe("zestaw." + k + "." + pole, Konfiguracja.liczba("zestaw." + (k + 1) + "." + pole, 0));
			}
			Konfiguracja.ustawTekst("zestaw." + k + ".nazwa", nazwaZestawu(k + 1));
		}
		Konfiguracja.ustawLiczbe("zestawy.n", ile - 1);
		Konfiguracja.zapisz();
	}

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
		Konfiguracja.usun("wyglad.tloRGB");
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
		if (teczowy()) {
			return java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000.0F, 0.85F, 1.0F) | 0xFF000000;
		}
		return 0xFF000000 | (akcentRgb() >= 0 ? akcentRgb() : AKCENTY[akcentIdx()]);
	}

	/** Kolor tła panelu; bazowaAlfa to nieprzezroczystość panelu przy 100% (255 = pełny, 170 = lekko przezroczysty). */
	public static int tlo(int bazowaAlfa) {
		int a = Math.max(0, Math.min(255, bazowaAlfa * przezroczystosc() / 100));
		return (a << 24) | tloRgbAktualne();
	}

	/** Własny kolor tła panelu (RGB) z suwaków; -1 = kolor z motywu. */
	public static int tloRgb() {
		return Konfiguracja.ma("wyglad.tloRGB") ? (Konfiguracja.liczba("wyglad.tloRGB", 0) & 0xFFFFFF) : -1;
	}

	public static int tloRgbAktualne() {
		return tloRgb() >= 0 ? tloRgb() : MOTYWY[motyw()];
	}

	public static int tloSkladowa(int numer) {
		return (tloRgbAktualne() >> (16 - 8 * numer)) & 255;
	}

	public static void ustawTloSkladowa(int numer, int wartosc) {
		int c = tloRgbAktualne();
		int maska = 255 << (16 - 8 * numer);
		c = (c & ~maska) | (Math.max(0, Math.min(255, wartosc)) << (16 - 8 * numer));
		Konfiguracja.ustawLiczbe("wyglad.tloRGB", c);
		Konfiguracja.zapisz();
	}

	// --- Obramowanie paneli w kolorze akcentu: 0 = brak, 1 = 1 px, 2 = 2 px ---
	public static int ramka() {
		return Math.max(0, Math.min(2, Konfiguracja.liczba("wyglad.ramka", 0)));
	}

	public static void nastepnaRamka() {
		Konfiguracja.ustawLiczbe("wyglad.ramka", (ramka() + 1) % 3);
		Konfiguracja.zapisz();
	}

	// --- Eksport i import motywu jako tekst ---
	public static String eksport() {
		return String.format("PCM1;%d;%d;%d;%d;%d;%d;%d", motyw(), akcentRgb() >= 0 ? akcentRgb() : AKCENTY[akcentIdx()], tloRgb(),
				zaokraglenie(), przezroczystosc(), teczowy() ? 1 : 0, ramka());
	}

	/** Wczytuje motyw z tekstu utworzonego przez eksport(); zwraca false, jeśli tekst jest nieprawidłowy. */
	public static boolean importuj(String tekst) {
		try {
			String[] p = tekst.trim().split(";");
			if (p.length != 8 || !p[0].equals("PCM1")) {
				return false;
			}
			int[] v = new int[7];
			for (int i = 0; i < 7; i++) {
				v[i] = Integer.parseInt(p[i + 1].trim());
			}
			Konfiguracja.ustawLiczbe("wyglad.motyw", Math.max(0, Math.min(MOTYWY.length - 1, v[0])));
			Konfiguracja.ustawLiczbe("wyglad.akcentRGB", v[1] & 0xFFFFFF);
			if (v[2] >= 0) {
				Konfiguracja.ustawLiczbe("wyglad.tloRGB", v[2] & 0xFFFFFF);
			} else {
				Konfiguracja.usun("wyglad.tloRGB");
			}
			Konfiguracja.ustawLiczbe("wyglad.zaokr", Math.max(0, Math.min(12, v[3])));
			Konfiguracja.ustawLiczbe("wyglad.przezr", Math.max(10, Math.min(100, v[4])));
			Konfiguracja.ustawLiczbe("wyglad.teczowy", v[5] != 0 ? 1 : 0);
			Konfiguracja.ustawLiczbe("wyglad.ramka", Math.max(0, Math.min(2, v[6])));
			Konfiguracja.zapisz();
			return true;
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** Prostokąt z zaokrąglonymi rogami (zaokrąglenie z ustawień). */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
		panelBezRamki(g, x, y, w, h, argb);
		int b = ramka();
		if (b > 0 && (argb >>> 24) > 16) {
			int r = Math.min(zaokraglenie(), Math.min(w, h) / 2);
			int k = (Math.max(32, argb >>> 24) << 24) | (akcent() & 0xFFFFFF);
			g.fill(x + r, y, x + w - r, y + b, k);
			g.fill(x + r, y + h - b, x + w - r, y + h, k);
			g.fill(x, y + r, x + b, y + h - r, k);
			g.fill(x + w - b, y + r, x + w, y + h - r, k);
		}
	}

	private static void panelBezRamki(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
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
