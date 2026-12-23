package com.example.pteroclient;

import net.minecraft.client.Minecraft;

/** Elementy HUD, które można przesuwać w edytorze (pozycje zapisują się w konfiguracji). */
public final class Pozycje {
	public enum Element {
		LISTA("Lista (CPS, FPS, koordynaty, zbroja)"),
		KLAWIATURA("Klawiatura"),
		MYSZ("Mysz"),
		EKWIPUNEK("Ekwipunek"),
		EFEKTY("Panel efektów"),
		MINIMAPA("Minimapa"),
		SCOREBOARD("Scoreboard");

		public final String nazwa;

		Element(String nazwa) {
			this.nazwa = nazwa;
		}
	}

	/** Bazowe rozmiary i widoczność elementów (uzupełnia je HUD co klatkę; używa ich edytor). */
	public static final int[] BAZA_SZER = new int[Element.values().length];
	public static final int[] BAZA_WYS = new int[Element.values().length];
	public static final boolean[] WLACZONY = new boolean[Element.values().length];

	private Pozycje() {
	}

	public static int[] domyslna(Minecraft mc, Element e, int szer, int wys) {
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		return switch (e) {
			case LISTA -> new int[] { 6, 6 };
			case KLAWIATURA -> new int[] { w - szer - 6, h - wys - 30 };
			case EKWIPUNEK -> new int[] { 6, 70 };
			case EFEKTY -> new int[] { w - szer - 6, 40 };
			case MINIMAPA -> new int[] { w - szer - 6, 6 };
			case SCOREBOARD -> new int[] { w - szer - 6, h / 2 - wys / 2 };
			case MYSZ -> new int[] { w - KlawiaturaHud.SZEROKOSC - 6 - szer - 6, h - wys - 30 };
		};
	}

	public static int[] pobierz(Minecraft mc, Element e, int szer, int wys) {
		int[] d = domyslna(mc, e, szer, wys);
		int x = Konfiguracja.liczba("poz." + e.name() + ".x", d[0]);
		int y = Konfiguracja.liczba("poz." + e.name() + ".y", d[1]);
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		x = Math.max(0, Math.min(w - szer, x));
		y = Math.max(0, Math.min(h - wys, y));
		return new int[] { x, y };
	}

	/** {x, y, szerokość, wysokość} elementu z uwzględnieniem skali. */
	public static int[] prostokat(Minecraft mc, Element e) {
		int i = e.ordinal();
		float s = skala(e);
		int w = Math.max(1, Math.round(BAZA_SZER[i] * s));
		int h = Math.max(1, Math.round(BAZA_WYS[i] * s));
		int[] p = pobierz(mc, e, w, h);
		return new int[] { p[0], p[1], w, h };
	}

	public static boolean zablokowany(Element e) {
		return Konfiguracja.liczba("poz." + e.name() + ".lock", 0) != 0;
	}

	public static void przelaczBlokade(Element e) {
		Konfiguracja.ustawLiczbe("poz." + e.name() + ".lock", zablokowany(e) ? 0 : 1);
		Konfiguracja.zapisz();
	}

	public static boolean przyciaganie() {
		return Konfiguracja.liczba("przesuw.snap", 1) != 0;
	}

	public static void przelaczPrzyciaganie() {
		Konfiguracja.ustawLiczbe("przesuw.snap", przyciaganie() ? 0 : 1);
		Konfiguracja.zapisz();
	}

	/** Przyciąga pozycję do krawędzi ekranu, jego środka (w poziomie i pionie) oraz siatki 5 px. */
	public static int[] przyciagnij(Minecraft mc, int x, int y, int szer, int wys) {
		if (!przyciaganie()) {
			return new int[] { x, y };
		}
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		final int prog = 6;
		int nx = Math.round(x / 5.0F) * 5;
		int ny = Math.round(y / 5.0F) * 5;
		if (Math.abs(x) <= prog) {
			nx = 0;
		} else if (Math.abs(x + szer - w) <= prog) {
			nx = w - szer;
		} else if (Math.abs(x + szer / 2 - w / 2) <= prog) {
			nx = w / 2 - szer / 2;
		}
		if (Math.abs(y) <= prog) {
			ny = 0;
		} else if (Math.abs(y + wys - h) <= prog) {
			ny = h - wys;
		} else if (Math.abs(y + wys / 2 - h / 2) <= prog) {
			ny = h / 2 - wys / 2;
		}
		return new int[] { nx, ny };
	}

	public static void ustaw(Element e, int x, int y) {
		Konfiguracja.ustawLiczbe("poz." + e.name() + ".x", x);
		Konfiguracja.ustawLiczbe("poz." + e.name() + ".y", y);
	}

	public static float skala(Element e) {
		return Konfiguracja.liczba("poz." + e.name() + ".s", 100) / 100.0F;
	}

	public static void ustawSkale(Element e, float s) {
		float c = Math.max(0.10F, Math.min(2.50F, s));
		Konfiguracja.ustawLiczbe("poz." + e.name() + ".s", Math.round(c * 100));
	}

	public static final String[] SZABLONY = { "Minimal", "PvP", "Streamer", "Własny" };
	public static int szablonIdx;

