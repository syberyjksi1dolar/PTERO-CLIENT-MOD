package com.example.pteroclient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Powiadomienia na ekranie: moduły, niskie HP, trwałość zbroi, zdobycie i utrata przedmiotów. Każdy rodzaj ma własny przełącznik. */
public final class Powiadomienia {
	public enum Typ {
		MODUL_WL("Włączanie modułów"),
		MODUL_WYL("Wyłączanie modułów"),
		HP("Niskie HP"),
		ZBROJA("Niska trwałość zbroi"),
		ZDOBYTO("Zdobycie przedmiotu"),
		UTRACONO("Utrata przedmiotu"),
		GLOD("Niski głód"),
		GRACZ("Gracz w pobliżu"),
		UDERZENIE("Ktoś Cię uderzył"),
		BRON("Gracz z dużą bronią"),
		CEL("Ukończenie celu"),
		KONIEC_MIKSTURY("Koniec działania mikstury"),
		PELNY_EKWIPUNEK("Ekwipunek pełny"),
		ZMIANA_DNIA("Zmiana dnia i nocy"),
		POGODA("Zmiana pogody"),
		GRACZE_WEJSCIE("Wejście i wyjście graczy");

		public final String nazwa;

		Typ(String nazwa) {
			this.nazwa = nazwa;
		}

		public boolean wlaczony() {
			return Konfiguracja.liczba("pow." + name(), 0) != 0;
		}

		public void przelacz() {
			Konfiguracja.ustawLiczbe("pow." + name(), wlaczony() ? 0 : 1);
			Konfiguracja.zapisz();
		}
	}

	private record Wpis(String tekst, int kolor, long start) {
	}

	public static final int[] CZASY = { 2, 3, 5, 8 };
	public static final String[] POZYCJE = { "góra-lewo", "góra-środek", "góra-prawo", "dół-lewo", "dół-środek", "dół-prawo" };
	public static final int[] PRZEZROCZYSTOSC = { 25, 50, 75, 100 };
	public static final int[] ROZMIARY = { 75, 100, 150, 200 };
	public static final int[] PROGI_HP = { 3, 5, 7, 10 }; // w sercach
	public static final int[] PROGI_ZBROI = { 10, 25, 50 }; // w procentach pozostałej trwałości

	private static final List<Wpis> LISTA = new ArrayList<>();
	private static final Map<String, Integer> ILOSCI = new HashMap<>();
	private static final Map<String, String> NAZWY = new HashMap<>();
	private static boolean maSnapshot;
	private static int tyk;
	private static boolean hpNiskie;
	private static final boolean[] ZBROJA_NISKA = new boolean[4];
	private static boolean glodNiski;
	private static final java.util.Set<Integer> BRON_BLISKO = new java.util.HashSet<>();
	private static float poprzednieHp = -1;
	private static final java.util.Set<Integer> BLISKO = new java.util.HashSet<>();
	private static Object ostatniSwiat;
	private static int tykSwiata;

	private Powiadomienia() {
	}

	private static int indeks(int[] t, String klucz, int domyslna) {
		int v = Konfiguracja.liczba(klucz, domyslna);
		for (int i = 0; i < t.length; i++) {
			if (t[i] == v) {
				return i;
			}
		}
		return 0;
	}

	public static void nastepna(int[] t, String klucz, int domyslna) {
		Konfiguracja.ustawLiczbe(klucz, t[(indeks(t, klucz, domyslna) + 1) % t.length]);
		Konfiguracja.zapisz();
	}

	public static final String[] DZWIEKI = { "wył", "kliknięcie", "orb", "dzwonek" };

	public static int dzwiek() {
		return Math.max(0, Math.min(DZWIEKI.length - 1, Konfiguracja.liczba("pow.dzwiek", 0)));
	}

	public static void nastepnyDzwiek() {
		Konfiguracja.ustawLiczbe("pow.dzwiek", (dzwiek() + 1) % DZWIEKI.length);
		Konfiguracja.zapisz();
		zagrajDzwiek();
	}

	private static int dzwiekDla(Typ t) {
		if (t != null) {
			int o = Konfiguracja.liczba("pow.dz." + t.name(), -1);
			if (o >= 0) {
				return Math.min(DZWIEKI.length - 1, o);
			}
		}
		return dzwiek();
	}

	public static String dzwiekTypu(Typ t) {
		int o = Konfiguracja.liczba("pow.dz." + t.name(), -1);
		return o < 0 ? "jak globalny" : DZWIEKI[Math.min(DZWIEKI.length - 1, o)];
	}

	public static void nastepnyDzwiekTypu(Typ t) {
		int o = Konfiguracja.liczba("pow.dz." + t.name(), -1) + 1;
		Konfiguracja.ustawLiczbe("pow.dz." + t.name(), o >= DZWIEKI.length ? -1 : o);
		Konfiguracja.zapisz();
		zagrajDzwiek(t);
	}

	private static void zagrajDzwiek() {
		zagrajDzwiek(null);
	}

