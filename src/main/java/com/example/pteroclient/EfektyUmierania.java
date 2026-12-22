package com.example.pteroclient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/**
 * Efekt umierania "Piksele": gdy byt umiera, w 0. sekundzie jest normalny (chmura pikseli w jego kolorze).
 * W 1. sekundzie 3 piksele (kwadraciki 1/16 bloku, od góry do dołu) uciekają w górę o 5 pikseli i znikają,
 * w 2. sekundzie kolejne 3 i tak dalej. Cząsteczki są rysowane po stronie klienta, więc widzisz je tylko Ty.
 */
public final class EfektyUmierania {
	private static final int PIKSELI_NA_SEKUNDE = 8;
	private static final double PIKSEL = 1.0 / 16.0; // jeden piksel Minecrafta to 1/16 bloku
	private static final double UNIESIENIE = 5 * PIKSEL; // uciekają o 5 pikseli w górę
	private static final Random LOS = new Random();

	private static final class Smierc {
		final double minX, minY, minZ, maxX, maxY, maxZ;
		final int start;
		final int kolor;
		final int rodzaj; // 0 = piksele, 1 = rozpad, 2 = słup światła, 3 = zamrożenie, 4 = teleport, 5 = ogień, 6 = glitch, 7 = gwiazdy, 8 = piorun
		final boolean odwrotny; // true = odradzanie (piksele wracają od dołu do góry)
		final List<int[]> komorki = new ArrayList<>(); // {kolumna, wiersz, rgb, głębokość 0..1000}, od góry do dołu

		Smierc(AABB b, int start, int kolor, boolean odwrotny, int rodzaj) {
			this.odwrotny = odwrotny;
			this.rodzaj = rodzaj;
			this.minX = b.minX;
			this.minY = b.minY;
			this.minZ = b.minZ;
			this.maxX = b.maxX;
			this.maxY = b.maxY;
			this.maxZ = b.maxZ;
			this.start = start;
			this.kolor = kolor;
			if (rodzaj == 2) {
				return;
			}
			int kolumny = Math.max(1, (int) Math.round((maxX - minX) / PIKSEL));
			int wiersze = Math.max(1, (int) Math.round((maxY - minY) / PIKSEL));
			for (int r = 0; r < wiersze; r++) {
				List<int[]> rzad = new ArrayList<>();
				for (int c = 0; c < kolumny; c++) {
					rzad.add(new int[] { c, r, odcien(kolor), LOS.nextInt(1001) });
				}
				Collections.shuffle(rzad, LOS); // w obrębie wiersza losowa kolejność
				komorki.addAll(rzad);
			}
		}

		double x(int[] k) {
			return Math.min(maxX, minX + (k[0] + 0.5) * PIKSEL);
		}

		double y(int[] k) {
			return maxY - (k[1] + 0.5) * PIKSEL;
		}

		double z(int[] k) {
			return minZ + (k[3] / 1000.0) * (maxZ - minZ);
		}
	}

	private static final Map<Integer, Smierc> AKTYWNE = new HashMap<>();
	private static int tyk;

	private EfektyUmierania() {
	}

	/** Kolor pikseli zależny od bytu (przybliżone główne kolory popularnych mobów). */
	private static int kolorBytu(LivingEntity e) {
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		return switch (id) {
			case "pig" -> 0xF0A0A8;
			case "cow", "mooshroom" -> 0x5A4030;
			case "sheep" -> 0xE8E8E8;
			case "chicken" -> 0xF4F4F4;
			case "zombie", "husk", "drowned" -> 0x4A8A4A;
			case "skeleton", "stray", "bogged" -> 0xD8D8D0;
			case "creeper" -> 0x50B050;
			case "spider", "cave_spider" -> 0x3A2A2A;
			case "enderman" -> 0x1A1A1A;
			case "slime" -> 0x70C070;
			case "player", "mannequin" -> 0xC89870;
			case "villager", "wandering_trader" -> 0x8A6A50;
			case "wolf" -> 0xD0D0D0;
			case "horse", "donkey", "mule" -> 0x8A6040;
			default -> 0xB0B0B0;
		};
	}

