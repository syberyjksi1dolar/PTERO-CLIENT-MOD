package com.example.pteroclient;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

/** Trzecia partia dodatków: DPS, napisy combo, efekty zabicia, linie informacji, powiadomienia o świecie, wykresy i narzędzia. */
public final class Dodatki2 {
	public static boolean panic;
	public static String status = "";
	public static String statusHist = "";
	public static int filtrHist;
	public static final String[] FILTRY = { "wszystko", "zabójstwa i śmierci", "uderzenia" };
	public static final String[] ROZMIARY_TEKSTU = { "mały", "normalny", "duży" };
	private static final float[] MNOZNIKI = { 0.8F, 1.0F, 1.25F };

	private record Dmg(long t, float hp) {
	}

	private record Iskra(Vec3 start, Vec3 v, int kolor, long t0) {
	}

	private static final Deque<Dmg> DMG = new ArrayDeque<>();
	private static final List<Iskra> ISKRY = new ArrayList<>();
	private static long comboStart;
	private static int comboWartosc;
	private static long blysk;
	private static String podsumSmierci;
	private static long podsumDo;
	private static long zabicieCzas = -100000;
	private static Vec3 zabicieMiejsce;
	private static long ostatniaSmierc = System.currentTimeMillis();
	public static long zamkniecie = -100000;
	private static Object swiat;
	private static int tyk;
	private static int tykSwiata;
	private static Boolean bylaNoc;
	private static Boolean padalo;
	private static Boolean bylaBurza;
	private static Object polaczenie;
	private static int tykPolaczenia;
	private static Set<String> obecni;
	private static final Deque<Float> WYKRES_HP = new ArrayDeque<>();
	private static final Deque<Integer> WYKRES_CPS = new ArrayDeque<>();

	private Dodatki2() {
	}

	// ---------- refleksja (pewność kompilacji między wersjami gry) ----------
	private static Object wywolaj(Object o, String... nazwy) {
		for (String n : nazwy) {
			try {
				Method m = o.getClass().getMethod(n);
				return m.invoke(o);
			} catch (ReflectiveOperationException | RuntimeException e) {
				// próbujemy następną nazwę
			}
		}
		return null;
	}

	private static Long czasSwiata(Minecraft mc) {
		Object r = mc.level == null ? null : wywolaj(mc.level, "getDayTime", "getGameTime");
		return r instanceof Long l ? l : null;
	}

	// ---------- DPS, combo, śmierć ----------
	public static void zadano(float hp) {
		DMG.addLast(new Dmg(System.currentTimeMillis(), hp));
	}

	public static String dps() {
		long teraz = System.currentTimeMillis();
		while (!DMG.isEmpty() && teraz - DMG.peekFirst().t() > 5000) {
			DMG.removeFirst();
		}
		if (DMG.isEmpty()) {
			return "DPS: 0.0";
		}
		float suma = 0;
		for (Dmg d : DMG) {
			suma += d.hp();
		}
		double okno = Math.max(1.0, Math.min(5.0, (teraz - DMG.peekFirst().t()) / 1000.0));
		return String.format("DPS: %.1f", suma / okno);
	}

	public static void combo(int c) {
		if (c > Konfiguracja.liczba("dzien.rekord.combo", 0)) {
			Konfiguracja.ustawLiczbe("dzien.rekord.combo", c);
			Konfiguracja.zapisz();
		}
		if (c >= 5 && c % 5 == 0) {
			comboStart = System.currentTimeMillis();
			comboWartosc = c;
		}
		if (c >= 10 && c % 10 == 0) {
			blysk = System.currentTimeMillis();
		}
	}

	public static void rekordSerii(int s) {
		if (s > Konfiguracja.liczba("dzien.rekord.seria", 0)) {
			Konfiguracja.ustawLiczbe("dzien.rekord.seria", s);
		}
	}

	public static void smierc(String zabojca, float zadane) {
		ostatniaSmierc = System.currentTimeMillis();
		podsumSmierci = "Zabił Cię: " + zabojca + " | zadano " + String.format("%.1f", zadane) + " HP w tej walce";
		podsumDo = ostatniaSmierc + 8000;
	}

	public static long minutyBezSmierci(long odKiedy) {
		return Math.max(0, (System.currentTimeMillis() - Math.max(odKiedy, ostatniaSmierc)) / 60000);
	}

	public static long minutyBezSmierci() {
		return minutyBezSmierci(0);
	}

