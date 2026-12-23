package com.example.pteroclient;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Licznik combo (trafienia z rzędu, zeruje się po otrzymaniu obrażeń) i liczby obrażeń unoszące się nad uderzonym bytem. */
public final class PvpExtra {
	private record Wpis(double x, double y, double z, String tekst, long start) {
	}

	private static final long CZAS_MS = 1000;
	private static final List<Wpis> WPISY = new ArrayList<>();
	private static int combo;
	private static int zabojstwa;
	private static int smierci;
	private static int maxCombo;
	private static double dystans;
	private static net.minecraft.world.phys.Vec3 ostatniaPozycja;
	private static boolean bylMartwy;
	private static int proby;
	private static int trafienia;
	private static String ostatniZabity = "-";
	private static final java.util.Map<Integer, String> NICKI = new java.util.HashMap<>();
	private static final java.util.Map<Integer, Integer> TRAFIENIA = new java.util.HashMap<>(); // id bytu -> tyk ostatniego trafienia
	private static int tyk;
	private static float poprzednieZdrowie = -1;
	private static LivingEntity cel;
	private static float zdrowieCelu;
	private static int tykiSledzenia;
	// --- podsumowanie po walce ---
	private static boolean walkaTrwa;
	private static int walkaOstatni;
	private static float walkaZadane;
	private static float walkaStracone;
	private static int walkaTrafienia;
	private static String podsumowanie;
	private static long podsumowanieDo;
	// --- ostatnia śmierć ---
	private static Vec3 pozycjaSmierci;
	private static String wymiarSmierci;

	private static void walkaAktywnosc() {
		walkaTrwa = true;
		walkaOstatni = tyk;
	}

	public static void straciles(float hp) {
		walkaStracone += hp;
		walkaAktywnosc();
	}

	/** Napis o kierunku i odległości do miejsca ostatniej śmierci (np. "↗ 125 m"). */
	public static String kierunekSmierci(Minecraft mc) {
		if (pozycjaSmierci == null || mc.player == null || mc.level == null) {
			return "brak";
		}
		if (!mc.level.dimension().toString().equals(wymiarSmierci)) {
			return "inny wymiar";
		}
		double dx = pozycjaSmierci.x - mc.player.getX();
		double dz = pozycjaSmierci.z - mc.player.getZ();
		double odl = Math.sqrt(dx * dx + dz * dz);
		double cel = Math.toDegrees(Math.atan2(-dx, dz)); // kąt w konwencji yaw Minecrafta
		double wzgl = net.minecraft.util.Mth.wrapDegrees(cel - mc.player.getYRot());
		String[] strzalki = { "↑", "↗", "→", "↘", "↓", "↙", "←", "↖" };
		int idx = ((int) Math.round(wzgl / 45.0) % 8 + 8) % 8;
		return strzalki[idx] + " " + Math.round(odl) + " m";
	}

	private PvpExtra() {
	}

	public static String miejsceSmierci() {
		return pozycjaSmierci == null ? "brak" : String.format("%.0f %.0f %.0f", pozycjaSmierci.x, pozycjaSmierci.y, pozycjaSmierci.z);
	}

	public static int trafienia() {
		return trafienia;
	}

	public static int smierci() {
		return smierci;
	}

	public static int maxCombo() {
		return maxCombo;
	}

	public static long dystans() {
		return Math.round(dystans);
	}

	public static void zerujStatystyki() {
		zabojstwa = 0;
		smierci = 0;
		maxCombo = 0;
		combo = 0;
		proby = 0;
		trafienia = 0;
		dystans = 0;
		ostatniZabity = "-";
		Dodatki.zerujSerie();
	}

	public static String ostatniZabity() {
		return ostatniZabity;
	}

	/** Wywoływane przy każdym kliknięciu lewego przycisku (próba ataku), gdy nie ma otwartego ekranu. */
	public static void proba() {
		proby++;
	}

	public static String celnosc() {
		int proc = proby == 0 ? 0 : Math.min(100, trafienia * 100 / proby);
		return proc + "% (" + Math.min(trafienia, proby) + "/" + proby + ")";
	}

	public static int zabojstwa() {
		return zabojstwa;
	}

	public static int combo() {
		return combo;
	}

