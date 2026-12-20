package com.example.pteroclient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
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
	private static final int PIKSELI_NA_SEKUNDE = 3;
	private static final double PIKSEL = 1.0 / 16.0; // jeden piksel Minecrafta to 1/16 bloku
	private static final double UNIESIENIE = 5 * PIKSEL; // uciekają o 5 pikseli w górę
	private static final Random LOS = new Random();

	private static final class Smierc {
		final double minX, minY, minZ, maxX, maxY, maxZ;
		final int start;
		final int kolor;
		final boolean odwrotny; // true = odradzanie (piksele wracają od dołu do góry)
		final List<int[]> komorki = new ArrayList<>(); // {kolumna, wiersz}, od góry do dołu

		Smierc(AABB b, int start, int kolor, boolean odwrotny) {
			this.odwrotny = odwrotny;
			this.minX = b.minX;
			this.minY = b.minY;
			this.minZ = b.minZ;
			this.maxX = b.maxX;
			this.maxY = b.maxY;
			this.maxZ = b.maxZ;
			this.start = start;
			this.kolor = kolor;
			int kolumny = Math.max(1, (int) Math.round((maxX - minX) / PIKSEL));
			int wiersze = Math.max(1, (int) Math.round((maxY - minY) / PIKSEL));
			for (int r = 0; r < wiersze; r++) {
				List<int[]> rzad = new ArrayList<>();
				for (int c = 0; c < kolumny; c++) {
					rzad.add(new int[] { c, r });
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

		double z() {
			return minZ + LOS.nextDouble() * (maxZ - minZ);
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

	/** Pojedynczy piksel żyje tylko 2 tyki, więc jego położenie odświeżamy co tyk (stąd płynne unoszenie i znikanie). */
	private static void piksel(Minecraft mc, double x, double y, double z, int kolor) {
		DustParticleOptions opcje = new DustParticleOptions(odcien(kolor), 0.7F);
		Particle p = mc.particleEngine.createParticle(opcje, x, y, z, 0.0, 0.0, 0.0);
		if (p != null) {
			p.setLifetime(2);
		}
	}

	/**
	 * Serwery (np. boty na anarchia.ffa) często usuwają byt od razu po śmierci, zanim klient zobaczy zero zdrowia.
	 * Dlatego efekt uruchamiamy też w chwili usunięcia bytu z pobliża, jeśli właśnie ginął lub dostał obrażenia.
	 */
	public static void przyUsunieciu(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		if (!Modul.PIKSELE.wlaczony() || mc.level == null || mc.player == null || e == mc.player || !(e instanceof LivingEntity le)) {
			return;
		}
		if (AKTYWNE.containsKey(e.getId()) || e.distanceTo(mc.player) > 30.0F) {
			return;
		}
		boolean zginal = le.isDeadOrDying() || e.getRemovalReason() == Entity.RemovalReason.KILLED || le.hurtTime > 0;
		if (zginal) {
			AKTYWNE.put(e.getId(), new Smierc(e.getBoundingBox(), tyk, kolorBytu(le), false));
		}
	}

	private static int tykZmianySwiata = -1000;
	private static Object ostatniSwiat;

	/** Odradzanie: ten sam efekt co umieranie, tylko odwrotnie (piksele spadają z góry i składają byta od dołu do góry). */
	public static void przyWczytaniu(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		if (!Modul.PIKSELE_ODRADZANIE.wlaczony() || mc.level == null || mc.player == null) {
			return;
		}
		if (tyk - tykZmianySwiata < 60 || !(e instanceof net.minecraft.world.entity.player.Player || e instanceof net.minecraft.world.entity.decoration.Mannequin)) {
			return; // pomijamy wczytywanie świata (wejście na serwer, zmiana wymiaru)
		}
		if (e.distanceTo(mc.player) > 30.0F || AKTYWNE.containsKey(-e.getId() - 1)) {
			return;
		}
		AKTYWNE.put(-e.getId() - 1, new Smierc(e.getBoundingBox(), tyk, e instanceof LivingEntity le ? kolorBytu(le) : 0xB0B0B0, true));
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			AKTYWNE.clear();
			return;
		}
		tyk++;
		if (mc.level != ostatniSwiat) {
			ostatniSwiat = mc.level;
			tykZmianySwiata = tyk;
			AKTYWNE.clear();
		}
		if (!Modul.PIKSELE.wlaczony() && !Modul.PIKSELE_ODRADZANIE.wlaczony()) {
			AKTYWNE.clear();
			return;
		}
		AABB okolica = mc.player.getBoundingBox().inflate(40.0);
		for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, okolica)) {
			if (Modul.PIKSELE.wlaczony() && e != mc.player && e.isDeadOrDying() && !AKTYWNE.containsKey(e.getId())) {
				AKTYWNE.put(e.getId(), new Smierc(e.getBoundingBox(), tyk, kolorBytu(e), false));
			}
		}
		Iterator<Smierc> it = AKTYWNE.values().iterator();
		while (it.hasNext()) {
			Smierc s = it.next();
			int razem = s.komorki.size();
			int sekunda = (tyk - s.start) / 20; // 0 = normalny, 1 = pierwsze 3 piksele uciekają...
			int zniknelo = Math.max(0, (sekunda - 1) * PIKSELI_NA_SEKUNDE);
			if (zniknelo >= razem) {
				it.remove();
				continue;
			}
			int doDo = sekunda >= 1 ? Math.min(razem, zniknelo + PIKSELI_NA_SEKUNDE) : razem;
			double postep = ((tyk - s.start) % 20) / 20.0;
			if (!s.odwrotny) {
				for (int i = zniknelo; i < razem; i++) {
					int[] k = s.komorki.get(i);
					boolean ucieka = sekunda >= 1 && i < doDo;
					double y = s.y(k) + (ucieka ? UNIESIENIE * postep : 0.0);
					piksel(mc, s.x(k), y, s.z(), s.kolor);
				}
			} else {
				// odradzanie: kolejność od dołu do góry; w sekundzie N 3 piksele spadają z wysokości +5 px na swoje miejsce
				int przybyly = Math.max(0, (sekunda - 1) * PIKSELI_NA_SEKUNDE);
				int przylatuje = sekunda >= 1 ? Math.min(razem, przybyly + PIKSELI_NA_SEKUNDE) : 0;
				for (int i = 0; i < Math.min(razem, przylatuje); i++) {
					int[] k = s.komorki.get(razem - 1 - i);
					boolean leci = i >= przybyly;
					double y = s.y(k) + (leci ? UNIESIENIE * (1.0 - postep) : 0.0);
					piksel(mc, s.x(k), y, s.z(), s.kolor);
				}
			}
		}
	}
}