	/** Po zabiciu: fala, fajerwerki, skok celownika. */
	public static void zabicie() {
		zabicieCzas = System.currentTimeMillis();
		zabicieMiejsce = Dodatki.ostatniCel();
		int s = Dodatki.seria();
		if (Modul.FAJERWERKI.wlaczony() && zabicieMiejsce != null && s >= 5 && s % 5 == 0) {
			java.util.Random r = new java.util.Random();
			int[] kolory = { 0xFFFF3C3C, 0xFFFFDC28, 0xFF3CC8FF, 0xFF78FF64, 0xFFFF64DC };
			for (int i = 0; i < 70; i++) {
				double th = r.nextDouble() * Math.PI * 2;
				double ph = Math.acos(2 * r.nextDouble() - 1);
				double sp = 3 + r.nextDouble() * 2;
				ISKRY.add(new Iskra(zabicieMiejsce.add(0, 2.0, 0), new Vec3(Math.sin(ph) * Math.cos(th) * sp, Math.cos(ph) * sp, Math.sin(ph) * Math.sin(th) * sp),
						kolory[r.nextInt(kolory.length)], zabicieCzas));
			}
		}
	}

	public static int skokCelownika() {
		if (!Modul.CELOWNIK_ZABICIE.wlaczony()) {
			return 0;
		}
		long wiek = System.currentTimeMillis() - zabicieCzas;
		return wiek >= 0 && wiek < 600 ? (int) (8 * (1.0 - wiek / 600.0)) : 0;
	}

	public static int kolorHp(float hp, float max) {
		float f = Math.max(0.0F, Math.min(1.0F, hp / Math.max(1.0F, max)));
		int r = (int) (255 * (1.0F - f));
		int g = (int) (255 * f);
		return 0xFF000000 | (r << 16) | (g << 8) | 0x20;
	}

	// ---------- ustawienia wyglądu listy ----------
	public static int rozmiarTekstuIdx() {
		return Math.max(0, Math.min(MNOZNIKI.length - 1, Konfiguracja.liczba("wyglad.rozmiar_tekstu", 1)));
	}

	public static void nastepnyRozmiarTekstu() {
		Konfiguracja.ustawLiczbe("wyglad.rozmiar_tekstu", (rozmiarTekstuIdx() + 1) % MNOZNIKI.length);
		Konfiguracja.zapisz();
	}

	public static float mnoznikTekstu() {
		return MNOZNIKI[rozmiarTekstuIdx()];
	}

	public static boolean cien() {
		return Konfiguracja.liczba("wyglad.cien", 1) != 0;
	}

	public static void przelaczCien() {
		Konfiguracja.ustawLiczbe("wyglad.cien", cien() ? 0 : 1);
		Konfiguracja.zapisz();
	}

	// ---------- linie informacji ----------
	public static String liniaNether(Minecraft mc) {
		String dim = mc.level.dimension().toString().toLowerCase();
		double x = mc.player.getX();
		double z = mc.player.getZ();
		if (dim.contains("nether")) {
			return String.format("Overworld: %.0f %.0f %.0f", x * 8, mc.player.getY(), z * 8);
		}
		if (dim.contains("overworld")) {
			return String.format("Nether: %.0f %.0f %.0f", x / 8, mc.player.getY(), z / 8);
		}
		return "Nether: (tu niedostępne)";
	}

	public static String liniaBiom(Minecraft mc) {
		String biom = "?";
		try {
			var h = mc.level.getBiome(mc.player.blockPosition());
			String s = h.unwrapKey().map(Object::toString).orElse("?");
			int i = s.lastIndexOf(" / ");
			if (i >= 0) {
				s = s.substring(i + 3);
			}
			s = s.replace("]", "");
			int d = s.indexOf(':');
			biom = (d >= 0 ? s.substring(d + 1) : s).replace('_', ' ');
		} catch (RuntimeException e) {
			biom = "?";
		}
		Long t = czasSwiata(mc);
		if (t == null) {
			return "Biom: " + biom;
		}
		long dt = t % 24000;
		long godz = (dt / 1000 + 6) % 24;
		long min = (dt % 1000) * 60 / 1000;
		boolean noc = dt >= 13000 && dt < 23000;
		return String.format("%s | %s (%02d:%02d)", biom, noc ? "noc" : "dzień", godz, min);
	}

	public static String liniaGlod(Minecraft mc) {
		var f = mc.player.getFoodData();
		return String.format("Głód %d/20 (nasyc. %.1f)", f.getFoodLevel(), f.getSaturationLevel());
	}

	public static String liniaTydzien() {
		return String.format("Tydzień: %d/%d zabójstw", Dodatki.tygZab(), Dodatki.tygCel());
	}

