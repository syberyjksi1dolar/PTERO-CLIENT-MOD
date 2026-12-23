package com.example.pteroclient;

import java.util.ArrayDeque;
import java.util.Deque;

/** Dziennik walk z bieżącej sesji: kto Cię uderzył, kto Cię zabił, kogo Ty uderzyłeś i zabiłeś. */
public final class Historia {
	public enum Typ {
		UDERZYL_MNIE("Uderzył Cię"),
		ZABIL_MNIE("Zabił Cię"),
		UDERZYLEM("Uderzyłeś"),
		ZABILEM("Zabiłeś");

		public final String opis;

		Typ(String opis) {
			this.opis = opis;
		}
	}

	public record Wpis(Typ typ, String nick, float hp, long czas) {
		String tekst() {
			return typ.opis + ": " + nick + (hp > 0 ? String.format(" (-%.1f HP)", hp) : "") + ", " + temu(czas);
		}
	}

	private static final Deque<Wpis> WPISY = new ArrayDeque<>(); // najnowszy na początku
	private static final int MAX = 30;

	private Historia() {
	}

	public static void dodaj(Typ typ, String nick, float hp) {
		WPISY.addFirst(new Wpis(typ, nick, hp, System.currentTimeMillis()));
		while (WPISY.size() > MAX) {
			WPISY.removeLast();
		}
	}

	public static void wyczysc() {
		WPISY.clear();
	}

	public static String temu(long czas) {
		long s = Math.max(0, (System.currentTimeMillis() - czas) / 1000);
		if (s < 60) {
			return s + " s temu";
		}
		if (s < 3600) {
			return s / 60 + " min temu";
		}
		return s / 3600 + " h temu";
	}

	/** Ostatni wpis danego typu albo tekst "brak". */
	public static String ostatni(Typ typ) {
		for (Wpis w : WPISY) {
			if (w.typ() == typ) {
				return typ.opis + ": " + w.nick() + (w.hp() > 0 ? String.format(" (-%.1f HP)", w.hp()) : "") + ", " + temu(w.czas());
			}
		}
		return typ.opis + ": brak";
	}

	/** Krótko: "nick, 12 s temu" albo "brak". */
	public static String ostatniKrotko(Typ typ) {
		for (Wpis w : WPISY) {
			if (w.typ() == typ) {
				return w.nick() + ", " + temu(w.czas());
			}
		}
		return "brak";
	}

	public static java.util.List<String> ostatnie(int ile, int filtr) {
		java.util.List<String> l = new java.util.ArrayList<>();
		for (Wpis w : WPISY) {
			if (l.size() >= ile) {
				break;
			}
			boolean ok = filtr == 0 || (filtr == 1 && (w.typ() == Typ.ZABILEM || w.typ() == Typ.ZABIL_MNIE))
					|| (filtr == 2 && (w.typ() == Typ.UDERZYL_MNIE || w.typ() == Typ.UDERZYLEM));
			if (ok) {
				l.add(w.tekst());
			}
		}
		return l;
	}

	public static String eksport() {
		try {
			java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pteroclient_historia.txt");
			StringBuilder sb = new StringBuilder();
			for (Wpis w : WPISY) {
				sb.append(w.tekst()).append('\n');
			}
			java.nio.file.Files.writeString(f, sb.toString());
			return "Zapisano: config/pteroclient_historia.txt";
		} catch (java.io.IOException | RuntimeException e) {
			return "Błąd zapisu historii";
		}
	}

	/** Ostatnie zdarzenia (najnowsze pierwsze). */
	public static java.util.List<String> ostatnie(int ile) {
		java.util.List<String> l = new java.util.ArrayList<>();
		for (Wpis w : WPISY) {
			if (l.size() >= ile) {
				break;
			}
			l.add(w.tekst());
		}
		return l;
	}
}
