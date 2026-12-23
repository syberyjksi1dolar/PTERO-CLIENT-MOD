package com.example.pteroclient;

/** Profile: cała konfiguracja moda (moduły, pozycje HUD, wygląd, celownik) zapisana pod nazwą, np. "PvP" albo "Budowanie". */
public final class Profile {
	public static final int MAX = 8;

	private Profile() {
	}

	/** Klucz bieżącego serwera (adres) albo null w grze jednoosobowej. */
	public static String serwer(net.minecraft.client.Minecraft mc) {
		var s = mc.getCurrentServer();
		return s == null || s.ip == null ? null : s.ip.toLowerCase().replaceAll("[^a-z0-9._-]", "_");
	}

	public static String przypisany(String klucz) {
		return Konfiguracja.tekst("profilserwer." + klucz, "");
	}

	public static void przypisz(String klucz, String nazwa) {
		if (nazwa.isEmpty()) {
			Konfiguracja.usun("profilserwer." + klucz);
		} else {
			Konfiguracja.ustawTekst("profilserwer." + klucz, nazwa);
		}
		Konfiguracja.zapisz();
	}

	/** Po wejściu na serwer wczytuje przypisany do niego profil. */
	public static void zaladujDlaSerwera(net.minecraft.client.Minecraft mc) {
		String k = serwer(mc);
		if (k == null) {
			return;
		}
		String n = przypisany(k);
		for (int i = 0; i < liczba() && !n.isEmpty(); i++) {
			if (nazwa(i).equals(n)) {
				wczytaj(i);
				Powiadomienia.dodaj(Powiadomienia.Typ.MODUL_WL, "Wczytano profil serwera: " + n, 0xFF55FF55);
				return;
			}
		}
	}

	public static void duplikuj(int i) {
		int ile = liczba();
		if (i < 0 || i >= ile || ile >= MAX) {
			return;
		}
		Konfiguracja.ustawTekst("profil." + ile + ".nazwa", nazwa(i) + " (2)");
		Konfiguracja.ustawTekst("profil." + ile + ".dane", Konfiguracja.tekst("profil." + i + ".dane", ""));
		Konfiguracja.ustawLiczbe("profil.n", ile + 1);
		Konfiguracja.zapisz();
	}

	public static void zmienNazwe(int i, String nowa) {
		if (i < 0 || i >= liczba() || nowa == null || nowa.isBlank()) {
			return;
		}
		String stara = nazwa(i);
		int klawisz = Konfiguracja.liczba("skrot.pk." + stara, -1);
		if (klawisz >= 0) {
			Konfiguracja.usun("skrot.pk." + stara);
			Konfiguracja.ustawLiczbe("skrot.pk." + nowa.trim(), klawisz);
		}
		Konfiguracja.ustawTekst("profil." + i + ".nazwa", nowa.trim());
		Konfiguracja.zapisz();
	}

	/** Kod z bieżącą konfiguracją moda (do wklejenia w "Import" u kogoś innego). */
	public static String eksport(String nazwa) {
		String n = nazwa == null || nazwa.isBlank() ? "Eksport" : nazwa.trim().replace(';', '_');
		return "PCP1;" + n + ";" + Konfiguracja.migawka();
	}

	public static boolean importuj(String kod) {
		if (kod == null || !kod.startsWith("PCP1;")) {
			return false;
		}
		int i = kod.indexOf(';', 5);
		int ile = liczba();
		if (i < 0 || ile >= MAX) {
			return false;
		}
		String n = kod.substring(5, i).trim();
		String dane = kod.substring(i + 1);
		if (!dane.contains("~")) {
			return false;
		}
		Konfiguracja.ustawTekst("profil." + ile + ".nazwa", n.isEmpty() ? "Import" : n);
		Konfiguracja.ustawTekst("profil." + ile + ".dane", dane);
		Konfiguracja.ustawLiczbe("profil.n", ile + 1);
		Konfiguracja.zapisz();
		return true;
	}

	public static int liczba() {
		return Math.max(0, Math.min(MAX, Konfiguracja.liczba("profil.n", 0)));
	}

	public static String nazwa(int i) {
		return Konfiguracja.tekst("profil." + i + ".nazwa", "?");
	}

	public static void zapisz(String nazwa) {
		String n = nazwa == null || nazwa.isBlank() ? "Profil " + (liczba() + 1) : nazwa.trim();
		int ile = liczba();
		int i = ile;
		for (int k = 0; k < ile; k++) { // ta sama nazwa nadpisuje profil
			if (nazwa(k).equalsIgnoreCase(n)) {
				i = k;
			}
		}
		if (i >= MAX) {
			return;
		}
		Konfiguracja.ustawTekst("profil." + i + ".nazwa", n);
		Konfiguracja.ustawTekst("profil." + i + ".dane", Konfiguracja.migawka());
		if (i == ile) {
			Konfiguracja.ustawLiczbe("profil.n", ile + 1);
		}
		Konfiguracja.zapisz();
	}

	public static void wczytaj(int i) {
		if (i >= 0 && i < liczba()) {
			Konfiguracja.przywroc(Konfiguracja.tekst("profil." + i + ".dane", ""));
		}
	}

	public static void usun(int i) {
		int ile = liczba();
		if (i < 0 || i >= ile) {
			return;
		}
		for (int k = i; k < ile - 1; k++) {
			Konfiguracja.ustawTekst("profil." + k + ".nazwa", nazwa(k + 1));
			Konfiguracja.ustawTekst("profil." + k + ".dane", Konfiguracja.tekst("profil." + (k + 1) + ".dane", ""));
		}
		Konfiguracja.ustawLiczbe("profil.n", ile - 1);
		Konfiguracja.zapisz();
	}
}