	private static int odcien(int rgb) {
		int d = LOS.nextInt(41) - 20; // lekka zmiana odcienia, jak piksele na teksturze
		int r = Math.max(0, Math.min(255, ((rgb >> 16) & 255) + d));
		int g = Math.max(0, Math.min(255, ((rgb >> 8) & 255) + d));
		int b = Math.max(0, Math.min(255, (rgb & 255) + d));
		return (r << 16) | (g << 8) | b;
	}

	/**
	 * Serwery (np. boty na anarchia.ffa) często usuwają byt od razu po śmierci, zanim klient zobaczy zero zdrowia.
	 * Dlatego efekt uruchamiamy też w chwili usunięcia bytu z pobliża, jeśli właśnie ginął lub dostał obrażenia.
	 */
	private static void smiercBytu(LivingEntity le) {
		if (Modul.PIKSELE.wlaczony() && !AKTYWNE.containsKey(le.getId())) {
			AKTYWNE.put(le.getId(), new Smierc(le.getBoundingBox(), tyk, kolorBytu(le), false, 0));
		}
		if (Modul.PIORUN.wlaczony() && !AKTYWNE.containsKey(le.getId() + 8_000_000)) {
			AKTYWNE.put(le.getId() + 8_000_000, new Smierc(le.getBoundingBox(), tyk, kolorBytu(le), false, 8));
		}
		if (Modul.OGIEN.wlaczony() && !AKTYWNE.containsKey(le.getId() + 5_000_000)) {
			AKTYWNE.put(le.getId() + 5_000_000, new Smierc(le.getBoundingBox(), tyk, kolorBytu(le), false, 5));
		}
		if (Modul.GLITCH.wlaczony() && !AKTYWNE.containsKey(le.getId() + 6_000_000)) {
			AKTYWNE.put(le.getId() + 6_000_000, new Smierc(le.getBoundingBox(), tyk, kolorBytu(le), false, 6));
		}
		if (Modul.ZAMROZENIE.wlaczony() && !AKTYWNE.containsKey(le.getId() + 3_000_000)) {
			AKTYWNE.put(le.getId() + 3_000_000, new Smierc(le.getBoundingBox(), tyk, kolorBytu(le), false, 3));
		}
		if (Modul.ROZPAD.wlaczony() && !AKTYWNE.containsKey(le.getId() + 1_000_000)) {
			AKTYWNE.put(le.getId() + 1_000_000, new Smierc(le.getBoundingBox(), tyk, kolorBytu(le), false, 1));
		}
	}

	public static void przyUsunieciu(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		if (!(Modul.PIKSELE.wlaczony() || Modul.ROZPAD.wlaczony() || Modul.ZAMROZENIE.wlaczony() || Modul.OGIEN.wlaczony() || Modul.GLITCH.wlaczony() || Modul.PIORUN.wlaczony()) || mc.level == null || mc.player == null || e == mc.player || !(e instanceof LivingEntity le)) {
			return;
		}
		if (AKTYWNE.containsKey(e.getId()) || AKTYWNE.containsKey(e.getId() + 1_000_000) || AKTYWNE.containsKey(e.getId() + 3_000_000) || AKTYWNE.containsKey(e.getId() + 5_000_000) || AKTYWNE.containsKey(e.getId() + 6_000_000) || AKTYWNE.containsKey(e.getId() + 8_000_000) || e.distanceTo(mc.player) > 30.0F) {
			return;
		}
		boolean zginal = le.isDeadOrDying() || e.getRemovalReason() == Entity.RemovalReason.KILLED || le.hurtTime > 0;
		if (zginal) {
			smiercBytu(le);
		}
	}

