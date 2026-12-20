package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Cały ekwipunek (plecak + hotbar) na ekranie, bez otwierania go. */
public final class EkwipunekHud {
	private static final int SLOT = 18;
	private static final int MARGINES = 3;
	public static final int SZEROKOSC = 9 * SLOT + MARGINES * 2;
	public static final int WYSOKOSC = 4 * SLOT + MARGINES * 3 + 2;

	private EkwipunekHud() {
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Modul.EKWIPUNEK.wlaczony() || mc.player == null) {
			return;
		}
		float skala = Pozycje.skala(Pozycje.Element.EKWIPUNEK);
		int[] poz = Pozycje.pobierz(mc, Pozycje.Element.EKWIPUNEK, Math.round(SZEROKOSC * skala), Math.round(WYSOKOSC * skala));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) poz[0], (float) poz[1]);
			g.pose().scale(skala, skala);
			Wyglad.panel(g, 0, 0, SZEROKOSC, WYSOKOSC, Wyglad.tlo(170));
			var inv = mc.player.getInventory();
			// plecak: sloty 9..35 (3 rzędy), pod nim hotbar: sloty 0..8
			for (int i = 0; i < 36; i++) {
				int rzad = i < 9 ? 3 : (i - 9) / 9;
				int kol = i % 9;
				int x = MARGINES + kol * SLOT;
				int y = MARGINES + rzad * SLOT + (rzad == 3 ? MARGINES - 1 : 0);
				g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0xFF202020);
				ItemStack s = inv.getItem(i);
				if (!s.isEmpty()) {
					g.item(s, x, y);
					g.itemDecorations(mc.font, s, x, y);
				}
			}
		} finally {
			g.pose().popMatrix();
		}
	}
}
