package com.example.pteroclient;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;

/** Własne skróty klawiszowe do włączania i wyłączania wybranych modułów (poza otwartymi ekranami). */
public final class Skroty {
	public static final int MAX = 12;
	private static final boolean[] BYL = new boolean[MAX];
	private static final boolean[] KLAWISZE = new boolean[400];
	/** -2 = nie przechwytujemy, -1 = przechwytujemy klawisz dla nowego skrótu, 0.. = zmiana klawisza istniejącego skrótu. */
	public static int przechwyt = -2;
	public static Modul nowyModul = Modul.values()[0];

	private Skroty() {
	}

	public static int liczba() {
		return Math.max(0, Math.min(MAX, Konfiguracja.liczba("skrot.n", 0)));
	}

	public static Modul modul(int i) {
		try {
			return Modul.valueOf(Konfiguracja.tekst("skrot." + i + ".modul", ""));
		} catch (IllegalArgumentException e) {
			return Modul.values()[0];
		}
	}

	public static int klawiszMenu() {
		return Konfiguracja.liczba("skrot.menu", 46);
	}

	private static final boolean[] BYL_P = new boolean[Profile.MAX];
	private static boolean bylCykl;
	private static int biezacyProfil = -1;

	public static int klawiszProfilu() {
		return Konfiguracja.liczba("skrot.profilkl", -1);
	}

	public static int klawiszProfilu(int i) {
		return Konfiguracja.liczba("skrot.pk." + Profile.nazwa(i), -1);
	}

	/** Czy klawisz jest już użyty przez menu, zoom, skrót, akcję lub zmianę profilu. */
	private static boolean uzywany(int kod) {
		if (kod == klawiszMenu() || kod == Swiat.klawiszZoomu() || kod == FreeLook.klawisz() || kod == klawiszProfilu()) {
			return true;
		}
		for (int i = 0; i < liczba(); i++) {
			if (klawisz(i) == kod) {
				return true;
			}
		}
		for (int a = 0; a < 3; a++) {
			if (klawiszAkcji(a) == kod) {
				return true;
			}
		}
		for (int i = 0; i < Profile.liczba(); i++) {
			if (klawiszProfilu(i) == kod) {
				return true;
			}
		}
		return false;
	}

	private static boolean dozwolony(int kod) {
		if (przechwyt == -30 || przechwyt == -31) {
			return !zajety(kod) && !uzywany(kod);
		}
		if (przechwyt == -3) {
			return !zajety(kod) && kod != Swiat.klawiszZoomu() && kod != FreeLook.klawisz();
		}
		if (przechwyt <= -4) {
			return !zajety(kod) && kod != klawiszMenu() && kod != Swiat.klawiszZoomu() && kod != FreeLook.klawisz();
		}
		return kod != klawiszMenu() && kod != Swiat.klawiszZoomu() && kod != FreeLook.klawisz();
	}

	public static final String[] AKCJE = { "Otwórz edytor pozycji", "Zeruj statystyki", "Panic: ukryj/pokaż cały HUD" };
	private static final boolean[] BYL_A = new boolean[3];

	public static int klawiszAkcji(int a) {
		return Konfiguracja.liczba("skrot.akcja." + a, -1);
	}

	private static boolean zajety(int k) {
		return k == 87 || k == 65 || k == 83 || k == 68 || k == 32 || k == 69; // W A S D, spacja, E
	}

	public static int klawisz(int i) {
		return Konfiguracja.liczba("skrot." + i + ".klawisz", -1);
	}

	public static void nastepnyModul() {
		Modul[] w = Modul.values();
		nowyModul = w[(nowyModul.ordinal() + 1) % w.length];
	}

	public static void usun(int i) {
		int ile = liczba();
		if (i < 0 || i >= ile) {
			return;
		}
		for (int k = i; k < ile - 1; k++) {
			Konfiguracja.ustawTekst("skrot." + k + ".modul", modul(k + 1).name());
			Konfiguracja.ustawLiczbe("skrot." + k + ".klawisz", klawisz(k + 1));
		}
		Konfiguracja.ustawLiczbe("skrot.n", ile - 1);
		Konfiguracja.zapisz();
	}

	/** Nazwa klawisza po kodzie GLFW (litery, cyfry, F1-F12, klawiatura numeryczna; inne jako kod). */
	public static String nazwaKlawisza(int kod) {
		if (kod < 0) {
			return "(brak)";
		}
		if (kod >= 65 && kod <= 90) {
			return String.valueOf((char) kod);
		}
		if (kod >= 48 && kod <= 57) {
			return String.valueOf((char) kod);
		}
		if (kod >= 290 && kod <= 301) {
			return "F" + (kod - 289);
		}
		if (kod >= 320 && kod <= 329) {
			return "Num " + (kod - 320);
		}
		return switch (kod) {
			case 32 -> "Spacja";
			case 44 -> ",";
			case 46 -> ".";
			case 47 -> "/";
			case 59 -> ";";
			case 91 -> "[";
			case 93 -> "]";
			case 256 -> "Esc";
			case 258 -> "Tab";
			case 262 -> "Strzałka w prawo";
			case 263 -> "Strzałka w lewo";
			case 264 -> "Strzałka w dół";
			case 265 -> "Strzałka w górę";
			default -> "kod " + kod;
		};
	}

