package com.example.pteroclient;

import net.minecraft.client.Minecraft;

/** Elementy HUD, które można przesuwać w edytorze (pozycje zapisują się w konfiguracji). */
public final class Pozycje {
	public enum Element {
		LISTA("Lista (CPS, FPS, koordynaty, zbroja)"),
		KLAWIATURA("Klawiatura"),
		MYSZ("Mysz"),
		EKWIPUNEK("Ekwipunek"),
		EFEKTY("Panel efektów");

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

	public static void resetuj() {
		for (Element e : Element.values()) {
			Konfiguracja.usun("poz." + e.name() + ".x");
			Konfiguracja.usun("poz." + e.name() + ".y");
			Konfiguracja.usun("poz." + e.name() + ".s");
		}
		Konfiguracja.zapisz();
	}
}