	/** Wywoływane przy uderzeniu bytu. */
	public static void uderzenie(Entity e) {
		combo++;
		maxCombo = Math.max(maxCombo, combo);
		Dzwieki.zagrajCombo(combo);
		walkaAktywnosc();
		walkaTrafienia++;
		trafienia++;
		Dodatki.trafienie();
		Dodatki2.combo(combo);
		Dodatki.zapamietajCel(e.position());
		Dzwieki.zagraj(Dzwieki.Zdarzenie.UDERZENIE);
		if (e instanceof net.minecraft.world.entity.player.Player || e instanceof net.minecraft.world.entity.decoration.Mannequin) {
			Historia.dodaj(Historia.Typ.UDERZYLEM, e.getName().getString(), 0);
		}
		if ((e instanceof net.minecraft.world.entity.player.Player || e instanceof net.minecraft.world.entity.decoration.Mannequin)) {
			TRAFIENIA.put(e.getId(), tyk);
			NICKI.put(e.getId(), e.getName().getString());
		}
		if (e instanceof LivingEntity le) {
			cel = le;
			zdrowieCelu = le.getHealth();
			tykiSledzenia = 10; // przez 10 tyków sprawdzamy, czy zdrowie celu spadło
		}
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			combo = 0;
			poprzednieZdrowie = -1;
			ostatniaPozycja = null;
			bylMartwy = false;
			return;
		}
		tyk++;
		if (walkaTrwa && tyk - walkaOstatni > 120) { // 6 s bez trafień = koniec walki
			walkaTrwa = false;
			if (Modul.PODSUMOWANIE_WALKI.wlaczony()) {
				podsumowanie = String.format("Walka: zadano %.1f HP | straciłeś %.1f HP | %d trafień", walkaZadane, walkaStracone, walkaTrafienia);
				podsumowanieDo = System.currentTimeMillis() + 8000;
			}
			walkaZadane = 0;
			walkaStracone = 0;
			walkaTrafienia = 0;
		}
		if (!TRAFIENIA.isEmpty()) {
			var it = TRAFIENIA.entrySet().iterator();
			while (it.hasNext()) {
				var en = it.next();
				Entity ent = mc.level == null ? null : mc.level.getEntity(en.getKey());
				boolean zabity = ent instanceof LivingEntity le && le.isDeadOrDying();
				boolean zniknal = ent == null && tyk - en.getValue() <= 60; // serwery często usuwają byt od razu po śmierci
				if (zabity || zniknal) {
					zabojstwa++;
					Dzwieki.zagraj(Dzwieki.Zdarzenie.ZABICIE);
					Historia.dodaj(Historia.Typ.ZABILEM, NICKI.getOrDefault(en.getKey(), "?"), 0);
					ostatniZabity = NICKI.getOrDefault(en.getKey(), "?");
					if (ent != null) {
						Dodatki.zapamietajCel(ent.position());
					}
					Dodatki.zabojstwo(ostatniZabity);
					Dodatki.konfetti();
					Dodatki2.zabicie();
					it.remove();
				} else if (tyk - en.getValue() > 100) {
					it.remove();
				}
			}
		}
		boolean martwy = mc.player.isDeadOrDying();
		if (martwy && !bylMartwy) {
			smierci++;
			pozycjaSmierci = mc.player.position();
			wymiarSmierci = mc.level == null ? "" : mc.level.dimension().toString();
			var zabojca = mc.player.getLastHurtByMob();
			Historia.dodaj(Historia.Typ.ZABIL_MNIE, zabojca != null ? zabojca.getName().getString() : "nieznane źródło", 0);
			Dodatki.smierc(zabojca != null ? zabojca.getName().getString() : "");
			Dodatki2.smierc(zabojca != null ? zabojca.getName().getString() : "nieznane źródło", walkaZadane);
		}
		bylMartwy = martwy;
		var poz = mc.player.position();
		if (ostatniaPozycja != null) {
			double dx = poz.x - ostatniaPozycja.x;
			double dz = poz.z - ostatniaPozycja.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d < 5.0) { // większe skoki to teleportacja, nie liczymy
				dystans += d;
			}
		}
		ostatniaPozycja = poz;
		float zdrowie = mc.player.getHealth();
		if (poprzednieZdrowie >= 0 && zdrowie < poprzednieZdrowie - 0.01F) {
			combo = 0; // oberwałeś: combo się kończy
		}
		if (mc.player.isDeadOrDying()) {
			combo = 0;
		}
		poprzednieZdrowie = zdrowie;
		if (tykiSledzenia > 0 && cel != null) {
			tykiSledzenia--;
			float teraz = cel.getHealth();
			if (teraz < zdrowieCelu - 0.01F) {
				walkaZadane += zdrowieCelu - teraz;
				Dodatki2.zadano(zdrowieCelu - teraz);
				walkaAktywnosc();
				Vec3 p = cel.position();
				if (Modul.OBRAZENIA.wlaczony()) WPISY.add(new Wpis(p.x, p.y + cel.getBbHeight() + 0.2, p.z, String.format("-%.1f", zdrowieCelu - teraz), System.currentTimeMillis()));
				zdrowieCelu = teraz;
			} else if (teraz > zdrowieCelu) {
				zdrowieCelu = teraz;
			}
		}
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		long teraz = System.currentTimeMillis();
		WPISY.removeIf(w -> teraz - w.start() > CZAS_MS);
		if (podsumowanie != null && teraz < podsumowanieDo && Modul.PODSUMOWANIE_WALKI.wlaczony() && mc.screen == null) {
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			int szer = mc.font.width(podsumowanie) + 12;
			Wyglad.panel(g, sw / 2 - szer / 2, sh / 2 + 40, szer, 16, Wyglad.tlo(200));
			g.text(mc.font, podsumowanie, sw / 2 - szer / 2 + 6, sh / 2 + 44, 0xFFFFFFFF, true);
		}
		if (!Modul.OBRAZENIA.wlaczony() || mc.player == null) {
			return;
		}
		for (Wpis w : WPISY) {
			double t = (teraz - w.start()) / (double) CZAS_MS;
			var p = Projekcja.rzut(mc, new Vec3(w.x(), w.y() + t * 0.6, w.z()), pt);
			if (!p.przed()) {
				continue;
			}
			int a = (int) (255 * Math.min(1.0, (1.0 - t) * 2.0));
			if (a < 8) {
				continue;
			}
			int sz = mc.font.width(w.tekst());
			g.text(mc.font, w.tekst(), (int) p.x() - sz / 2, (int) p.y(), (a << 24) | 0xFF5555, true);
		}
	}
}