	private static int tykZmianySwiata = -1000;
	private static Object ostatniSwiat;
	private static boolean graczUmarl;
	private static final List<Entity> DO_ODRADZANIA = new ArrayList<>();

	/** Odradzanie: ten sam efekt co umieranie, tylko odwrotnie (piksele spadają z góry i składają byta od dołu do góry). */
	public static void przyWczytaniu(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		if (!(Modul.PIKSELE_ODRADZANIE.wlaczony() || Modul.SLUP_SWIATLA.wlaczony() || Modul.TELEPORT.wlaczony() || Modul.GWIAZDY.wlaczony()) || mc.level == null) {
			return;
		}
		if (mc.level != ostatniSwiat) {
			ostatniSwiat = mc.level;
			tykZmianySwiata = tyk;
		}
		boolean wlasny = mc.player != null && e == mc.player;
		if (wlasny) {
			if (graczUmarl) {
				graczUmarl = false;
				DO_ODRADZANIA.add(e); // własne odrodzenie
			}
			return;
		}
		if (tyk - tykZmianySwiata < 60 || !(e instanceof net.minecraft.world.entity.player.Player || e instanceof net.minecraft.world.entity.decoration.Mannequin)) {
			return; // pomijamy wczytywanie świata (wejście na serwer, zmiana wymiaru)
		}
		DO_ODRADZANIA.add(e);
	}