	/** Co tik: przechwytywanie klawisza w menu i przełączanie modułów skrótami w grze. */
	public static void tick(Minecraft mc) {
		if (przechwyt != -2 && mc.screen instanceof ModulyScreen ekran) {
			for (int kod = 32; kod < 349; kod++) {
				boolean d = InputConstants.isKeyDown(mc.getWindow(), kod);
				if (d && !KLAWISZE[kod]) {
					if (kod == 256) { // Esc anuluje
						przechwyt = -2;
					} else if (dozwolony(kod)) { // klawisz menu jest zarezerwowany
						if (przechwyt == -3) {
							Konfiguracja.ustawLiczbe("skrot.menu", kod);
						} else if (przechwyt == -4) {
							Konfiguracja.ustawLiczbe("skrot.profilkl", kod);
						} else if (przechwyt == -31) {
							Konfiguracja.ustawLiczbe("freelook.klawisz", kod);
						} else if (przechwyt == -30) {
							Konfiguracja.ustawLiczbe("zoom.klawisz", kod);
						} else if (przechwyt <= -20) {
							Konfiguracja.ustawLiczbe("skrot.akcja." + (-20 - przechwyt), kod);
						} else if (przechwyt <= -10) {
							Konfiguracja.ustawLiczbe("skrot.pk." + Profile.nazwa(-10 - przechwyt), kod);
						} else if (przechwyt == -1) {
							int ile = liczba();
							if (ile < MAX) {
								Konfiguracja.ustawTekst("skrot." + ile + ".modul", nowyModul.name());
								Konfiguracja.ustawLiczbe("skrot." + ile + ".klawisz", kod);
								Konfiguracja.ustawLiczbe("skrot.n", ile + 1);
							}
						} else {
							Konfiguracja.ustawLiczbe("skrot." + przechwyt + ".klawisz", kod);
						}
						Konfiguracja.zapisz();
						przechwyt = -2;
					}
					ekran.odswiez();
				}
				KLAWISZE[kod] = d;
			}
			return;
		}
		if (mc.screen != null) {
			java.util.Arrays.fill(BYL_P, true);
			java.util.Arrays.fill(BYL_A, true);
			bylCykl = true;
			for (int i = 0; i < BYL.length; i++) {
				BYL[i] = true; // klawisz wciśnięty w menu nie ma od razu przełączyć modułu po jego zamknięciu
			}
			return;
		}
		if (mc.player == null) {
			return;
		}
		for (int a = 0; a < BYL_A.length; a++) {
			int ka = klawiszAkcji(a);
			boolean da = ka > 0 && InputConstants.isKeyDown(mc.getWindow(), ka);
			if (da && !BYL_A[a]) {
				if (a == 0) {
					mc.setScreen(new PrzesuwanieScreen());
				} else if (a == 1) {
					PvpExtra.zerujStatystyki();
				} else {
					Dodatki2.panic = !Dodatki2.panic;
				}
			}
			BYL_A[a] = da;
		}
		int kc = klawiszProfilu();
		boolean dc = kc > 0 && InputConstants.isKeyDown(mc.getWindow(), kc);
		if (dc && !bylCykl && Profile.liczba() > 0) {
			biezacyProfil = (biezacyProfil + 1) % Profile.liczba();
			Profile.wczytaj(biezacyProfil);
			Powiadomienia.dodaj(Powiadomienia.Typ.MODUL_WL, "Profil: " + Profile.nazwa(biezacyProfil), 0xFF55FF55);
		}
		bylCykl = dc;
		for (int i = 0; i < Profile.liczba() && i < BYL_P.length; i++) {
			int kp = klawiszProfilu(i);
			boolean dp = kp > 0 && InputConstants.isKeyDown(mc.getWindow(), kp);
			if (dp && !BYL_P[i]) {
				biezacyProfil = i;
				Profile.wczytaj(i);
				Powiadomienia.dodaj(Powiadomienia.Typ.MODUL_WL, "Profil: " + Profile.nazwa(i), 0xFF55FF55);
			}
			BYL_P[i] = dp;
		}
		for (int i = 0; i < liczba(); i++) {
			int kod = klawisz(i);
			boolean d = kod > 0 && InputConstants.isKeyDown(mc.getWindow(), kod);
			if (d && !BYL[i]) {
				modul(i).przelacz();
			}
			BYL[i] = d;
		}
	}
}
