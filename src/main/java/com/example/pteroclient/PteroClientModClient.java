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

	private static boolean przeciaga;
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
		int[] pL = Pozycje.pobierz(mc, Pozycje.Element.LISTA, szerL, wysL);
		int y = pL[1];
		for (Linia l : linie) {
			g.text(mc.font, l.tekst(), pL[0], y, l.kolor(), true);
			y += 11;
		}
		KlawiaturaHud.rysuj(g, mc);
		MyszHud.rysuj(g, mc);

		if (edytor) {
			edytor(g, mc, pL, szerL, wysL);
		} else {
			przeciaga = false;
		}
	}

	/** Ramki wokół elementów + przeciąganie myszą (obsługa co klatkę, więc ruch jest płynny). */
	private static void edytor(GuiGraphicsExtractor g, Minecraft mc, int[] pLista, int szerL, int wysL) {
		double sx = (double) mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
		double sy = (double) mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
		int mx = (int) (mc.mouseHandler.xpos() * sx);
		int my = (int) (mc.mouseHandler.ypos() * sy);
		boolean lpm = mc.mouseHandler.isLeftPressed();

		Pozycje.Element[] el = Pozycje.Element.values();
		int[][] rozm = {
				{ szerL, wysL, Modul.CPS.wlaczony() || Modul.FPS.wlaczony() || Modul.KOORDYNATY.wlaczony() || Modul.ZBROJA.wlaczony() ? 1 : 0 },
				{ KlawiaturaHud.SZEROKOSC, KlawiaturaHud.WYSOKOSC, Modul.KLAWIATURA.wlaczony() ? 1 : 0 },
				{ MyszHud.SZEROKOSC, MyszHud.WYSOKOSC, Modul.MYSZ.wlaczony() ? 1 : 0 } };

		if (!lpm) {
			if (przeciaga) {
				Konfiguracja.zapisz();
			}
			przeciaga = false;
		}
		for (int i = 0; i < el.length; i++) {
			int w = rozm[i][0];
			int h = rozm[i][1];
			int[] p = i == 0 ? pLista : Pozycje.pobierz(mc, el[i], w, h);
			boolean wlaczony = rozm[i][2] == 1;
			boolean nad = mx >= p[0] && mx < p[0] + w && my >= p[1] && my < p[1] + h;
			if (lpm && !lpmWczesniej && nad && !przeciaga && wlaczony) {
				przeciaga = true;
				przeciaganyElement = el[i];
				przesX = mx - p[0];
				przesY = my - p[1];
			}
			if (przeciaga && przeciaganyElement == el[i]) {
				Pozycje.ustaw(el[i], mx - przesX, my - przesY);
				p = Pozycje.pobierz(mc, el[i], w, h);
			}
			int kolor = !wlaczony ? 0xFF666666 : (przeciaga && przeciaganyElement == el[i]) ? 0xFF2D7DFF : nad ? 0xFFFFFF55 : 0xFFFFFFFF;
			g.fill(p[0] - 1, p[1] - 1, p[0] + w + 1, p[1], kolor);
			g.fill(p[0] - 1, p[1] + h, p[0] + w + 1, p[1] + h + 1, kolor);
			g.fill(p[0] - 1, p[1], p[0], p[1] + h, kolor);
			g.fill(p[0] + w, p[1], p[0] + w + 1, p[1] + h, kolor);
			g.text(mc.font, el[i].nazwa + (wlaczony ? "" : " (wyłączony)"), p[0], p[1] - 11, kolor, true);
		}
		lpmWczesniej = lpm;
	}
}