	private static void dodajOdradzanie(Minecraft mc, Entity e) {
		if (e.distanceTo(mc.player) > 30.0F) {
			return;
		}
		int kolor = e instanceof LivingEntity le ? kolorBytu(le) : 0xB0B0B0;
		if (Modul.PIKSELE_ODRADZANIE.wlaczony() && !AKTYWNE.containsKey(-e.getId() - 1)) {
			AKTYWNE.put(-e.getId() - 1, new Smierc(e.getBoundingBox(), tyk, kolor, true, 0));
		}
		if (Modul.GWIAZDY.wlaczony() && !AKTYWNE.containsKey(-e.getId() - 7_000_001)) {
			AKTYWNE.put(-e.getId() - 7_000_001, new Smierc(e.getBoundingBox(), tyk, kolor, true, 7));
		}
		if (Modul.TELEPORT.wlaczony() && !AKTYWNE.containsKey(-e.getId() - 4_000_001)) {
			AKTYWNE.put(-e.getId() - 4_000_001, new Smierc(e.getBoundingBox(), tyk, kolor, true, 4));
		}
		if (Modul.SLUP_SWIATLA.wlaczony() && !AKTYWNE.containsKey(-e.getId() - 2_000_001)) {
			AKTYWNE.put(-e.getId() - 2_000_001, new Smierc(e.getBoundingBox(), tyk, kolor, true, 2));
		}
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			AKTYWNE.clear();
			return;
		}
		tyk++;
		if (mc.player.isDeadOrDying()) {
			graczUmarl = true;
		}
		if (mc.level != ostatniSwiat) {
			ostatniSwiat = mc.level;
			tykZmianySwiata = tyk;
		}
		for (Entity e : DO_ODRADZANIA) {
			if (!e.isRemoved()) {
				dodajOdradzanie(mc, e);
			}
		}
		DO_ODRADZANIA.clear();
		if (!Modul.PIKSELE.wlaczony() && !Modul.PIKSELE_ODRADZANIE.wlaczony() && !Modul.ROZPAD.wlaczony() && !Modul.SLUP_SWIATLA.wlaczony() && !Modul.ZAMROZENIE.wlaczony() && !Modul.TELEPORT.wlaczony()
				&& !Modul.OGIEN.wlaczony() && !Modul.GLITCH.wlaczony() && !Modul.GWIAZDY.wlaczony() && !Modul.PIORUN.wlaczony()) {
			AKTYWNE.clear();
			return;
		}
		AABB okolica = mc.player.getBoundingBox().inflate(40.0);
		for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, okolica)) {
			if ((Modul.PIKSELE.wlaczony() || Modul.ROZPAD.wlaczony() || Modul.ZAMROZENIE.wlaczony() || Modul.OGIEN.wlaczony() || Modul.GLITCH.wlaczony() || Modul.PIORUN.wlaczony()) && e != mc.player && e.isDeadOrDying()) {
				smiercBytu(e);
			}
		}
		Iterator<Smierc> it = AKTYWNE.values().iterator();
		while (it.hasNext()) {
			Smierc s = it.next();
			if (s.rodzaj >= 1) {
				if (tyk - s.start >= (s.rodzaj == 1 ? 60 : s.rodzaj == 2 ? 45 : s.rodzaj == 3 ? 70 : s.rodzaj == 5 ? 90 : s.rodzaj == 6 ? 50 : s.rodzaj == 7 ? 45 : s.rodzaj == 8 ? 40 : 40)) {
					it.remove();
				}
				continue;
			}
			int razem = s.komorki.size();
			int sekunda = (tyk - s.start) / 20; // 0 = normalny, 1 = pierwsze 3 piksele uciekają...
			int zniknelo = Math.max(0, (sekunda - 1) * PIKSELI_NA_SEKUNDE);
			if (zniknelo >= razem) {
				it.remove();
				continue;
			}
			int doDo = sekunda >= 1 ? Math.min(razem, zniknelo + PIKSELI_NA_SEKUNDE) : razem;
		}
	}

	/** Rysuje piksele bytu na ekranie (pozycje w świecie rzutowane na ekran, więc widzisz je tylko Ty). */
	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		if (AKTYWNE.isEmpty() || mc.player == null) {
			return;
		}
		for (Smierc s : AKTYWNE.values()) {
			if (s.rodzaj == 1) {
				rozpad(g, mc, pt, s);
				continue;
			}
			if (s.rodzaj == 2) {
				slup(g, mc, pt, s);
				continue;
			}
			if (s.rodzaj == 3) {
				zamrozenie(g, mc, pt, s);
				continue;
			}
			if (s.rodzaj == 4) {
				teleport(g, mc, pt, s);
				continue;
			}
			if (s.rodzaj == 5) {
				ogien(g, mc, pt, s);
				continue;
			}
			if (s.rodzaj == 6) {
				glitch(g, mc, pt, s);
				continue;
			}
			if (s.rodzaj == 7) {
				gwiazdy(g, mc, pt, s);
				continue;
			}
			if (s.rodzaj == 8) {
				piorun(g, mc, pt, s);
				continue;
			}
			int razem = s.komorki.size();
			int sekunda = (tyk - s.start) / 20;
			int zniknelo = Math.max(0, (sekunda - 1) * PIKSELI_NA_SEKUNDE);
			if (zniknelo >= razem) {
				continue;
			}
			int doDo = sekunda >= 1 ? Math.min(razem, zniknelo + PIKSELI_NA_SEKUNDE) : razem;
			double postep = (((tyk - s.start) % 20) + pt) / 20.0;
			postep = Math.max(0.0, Math.min(1.0, postep));
			if (!s.odwrotny) {
				for (int i = zniknelo; i < razem; i++) {
					int[] k = s.komorki.get(i);
					boolean ucieka = sekunda >= 1 && i < doDo;
					punkt(g, mc, pt, s.x(k), s.y(k) + (ucieka ? UNIESIENIE * postep : 0.0), s.z(k), k[2]);
				}
			} else {
				int przybyly = Math.max(0, (sekunda - 1) * PIKSELI_NA_SEKUNDE);
				int przylatuje = sekunda >= 1 ? Math.min(razem, przybyly + PIKSELI_NA_SEKUNDE) : 0;
				for (int i = 0; i < przylatuje; i++) {
					int[] k = s.komorki.get(razem - 1 - i);
					boolean leci = i >= przybyly;
					punkt(g, mc, pt, s.x(k), s.y(k) + (leci ? UNIESIENIE * (1.0 - postep) : 0.0), s.z(k), k[2]);
				}
			}
		}
	}

	/** Rozpad: przez 1 s byt jest normalny, potem jego piksele rozlatują się na boki i zanikają. */
	private static void rozpad(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		double t = wiek < 20 ? 0.0 : Math.min(1.0, (wiek - 20) / 40.0);
		int alfa = (int) (255 * (1.0 - t));
		if (alfa < 5) {
			return;
		}
		for (int[] k : s.komorki) {
			double kat = k[3] / 1000.0 * 2 * Math.PI;
			double tempo = 0.5 + ((k[0] * 7 + k[1] * 13) % 1000) / 1000.0;
			double d = t * tempo * 2.5;
			double x = s.x(k) + Math.cos(kat) * d;
			double y = s.y(k) + 0.3 * d;
			double z = s.z(k) + Math.sin(kat) * d;
			var a = Projekcja.rzut(mc, new Vec3(x, y, z), pt);
			if (!a.przed()) {
				continue;
			}
			var b = Projekcja.rzut(mc, new Vec3(x, y + PIKSEL, z), pt);
			int rozmiar = Math.max(1, (int) Math.round(Math.abs(b.y() - a.y())));
			int px = (int) Math.round(a.x()) - rozmiar / 2;
			int py = (int) Math.round(a.y()) - rozmiar / 2;
			g.fill(px, py, px + rozmiar, py + rozmiar, (alfa << 24) | k[2]);
		}
	}

	/** Słup światła: jasna kolumna nad miejscem odrodzenia, która rośnie i gaśnie przez około 2 sekundy. */
	private static void slup(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		double obwiednia = Math.sin(Math.PI * Math.min(1.0, wiek / 45.0));
		if (obwiednia <= 0.02) {
			return;
		}
		double cx = (s.minX + s.maxX) / 2.0;
		double cz = (s.minZ + s.maxZ) / 2.0;
		Vec3 przod = mc.player.getViewVector(pt);
		Vec3 prawo = new Vec3(-przod.z, 0, przod.x);
		if (prawo.lengthSqr() < 1.0E-6) {
			return;
		}
		prawo = prawo.normalize().scale(0.45);
		double wysokosc = 10.0 * Math.min(1.0, wiek / 8.0);
		int segmenty = 20;
		for (int i = 0; i < segmenty; i++) {
			double y1 = s.minY + wysokosc * i / segmenty;
			double y2 = s.minY + wysokosc * (i + 1) / segmenty;
			var l1 = Projekcja.rzut(mc, new Vec3(cx - prawo.x, y1, cz - prawo.z), pt);
			var r1 = Projekcja.rzut(mc, new Vec3(cx + prawo.x, y1, cz + prawo.z), pt);
			var l2 = Projekcja.rzut(mc, new Vec3(cx - prawo.x, y2, cz - prawo.z), pt);
			var r2 = Projekcja.rzut(mc, new Vec3(cx + prawo.x, y2, cz + prawo.z), pt);
			if (!l1.przed() || !r1.przed() || !l2.przed() || !r2.przed()) {
				continue;
			}
			int x1 = (int) Math.round(Math.min(Math.min(l1.x(), r1.x()), Math.min(l2.x(), r2.x())));
			int x2 = (int) Math.round(Math.max(Math.max(l1.x(), r1.x()), Math.max(l2.x(), r2.x())));
			int ya = (int) Math.round(Math.min(l2.y(), l1.y()));
			int yb = (int) Math.round(Math.max(l2.y(), l1.y()));
			int a = (int) (255 * obwiednia * 0.45 * (1.0 - 0.8 * i / segmenty));
			g.fill(x1, ya, x2, yb + 1, (a << 24) | 0xFFF0B0);
		}
	}

	private static void kwadrat(GuiGraphicsExtractor g, Minecraft mc, float pt, double x, double y, double z, int argb) {
		var a = Projekcja.rzut(mc, new Vec3(x, y, z), pt);
		if (!a.przed()) {
			return;
		}
		var b = Projekcja.rzut(mc, new Vec3(x, y + PIKSEL, z), pt);
		int rozmiar = Math.max(1, (int) Math.round(Math.abs(b.y() - a.y())));
		int px = (int) Math.round(a.x()) - rozmiar / 2;
		int py = (int) Math.round(a.y()) - rozmiar / 2;
		g.fill(px, py, px + rozmiar, py + rozmiar, argb);
	}

	/** Zamrożenie: 1 s normalnie, potem byt zamienia się w niebieski lód, a po 2 s lód pęka i odłamki spadają. */
	private static void zamrozenie(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		for (int[] k : s.komorki) {
			int rgb = k[2];
			double x = s.x(k);
			double y = s.y(k);
			double z = s.z(k);
			int alfa = 255;
			if (wiek >= 20) {
				double m = Math.min(1.0, (wiek - 20) / 20.0); // 20-40 tyków: zmiana koloru na lód
				int cien = (k[3] % 40) - 20;
				int r = (int) (((rgb >> 16) & 255) * (1 - m) + Math.max(0, Math.min(255, 150 + cien)) * m);
				int gg = (int) (((rgb >> 8) & 255) * (1 - m) + Math.max(0, Math.min(255, 220 + cien)) * m);
				int b = (int) ((rgb & 255) * (1 - m) + 255 * m);
				rgb = (r << 16) | (gg << 8) | b;
			}
			if (wiek >= 40) { // 40-70 tyków: pęknięcie, odłamki lecą na boki i spadają
				double t = (wiek - 40) / 30.0;
				double kat = k[3] / 1000.0 * 2 * Math.PI;
				double d = t * (0.3 + ((k[0] * 7 + k[1] * 13) % 1000) / 1000.0) * 1.2;
				x += Math.cos(kat) * d;
				z += Math.sin(kat) * d;
				y -= t * t * 1.5;
				alfa = (int) (255 * (1.0 - t));
				if (alfa < 5) {
					continue;
				}
			}
			kwadrat(g, mc, pt, x, y, z, (alfa << 24) | rgb);
		}
	}

	/** Teleport: fioletowe piksele zlatują się do miejsca odrodzenia, potem na ziemi rozchodzi się fioletowy pierścień. */
	private static void teleport(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		if (wiek < 25) {
			double t = wiek / 25.0;
			for (int[] k : s.komorki) {
				double kat = k[3] / 1000.0 * 2 * Math.PI;
				double odleglosc = 2.0 * (1.0 - t);
				double x = s.x(k) + Math.cos(kat) * odleglosc;
				double z = s.z(k) + Math.sin(kat) * odleglosc;
				double y = s.y(k) + (k[3] % 7) * 0.15 * (1.0 - t);
				int cien = (k[3] % 60) - 30;
				int rgb = (Math.max(0, Math.min(255, 170 + cien)) << 16) | (60 << 8) | 255;
				kwadrat(g, mc, pt, x, y, z, ((int) (255 * t) << 24) | rgb);
			}
		} else {
			double t = (wiek - 25) / 15.0;
			int alfa = (int) (200 * (1.0 - t));
			if (alfa < 5) {
				return;
			}
			double cx = (s.minX + s.maxX) / 2.0;
			double cz = (s.minZ + s.maxZ) / 2.0;
			double promien = 0.3 + 1.7 * t;
			for (int i = 0; i < 40; i++) {
				double a = 2 * Math.PI * i / 40;
				kwadrat(g, mc, pt, cx + Math.cos(a) * promien, s.minY + 0.05, cz + Math.sin(a) * promien, (alfa << 24) | 0xB04CFF);
			}
		}
	}

	/** Ogień: przez 1,5 s byt płonie (pomarańczowo-żółte migotanie, piksele lekko się unoszą), potem zamienia się w popiół, który opada. */
	private static void ogien(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		int[] plomien = { 0xFF4A10, 0xFF8A1A, 0xFFC832 };
		for (int[] k : s.komorki) {
			double x = s.x(k);
			double y = s.y(k);
			double z = s.z(k);
			int rgb;
			int alfa = 255;
			if (wiek < 30) {
				rgb = plomien[(k[3] + tyk / 2) % 3];
				y += (wiek / 30.0) * 0.12 * ((k[3] % 5) / 4.0);
			} else {
				double t = (wiek - 30) / 60.0; // popiół opada i zanika
				int szary = 40 + (k[3] % 50);
				rgb = (szary << 16) | (szary << 8) | szary;
				y -= t * (0.4 + (k[3] % 10) / 10.0);
				x += Math.cos(k[3]) * t * 0.2;
				alfa = (int) (255 * (1.0 - t));
				if (alfa < 5) {
					continue;
				}
			}
			kwadrat(g, mc, pt, x, y, z, (alfa << 24) | rgb);
		}
	}

	/** Glitch: przez ok. 2 s piksele migają jak zakłócenia (przesunięte rzędy, kolory cyjan i magenta), po kolei znikając. */
	private static void glitch(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		int krok = tyk / 2; // zakłócenia zmieniają się co 2 tyki
		for (int[] k : s.komorki) {
			if (wiek > 15 + (k[3] / 1000.0) * 35) {
				continue; // ten piksel już zniknął
			}
			double x = s.x(k);
			double y = s.y(k);
			if ((k[1] * 31 + krok) % 6 == 0) {
				x += (((k[1] + krok) % 7) - 3) * PIKSEL; // cały rząd przesunięty w bok
			}
			int rgb = k[2];
			int los = (k[0] * 17 + k[1] * 5 + krok * 13) % 12;
			if (los == 0) {
				rgb = 0x00FFFF;
			} else if (los == 1) {
				rgb = 0xFF00FF;
			}
			kwadrat(g, mc, pt, x, y, s.z(k), 0xFF000000 | rgb);
		}
	}

	/** Gwiazdy: byt składa się ze złotych gwiazdek, które zlatują się na miejsce, po czym migoczą i gasną. */
	private static void gwiazdy(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		double t = Math.min(1.0, wiek / 30.0);
		int alfa = wiek < 30 ? 255 : (int) (255 * (1.0 - (wiek - 30) / 15.0));
		if (alfa < 5) {
			return;
		}
		for (int[] k : s.komorki) {
			if ((k[0] + k[1]) % 2 != 0) {
				continue; // co druga komórka, gwiazdki są większe niż piksele
			}
			double kat = k[3] / 1000.0 * 2 * Math.PI;
			double odleglosc = 2.5 * (1.0 - t);
			double x = s.x(k) + Math.cos(kat) * odleglosc;
			double z = s.z(k) + Math.sin(kat) * odleglosc;
			double y = s.y(k) + 2.0 * (1.0 - t) * ((k[3] % 5) / 4.0);
			var a = Projekcja.rzut(mc, new Vec3(x, y, z), pt);
			if (!a.przed()) {
				continue;
			}
			var b = Projekcja.rzut(mc, new Vec3(x, y + PIKSEL, z), pt);
			int r = Math.max(1, (int) Math.round(Math.abs(b.y() - a.y()) * 1.5));
			int px = (int) Math.round(a.x());
			int py = (int) Math.round(a.y());
			boolean bialy = (k[3] + tyk / 3) % 4 == 0; // część gwiazdek migocze na biało
			int kolor = (alfa << 24) | (bialy ? 0xFFFFFF : 0xFFD94A);
			g.fill(px - r, py, px + r + 1, py + 1, kolor);
			g.fill(px, py - r, px + 1, py + r + 1, kolor);
		}
	}

	private static void linia(GuiGraphicsExtractor g, double x1, double y1, double x2, double y2, int grubosc, int argb) {
		int n = (int) Math.max(1, Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)));
		for (int i = 0; i <= n; i++) {
			int x = (int) Math.round(x1 + (x2 - x1) * i / n);
			int y = (int) Math.round(y1 + (y2 - y1) * i / n);
			g.fill(x - grubosc / 2, y - grubosc / 2, x - grubosc / 2 + grubosc, y - grubosc / 2 + grubosc, argb);
		}
	}

	/** Piorun: przez pół sekundy z nieba w byta uderza zygzakowaty piorun, a byt rozbłyska na biało i zwęgla się (ciemnoszare piksele, które gasną). */
	private static void piorun(GuiGraphicsExtractor g, Minecraft mc, float pt, Smierc s) {
		double wiek = tyk - s.start + pt;
		double cx = (s.minX + s.maxX) / 2.0;
		double cz = (s.minZ + s.maxZ) / 2.0;
		if (wiek < 10) {
			Random los = new Random((tyk / 2) * 7919L + s.start); // kształt pioruna zmienia się co 2 tyki
			int segmenty = 14;
			double[] px = new double[segmenty + 1];
			double[] py = new double[segmenty + 1];
			boolean ok = true;
			double ox = 0;
			double oz = 0;
			for (int i = 0; i <= segmenty; i++) {
				double y = s.minY + 18.0 * (1.0 - (double) i / segmenty);
				if (i > 0 && i < segmenty) {
					ox += (los.nextDouble() - 0.5) * 1.2;
					oz += (los.nextDouble() - 0.5) * 1.2;
				} else if (i == segmenty) {
					ox = 0;
					oz = 0;
				}
				var p = Projekcja.rzut(mc, new Vec3(cx + ox, y, cz + oz), pt);
				if (!p.przed()) {
					ok = false;
					break;
				}
				px[i] = p.x();
				py[i] = p.y();
			}
			if (ok) {
				for (int i = 0; i < segmenty; i++) {
					linia(g, px[i], py[i], px[i + 1], py[i + 1], 4, 0x884A7DFF);
					linia(g, px[i], py[i], px[i + 1], py[i + 1], 2, 0xFFFFFFFF);
				}
			}
		}
		for (int[] k : s.komorki) {
			int rgb;
			int alfa = 255;
			if (wiek < 10) {
				rgb = (k[3] + tyk) % 2 == 0 ? 0xFFFFFF : 0xBFD8FF; // błysk
			} else {
				double t = (wiek - 10) / 30.0;
				int szary = 25 + (k[3] % 30);
				rgb = (szary << 16) | (szary << 8) | szary;
				alfa = (int) (255 * (1.0 - t));
				if (alfa < 5) {
					continue;
				}
			}
			kwadrat(g, mc, pt, s.x(k), s.y(k), s.z(k), (alfa << 24) | rgb);
		}
	}

	private static void punkt(GuiGraphicsExtractor g, Minecraft mc, float pt, double x, double y, double z, int rgb) {
		var a = Projekcja.rzut(mc, new Vec3(x, y, z), pt);
		if (!a.przed()) {
			return;
		}
		var b = Projekcja.rzut(mc, new Vec3(x, y + PIKSEL, z), pt);
		int rozmiar = Math.max(1, (int) Math.round(Math.abs(b.y() - a.y())));
		int px = (int) Math.round(a.x()) - rozmiar / 2;
		int py = (int) Math.round(a.y()) - rozmiar / 2;
		g.fill(px, py, px + rozmiar, py + rozmiar, 0xFF000000 | rgb);
	}
}
