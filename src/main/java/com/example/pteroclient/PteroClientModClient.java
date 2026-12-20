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
import net.minecraft.world.item.Items;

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
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> EfektyUmierania.przyUsunieciu(entity));
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> EfektyUmierania.przyWczytaniu(entity));
		ClientTickEvents.END_CLIENT_TICK.register(PteroClientModClient::tick);
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide()) {
				Efekty.uderzenie(entity);
				AnimacjaMiecza.uderzenie(Minecraft.getInstance());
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
		PrzesuwanieScreen.tick(mc);
		AnimacjaMiecza.tick(mc);
		Powiadomienia.tick(mc);
		PvpExtra.tick(mc);

		// Toggle Sprint: sprint włączony na stałe, gdy idziesz do przodu.
		if (Modul.TOGGLE_SPRINT.wlaczony() && mc.screen == null) {
			mc.options.keySprint.setDown(true);
		}
	}

	private record Linia(String tekst, int kolor, ItemStack ikona) {
		Linia(String tekst, int kolor) {
			this(tekst, kolor, ItemStack.EMPTY);
		}

		int wysokosc() {
			return ikona.isEmpty() ? 11 : 17;
		}
	}


	private static void rysujHud(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) {
			return;
		}
		float pt = delta.getGameTimeDeltaPartialTick(false);
		boolean edytor = mc.screen instanceof PrzesuwanieScreen;
		Efekty.rysujKolo(g, mc, pt);
		Efekty.rysujKwadraty(g, mc, pt);
		EfektyUmierania.rysuj(g, mc, pt);
		PvpExtra.rysuj(g, mc, pt);
		BlokHud.rysuj(g, mc, pt);
		InfoCelu.rysuj(g, mc, pt);
		CelownikHud.rysuj(g, mc);
		CelownikHud.rysujDodatki(g, mc, pt);

		// Lista tekstowa (CPS, FPS, koordynaty, zbroja).
		java.util.List<Linia> linie = new java.util.ArrayList<>();
		if (Modul.CPS.wlaczony()) {
			linie.add(new Linia("CPS: " + KLIKNIECIA.size(), 0xFFFFFFFF));
		}
		if (Modul.LICZNIK_COMBO.wlaczony()) {
			linie.add(new Linia("Combo: " + PvpExtra.combo(), 0xFFFFAA33));
		}
		if (Modul.FPS.wlaczony()) {
			linie.add(new Linia("FPS: " + mc.getFps(), 0xFFFFFFFF));
		}
		if (Modul.KOORDYNATY.wlaczony()) {
			linie.add(new Linia(String.format("XYZ: %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), 0xFFFFFFFF));
		}
		if (Modul.ZBROJA.wlaczony()) {
			EquipmentSlot[] sloty = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
			for (EquipmentSlot slot : sloty) {
				ItemStack s = mc.player.getItemBySlot(slot);
				if (s.isEmpty()) {
					continue;
				}
				String tekst = s.getHoverName().getString();
				int kolor = 0xFFFFFFFF;
				if (s.getMaxDamage() > 0) {
					int zostalo = s.getMaxDamage() - s.getDamageValue();
					tekst += " - " + zostalo + "/" + s.getMaxDamage();
					kolor = zostalo * 4 < s.getMaxDamage() ? 0xFFFF5555 : 0xFFFFFFFF;
				} else {
					tekst += " - niezniszczalny";
				}
				linie.add(new Linia(tekst, kolor, s));
			}
		}
		if (Modul.PERLA.wlaczony()) {
			ItemStack p1 = mc.player.getMainHandItem();
			ItemStack p2 = mc.player.getOffhandItem();
			if (p1.is(Items.ENDER_PEARL)) {
				linie.add(new Linia("x" + p1.getCount() + " (1. ręka)", 0xFFFFFFFF, p1));
			}
			if (p2.is(Items.ENDER_PEARL)) {
				linie.add(new Linia("x" + p2.getCount() + " (2. ręka)", 0xFFFFFFFF, p2));
			}
		}
		if (edytor && linie.isEmpty()) {
			linie.add(new Linia("(lista pusta: włącz CPS/FPS/XYZ/zbroję)", 0xFFAAAAAA));
		}
		int szerL = 10;
		for (Linia l : linie) {
			szerL = Math.max(szerL, mc.font.width(l.tekst()) + (l.ikona().isEmpty() ? 0 : 18));
		}
		int wysL = 11;
		for (Linia l : linie) {
			wysL += l.wysokosc();
		}
		wysL = Math.max(11, wysL - 11);
		float skalaL = Pozycje.skala(Pozycje.Element.LISTA);
		int[] pL = Pozycje.pobierz(mc, Pozycje.Element.LISTA, Math.round(szerL * skalaL), Math.round(wysL * skalaL));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) pL[0], (float) pL[1]);
			g.pose().scale(skalaL, skalaL);
			int y = 0;
			for (Linia l : linie) {
				if (l.ikona().isEmpty()) {
					g.text(mc.font, l.tekst(), 0, y, l.kolor(), true);
				} else {
					g.item(l.ikona(), 0, y);
					g.text(mc.font, l.tekst(), 18, y + 4, l.kolor(), true);
				}
				y += l.wysokosc();
			}
		} finally {
			g.pose().popMatrix();
		}
		Pozycje.BAZA_SZER[0] = szerL;
		Pozycje.BAZA_WYS[0] = wysL;
		Pozycje.WLACZONY[0] = Modul.CPS.wlaczony() || Modul.FPS.wlaczony() || Modul.KOORDYNATY.wlaczony() || Modul.ZBROJA.wlaczony() || Modul.PERLA.wlaczony() || Modul.LICZNIK_COMBO.wlaczony();
		Pozycje.BAZA_SZER[1] = KlawiaturaHud.SZEROKOSC;
		Pozycje.BAZA_WYS[1] = KlawiaturaHud.WYSOKOSC;
		Pozycje.WLACZONY[1] = Modul.KLAWIATURA.wlaczony();
		Pozycje.BAZA_SZER[2] = MyszHud.SZEROKOSC;
		Pozycje.BAZA_WYS[2] = MyszHud.WYSOKOSC;
		Pozycje.WLACZONY[2] = Modul.MYSZ.wlaczony();
		Pozycje.BAZA_SZER[3] = EkwipunekHud.SZEROKOSC;
		Pozycje.BAZA_WYS[3] = EkwipunekHud.WYSOKOSC;
		Pozycje.WLACZONY[3] = Modul.EKWIPUNEK.wlaczony();
		KlawiaturaHud.rysuj(g, mc);
		MyszHud.rysuj(g, mc);
		EkwipunekHud.rysuj(g, mc);
		EfektyHud.rysuj(g, mc, edytor);
		Powiadomienia.rysuj(g, mc);

		if (edytor) {
			edytor(g, mc);
		}
	}

	/** Rysuje ramki edytora; przeciąganie obsługuje PrzesuwanieScreen (zdarzenia myszy ekranu). */
	private static void edytor(GuiGraphicsExtractor g, Minecraft mc) {
		g.text(mc.font, "Przeciągnij element, aby go przesunąć. Najedź na obrys i przeciągnij, aby zmienić rozmiar. ESC = zapisz i wyjdź.",
				6, 4, 0xFFFFFFFF, true);
		Pozycje.Element[] el = Pozycje.Element.values();
		for (int i = 0; i < el.length; i++) {
			int[] r = Pozycje.prostokat(mc, el[i]);
			boolean wlaczony = Pozycje.WLACZONY[i];
			int mx = PrzesuwanieScreen.mx;
			int my = PrzesuwanieScreen.my;
			boolean aktywny = PrzesuwanieScreen.tryb != 0 && PrzesuwanieScreen.element == el[i];
			boolean wEle = mx >= r[0] - 4 && mx < r[0] + r[2] + 4 && my >= r[1] - 4 && my < r[1] + r[3] + 4;
			boolean wSrodku = mx >= r[0] + 4 && mx < r[0] + r[2] - 4 && my >= r[1] + 4 && my < r[1] + r[3] - 4;
			int kolor = !wlaczony ? 0xFF666666 : aktywny ? 0xFF2D7DFF : (wEle && !wSrodku) ? 0xFF55FF55 : wEle ? 0xFFFFFF55 : 0xFFFFFFFF;
			g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1], kolor);
			g.fill(r[0] - 1, r[1] + r[3], r[0] + r[2] + 1, r[1] + r[3] + 1, kolor);
			g.fill(r[0] - 1, r[1], r[0], r[1] + r[3], kolor);
			g.fill(r[0] + r[2], r[1], r[0] + r[2] + 1, r[1] + r[3], kolor);
			g.text(mc.font, el[i].nazwa + " " + Math.round(Pozycje.skala(el[i]) * 100) + "%" + (el[i] == PrzesuwanieScreen.wybrany ? " [wpisz 10-250 + Enter: " + PrzesuwanieScreen.bufor + "_]" : "") + (wlaczony ? "" : " (wyłączony)"), r[0], r[1] - 11, kolor, true);
		}
	}
}