	private static void zagrajDzwiek(Typ typ) {
		int d = dzwiekDla(typ);
		if (d == 0) {
			return;
		}
		try {
			var mc = Minecraft.getInstance();
			var gestor = mc.getSoundManager();
			if (d == 1) {
				gestor.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
			} else if (d == 2) {
				gestor.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F));
			} else {
				gestor.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME, 1.0F));
			}
		} catch (RuntimeException e) {
			// dźwięk jest dodatkiem, brak nie przeszkadza
		}
	}

	public static int czas() {
		return Konfiguracja.liczba("pow.czas", 3);
	}

	public static int pozycja() {
		return Math.max(0, Math.min(POZYCJE.length - 1, Konfiguracja.liczba("pow.pozycja", 2)));
	}

	public static void nastepnaPozycja() {
		Konfiguracja.ustawLiczbe("pow.pozycja", (pozycja() + 1) % POZYCJE.length);
		Konfiguracja.zapisz();
	}

	public static int przezroczystosc() {
		return Konfiguracja.liczba("pow.przezr", 100);
	}

	public static int rozmiar() {
		return Konfiguracja.liczba("pow.rozmiar", 100);
	}

	public static int progHp() {
		return Konfiguracja.liczba("pow.prog_hp", 5);
	}

	public static int progZbroi() {
		return Konfiguracja.liczba("pow.prog_zbroi", 25);
	}

	public static void dodaj(Typ typ, String tekst, int kolor) {
		if (!typ.wlaczony()) {
			return;
		}
		LISTA.add(new Wpis(tekst, kolor, System.currentTimeMillis()));
		zagrajDzwiek(typ);
		while (LISTA.size() > 6) {
			LISTA.remove(0);
		}
	}

	public static void modul(Modul m, boolean wlaczony) {
		dodaj(wlaczony ? Typ.MODUL_WL : Typ.MODUL_WYL, m.nazwa + (wlaczony ? ": włączony" : ": wyłączony"), wlaczony ? 0xFF55FF55 : 0xFFFF7777);
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			maSnapshot = false;
			poprzednieHp = -1;
			return;
		}
		tyk++;
		if (mc.level != ostatniSwiat) {
			ostatniSwiat = mc.level;
			tykSwiata = tyk;
			maSnapshot = false;
			BLISKO.clear();
			BRON_BLISKO.clear();
		}
		if (mc.player.isDeadOrDying()) {
			maSnapshot = false;
			return;
		}
		// Ktoś Cię uderzył: spadek zdrowia, od kogo (jeśli gra zna sprawcę) i ile HP.
		float hpTeraz = mc.player.getHealth();
		if (poprzednieHp >= 0 && hpTeraz < poprzednieHp - 0.01F && tyk - tykSwiata > 40) {
			var sprawca = mc.player.getLastHurtByMob();
			String kto = sprawca != null ? sprawca.getName().getString() : "nieznane źródło";
			dodaj(Typ.UDERZENIE, String.format("-%.1f HP od: %s", poprzednieHp - hpTeraz, kto), 0xFFFF5555);
			Historia.dodaj(Historia.Typ.UDERZYL_MNIE, kto, poprzednieHp - hpTeraz);
			PvpExtra.straciles(poprzednieHp - hpTeraz);
		}
		poprzednieHp = hpTeraz;
		// Niskie HP: ostrzeżenie raz, gdy zdrowie spadnie poniżej progu (ponownie po wyleczeniu powyżej).
		float serca = mc.player.getHealth() / 2.0F;
		boolean niskie = serca <= progHp();
		if (niskie && !hpNiskie) {
			dodaj(Typ.HP, String.format("Niskie HP: %.1f serc!", serca), 0xFFFF5555);
			Dzwieki.zagraj(Dzwieki.Zdarzenie.NISKIE_HP);
		}
		hpNiskie = niskie;
		// Głód: ostrzeżenie raz, gdy poziom jedzenia spadnie do 6 (3 udka) lub niżej.
		int glod = mc.player.getFoodData().getFoodLevel();
		boolean glodny = glod <= 6;
		if (glodny && !glodNiski) {
			dodaj(Typ.GLOD, "Niski głód: " + glod + "/20", 0xFFFFAA33);
		}
		glodNiski = glodny;
		// Gracz w pobliżu: komunikat, gdy ktoś wejdzie w zasięg 30 bloków (ponownie dopiero po oddaleniu się na 40).
		if (tyk % 10 == 0) {
			boolean spokoj = tyk - tykSwiata <= 40;
			for (var gracz : mc.level.players()) {
				if (gracz == mc.player) {
					continue;
				}
				float d = gracz.distanceTo(mc.player);
				if (d <= 30.0F && BLISKO.add(gracz.getId()) && !spokoj) {
					dodaj(Typ.GRACZ, "Gracz w pobliżu: " + gracz.getName().getString() + " (" + Math.round(d) + " m)", 0xFFFF7777);
				} else if (d > 40.0F) {
					BLISKO.remove(gracz.getId());
				}
			}
		}
		// Gracz z dużą bronią w pobliżu (topór, buława, trójząb): komunikat raz, gdy podejdzie bliżej niż 10 bloków.
		if (tyk % 10 == 0) {
			for (var gracz : mc.level.players()) {
				if (gracz == mc.player) {
					continue;
				}
				ItemStack bron = gracz.getMainHandItem();
				boolean duza = bron.is(net.minecraft.tags.ItemTags.AXES) || bron.is(net.minecraft.world.item.Items.MACE) || bron.is(net.minecraft.world.item.Items.TRIDENT);
				float d = gracz.distanceTo(mc.player);
				if (duza && d <= 10.0F) {
					if (BRON_BLISKO.add(gracz.getId()) && tyk - tykSwiata > 40) {
						dodaj(Typ.BRON, "Uwaga: " + gracz.getName().getString() + " z " + bron.getHoverName().getString() + " (" + Math.round(d) + " m)", 0xFFFFAA33);
					}
				} else if (!duza || d > 15.0F) {
					BRON_BLISKO.remove(gracz.getId());
				}
			}
		}
		// Trwałość zbroi.
		EquipmentSlot[] sloty = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
		for (int i = 0; i < sloty.length; i++) {
			ItemStack s = mc.player.getItemBySlot(sloty[i]);
			boolean niska = false;
			int proc = 100;
			if (!s.isEmpty() && s.getMaxDamage() > 0) {
				proc = (s.getMaxDamage() - s.getDamageValue()) * 100 / s.getMaxDamage();
				niska = proc <= progZbroi();
			}
			if (niska && !ZBROJA_NISKA[i]) {
				dodaj(Typ.ZBROJA, "Niska trwałość: " + s.getHoverName().getString() + " (" + proc + "%)", 0xFFFFAA33);
			}
			ZBROJA_NISKA[i] = niska;
		}
		// Przedmioty: porównanie zawartości ekwipunku co 5 tyków.
		if (tyk % 5 != 0) {
			return;
		}
		Map<String, Integer> teraz = new HashMap<>();
		var inv = mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) {
				continue;
			}
			String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
			teraz.merge(id, s.getCount(), Integer::sum);
			NAZWY.putIfAbsent(id, s.getHoverName().getString());
		}
		if (maSnapshot && tyk - tykSwiata > 40) {
			for (Map.Entry<String, Integer> e : teraz.entrySet()) {
				int bylo = ILOSCI.getOrDefault(e.getKey(), 0);
				if (e.getValue() > bylo) {
					dodaj(Typ.ZDOBYTO, "+" + (e.getValue() - bylo) + " " + NAZWY.get(e.getKey()), 0xFF55FF55);
				}
			}
			for (Map.Entry<String, Integer> e : ILOSCI.entrySet()) {
				int jest = teraz.getOrDefault(e.getKey(), 0);
				if (jest < e.getValue()) {
					dodaj(Typ.UTRACONO, "-" + (e.getValue() - jest) + " " + NAZWY.getOrDefault(e.getKey(), e.getKey()), 0xFFFF7777);
				}
			}
		}
		ILOSCI.clear();
		ILOSCI.putAll(teraz);
		maSnapshot = true;
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		long teraz = System.currentTimeMillis();
		LISTA.removeIf(w -> teraz - w.start() > czas() * 1000L);
		if (LISTA.isEmpty() || mc.player == null) {
			return;
		}
		float skala = rozmiar() / 100.0F;
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		int wiersz = 14;
		int szer = 40;
		for (Wpis w : LISTA) {
			szer = Math.max(szer, mc.font.width(w.tekst()) + 14);
		}
		int wys = LISTA.size() * wiersz;
		int p = pozycja();
		int x = p % 3 == 0 ? 6 : p % 3 == 1 ? Math.round(sw / 2.0F - szer * skala / 2.0F) : Math.round(sw - szer * skala - 6);
		int y = p < 3 ? 6 : Math.round(sh - wys * skala - 50);
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) x, (float) y);
			g.pose().scale(skala, skala);
			int yy = 0;
			for (Wpis w : LISTA) {
				long wiek = teraz - w.start();
				long zostalo = czas() * 1000L - wiek;
				float zanik = zostalo < 400 ? zostalo / 400.0F : 1.0F; // płynne znikanie na końcu
				float wejscie = Math.min(1.0F, wiek / 200.0F);
				int a = (int) (255 * zanik * wejscie * przezroczystosc() / 100.0F);
				if (a > 3) {
					Wyglad.panel(g, 0, yy, szer, wiersz - 2, ((int) (a * 0.75F) << 24) | (Wyglad.tlo(255) & 0xFFFFFF));
					g.fill(0, yy, 3, yy + wiersz - 2, (a << 24) | (Wyglad.akcent() & 0xFFFFFF));
					g.text(mc.font, w.tekst(), 8, yy + 3, (a << 24) | (w.kolor() & 0xFFFFFF), true);
				}
				yy += wiersz;
			}
		} finally {
			g.pose().popMatrix();
		}
	}
}
