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
	static final long START = System.currentTimeMillis();
	private static boolean lpmBylWcisniety;

	@Override
	public void onInitializeClient() {
		Konfiguracja.wczytaj();
		EkranyHook.initialize();
		CzatHook.initialize();
		Swiat.zainicjujScoreboard();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(Swiat::zainicjujScroll);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(c -> Swiat.przywrocZoom());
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
		boolean kropka = InputConstants.isKeyDown(mc.getWindow(), Skroty.klawiszMenu());
		if (kropka && !kropkaBylaWcisnieta && mc.screen == null) {
			mc.setScreen(new ModulyScreen());
		}
		kropkaBylaWcisnieta = kropka;

		// CPS: liczymy wciśnięcia lewego przycisku myszy.
		boolean lpm = mc.options.keyAttack.isDown();
		if (lpm && !lpmBylWcisniety) {
			KLIKNIECIA.addLast(System.currentTimeMillis());
			if (mc.screen == null) {
				PvpExtra.proba();
			}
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
		Skroty.tick(mc);
		Cele.tick();
		Dodatki.tick(mc);
		Dodatki2.tick(mc);
		Swiat.tick(mc);

		// Toggle Sprint: sprint włączony na stałe, gdy idziesz do przodu.
		if (Modul.TOGGLE_SPRINT.wlaczony() && mc.screen == null) {
			mc.options.keySprint.setDown(true);
		}
	}

	public static int cps() {
		return KLIKNIECIA.size();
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
		if (mc.player == null || mc.options.hideGui || Dodatki2.panic) {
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
		Dodatki.rysuj(g, mc, pt);
		Dodatki2.rysuj(g, mc, pt);
		Swiat.rysuj(g, mc, pt);

		// Lista tekstowa (CPS, FPS, koordynaty, zbroja).
		java.util.List<Linia> linie = new java.util.ArrayList<>();
		if (Modul.CPS.wlaczony()) {
			linie.add(new Linia("CPS: " + KLIKNIECIA.size(), 0xFFFFFFFF));
		}
		if (Modul.LICZNIK_STRZAL.wlaczony()) {
			int strzaly = 0;
			int mikstury = 0;
			var inv2 = mc.player.getInventory();
			for (int i = 0; i < inv2.getContainerSize(); i++) {
				ItemStack st = inv2.getItem(i);
				if (st.is(Items.ARROW) || st.is(Items.SPECTRAL_ARROW) || st.is(Items.TIPPED_ARROW)) {
					strzaly += st.getCount();
				} else if (st.is(Items.POTION) || st.is(Items.SPLASH_POTION) || st.is(Items.LINGERING_POTION)) {
					mikstury += st.getCount();
				}
			}
			linie.add(new Linia("x" + strzaly, 0xFFFFFFFF, new ItemStack(Items.ARROW)));
			linie.add(new Linia("x" + mikstury, 0xFFFFFFFF, new ItemStack(Items.POTION)));
		}
		if (Modul.SMIERC_KIERUNEK.wlaczony()) {
			linie.add(new Linia("Ostatnia śmierć: " + PvpExtra.kierunekSmierci(mc), 0xFFFF7777));
		}
		if (Modul.CELE_HUD.wlaczony()) {
			for (Cele.Cel cel : Cele.lista()) {
				linie.add(new Linia("Cel: " + cel.opis(), cel.postep() >= 0 && cel.opis().endsWith("OK") ? 0xFF55FF55 : 0xFFFFFFFF));
			}
		}
		if (Modul.OSTATNI_ZABITY.wlaczony()) {
			linie.add(new Linia("Zabity: " + PvpExtra.ostatniZabity(), 0xFFFF5555));
		}
		if (Modul.CELNOSC.wlaczony()) {
			linie.add(new Linia("Celność: " + PvpExtra.celnosc(), 0xFFFFFFFF));
		}
		if (Modul.PREDKOSCIOMIERZ.wlaczony()) {
			linie.add(new Linia(Dodatki.predkosc(), 0xFFFFFFFF));
		}
		if (Modul.STATYSTYKI_HUD.wlaczony()) {
			int zb = PvpExtra.zabojstwa();
			int sm = PvpExtra.smierci();
			long ss = (System.currentTimeMillis() - START) / 1000;
			linie.add(new Linia(String.format("K/D: %.2f | sesja %d:%02d:%02d", sm == 0 ? (double) zb : zb / (double) sm, ss / 3600, (ss / 60) % 60, ss % 60), 0xFFFFFFFF));
		}
		if (Modul.OSTATNI_BIL.wlaczony()) {
			linie.add(new Linia("Bił: " + Historia.ostatniKrotko(Historia.Typ.UDERZYL_MNIE), 0xFFFF7777));
		}
		if (Modul.CEL_DZIENNY.wlaczony()) {
			linie.add(new Linia(Dodatki.dzienLinia(), Dodatki.dzienZab() >= Dodatki.dzienCel() ? 0xFF55FF55 : 0xFFFFFFFF));
		}
		if (Modul.TRWALOSC_REKA.wlaczony()) {
			ItemStack ręka = mc.player.getMainHandItem();
			if (!ręka.isEmpty() && ręka.getMaxDamage() > 0) {
				int zostalo = ręka.getMaxDamage() - ręka.getDamageValue();
				linie.add(new Linia(zostalo + "/" + ręka.getMaxDamage(), zostalo * 4 < ręka.getMaxDamage() ? 0xFFFF5555 : 0xFFFFFFFF, ręka.copy()));
			}
		}
		if (Modul.DPS.wlaczony()) {
			linie.add(new Linia(Dodatki2.dps(), 0xFFFFAA33));
		}
		if (Modul.NETHER_KOORD.wlaczony()) {
			linie.add(new Linia(Dodatki2.liniaNether(mc), 0xFFFFFFFF));
		}
		if (Modul.BIOM_CZAS.wlaczony()) {
			linie.add(new Linia(Dodatki2.liniaBiom(mc), 0xFFFFFFFF));
		}
		if (Modul.GLOD_HUD.wlaczony()) {
			linie.add(new Linia(Dodatki2.liniaGlod(mc), 0xFFFFFFFF));
		}
		if (Modul.CEL_TYGODNIOWY.wlaczony()) {
			linie.add(new Linia(Dodatki2.liniaTydzien(), Dodatki.tygZab() >= Dodatki.tygCel() ? 0xFF55FF55 : 0xFFFFFFFF));
		}
		if (Modul.ZEGAR.wlaczony()) {
			long s = (System.currentTimeMillis() - START) / 1000;
			linie.add(new Linia(String.format("Czas: %d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60), 0xFFFFFFFF));
		}
		if (Modul.PING.wlaczony()) {
			int ping = 0;
			var polaczenie = mc.getConnection();
			if (polaczenie != null) {
				var info = polaczenie.getPlayerInfo(mc.player.getUUID());
				ping = info == null ? 0 : info.getLatency();
			}
			linie.add(new Linia("Ping: " + ping + " ms", 0xFFFFFFFF));
		}
		if (Modul.LICZNIK_ZABOJSTW.wlaczony()) {
			linie.add(new Linia("Zabójstwa: " + PvpExtra.zabojstwa(), 0xFFFF5555));
		}
		if (Modul.LICZNIK_ITEMOW.wlaczony()) {
			int totemy = 0;
			int perly = 0;
			int jablka = 0;
			var inv = mc.player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack st = inv.getItem(i);
				if (st.is(Items.TOTEM_OF_UNDYING)) {
					totemy += st.getCount();
				} else if (st.is(Items.ENDER_PEARL)) {
					perly += st.getCount();
				} else if (st.is(Items.GOLDEN_APPLE) || st.is(Items.ENCHANTED_GOLDEN_APPLE)) {
					jablka += st.getCount();
				}
			}
			linie.add(new Linia("x" + totemy, 0xFFFFFFFF, new ItemStack(Items.TOTEM_OF_UNDYING)));
			linie.add(new Linia("x" + perly, 0xFFFFFFFF, new ItemStack(Items.ENDER_PEARL)));
			linie.add(new Linia("x" + jablka, 0xFFFFFFFF, new ItemStack(Items.GOLDEN_APPLE)));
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
		float skalaL = Pozycje.skala(Pozycje.Element.LISTA) * Dodatki2.mnoznikTekstu();
		int[] pL = Pozycje.pobierz(mc, Pozycje.Element.LISTA, Math.round(szerL * skalaL), Math.round(wysL * skalaL));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) pL[0], (float) pL[1]);
			g.pose().scale(skalaL, skalaL);
			int y = 0;
			for (Linia l : linie) {
				if (l.ikona().isEmpty()) {
					g.text(mc.font, l.tekst(), 0, y, Dodatki.kolorTekstu(l.kolor()), Dodatki2.cien());
				} else {
					g.item(l.ikona(), 0, y);
					g.text(mc.font, l.tekst(), 18, y + 4, Dodatki.kolorTekstu(l.kolor()), Dodatki2.cien());
				}
				y += l.wysokosc();
			}
		} finally {
			g.pose().popMatrix();
		}
		Pozycje.BAZA_SZER[0] = Math.round(szerL * Dodatki2.mnoznikTekstu());
		Pozycje.BAZA_WYS[0] = Math.round(wysL * Dodatki2.mnoznikTekstu());
		Pozycje.WLACZONY[0] = Modul.CPS.wlaczony() || Modul.FPS.wlaczony() || Modul.KOORDYNATY.wlaczony() || Modul.ZBROJA.wlaczony() || Modul.PERLA.wlaczony() || Modul.LICZNIK_COMBO.wlaczony() || Modul.LICZNIK_ZABOJSTW.wlaczony() || Modul.LICZNIK_ITEMOW.wlaczony()
				|| Modul.OSTATNI_ZABITY.wlaczony() || Modul.CELNOSC.wlaczony() || Modul.ZEGAR.wlaczony() || Modul.PING.wlaczony()
				|| Modul.LICZNIK_STRZAL.wlaczony() || Modul.SMIERC_KIERUNEK.wlaczony() || Modul.CELE_HUD.wlaczony()
				|| Modul.PREDKOSCIOMIERZ.wlaczony() || Modul.STATYSTYKI_HUD.wlaczony() || Modul.OSTATNI_BIL.wlaczony()
				|| Modul.CEL_DZIENNY.wlaczony() || Modul.TRWALOSC_REKA.wlaczony() || Modul.DPS.wlaczony() || Modul.NETHER_KOORD.wlaczony()
				|| Modul.BIOM_CZAS.wlaczony() || Modul.GLOD_HUD.wlaczony() || Modul.CEL_TYGODNIOWY.wlaczony();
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
		Kompas.rysuj(g, mc);

		if (edytor) {
			edytor(g, mc);
		}
	}

	/** Rysuje ramki edytora; przeciąganie obsługuje PrzesuwanieScreen (zdarzenia myszy ekranu). */
	private static void edytor(GuiGraphicsExtractor g, Minecraft mc) {
		g.text(mc.font, "Przeciągnij element, aby go przesunąć. Obrys = zmiana rozmiaru. PPM = blokada. Ctrl+Z = cofnij. ESC = zapisz i wyjdź.",
				6, 4, 0xFFFFFFFF, true);
		Dodatki.rysujSiatke(g, mc);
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
			g.text(mc.font, el[i].nazwa + " " + Math.round(Pozycje.skala(el[i]) * 100) + "%" + (el[i] == PrzesuwanieScreen.wybrany ? " [wpisz 10-250 + Enter: " + PrzesuwanieScreen.bufor + "_]" : "") + (Pozycje.zablokowany(el[i]) ? " (zablokowany)" : "") + (wlaczony ? "" : " (wyłączony)"), r[0], r[1] - 11, kolor, true);
			if (aktywny && PrzesuwanieScreen.tryb == 1) { // odległości od krawędzi ekranu podczas przeciągania
				int sw = mc.getWindow().getGuiScaledWidth();
				int sh = mc.getWindow().getGuiScaledHeight();
				String odl = "L " + r[0] + "  P " + (sw - r[0] - r[2]) + "  G " + r[1] + "  D " + (sh - r[1] - r[3]);
				g.text(mc.font, odl, r[0], r[1] + r[3] + 4, 0xFF55FF55, true);
			}
		}
	}
}
