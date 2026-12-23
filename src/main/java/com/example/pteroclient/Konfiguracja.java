package com.example.pteroclient;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Zapis ustawień (plik config/pteroclient.properties): które moduły są włączone, pozycje elementów, ustawienia celownika. */
public final class Konfiguracja {
	private static final Properties P = new Properties();

	private Konfiguracja() {
	}

	private static Path plik() {
		return FabricLoader.getInstance().getConfigDir().resolve("pteroclient.properties");
	}

	public static void wczytaj() {
		Path f = plik();
		if (!Files.exists(f)) {
			return;
		}
		try (Reader r = Files.newBufferedReader(f)) {
			P.load(r);
			for (Modul m : Modul.values()) {
				m.ustaw(Boolean.parseBoolean(P.getProperty(m.name(), "false")));
			}
		} catch (IOException | RuntimeException e) {
			System.err.println("[PteroClientMod] Nie udało się wczytać konfiguracji: " + e);
		}
	}

	public static int liczba(String klucz, int domyslna) {
		try {
			return Integer.parseInt(P.getProperty(klucz, Integer.toString(domyslna)));
		} catch (NumberFormatException e) {
			return domyslna;
		}
	}

	public static String tekst(String klucz, String domyslny) {
		return P.getProperty(klucz, domyslny);
	}

	public static void ustawTekst(String klucz, String wartosc) {
		P.setProperty(klucz, wartosc);
	}

	private static boolean wykluczony(String klucz) {
		return klucz.startsWith("profil") || klucz.startsWith("zestaw") || klucz.startsWith("skrot") || klucz.startsWith("dzien") || klucz.startsWith("wp.") || klucz.startsWith("mapa.") || klucz.startsWith("tnt.");
	}

	/** Zapis całej konfiguracji (poza profilami, zestawami motywów i skrótami) jako jeden tekst. */
	public static String migawka() {
		zapisz();
		StringBuilder sb = new StringBuilder();
		for (String klucz : new java.util.TreeSet<>(P.stringPropertyNames())) {
			if (!wykluczony(klucz)) {
				sb.append(klucz).append('~').append(P.getProperty(klucz)).append('|');
			}
		}
		return sb.toString();
	}

	/** Przywraca konfigurację z migawki (pozycje, moduły, wygląd...); profile i skróty zostają bez zmian. */
	public static void przywroc(String dane) {
		for (String klucz : new java.util.ArrayList<>(P.stringPropertyNames())) {
			if (!wykluczony(klucz)) {
				P.remove(klucz);
			}
		}
		for (String para : dane.split("\\|")) {
			int i = para.indexOf('~');
			if (i > 0) {
				P.setProperty(para.substring(0, i), para.substring(i + 1));
			}
		}
		for (Modul mod : Modul.values()) {
			mod.ustaw(Boolean.parseBoolean(P.getProperty(mod.name(), "false")));
		}
		zapisz();
	}

	public static boolean ma(String klucz) {
		return P.containsKey(klucz);
	}

	public static void ustawLiczbe(String klucz, int wartosc) {
		P.setProperty(klucz, Integer.toString(wartosc));
	}

	public static void usun(String klucz) {
		P.remove(klucz);
	}

	public static void zapisz() {
		for (Modul m : Modul.values()) {
			P.setProperty(m.name(), Boolean.toString(m.wlaczony()));
		}
		try (Writer w = Files.newBufferedWriter(plik())) {
			P.store(w, "PteroClient mod");
		} catch (IOException e) {
			System.err.println("[PteroClientMod] Nie udało się zapisać konfiguracji: " + e);
		}
	}
}
