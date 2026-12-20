package com.example.pteroclient;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Ekran edytora pozycji (ramki rysuje HUD w PteroClientModClient). Przeciągnij element, aby go przesunąć;
 * najedź na obrys i przeciągnij, aby zmienić rozmiar; ESC zapisuje i zamyka. Mysz obsługujemy zdarzeniami ekranu.
 */
public class PrzesuwanieScreen extends Screen {
	public static int mx;
	public static int my;
	public static int tryb; // 0 nic, 1 przesuwanie, 2 zmiana rozmiaru
	public static Pozycje.Element element;
	public static Pozycje.Element wybrany;
	private static final java.util.ArrayDeque<int[]> COFNIJ = new java.util.ArrayDeque<>(); // {element, x, y, skala%}
	private static boolean ctrlZBylo;
	public static String bufor = "";
	private static final boolean[] BYL = new boolean[12];
	private int przesX;
	private int przesY;

	public PrzesuwanieScreen() {
		super(Component.literal("Przesuwanie elementów"));
	}

	@Override
	protected void init() {
		tryb = 0;
		wybrany = null;
		bufor = "";
	}

	/** Wpisywanie rozmiaru w %: kliknij element, wpisz cyfry (10-250), Enter zatwierdza, Backspace kasuje. Sprawdzamy klawisze co tik. */
	public static void tick(net.minecraft.client.Minecraft mc) {
		if (!(mc.screen instanceof PrzesuwanieScreen)) {
			return;
		}
		// Ctrl+Z cofa ostatnie przesunięcie lub zmianę rozmiaru.
		boolean ctrl = com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 341) || com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 345);
		boolean z = ctrl && com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 90);
		if (z && !ctrlZBylo && !COFNIJ.isEmpty()) {
			int[] u = COFNIJ.pop();
			Pozycje.Element e = Pozycje.Element.values()[u[0]];
			Pozycje.ustaw(e, u[1], u[2]);
			Pozycje.ustawSkale(e, u[3] / 100.0F);
			Konfiguracja.zapisz();
		}
		ctrlZBylo = z;
		if (wybrany == null) {
			return;
		}
		for (int i = 0; i < 10; i++) {
			boolean d = com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 48 + i)
					|| com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 320 + i);
			if (d && !BYL[i] && bufor.length() < 3) {
				bufor += i;
			}
			BYL[i] = d;
		}
		boolean back = com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 259);
		if (back && !BYL[10] && !bufor.isEmpty()) {
			bufor = bufor.substring(0, bufor.length() - 1);
		}
		BYL[10] = back;
		boolean enter = com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 257)
				|| com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 335);
		if (enter && !BYL[11] && !bufor.isEmpty()) {
			int v = Math.max(10, Math.min(250, Integer.parseInt(bufor)));
			Pozycje.ustawSkale(wybrany, v / 100.0F);
			Konfiguracja.zapisz();
			bufor = "";
		}
		BYL[11] = enter;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent ev, boolean podwojne) {
		mx = (int) ev.x();
		my = (int) ev.y();
		if (ev.button() == 1) { // prawy przycisk: blokada elementu (zablokowany nie da się przesunąć)
			for (Pozycje.Element e : Pozycje.Element.values()) {
				if (!Pozycje.WLACZONY[e.ordinal()]) {
					continue;
				}
				int[] r = Pozycje.prostokat(this.minecraft, e);
				if (mx >= r[0] - 4 && mx < r[0] + r[2] + 4 && my >= r[1] - 4 && my < r[1] + r[3] + 4) {
					Pozycje.przelaczBlokade(e);
					return true;
				}
			}
		}
		if (ev.button() == 0) {
			for (Pozycje.Element e : Pozycje.Element.values()) {
				if (!Pozycje.WLACZONY[e.ordinal()]) {
					continue;
				}
				int[] r = Pozycje.prostokat(this.minecraft, e);
				boolean wEle = mx >= r[0] - 4 && mx < r[0] + r[2] + 4 && my >= r[1] - 4 && my < r[1] + r[3] + 4;
				boolean wSrodku = mx >= r[0] + 4 && mx < r[0] + r[2] - 4 && my >= r[1] + 4 && my < r[1] + r[3] - 4;
				if (wEle && Pozycje.zablokowany(e)) {
					return true; // zablokowany element: ignorujemy
				}
				if (wEle) {
					COFNIJ.push(new int[] { e.ordinal(), r[0], r[1], Math.round(Pozycje.skala(e) * 100) });
					while (COFNIJ.size() > 30) {
						COFNIJ.removeLast();
					}
					element = e;
					wybrany = e;
					bufor = "";
					tryb = wSrodku ? 1 : 2;
					przesX = mx - r[0];
					przesY = my - r[1];
					return true;
				}
			}
		}
		return super.mouseClicked(ev, podwojne);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent ev, double dx, double dy) {
		mx = (int) ev.x();
		my = (int) ev.y();
		if (tryb != 0 && element != null) {
			int i = element.ordinal();
			if (tryb == 1) {
				int[] rr = Pozycje.prostokat(this.minecraft, element);
				int[] sn = Pozycje.przyciagnij(this.minecraft, mx - przesX, my - przesY, rr[2], rr[3]);
				Pozycje.ustaw(element, sn[0], sn[1]);
			} else {
				int[] r = Pozycje.prostokat(this.minecraft, element);
				float nowa = Math.max((mx - r[0]) / (float) Math.max(1, Pozycje.BAZA_SZER[i]), (my - r[1]) / (float) Math.max(1, Pozycje.BAZA_WYS[i]));
				Pozycje.ustawSkale(element, nowa);
			}
			return true;
		}
		return super.mouseDragged(ev, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent ev) {
		if (tryb != 0) {
			tryb = 0;
			Konfiguracja.zapisz();
			return true;
		}
		return super.mouseReleased(ev);
	}

	@Override
	public void mouseMoved(double x, double y) {
		mx = (int) x;
		my = (int) y;
	}

	@Override
	public void onClose() {
		tryb = 0;
		Konfiguracja.zapisz();
		super.onClose();
	}
}