	// ---------- tick: powiadomienia o świecie, wykresy ----------
	private static String nazwaProfilu(Object info) {
		try {
			Object prof = wywolaj(info, "getProfile");
			Object n = prof == null ? null : wywolaj(prof, "name", "getName");
			return n == null ? null : n.toString();
		} catch (RuntimeException e) {
			return null;
		}
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		tyk++;
		if (mc.level != swiat) {
			swiat = mc.level;
			tykSwiata = tyk;
			bylaNoc = null;
			padalo = null;
			bylaBurza = null;
		}
		boolean spokoj = tyk - tykSwiata <= 60;
		if (tyk % 20 == 0) {
			WYKRES_HP.addLast(mc.player.getHealth());
			WYKRES_CPS.addLast(PteroClientModClient.cps());
			while (WYKRES_HP.size() > 60) {
				WYKRES_HP.removeFirst();
				WYKRES_CPS.removeFirst();
			}
			Long t = czasSwiata(mc);
			if (t != null) {
				long dt = t % 24000;
				boolean noc = dt >= 13000 && dt < 23000;
				if (bylaNoc != null && bylaNoc != noc && !spokoj) {
					Powiadomienia.dodaj(Powiadomienia.Typ.ZMIANA_DNIA, noc ? "Zapada noc" : "Wschodzi słońce", 0xFFFFDD55);
				}
				bylaNoc = noc;
			}
			Object deszcz = wywolaj(mc.level, "isRaining");
			Object burza = wywolaj(mc.level, "isThundering");
			if (deszcz instanceof Boolean d && burza instanceof Boolean b) {
				if (padalo != null && !spokoj) {
					if (b && !bylaBurza) {
						Powiadomienia.dodaj(Powiadomienia.Typ.POGODA, "Zaczyna się burza", 0xFF8888FF);
					} else if (d && !padalo) {
						Powiadomienia.dodaj(Powiadomienia.Typ.POGODA, "Zaczyna padać", 0xFF88AAFF);
					} else if (!d && padalo) {
						Powiadomienia.dodaj(Powiadomienia.Typ.POGODA, "Przestało padać", 0xFFAADDFF);
					}
				}
				padalo = d;
				bylaBurza = b;
			}
		}
		var pol = mc.getConnection();
		if (pol != polaczenie) {
			polaczenie = pol;
			tykPolaczenia = tyk;
			obecni = null;
		}
		if (pol != null && tyk % 20 == 0) {
			Set<String> teraz = new HashSet<>();
			for (var info : pol.getOnlinePlayers()) {
				String n = nazwaProfilu(info);
				if (n != null) {
					teraz.add(n);
				}
			}
			if (obecni != null && tyk - tykPolaczenia > 200) {
				int ile = 0;
				for (String n : teraz) {
					if (!obecni.contains(n) && ile++ < 3) {
						Powiadomienia.dodaj(Powiadomienia.Typ.GRACZE_WEJSCIE, "+ " + n + " wszedł", 0xFF55FF55);
					}
				}
				ile = 0;
				for (String n : obecni) {
					if (!teraz.contains(n) && ile++ < 3) {
						Powiadomienia.dodaj(Powiadomienia.Typ.GRACZE_WEJSCIE, "- " + n + " wyszedł", 0xFFFF7777);
					}
				}
			}
			obecni = teraz;
		}
	}

