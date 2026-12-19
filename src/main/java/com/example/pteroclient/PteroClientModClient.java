package com.example.pteroclient;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * PteroClient mod (klient): klawisz . otwiera GUI z modułami do walki (HUD: CPS, FPS, koordynaty, zbroja; Toggle Sprint).
 * Nic nie daje przewagi nad innymi graczami, to tylko informacje na ekranie i wygoda.
 */
public class PteroClientModClient implements ClientModInitializer {
	private static final int OTWORZ_GUI = 46; // GLFW_KEY_PERIOD = '.'
	private static final Deque<Long> KLIKNIECIA = new ArrayDeque<>();
	private static boolean kropkaBylaWcisnieta;
	private static boolean lpmBylWcisniety;

	@Override
	public void onInitializeClient() {
		Konfiguracja.wczytaj();
		EkranyHook.initialize();
		ClientTickEvents.END_CLIENT_TICK.register(PteroClientModClient::tick);
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide()) {
				Efekty.uderzenie(entity);
			}
			return InteractionResult.PASS;
		});
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("pteroclient", "moduly_hud"), PteroClientModClient::rysujHud);
	}

	private static void tick(Minecraft mc) {
		MojNick.tick(mc);
		EfektyUmierania.tick(mc);
		if (mc.player == null) {
			return;
		}
		// Klawisz . otwiera menu (tylko gdy żaden ekran nie jest otwarty, czyli nie przy pisaniu na czacie).
		boolean kropka = InputConstants.isKeyDown(mc.getWindow(), OTWORZ_GUI);
		if (kropka && !kropkaBylaWcisnieta && mc.screen == null) {
			mc.setScreen(new ModulyScreen());
		}
		kropkaBylaWcisnieta = kropka;

		// CPS: liczymy wciśnięcia lewego przycisku myszy.
		boolean lpm = mc.options.keyAttack.isDown();
		if (lpm && !lpmBylWcisniety) {
			KLIKNIECIA.addLast(System.currentTimeMillis());
		}
		lpmBylWcisniety = lpm;
		long teraz = System.currentTimeMillis();
		while (!KLIKNIECIA.isEmpty() && teraz - KLIKNIECIA.peekFirst() > 1000) {
			KLIKNIECIA.removeFirst();
		}

		Efekty.tickCel(mc);

		// Toggle Sprint: sprint włączony na stałe, gdy idziesz do przodu.
		if (Modul.TOGGLE_SPRINT.wlaczony() && mc.screen == null) {
			mc.options.keySprint.setDown(true);
		}
	}

	private record Linia(String tekst, int kolor) {
	}

	private static Pozycje.Element przeciaganyElement;
	private static int przesX, przesY;
	private static boolean lpmWczesniej;

	private static void rysujHud(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) {
			return;
		}
		float pt = delta.getGameTimeDeltaPartialTick(false);
		boolean edytor = mc.screen instanceof PrzesuwanieScreen;
		Efekty.rysujKolo(g, mc, pt);
		BlokHud.rysuj(g, mc, pt);
		InfoCelu.rysuj(g, mc, pt);
		CelownikHud.rysuj(g, mc);

		// Lista tekstowa (CPS, FPS, koordynaty, zbroja).
		java.util.List<Linia> linie = new java.util.ArrayList<>();
		if (Modul.CPS.wlaczony()) {
			linie.add(new Linia("CPS: " + KLIKNIECIA.size(), 0xFFFFFFFF));
		}
		if (Modul.FPS.wlaczony()) {
			linie.add(new Linia("FPS: " + mc.getFps(), 0xFFFFFFFF));
		}
		if (Modul.KOORDYNATY.wlaczony()) {
			linie.add(new Linia(String.format("XYZ: %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), 0xFFFFFFFF));
		}
		if (Modul.ZBROJA.wlaczony()) {
			EquipmentSlot[] sloty = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
			String[] nazwy = { "Hełm", "Napierśnik", "Spodnie", "Buty" };
			for (int i = 0; i < sloty.length; i++) {
				ItemStack s = mc.player.getItemBySlot(sloty[i]);
				if (s.isEmpty()) {
					continue;
				}
				String tekst = nazwy[i] + ": ";
				int kolor = 0xFFFFFFFF;
				if (s.getMaxDamage() > 0) {
					int zostalo = s.getMaxDamage() - s.getDamageValue();
					tekst += zostalo + "/" + s.getMaxDamage();
					kolor = zostalo * 4 < s.getMaxDamage() ? 0xFFFF5555 : 0xFFFFFFFF;
				} else {
					tekst += "niezniszczalny";
				}
				linie.add(new Linia(tekst, kolor));
			}
		}
		if (edytor && linie.isEmpty()) {
			linie.add(new Linia("(lista pusta: włącz CPS/FPS/XYZ/zbroję)", 0xFFAAAAAA));
		}
		int szerL = 10;
		for (Linia l : linie) {
			szerL = Math.max(szerL, mc.font.width(l.tekst()));
		}
		int wysL = Math.max(11, linie.size() * 11);
		float skalaL = Pozycje.skala(Pozycje.Element.LISTA);
		int[] pL = Pozycje.pobierz(mc, Pozycje.Element.LISTA, Math.round(szerL * skalaL), Math.round(wysL * skalaL));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) pL[0], (float) pL[1]);
			g.pose().scale(skalaL, skalaL);
			int y = 0;
			for (Linia l : linie) {
				g.text(mc.font, l.tekst(), 0, y, l.kolor(), true);
				y += 11;
			}
		} finally {
			g.pose().popMatrix();
		}
		KlawiaturaHud.rysuj(g, mc);
		MyszHud.rysuj(g, mc);

		if (edytor) {
			edytor(g, mc, szerL, wysL);
		} else {
			tryb = 0;
		}
	}

	private static int tryb; // 0 nic, 1 przesuwanie, 2 zmiana rozmiaru

	/**
	 * Edytor: złap element i przesuń; najedź na obrys i przeciągnij, żeby zmienić rozmiar.
	 * Obsługa co klatkę, więc ruch jest płynny. ESC kończy.
	 */
	private static void edytor(GuiGraphicsExtractor g, Minecraft mc, int szerL, int wysL) {
		double sx = (double) mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
		double sy = (double) mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
		int mx = (int) (mc.mouseHandler.xpos() * sx);
		int my = (int) (mc.mouseHandler.ypos() * sy);
		boolean lpm = mc.mouseHandler.isLeftPressed();

		Pozycje.Element[] el = Pozycje.Element.values();
		int[][] baza = {
				{ szerL, wysL, Modul.CPS.wlaczony() || Modul.FPS.wlaczony() || Modul.KOORDYNATY.wlaczony() || Modul.ZBROJA.wlaczony() ? 1 : 0 },
				{ KlawiaturaHud.SZEROKOSC, KlawiaturaHud.WYSOKOSC, Modul.KLAWIATURA.wlaczony() ? 1 : 0 },
				{ MyszHud.SZEROKOSC, MyszHud.WYSOKOSC, Modul.MYSZ.wlaczony() ? 1 : 0 } };

		if (!lpm) {
			if (tryb != 0) {
				Konfiguracja.zapisz();
			}
			tryb = 0;
		}
		g.text(mc.font, "Przeciągnij element, aby go przesunąć. Najedź na obrys i przeciągnij, aby zmienić rozmiar. ESC = zapisz i wyjdź.",
				6, 4, 0xFFFFFFFF, true);
		final int krawedz = 4;
		for (int i = 0; i < el.length; i++) {
			float s = Pozycje.skala(el[i]);
			int w = Math.round(baza[i][0] * s);
			int h = Math.round(baza[i][1] * s);
			int[] p = Pozycje.pobierz(mc, el[i], w, h);
			boolean wlaczony = baza[i][2] == 1;
			boolean wEle = mx >= p[0] - krawedz && mx < p[0] + w + krawedz && my >= p[1] - krawedz && my < p[1] + h + krawedz;
			boolean wSrodku = mx >= p[0] + krawedz && mx < p[0] + w - krawedz && my >= p[1] + krawedz && my < p[1] + h - krawedz;
			boolean naObrysie = wEle && !wSrodku;
			if (lpm && !lpmWczesniej && wEle && tryb == 0 && wlaczony) {
				tryb = naObrysie ? 2 : 1;
				przeciaganyElement = el[i];
				przesX = mx - p[0];
				przesY = my - p[1];
			}
			boolean aktywny = tryb != 0 && przeciaganyElement == el[i];
			if (aktywny && tryb == 1) {
				Pozycje.ustaw(el[i], mx - przesX, my - przesY);
			} else if (aktywny && tryb == 2) {
				float nowa = Math.max((mx - p[0]) / (float) baza[i][0], (my - p[1]) / (float) baza[i][1]);
				Pozycje.ustawSkale(el[i], nowa);
			}
			s = Pozycje.skala(el[i]);
			w = Math.round(baza[i][0] * s);
			h = Math.round(baza[i][1] * s);
			p = Pozycje.pobierz(mc, el[i], w, h);
			int kolor = !wlaczony ? 0xFF666666 : aktywny ? 0xFF2D7DFF : naObrysie ? 0xFF55FF55 : wEle ? 0xFFFFFF55 : 0xFFFFFFFF;
			g.fill(p[0] - 1, p[1] - 1, p[0] + w + 1, p[1], kolor);
			g.fill(p[0] - 1, p[1] + h, p[0] + w + 1, p[1] + h + 1, kolor);
			g.fill(p[0] - 1, p[1], p[0], p[1] + h, kolor);
			g.fill(p[0] + w, p[1], p[0] + w + 1, p[1] + h, kolor);
			g.text(mc.font, el[i].nazwa + " " + Math.round(s * 100) + "%" + (wlaczony ? "" : " (wyłączony)"), p[0], p[1] - 11, kolor, true);
		}
		lpmWczesniej = lpm;
	}
}
