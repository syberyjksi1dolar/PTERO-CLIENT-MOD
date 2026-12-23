package com.example.pteroclient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;

/** Mniejsze moduły: hitmarker, reakcja celownika na atak, czerwone brzegi, prędkościomierz, koniec mikstury, pasek celów, siatka edytora, animacja menu. */
public final class Dodatki {
	private static long hitStart;
	private static float poprzednieHp = -1;
	private static long oberwalStart;
	private static Object ostatniSwiat;
	private static Object ostatniePolaczenie;
	private static int tyk;
	private static int tykSwiata;
	private static Vec3 ostPoz;
	private static double predkosc;
	private static final Map<String, String> EFEKTY = new HashMap<>();
	private static Vec3 sprawcaPoz;
	private static long sprawcaCzas;
	private static boolean bylPelny;
	private static Vec3 ostatniCel;
	private static int seria;
	private static int maxSeria;
	private static final Map<String, Integer> ZAB = new HashMap<>();
	private static final Map<String, Integer> ZAB_MNIE = new HashMap<>();
	private record Konf(Vec3 start, double vx, double vy, double vz, int kolor, long t0) {
	}

	private static final List<Konf> KONF = new ArrayList<>();
	public static final String[] TEKST_NAZWY = { "biały", "żółty", "zielony", "cyjan", "różowy" };
	private static final int[] TEKST_KOLORY = { 0xFFFFFFFF, 0xFFFFDD55, 0xFF55FF55, 0xFF55FFFF, 0xFFFF88DD };
	public static final int[] DZIENNE_CELE = { 10, 25, 50, 100, 200 };

	// --- kolor tekstu listy HUD ---
	public static int tekstIdx() {
		return Math.max(0, Math.min(TEKST_KOLORY.length - 1, Konfiguracja.liczba("wyglad.tekst", 0)));
	}

	public static void nastepnyTekst() {
		Konfiguracja.ustawLiczbe("wyglad.tekst", (tekstIdx() + 1) % TEKST_KOLORY.length);
		Konfiguracja.zapisz();
	}

	public static int kolorTekstu(int k) {
		return k == 0xFFFFFFFF ? TEKST_KOLORY[tekstIdx()] : k;
	}

	// --- zabójstwa, serie, rywale, cel dzienny ---
	public static void zapamietajCel(Vec3 p) {
		ostatniCel = p;
	}

	public static void zabojstwo(String nick) {
		seria++;
		maxSeria = Math.max(maxSeria, seria);
		Dodatki2.rekordSerii(seria);
		if (seria >= 2) {
			Dzwieki.zagrajSerie(seria);
		}
		tygSprawdz();
		Konfiguracja.ustawLiczbe("dzien.tyg.zab", Konfiguracja.liczba("dzien.tyg.zab", 0) + 1);
		ZAB.merge(nick, 1, Integer::sum);
		dzienSprawdz();
		Konfiguracja.ustawLiczbe("dzien.zab", Konfiguracja.liczba("dzien.zab", 0) + 1);
		Konfiguracja.zapisz();
	}

	public static void smierc(String zabojca) {
		seria = 0;
		if (!zabojca.isEmpty()) {
			ZAB_MNIE.merge(zabojca, 1, Integer::sum);
		}
	}

	public static void zerujSerie() {
		seria = 0;
		maxSeria = 0;
		ZAB.clear();
		ZAB_MNIE.clear();
	}

	public static int seria() {
		return seria;
	}

	public static int maxSeria() {
		return maxSeria;
	}

	public static String zabNaGodzine() {
		long ss = (System.currentTimeMillis() - PteroClientModClient.START) / 1000;
		return ss < 60 ? "-" : String.format("%.1f", PvpExtra.zabojstwa() * 3600.0 / ss);
	}

	private static String najczestszy(Map<String, Integer> m) {
		String best = null;
		int n = 0;
		for (Map.Entry<String, Integer> e : m.entrySet()) {
			if (e.getValue() > n) {
				n = e.getValue();
				best = e.getKey();
			}
		}
		return best == null ? "brak" : best + " (" + n + "x)";
	}

	public static String najczesciejZabijany() {
		return najczestszy(ZAB);
	}