	// ---------- rysowanie ----------
	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		long teraz = System.currentTimeMillis();
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		int cx = sw / 2;
		int cy = sh / 2;
		if (Modul.NAPIS_COMBO.wlaczony() && teraz - comboStart < 1200 && comboWartosc > 0) {
			float t = (teraz - comboStart) / 1200.0F;
			int a = (int) (255 * Math.min(1.0F, (1.0F - t) * 2.0F));
			String s = "COMBO x" + comboWartosc + "!";
			g.pose().pushMatrix();
			try {
				g.pose().translate((float) cx, (float) (sh / 4));
				g.pose().scale(2.0F, 2.0F);
				g.text(mc.font, s, -mc.font.width(s) / 2, 0, (Math.max(a, 4) << 24) | 0xFFAA33, true);
			} finally {
				g.pose().popMatrix();
			}
		}
		if (Modul.BLYSK_COMBO.wlaczony() && teraz - blysk < 200) {
			int a = (int) (120 * (1.0 - (teraz - blysk) / 200.0));
			g.fill(0, 0, sw, sh, (a << 24) | 0xFFFFFF);
		}
		if (Modul.EKRAN_SMIERCI.wlaczony() && podsumSmierci != null && teraz < podsumDo) {
			int szer = mc.font.width(podsumSmierci) + 12;
			Wyglad.panel(g, cx - szer / 2, 40, szer, 16, Wyglad.tlo(220));
			g.text(mc.font, podsumSmierci, cx - szer / 2 + 6, 44, 0xFFFF7777, true);
		}
		if (Modul.NICK_POD_CELOWNIKIEM.wlaczony() && mc.screen == null && mc.crosshairPickEntity instanceof net.minecraft.world.entity.LivingEntity le
				&& (le instanceof net.minecraft.world.entity.player.Player || le instanceof net.minecraft.world.entity.decoration.Mannequin)) {
			String n = le.getName().getString();
			g.text(mc.font, n, cx - mc.font.width(n) / 2, cy + CelownikHud.rozmiar() + 16, 0xFFFFFFFF, true);
		}
		if (Modul.FALA.wlaczony() && zabicieMiejsce != null && teraz - zabicieCzas < 1000) {
			double t = (teraz - zabicieCzas) / 1000.0;
			int a = (int) (255 * (1.0 - t));
			for (int i = 0; i < 40; i++) {
				double an = Math.PI * 2 * i / 40;
				var p = Projekcja.rzut(mc, zabicieMiejsce.add(Math.cos(an) * t * 5, 0.3, Math.sin(an) * t * 5), pt);
				if (p.przed()) {
					g.fill((int) p.x(), (int) p.y(), (int) p.x() + 3, (int) p.y() + 3, (Math.max(a, 4) << 24) | 0x55DDFF);
				}
			}
		}
		if (!ISKRY.isEmpty()) {
			ISKRY.removeIf(k -> teraz - k.t0() > 1600);
			for (Iskra k : ISKRY) {
				double t = (teraz - k.t0()) / 1000.0;
				var p = Projekcja.rzut(mc, k.start().add(k.v().x * t, k.v().y * t - 3.0 * t * t, k.v().z * t), pt);
				int a = (int) (255 * Math.min(1.0, (1.6 - t) * 2.0));
				if (p.przed() && a >= 8) {
					g.fill((int) p.x(), (int) p.y(), (int) p.x() + 2, (int) p.y() + 2, (a << 24) | (k.kolor() & 0xFFFFFF));
				}
			}
		}
		if (Modul.WYKRES.wlaczony() && mc.screen == null) {
			wykres(g, mc, 6, sh - 90, "HP", WYKRES_HP.stream().map(Float::doubleValue).toList(), Math.max(20.0, mc.player.getMaxHealth()), 0xFFFF5555);
			wykres(g, mc, 6, sh - 56, "CPS", WYKRES_CPS.stream().map(Integer::doubleValue).toList(), 20.0, 0xFF55AAFF);
		}
		long zam = teraz - zamkniecie;
		if (Modul.ANIMACJA_ZAMKNIECIA.wlaczony() && zam >= 0 && zam < 250) {
			g.fill(0, 0, sw, sh, ((int) (150 * (1.0 - zam / 250.0)) << 24));
		}
	}

	private static void wykres(GuiGraphicsExtractor g, Minecraft mc, int x, int y, String nazwa, List<Double> dane, double max, int kolor) {
		Wyglad.panel(g, x, y, 124, 32, Wyglad.tlo(180));
		g.text(mc.font, nazwa + " 60 s", x + 3, y + 2, 0xFFAAAAAA, false);
		for (int i = 0; i < dane.size(); i++) {
			int h = (int) Math.round(Math.min(1.0, dane.get(i) / max) * 16);
			g.fill(x + 2 + i * 2, y + 30 - h, x + 4 + i * 2, y + 30, kolor);
		}
	}

	// ---------- eksport do plików ----------
	public static String eksportStatystyk() {
		try {
			java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pteroclient_statystyki.txt");
			long sek = (System.currentTimeMillis() - PteroClientModClient.START) / 1000;
			String t = "Zabójstwa: " + PvpExtra.zabojstwa() + "\nŚmierci: " + PvpExtra.smierci() + "\nNajdłuższe combo: " + PvpExtra.maxCombo() + "\nCelność: " + PvpExtra.celnosc()
					+ "\nZabójstwa na godzinę: " + Dodatki.zabNaGodzine() + "\nNajdłuższa seria: " + Dodatki.maxSeria()
					+ "\nRekord serii (zawsze): " + Konfiguracja.liczba("dzien.rekord.seria", 0) + "\nRekord combo (zawsze): " + Konfiguracja.liczba("dzien.rekord.combo", 0)
					+ String.format("\nCzas gry: %d:%02d:%02d\n", sek / 3600, (sek / 60) % 60, sek % 60);
			java.nio.file.Files.writeString(f, t);
			status = "Zapisano: config/pteroclient_statystyki.txt";
		} catch (java.io.IOException | RuntimeException e) {
			status = "Błąd zapisu statystyk";
		}
		return status;
	}
}