	/** Szablon: 0 Minimal (małe), 1 PvP (normalne), 2 Streamer (duże) – pozycje wracają do domyślnych; 3 = własny zapisany układ. */
	public static void zaladujSzablon(int i) {
		if (i == 3) {
			String d = Konfiguracja.tekst("skrot.szablon", "");
			if (d.isEmpty()) {
				return;
			}
			for (String para : d.split(";")) {
				String[] p = para.split(",");
				if (p.length != 4) {
					continue;
				}
				try {
					Element e = Element.valueOf(p[0]);
					if (p[1].equals("n")) {
						Konfiguracja.usun("poz." + e.name() + ".x");
						Konfiguracja.usun("poz." + e.name() + ".y");
					} else {
						ustaw(e, Integer.parseInt(p[1]), Integer.parseInt(p[2]));
					}
					Konfiguracja.ustawLiczbe("poz." + e.name() + ".s", Integer.parseInt(p[3]));
				} catch (IllegalArgumentException ex) {
					// nieznany element: pomijamy
				}
			}
			Konfiguracja.zapisz();
			return;
		}
		int s = i == 0 ? 70 : i == 2 ? 130 : 100;
		for (Element e : Element.values()) {
			Konfiguracja.usun("poz." + e.name() + ".x");
			Konfiguracja.usun("poz." + e.name() + ".y");
			ustawSkale(e, s / 100.0F);
		}
		Konfiguracja.zapisz();
	}

	public static void zapiszWlasny() {
		StringBuilder sb = new StringBuilder();
		for (Element e : Element.values()) {
			boolean ma = Konfiguracja.ma("poz." + e.name() + ".x");
			sb.append(e.name()).append(',').append(ma ? Konfiguracja.liczba("poz." + e.name() + ".x", 0) : "n").append(',')
					.append(ma ? Konfiguracja.liczba("poz." + e.name() + ".y", 0) : "n").append(',').append(Math.round(skala(e) * 100)).append(';');
		}
		Konfiguracja.ustawTekst("skrot.szablon", sb.toString());
		Konfiguracja.zapisz();
	}

	public static boolean maWlasny() {
		return !Konfiguracja.tekst("skrot.szablon", "").isEmpty();
	}

	public static boolean wszystkieZablokowane() {
		for (Element e : Element.values()) {
			if (!zablokowany(e)) {
				return false;
			}
		}
		return true;
	}

	public static void ustawBlokady(boolean v) {
		for (Element e : Element.values()) {
			Konfiguracja.ustawLiczbe("poz." + e.name() + ".lock", v ? 1 : 0);
		}
		Konfiguracja.zapisz();
	}

	private static String budujUklad() {
		StringBuilder sb = new StringBuilder();
		for (Element e : Element.values()) {
			boolean ma = Konfiguracja.ma("poz." + e.name() + ".x");
			sb.append(e.name()).append(',').append(ma ? Konfiguracja.liczba("poz." + e.name() + ".x", 0) : "n").append(',')
					.append(ma ? Konfiguracja.liczba("poz." + e.name() + ".y", 0) : "n").append(',').append(Math.round(skala(e) * 100)).append(';');
		}
		return sb.toString();
	}

	public static String eksportUkladu() {
		return "PCL1;" + budujUklad();
	}

	public static boolean importujUklad(String kod) {
		if (kod == null || !kod.startsWith("PCL1;")) {
			return false;
		}
		boolean cokolwiek = false;
		for (String para : kod.substring(5).split(";")) {
			String[] p = para.split(",");
			if (p.length != 4) {
				continue;
			}
			try {
				Element e = Element.valueOf(p[0]);
				if (p[1].equals("n")) {
					Konfiguracja.usun("poz." + e.name() + ".x");
					Konfiguracja.usun("poz." + e.name() + ".y");
				} else {
					ustaw(e, Integer.parseInt(p[1]), Integer.parseInt(p[2]));
				}
				Konfiguracja.ustawLiczbe("poz." + e.name() + ".s", Integer.parseInt(p[3]));
				cokolwiek = true;
			} catch (IllegalArgumentException ex) {
				// pomijamy błędny element
			}
		}
		Konfiguracja.zapisz();
		return cokolwiek;
	}

	/** Wyrównanie wszystkich elementów w poziomie: 0 do lewej, 1 do środka, 2 do prawej. */
	public static void wyrownaj(Minecraft mc, int tryb) {
		int w = mc.getWindow().getGuiScaledWidth();
		for (Element e : Element.values()) {
			int[] r = prostokat(mc, e);
			int nx = tryb == 0 ? 6 : tryb == 1 ? (w - r[2]) / 2 : w - r[2] - 6;
			ustaw(e, nx, r[1]);
		}
		Konfiguracja.zapisz();
	}

	public static void resetuj() {
		for (Element e : Element.values()) {
			Konfiguracja.usun("poz." + e.name() + ".x");
			Konfiguracja.usun("poz." + e.name() + ".y");
			Konfiguracja.usun("poz." + e.name() + ".s");
		}
		Konfiguracja.zapisz();
	}
}
