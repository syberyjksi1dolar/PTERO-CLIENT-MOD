package com.example.pteroclient;

import net.minecraft.client.Minecraft;

/** Elementy HUD, które można przesuwać w edytorze (pozycje zapisują się w konfiguracji). */
public final class Pozycje {
	public enum Element {
		LISTA("Lista (CPS, FPS, koordynaty, zbroja)"),
		KLAWIATURA("Klawiatura"),
		MYSZ("Mysz");

		public final String nazwa;

		Element(String nazwa) {
			this.nazwa = nazwa;
		}
	}

	private Pozycje() {
	}

	public static int[] domyslna(Minecraft mc, Element e, int szer, int wys) {
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		return switch (e) {
			case LISTA -> new int[] { 6, 6 };
			case KLAWIATURA -> new int[] { w - szer - 6, h - wys - 30 };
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

	public static void ustaw(Element e, int x, int y) {
		Konfiguracja.ustawLiczbe("poz." + e.name() + ".x", x);
		Konfiguracja.ustawLiczbe("poz." + e.name() + ".y", y);
	}

	public static void resetuj() {
		for (Element e : Element.values()) {
			Konfiguracja.usun("poz." + e.name() + ".x");
			Konfiguracja.usun("poz." + e.name() + ".y");
		}
		Konfiguracja.zapisz();
	}
}