	public static String najczesciejZabijajacy() {
		return najczestszy(ZAB_MNIE);
	}

	private static void tygSprawdz() {
		String pon = java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY).toString();
		if (!pon.equals(Konfiguracja.tekst("dzien.tyg.data", ""))) {
			Konfiguracja.ustawTekst("dzien.tyg.data", pon);
			Konfiguracja.ustawLiczbe("dzien.tyg.zab", 0);
		}
	}

	public static final int[] TYGODNIOWE_CELE = { 50, 100, 250, 500, 1000 };

	public static int tygCel() {
		return Konfiguracja.liczba("dzien.tyg.cel", 500);
	}

	public static int tygZab() {
		tygSprawdz();
		return Konfiguracja.liczba("dzien.tyg.zab", 0);
	}

	public static void nastepnyTygCel() {
		int i = 0;
		for (int k = 0; k < TYGODNIOWE_CELE.length; k++) {
			if (TYGODNIOWE_CELE[k] == tygCel()) {
				i = k;
			}
		}
		Konfiguracja.ustawLiczbe("dzien.tyg.cel", TYGODNIOWE_CELE[(i + 1) % TYGODNIOWE_CELE.length]);
		Konfiguracja.zapisz();
	}

	private static void dzienSprawdz() {
		String dzis = java.time.LocalDate.now().toString();
		String d = Konfiguracja.tekst("dzien.data", "");
		if (!d.equals(dzis)) {
			if (!d.isEmpty()) {
				Konfiguracja.ustawLiczbe("dzien.poprzednio", Konfiguracja.liczba("dzien.zab", 0));
			}
			Konfiguracja.ustawTekst("dzien.data", dzis);
			Konfiguracja.ustawLiczbe("dzien.zab", 0);
		}
	}

	public static int dzienCel() {
		return Konfiguracja.liczba("dzien.cel", 100);
	}

	public static int dzienZab() {
		dzienSprawdz();
		return Konfiguracja.liczba("dzien.zab", 0);
	}

	public static void nastepnyDzienCel() {
		int i = 0;
		for (int k = 0; k < DZIENNE_CELE.length; k++) {
			if (DZIENNE_CELE[k] == dzienCel()) {
				i = k;
			}
		}
		Konfiguracja.ustawLiczbe("dzien.cel", DZIENNE_CELE[(i + 1) % DZIENNE_CELE.length]);
		Konfiguracja.zapisz();
	}

	public static String dzienLinia() {
		int dz = dzienZab();
		return String.format("Dziś: %d/%d zabójstw (poprzednio: %d)", dz, dzienCel(), Konfiguracja.liczba("dzien.poprzednio", 0));
	}

	/** Konfetti w miejscu ostatnio trafionego (zabitego) gracza. */
	public static void konfetti() {
		if (!Modul.KONFETTI.wlaczony() || ostatniCel == null) {
			return;
		}
		java.util.Random r = new java.util.Random();
		int[] kolory = { 0xFFFF3C3C, 0xFFFFDC28, 0xFF3CC8FF, 0xFF78FF64, 0xFFFF64DC };
		long t = System.currentTimeMillis();
		for (int i = 0; i < 45; i++) {
			KONF.add(new Konf(ostatniCel.add(0, 1.0, 0), r.nextDouble() * 4 - 2, 2 + r.nextDouble() * 3, r.nextDouble() * 4 - 2, kolory[r.nextInt(kolory.length)], t));
		}
	}

	private Dodatki() {
	}

	/** Wywoływane przy każdym trafieniu bytu. */
	public static Vec3 ostatniCel() {
		return ostatniCel;
	}

	public static void trafienie() {
		hitStart = System.currentTimeMillis();
	}

	public static String predkosc() {
		return String.format("Prędkość: %.1f m/s", predkosc);
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			poprzednieHp = -1;
			ostPoz = null;
			EFEKTY.clear();
			return;
		}
		tyk++;
		var polaczenie = mc.getConnection();
		if (polaczenie != ostatniePolaczenie) {
			ostatniePolaczenie = polaczenie;
			Profile.zaladujDlaSerwera(mc);
		}
		if (mc.level != ostatniSwiat) {
			ostatniSwiat = mc.level;
			tykSwiata = tyk;
			poprzednieHp = -1;
			ostPoz = null;
			EFEKTY.clear();
		}
		float hp = mc.player.getHealth();
		if (poprzednieHp >= 0 && hp < poprzednieHp - 0.01F && tyk - tykSwiata > 40 && !mc.player.isDeadOrDying()) {
			oberwalStart = System.currentTimeMillis();
			var sp = mc.player.getLastHurtByMob();
			if (sp != null) {
				sprawcaPoz = sp.position();
				sprawcaCzas = oberwalStart;
			}
			Dzwieki.zagraj(Dzwieki.Zdarzenie.OBERWANIE);
		}
		poprzednieHp = hp;
		Vec3 poz = mc.player.position();
		if (ostPoz != null) {
			double dx = poz.x - ostPoz.x;
			double dz = poz.z - ostPoz.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d < 5.0) {
				predkosc = predkosc * 0.8 + d * 20.0 * 0.2;
			}
		}
		ostPoz = poz;
		if (tyk % 10 == 0) {
			boolean pelny = true;
			var inv = mc.player.getInventory();
			for (int i = 0; i < 36; i++) {
				if (inv.getItem(i).isEmpty()) {
					pelny = false;
					break;
				}
			}
			if (pelny && !bylPelny && tyk - tykSwiata > 40) {
				Powiadomienia.dodaj(Powiadomienia.Typ.PELNY_EKWIPUNEK, "Ekwipunek pełny!", 0xFFFFAA33);
			}
			bylPelny = pelny;
		}
		Map<String, String> teraz = new HashMap<>();
		for (MobEffectInstance e : mc.player.getActiveEffects()) {
			String id = String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value()));
			teraz.put(id, e.getEffect().value().getDisplayName().getString());
		}
		if (!mc.player.isDeadOrDying() && tyk - tykSwiata > 40) {
			for (Map.Entry<String, String> en : EFEKTY.entrySet()) {
				if (!teraz.containsKey(en.getKey())) {
					Powiadomienia.dodaj(Powiadomienia.Typ.KONIEC_MIKSTURY, "Koniec efektu: " + en.getValue(), 0xFF55AAFF);
				}
			}
		}
		EFEKTY.clear();
		EFEKTY.putAll(teraz);
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		long teraz = System.currentTimeMillis();
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		int cx = sw / 2;
		int cy = sh / 2;
		if (mc.screen == null && Modul.HITMARKER.wlaczony()) {
			long wiek = teraz - hitStart;
			if (wiek >= 0 && wiek < 300) {
				int a = (int) (255 * (1.0 - wiek / 300.0));
				int c = (a << 24) | 0xFFFFFF;
				for (int i = 4; i <= 9; i++) {
					g.fill(cx - i - 1, cy - i - 1, cx - i + 1, cy - i + 1, c);
					g.fill(cx + i - 1, cy - i - 1, cx + i + 1, cy - i + 1, c);
					g.fill(cx - i - 1, cy + i - 1, cx - i + 1, cy + i + 1, c);
					g.fill(cx + i - 1, cy + i - 1, cx + i + 1, cy + i + 1, c);
				}
			}
		}
		if (mc.screen == null && Modul.CELOWNIK_ATAK.wlaczony() && mc.options.keyAttack.isDown()) {
			int d = 9 + (int) (Math.abs(Math.sin(teraz / 120.0)) * 3);
			int c = 0xCCFFFFFF;
			g.fill(cx - d - 4, cy, cx - d, cy + 1, c);
			g.fill(cx + d, cy, cx + d + 4, cy + 1, c);
			g.fill(cx, cy - d - 4, cx + 1, cy - d, c);
			g.fill(cx, cy + d, cx + 1, cy + d + 4, c);
		}
		if (Modul.CZERWONE_BRZEGI.wlaczony() && !mc.player.isDeadOrDying()) {
			long wiek = teraz - oberwalStart;
			float f = wiek >= 0 && wiek < 700 ? 1.0F - wiek / 700.0F : 0.0F;
			if (mc.player.getHealth() <= 6.0F) {
				f = Math.max(f, 0.35F);
			}
			if (f > 0.02F) {
				for (int i = 0; i < 10; i++) {
					int a = (int) (f * 150 * (1.0F - i / 10.0F));
					if (a < 2) {
						break;
					}
					int c = (a << 24) | 0xCC0000;
					int t0 = i * 5;
					g.fill(0, t0, sw, t0 + 5, c);
					g.fill(0, sh - t0 - 5, sw, sh - t0, c);
					g.fill(t0, 0, t0 + 5, sh, c);
					g.fill(sw - t0 - 5, 0, sw - t0, sh, c);
				}
			}
		}
		if (mc.screen == null && Modul.STRZALKA_OBRAZEN.wlaczony() && sprawcaPoz != null && teraz - sprawcaCzas < 1500) {
			double dx = sprawcaPoz.x - mc.player.getX();
			double dz = sprawcaPoz.z - mc.player.getZ();
			double rel = Math.toRadians(Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
			double sx = Math.sin(rel);
			double sy = -Math.cos(rel);
			int a = (int) (255 * (1.0 - (teraz - sprawcaCzas) / 1500.0));
			int c = (a << 24) | 0xFF3C3C;
			for (int i = 0; i < 6; i++) {
				double rr = 50 + i * 4;
				int px = (int) (cx + sx * rr);
				int py = (int) (cy + sy * rr);
				int sz = i == 5 ? 4 : 2;
				g.fill(px - sz, py - sz, px + sz + 1, py + sz + 1, c);
			}
		}
		if (!KONF.isEmpty()) {
			KONF.removeIf(k -> teraz - k.t0() > 1600);
			for (Konf k : KONF) {
				double t = (teraz - k.t0()) / 1000.0;
				Vec3 w = k.start().add(k.vx() * t, k.vy() * t - 4.9 * t * t, k.vz() * t);
				var p = Projekcja.rzut(mc, w, pt);
				if (!p.przed()) {
					continue;
				}
				int a = (int) (255 * Math.min(1.0, (1.6 - t) * 2.0));
				if (a < 8) {
					continue;
				}
				g.fill((int) p.x(), (int) p.y(), (int) p.x() + 3, (int) p.y() + 3, (a << 24) | (k.kolor() & 0xFFFFFF));
			}
		}
		if (Modul.CELE_PASEK.wlaczony()) {
			int y = 22;
			for (Cele.Cel cel : Cele.lista()) {
				int x = cx - 70;
				Wyglad.panel(g, x, y, 140, 14, Wyglad.tlo(200));
				int w = (int) (136L * cel.postep() / Math.max(1, cel.docelowa));
				g.fill(x + 2, y + 2, x + 2 + w, y + 12, 0xAA33CC33);
				String t = cel.typ.nazwa + " " + cel.postep() + "/" + cel.docelowa;
				g.text(mc.font, t, cx - mc.font.width(t) / 2, y + 3, 0xFFFFFFFF, true);
				y += 18;
			}
		}
	}

	/** Siatka pomocnicza w edytorze pozycji. */
	public static void rysujSiatke(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Modul.SIATKA_EDYTORA.wlaczony()) {
			return;
		}
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		for (int x = 0; x < sw; x += 20) {
			g.fill(x, 0, x + 1, sh, 0x22FFFFFF);
		}
		for (int y = 0; y < sh; y += 20) {
			g.fill(0, y, sw, y + 1, 0x22FFFFFF);
		}
		g.fill(sw / 2, 0, sw / 2 + 1, sh, 0x66FFFFFF);
		g.fill(0, sh / 2, sw, sh / 2 + 1, 0x66FFFFFF);
	}

	/** Płynne pojawianie się menu (przyciemnienie znika w 0,3 s). */
	public static void rysujFade(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Modul.ANIMACJA_MENU.wlaczony() || !(mc.screen instanceof ModulyScreen)) {
			return;
		}
		long wiek = System.currentTimeMillis() - ModulyScreen.otwarto;
		if (wiek < 0 || wiek >= 300) {
			return;
		}
		int a = (int) (200 * (1.0 - wiek / 300.0));
		g.fill(0, 0, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), a << 24);
	}
}
