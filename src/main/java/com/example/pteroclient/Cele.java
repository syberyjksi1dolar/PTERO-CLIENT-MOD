package com.example.pteroclient;

import java.util.ArrayList;
import java.util.List;

/** Własne cele sesji (np. "zabij 10 graczy") z postępem; ich lista znika po zamknięciu gry. */
public final class Cele {
	public enum Typ {
		ZABOJSTWA("Zabójstwa"),
		TRAFIENIA("Trafienia"),
		BLOKI("Przebyte bloki"),
		COMBO("Combo"),
		BEZ_SMIERCI("Minuty bez śmierci");

		public final String nazwa;

		Typ(String nazwa) {
			this.nazwa = nazwa;
		}
	}

	public static final class Cel {
		final Typ typ;
		final int docelowa;
		final long baza;
		long maxCombo;
		boolean zrobiony;

		Cel(Typ typ, int docelowa, long baza) {
			this.typ = typ;
			this.docelowa = docelowa;
			this.baza = baza;
		}

		public long postep() {
			long v = switch (typ) {
				case ZABOJSTWA -> PvpExtra.zabojstwa() - baza;
				case TRAFIENIA -> PvpExtra.trafienia() - baza;
				case BLOKI -> PvpExtra.dystans() - baza;
				case COMBO -> maxCombo;
				case BEZ_SMIERCI -> Dodatki2.minutyBezSmierci(baza);
			};
			return Math.max(0, Math.min(docelowa, v));
		}

		public String opis() {
			int dl = 10;
			int pelne = (int) (postep() * dl / Math.max(1, docelowa));
			return typ.nazwa + " " + postep() + "/" + docelowa + " [" + "#".repeat(pelne) + "-".repeat(dl - pelne) + "]" + (zrobiony ? " OK" : "");
		}
	}

	public static final int[] WARTOSCI = { 1, 5, 10, 25, 50, 100 };
	private static final List<Cel> CELE = new ArrayList<>();
	public static Typ wybranyTyp = Typ.ZABOJSTWA;
	public static int wybranaWartosc = 10;

	private Cele() {
	}

	public static List<Cel> lista() {
		return CELE;
	}

	public static void nastepnyTyp() {
		Typ[] t = Typ.values();
		wybranyTyp = t[(wybranyTyp.ordinal() + 1) % t.length];
	}

	public static void nastepnaWartosc() {
		int i = 0;
		for (int k = 0; k < WARTOSCI.length; k++) {
			if (WARTOSCI[k] == wybranaWartosc) {
				i = k;
			}
		}
		wybranaWartosc = WARTOSCI[(i + 1) % WARTOSCI.length];
	}

	public static void dodaj() {
		if (CELE.size() >= 8) {
			return;
		}
		long baza = switch (wybranyTyp) {
			case ZABOJSTWA -> PvpExtra.zabojstwa();
			case TRAFIENIA -> PvpExtra.trafienia();
			case BLOKI -> PvpExtra.dystans();
			case COMBO -> 0;
			case BEZ_SMIERCI -> System.currentTimeMillis();
		};
		CELE.add(new Cel(wybranyTyp, wybranaWartosc, baza));
	}

	public static void usun(int i) {
		if (i >= 0 && i < CELE.size()) {
			CELE.remove(i);
		}
	}

	public static void tick() {
		for (Cel c : CELE) {
			if (c.typ == Typ.COMBO) {
				c.maxCombo = Math.max(c.maxCombo, PvpExtra.combo());
			}
			if (!c.zrobiony && c.postep() >= c.docelowa) {
				c.zrobiony = true;
				Dzwieki.zagraj(Dzwieki.Zdarzenie.CEL_UKONCZONY);
				Powiadomienia.dodaj(Powiadomienia.Typ.CEL, "Cel ukończony: " + c.typ.nazwa + " " + c.docelowa, 0xFF55FF55);
			}
		}
	}
}
