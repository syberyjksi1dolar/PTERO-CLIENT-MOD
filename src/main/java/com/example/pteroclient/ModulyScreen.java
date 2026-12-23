package com.example.pteroclient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** GUI z zakładkami (PvP, Celownik, Pomocniki, Niebo): kliknij przycisk, aby włączyć lub wyłączyć moduł. */
public class ModulyScreen extends Screen {
	private static String ostatniaNazwa = "Mój zestaw";
	private static String ostatniKod = "";
	private static String ostatniNickSkina = "777gera";
	private static String ostatniKodUkladu = "";
	private static String wpNazwa = "";
	private static String wpX = "";
	private static String wpY = "";
	private static String wpZ = "";
	private static int wpKolor;
	private static int wpEdytowany = -1;
	private static String wpStatus = "";
	private static String ostatniKodProfilu = "";
	private static String ostatniaNazwaProfilu = "Mój profil";
	private static Modul.Zakladka aktualna = Modul.Zakladka.PVP; // pamięta ostatnio otwartą zakładkę

	public static long otwarto;

	@Override
	public void removed() {
		Dodatki2.zamkniecie = System.currentTimeMillis();
		super.removed();
	}

	public ModulyScreen() {
		super(Component.literal("PteroClient mod"));
		otwarto = System.currentTimeMillis();
	}

	private static Component etykieta(Modul m) {
		return Component.literal(m.nazwa + ": " + (m.wlaczony() ? "WŁĄCZONY" : "wyłączony"));
	}

	private record Opcja(Supplier<String> etykieta, Runnable akcja) {
	}

	public static Modul.Zakladka aktualnaZakladka() {
		return aktualna;
	}

	/** Odbudowuje widżety (np. po przechwyceniu klawisza skrótu). */
	public void odswiez() {
		this.rebuildWidgets();
	}

	private static String wl(boolean v) {
		return v ? "WŁ" : "wył";
	}

	private static List<Opcja> opcjeZakladki(Modul.Zakladka z) {
		List<Opcja> o = new ArrayList<>();
		if (z == Modul.Zakladka.POWIADOMIENIA) {
			for (Powiadomienia.Typ t : Powiadomienia.Typ.values()) {
				o.add(new Opcja(() -> t.nazwa + ": " + wl(t.wlaczony()), t::przelacz));
			}
			o.add(new Opcja(() -> "Czas wyświetlania: " + Powiadomienia.czas() + " s", () -> Powiadomienia.nastepna(Powiadomienia.CZASY, "pow.czas", 3)));
			o.add(new Opcja(() -> "Pozycja: " + Powiadomienia.POZYCJE[Powiadomienia.pozycja()], Powiadomienia::nastepnaPozycja));
			o.add(new Opcja(() -> "Przezroczystość: " + Powiadomienia.przezroczystosc() + "%", () -> Powiadomienia.nastepna(Powiadomienia.PRZEZROCZYSTOSC, "pow.przezr", 100)));
			o.add(new Opcja(() -> "Wielkość: " + Powiadomienia.rozmiar() + "%", () -> Powiadomienia.nastepna(Powiadomienia.ROZMIARY, "pow.rozmiar", 100)));
			o.add(new Opcja(() -> "Dźwięk powiadomień: " + Powiadomienia.DZWIEKI[Powiadomienia.dzwiek()], Powiadomienia::nastepnyDzwiek));
			o.add(new Opcja(() -> "Próg niskiego HP: " + Powiadomienia.progHp() + " serc", () -> Powiadomienia.nastepna(Powiadomienia.PROGI_HP, "pow.prog_hp", 5)));
			o.add(new Opcja(() -> "Próg trwałości zbroi: " + Powiadomienia.progZbroi() + "%", () -> Powiadomienia.nastepna(Powiadomienia.PROGI_ZBROI, "pow.prog_zbroi", 25)));
		} else if (z == Modul.Zakladka.STATYSTYKI) {
			int zab = PvpExtra.zabojstwa();
			int sm = PvpExtra.smierci();
			long sek = (System.currentTimeMillis() - PteroClientModClient.START) / 1000;
			o.add(new Opcja(() -> "Zabójstwa: " + zab, null));
			o.add(new Opcja(() -> "Śmierci: " + sm, null));
			o.add(new Opcja(() -> "K/D: " + (sm == 0 ? String.format("%.2f", (double) zab) : String.format("%.2f", zab / (double) sm)), null));
			o.add(new Opcja(() -> "Najdłuższe combo: " + PvpExtra.maxCombo(), null));
			o.add(new Opcja(() -> "Celność: " + PvpExtra.celnosc(), null));
			o.add(new Opcja(() -> String.format("Czas gry: %d:%02d:%02d", sek / 3600, (sek / 60) % 60, sek % 60), null));
			o.add(new Opcja(() -> "Przebyte bloki: " + PvpExtra.dystans(), null));
			o.add(new Opcja(() -> "Zabójstwa / godzinę: " + Dodatki.zabNaGodzine(), null));
			o.add(new Opcja(() -> "Aktualna seria: " + Dodatki.seria() + " (najdłuższa " + Dodatki.maxSeria() + ")", null));
			o.add(new Opcja(() -> "Rekord serii (zawsze): " + Konfiguracja.liczba("dzien.rekord.seria", 0), null));
			o.add(new Opcja(() -> "Rekord combo (zawsze): " + Konfiguracja.liczba("dzien.rekord.combo", 0), null));
			o.add(new Opcja(() -> Dodatki2.status.isEmpty() ? "Eksportuj statystyki do pliku .txt" : Dodatki2.status, Dodatki2::eksportStatystyk));
			o.add(new Opcja(() -> "Zeruj statystyki", PvpExtra::zerujStatystyki));
		} else if (z == Modul.Zakladka.HISTORIA) {
			for (Historia.Typ t : Historia.Typ.values()) {
				String linia = Historia.ostatni(t);
				o.add(new Opcja(() -> linia, null));
			}
			o.add(new Opcja(() -> "Ostatnia śmierć (XYZ): " + PvpExtra.miejsceSmierci(), null));
			o.add(new Opcja(() -> "Filtr zdarzeń: " + Dodatki2.FILTRY[Dodatki2.filtrHist], () -> Dodatki2.filtrHist = (Dodatki2.filtrHist + 1) % Dodatki2.FILTRY.length));
			o.add(new Opcja(() -> "--- Ostatnie zdarzenia ---", null));
			for (String linia : Historia.ostatnie(6, Dodatki2.filtrHist)) {
				o.add(new Opcja(() -> linia, null));
			}
			o.add(new Opcja(() -> "Najczęściej zabijany: " + Dodatki.najczesciejZabijany(), null));
			o.add(new Opcja(() -> "Najczęściej zabijający Cię: " + Dodatki.najczesciejZabijajacy(), null));
			o.add(new Opcja(() -> Dodatki2.statusHist.isEmpty() ? "Eksportuj historię do pliku .txt" : Dodatki2.statusHist, () -> Dodatki2.statusHist = Historia.eksport()));
			o.add(new Opcja(() -> "Wyczyść historię", Historia::wyczysc));
		} else if (z == Modul.Zakladka.DZWIEKI) {
			o.add(new Opcja(() -> "Dźwięk combo (wyższy z każdym trafieniem): " + wl(Dzwieki.comboWlaczone()), Dzwieki::przelaczCombo));
			o.add(new Opcja(() -> "Dźwięk serii zabójstw (coraz wyższy): " + wl(Dzwieki.serieWlaczone()), Dzwieki::przelaczSerie));
			for (Dzwieki.Zdarzenie d : Dzwieki.Zdarzenie.values()) {
				o.add(new Opcja(() -> d.nazwa + ": " + Dzwieki.NAZWY[Dzwieki.typ(d)], () -> Dzwieki.nastepnyTyp(d)));
				o.add(new Opcja(() -> "Głośność (" + d.nazwa.toLowerCase() + "): " + Dzwieki.glosnosc(d) + "%", () -> Dzwieki.nastepnaGlosnosc(d)));
			}
			for (Powiadomienia.Typ pt : Powiadomienia.Typ.values()) {
				o.add(new Opcja(() -> "Dźwięk: " + pt.nazwa + ": " + Powiadomienia.dzwiekTypu(pt), () -> Powiadomienia.nastepnyDzwiekTypu(pt)));
			}
		} else if (z == Modul.Zakladka.WYGLAD) {
			o.add(new Opcja(() -> "Zestaw motywu: " + (Konfiguracja.ma("wyglad.zestaw") ? Wyglad.ZESTAWY_NAZWY[Wyglad.zestaw()] : "(kliknij)"), Wyglad::nastepnyZestaw));
			o.add(new Opcja(() -> "Kolor motywu: " + Wyglad.MOTYWY_NAZWY[Wyglad.motyw()], Wyglad::nastepnyMotyw));
			o.add(new Opcja(() -> "Kolor akcentów: " + Wyglad.AKCENTY_NAZWY[Wyglad.akcentIdx()], Wyglad::nastepnyAkcent));
			o.add(new Opcja(() -> "Przezroczystość paneli: " + Wyglad.przezroczystosc() + "%", Wyglad::nastepnaPrzezroczystosc));
			o.add(new Opcja(() -> "Zaokrąglenie paneli: " + Wyglad.zaokraglenie() + " px", Wyglad::nastepneZaokraglenie));
			o.add(new Opcja(() -> "Tęczowy akcent: " + wl(Wyglad.teczowy()), Wyglad::przelaczTeczowy));
			o.add(new Opcja(() -> "Obramowanie paneli: " + (Wyglad.ramka() == 0 ? "wył" : Wyglad.ramka() + " px"), Wyglad::nastepnaRamka));
			o.add(new Opcja(() -> "Kolor tekstu listy HUD: " + Dodatki.TEKST_NAZWY[Dodatki.tekstIdx()], Dodatki::nastepnyTekst));
			o.add(new Opcja(() -> "Rozmiar tekstu listy HUD: " + Dodatki2.ROZMIARY_TEKSTU[Dodatki2.rozmiarTekstuIdx()], Dodatki2::nastepnyRozmiarTekstu));
			o.add(new Opcja(() -> "Cień tekstu listy HUD: " + wl(Dodatki2.cien()), Dodatki2::przelaczCien));
		}
		return o;
	}

	private static String nazwaKoloruBloku() {
		int k = CelownikHud.kolorBlok();
		return k == 6 ? CelownikHud.JAK_ZWYKLY : CelownikHud.KOLORY_NAZWY[k];
	}

	@Override
	protected void init() {
		Modul.Zakladka[] zakladki = Modul.Zakladka.values();
		int szerZ = 78;
		int odstep = 4;
		int naWiersz = Math.max(1, (this.width - 16) / (szerZ + odstep));
		int wiersze = (zakladki.length + naWiersz - 1) / naWiersz;
		int yZ = Math.max(4, this.height / 6 - 26);
		for (int i = 0; i < zakladki.length; i++) {
			Modul.Zakladka z = zakladki[i];
			int wiersz = i / naWiersz;
			int wWierszu = Math.min(naWiersz, zakladki.length - wiersz * naWiersz);
			int xZ = this.width / 2 - (wWierszu * (szerZ + odstep) - odstep) / 2;
			String nazwa = z == aktualna ? "> " + z.nazwa + " <" : z.nazwa;
			this.addRenderableWidget(Button.builder(Component.literal(nazwa), b -> {
				aktualna = z;
				przesuniecie = 0;
				this.rebuildWidgets();
			}).bounds(xZ + (i % naWiersz) * (szerZ + odstep), yZ + wiersz * 24, szerZ, 20).build());
		}
		int w = 220;
		int h = 20;
		int x = this.width / 2 - w / 2;
		int y = yZ + wiersze * 24 + 2;
		boolean cokolwiek = false;
		for (Modul m : Modul.values()) {
			if (m.zakladka != aktualna) {
				continue;
			}
			cokolwiek = true;
			this.addRenderableWidget(Button.builder(etykieta(m), b -> {
				m.przelacz();
				b.setMessage(etykieta(m));
			}).bounds(x, y, w, h).build());
			y += h + 4;
		}
		if (aktualna == Modul.Zakladka.PVP) {
			this.addRenderableWidget(Button.builder(Component.literal("Ruch miecza: " + RuchMiecza.NAZWY[RuchMiecza.tryb()]), b -> {
				RuchMiecza.nastepny();
				b.setMessage(Component.literal("Ruch miecza: " + RuchMiecza.NAZWY[RuchMiecza.tryb()]));
			}).bounds(x, y, w, h).build());
			y += h + 4;
		}
		if (aktualna == Modul.Zakladka.CELOWNIK) {
			cokolwiek = true;
			this.addRenderableWidget(Button.builder(Component.literal("Kolor celownika: " + CelownikHud.KOLORY_NAZWY[CelownikHud.kolorIdx()]), b -> {
				CelownikHud.nastepnyKolor();
				b.setMessage(Component.literal("Kolor celownika: " + CelownikHud.KOLORY_NAZWY[CelownikHud.kolorIdx()]));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Rozmiar celownika: " + CelownikHud.rozmiar()), b -> {
				CelownikHud.nastepnyRozmiar();
				b.setMessage(Component.literal("Rozmiar celownika: " + CelownikHud.rozmiar()));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Grubość celownika: " + CelownikHud.grubosc()), b -> {
				CelownikHud.nastepnaGrubosc();
				b.setMessage(Component.literal("Grubość celownika: " + CelownikHud.grubosc()));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Kolor na bycie/graczu: " + CelownikHud.KOLORY_NAZWY[CelownikHud.kolorCel()]), b -> {
				CelownikHud.nastepnyKolorCel();
				b.setMessage(Component.literal("Kolor na bycie/graczu: " + CelownikHud.KOLORY_NAZWY[CelownikHud.kolorCel()]));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Kolor na bloku: " + nazwaKoloruBloku()), b -> {
				CelownikHud.nastepnyKolorBlok();
				b.setMessage(Component.literal("Kolor na bloku: " + nazwaKoloruBloku()));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Styl celownika: " + CelownikHud.STYLE_NAZWY[CelownikHud.styl()]), b -> {
				CelownikHud.nastepnyStyl();
				b.setMessage(Component.literal("Styl celownika: " + CelownikHud.STYLE_NAZWY[CelownikHud.styl()]));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Własny obraz (PNG): wybierz plik z dysku..."), b -> CelownikHud.wybierzObraz())
					.bounds(x, y, w, h).build());
			y += h + 4;
			Button statusObr = Button.builder(Component.literal(CelownikHud.statusObrazu.isEmpty() ? "Tło obrazu wycina się automatycznie" : CelownikHud.statusObrazu), b -> {
			}).bounds(x, y, w, h).build();
			statusObr.active = false;
			this.addRenderableWidget(statusObr);
			y += h + 4;
		}
		if (aktualna == Modul.Zakladka.PRZESUWANIE) {
			cokolwiek = true;
			this.addRenderableWidget(Button.builder(Component.literal("Edytor pozycji (przeciągnij elementy)"), b -> this.minecraft.setScreen(new PrzesuwanieScreen()))
					.bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Resetuj pozycje"), b -> Pozycje.resetuj())
					.bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Przyciąganie do siatki i krawędzi: " + wl(Pozycje.przyciaganie())), b -> {
				Pozycje.przelaczPrzyciaganie();
				b.setMessage(Component.literal("Przyciąganie do siatki i krawędzi: " + wl(Pozycje.przyciaganie())));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Szablon układu: " + Pozycje.SZABLONY[Pozycje.szablonIdx]), b -> {
				Pozycje.szablonIdx = (Pozycje.szablonIdx + 1) % Pozycje.SZABLONY.length;
				b.setMessage(Component.literal("Szablon układu: " + Pozycje.SZABLONY[Pozycje.szablonIdx]));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Załaduj wybrany szablon"), b -> {
				if (Pozycje.szablonIdx != 3 || Pozycje.maWlasny()) {
					Pozycje.zaladujSzablon(Pozycje.szablonIdx);
				}
			}).bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Zapisz bieżący układ jako Własny"), b -> Pozycje.zapiszWlasny())
					.bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal(Pozycje.wszystkieZablokowane() ? "Odblokuj wszystkie elementy" : "Zablokuj wszystkie elementy"), b -> {
				Pozycje.ustawBlokady(!Pozycje.wszystkieZablokowane());
				b.setMessage(Component.literal(Pozycje.wszystkieZablokowane() ? "Odblokuj wszystkie elementy" : "Zablokuj wszystkie elementy"));
			}).bounds(x, y, w, h).build());
			y += h + 4;
			String[] wyr = { "Do lewej", "Do środka", "Do prawej" };
			for (int i = 0; i < 3; i++) {
				final int tr = i;
				this.addRenderableWidget(Button.builder(Component.literal(wyr[i]), b -> Pozycje.wyrownaj(this.minecraft, tr))
						.bounds(x + i * 74, y, 72, h).build());
			}
			y += h + 4;
			net.minecraft.client.gui.components.EditBox kodU = new net.minecraft.client.gui.components.EditBox(this.font, this.width / 2 - 202, y, 280, h, Component.literal("Kod układu"));
			kodU.setMaxLength(1000);
			kodU.setValue(ostatniKodUkladu);
			kodU.setResponder(t -> ostatniKodUkladu = t);
			this.addRenderableWidget(kodU);
			this.addRenderableWidget(Button.builder(Component.literal("Eksport"), b -> {
				ostatniKodUkladu = Pozycje.eksportUkladu();
				this.rebuildWidgets();
			}).bounds(this.width / 2 + 82, y, 58, h).build());
			this.addRenderableWidget(Button.builder(Component.literal("Import"), b -> {
				ostatniKodUkladu = Pozycje.importujUklad(kodU.getValue()) ? "" : "Nieprawidłowy kod";
				this.rebuildWidgets();
			}).bounds(this.width / 2 + 144, y, 58, h).build());
			y += h + 4;
		}
		if (aktualna == Modul.Zakladka.SWIAT) {
			cokolwiek = true;
			int lx = this.width / 2 - 202;
			this.addRenderableWidget(Button.builder(Component.literal("Kolor strzałki minimapy: " + Swiat.KOLORY_NAZWY[Swiat.kolorStrzalki()]), b -> {
				Swiat.nastepnyKolorStrzalki();
				b.setMessage(Component.literal("Kolor strzałki minimapy: " + Swiat.KOLORY_NAZWY[Swiat.kolorStrzalki()]));
			}).bounds(lx, y, 404, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Scoreboard serwera: " + (Swiat.scoreboardUkryty() ? "ukryty" : "pokazany")), b -> {
				Swiat.przelaczScoreboard();
				b.setMessage(Component.literal("Scoreboard serwera: " + (Swiat.scoreboardUkryty() ? "ukryty" : "pokazany")));
			}).bounds(lx, y, 404, h).build());
			y += h + 4;
			Button etykTnt = Button.builder(Component.literal("Nazwa timera TNT (np. Bomba atomowa):"), b -> {
			}).bounds(lx, y, 200, h).build();
			etykTnt.active = false;
			this.addRenderableWidget(etykTnt);
			net.minecraft.client.gui.components.EditBox poleTnt = new net.minecraft.client.gui.components.EditBox(this.font, lx + 204, y, 200, h, Component.literal("Nazwa TNT"));
			poleTnt.setMaxLength(24);
			poleTnt.setValue(Swiat.nazwaTnt());
			poleTnt.setResponder(Swiat::ustawNazweTnt);
			this.addRenderableWidget(poleTnt);
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Klawisz zoomu: " + (Skroty.przechwyt == -30 ? "naciśnij klawisz..." : Skroty.nazwaKlawisza(Swiat.klawiszZoomu()))), b -> {
				Skroty.przechwyt = Skroty.przechwyt == -30 ? -2 : -30;
				this.rebuildWidgets();
			}).bounds(lx, y, 404, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Poziom zoomu: " + String.format("%.1f", Swiat.poziomZoomu()) + "x"), b -> {
				Swiat.nastepnyPoziomZoomu();
				b.setMessage(Component.literal("Poziom zoomu: " + String.format("%.1f", Swiat.poziomZoomu()) + "x"));
			}).bounds(lx, y, 404, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Klawisz FreeLook: " + (Skroty.przechwyt == -31 ? "naciśnij klawisz..." : Skroty.nazwaKlawisza(FreeLook.klawisz()))), b -> {
				Skroty.przechwyt = Skroty.przechwyt == -31 ? -2 : -31;
				this.rebuildWidgets();
			}).bounds(lx, y, 404, h).build());
			y += h + 4;
			Button statusFl = Button.builder(Component.literal(FreeLook.status()), b -> {
			}).bounds(lx, y, 404, h).build();
			statusFl.active = false;
			this.addRenderableWidget(statusFl);
			y += h + 4;
			Button infoSw = Button.builder(Component.literal("Pozycja i rozmiar minimapy/scoreboardu: Przesuwanie. Kółko myszy zmienia zoom."), b -> {
			}).bounds(lx, y, 404, h).build();
			infoSw.active = false;
			this.addRenderableWidget(infoSw);
			y += h + 4;
		}
		if (aktualna == Modul.Zakladka.ZNACZNIKI) {
			cokolwiek = true;
			int lx = this.width / 2 - 202;
			net.minecraft.client.gui.components.EditBox pN = new net.minecraft.client.gui.components.EditBox(this.font, lx, y, 130, h, Component.literal("Nazwa"));
			pN.setMaxLength(20);
			pN.setValue(wpNazwa);
			pN.setResponder(t -> wpNazwa = t);
			this.addRenderableWidget(pN);
			net.minecraft.client.gui.components.EditBox pX = new net.minecraft.client.gui.components.EditBox(this.font, lx + 134, y, 88, h, Component.literal("X"));
			pX.setMaxLength(9);
			pX.setValue(wpX);
			pX.setResponder(t -> wpX = t);
			this.addRenderableWidget(pX);
			net.minecraft.client.gui.components.EditBox pY = new net.minecraft.client.gui.components.EditBox(this.font, lx + 226, y, 88, h, Component.literal("Y"));
			pY.setMaxLength(9);
			pY.setValue(wpY);
			pY.setResponder(t -> wpY = t);
			this.addRenderableWidget(pY);
			net.minecraft.client.gui.components.EditBox pZ = new net.minecraft.client.gui.components.EditBox(this.font, lx + 318, y, 86, h, Component.literal("Z"));
			pZ.setMaxLength(9);
			pZ.setValue(wpZ);
			pZ.setResponder(t -> wpZ = t);
			this.addRenderableWidget(pZ);
			y += h + 4;
			Button podp = Button.builder(Component.literal("Wpisz: Nazwa, X, Y, Z (liczby całkowite)"), b -> {
			}).bounds(lx, y, 404, h).build();
			podp.active = false;
			this.addRenderableWidget(podp);
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Kolor: " + Swiat.KOLORY_NAZWY[wpKolor]), b -> {
				wpKolor = (wpKolor + 1) % Swiat.KOLORY.length;
				b.setMessage(Component.literal("Kolor: " + Swiat.KOLORY_NAZWY[wpKolor]));
			}).bounds(lx, y, 130, h).build());
			this.addRenderableWidget(Button.builder(Component.literal("Moja pozycja"), b -> {
				if (this.minecraft.player != null) {
					wpX = Integer.toString((int) Math.floor(this.minecraft.player.getX()));
					wpY = Integer.toString((int) Math.floor(this.minecraft.player.getY()));
					wpZ = Integer.toString((int) Math.floor(this.minecraft.player.getZ()));
					this.rebuildWidgets();
				}
			}).bounds(lx + 134, y, 130, h).build());
			this.addRenderableWidget(Button.builder(Component.literal(wpEdytowany >= 0 ? "Zapisz zmiany" : "Dodaj znacznik"), b -> {
				try {
					int wx = Integer.parseInt(wpX.trim());
					int wy = Integer.parseInt(wpY.trim());
					int wz = Integer.parseInt(wpZ.trim());
					if (Swiat.zapiszZnacznik(wpEdytowany, wpNazwa, wx, wy, wz, wpKolor)) {
						wpStatus = wpEdytowany >= 0 ? "Zapisano zmiany" : "Dodano znacznik";
						wpEdytowany = -1;
						wpNazwa = "";
						wpX = "";
						wpY = "";
						wpZ = "";
					} else {
						wpStatus = "Limit znaczników: " + Swiat.MAX_ZNACZNIKOW;
					}
				} catch (NumberFormatException e) {
					wpStatus = "X, Y i Z muszą być liczbami całkowitymi";
				}
				this.rebuildWidgets();
			}).bounds(lx + 268, y, 136, h).build());
			y += h + 4;
			this.addRenderableWidget(new SuwakY(lx, y, 404, h));
			y += h + 4;
			if (!wpStatus.isEmpty()) {
				Button st = Button.builder(Component.literal(wpStatus), b -> {
				}).bounds(lx, y, 404, h).build();
				st.active = false;
				this.addRenderableWidget(st);
				y += h + 4;
			}
			for (int i = 0; i < Swiat.liczbaZnacznikow(); i++) {
				final int idx = i;
				Button opisZ = Button.builder(Component.literal(Swiat.zNazwa(idx) + "  " + Swiat.zX(idx) + " " + Swiat.zY(idx) + " " + Swiat.zZ(idx)), b -> {
				}).bounds(lx, y, 230, h).build();
				opisZ.active = false;
				this.addRenderableWidget(opisZ);
				this.addRenderableWidget(Button.builder(Component.literal(Swiat.KOLORY_NAZWY[Swiat.zKolor(idx)]), b -> {
					Swiat.nastepnyKolorZnacznika(idx);
					this.rebuildWidgets();
				}).bounds(lx + 234, y, 90, h).build());
				this.addRenderableWidget(Button.builder(Component.literal("Edytuj"), b -> {
					wpEdytowany = idx;
					wpNazwa = Swiat.zNazwa(idx);
					wpX = Integer.toString(Swiat.zX(idx));
					wpY = Integer.toString(Swiat.zY(idx));
					wpZ = Integer.toString(Swiat.zZ(idx));
					wpKolor = Swiat.zKolor(idx);
					this.rebuildWidgets();
				}).bounds(lx + 328, y, 44, h).build());
				this.addRenderableWidget(Button.builder(Component.literal("X"), b -> {
					Swiat.usunZnacznik(idx);
					wpEdytowany = -1;
					this.rebuildWidgets();
				}).bounds(lx + 376, y, 28, h).build());
				y += h + 4;
			}
		}
		List<Opcja> opcje = opcjeZakladki(aktualna);
		if (!opcje.isEmpty()) {
			cokolwiek = true;
			boolean jednaKolumna = aktualna == Modul.Zakladka.HISTORIA; // długie napisy: jedna szeroka kolumna
			int w2 = jednaKolumna ? 404 : 200;
			for (int i = 0; i < opcje.size(); i++) {
				Opcja op = opcje.get(i);
				int bx = jednaKolumna ? this.width / 2 - w2 / 2 : this.width / 2 + (i % 2 == 0 ? -w2 - 2 : 2);
				int by = jednaKolumna ? y + i * (h + 4) : y + (i / 2) * (h + 4);
				Button przycisk = Button.builder(Component.literal(op.etykieta().get()), b -> {
					if (op.akcja() == null) {
						return;
					}
					op.akcja().run();
					b.setMessage(Component.literal(op.etykieta().get()));
					if (aktualna == Modul.Zakladka.WYGLAD || aktualna == Modul.Zakladka.STATYSTYKI || aktualna == Modul.Zakladka.HISTORIA) {
						this.rebuildWidgets(); // suwaki RGB i statystyki muszą pokazać nowe wartości
					}
				}).bounds(bx, by, w2, h).build();
				przycisk.active = op.akcja() != null;
				this.addRenderableWidget(przycisk);
			}
			y += (jednaKolumna ? opcje.size() : (opcje.size() + 1) / 2) * (h + 4);
			if (aktualna == Modul.Zakladka.WYGLAD) {
				String[] skl = { "Akcent R", "Akcent G", "Akcent B" };
				for (int i = 0; i < 3; i++) {
					this.addRenderableWidget(new SuwakRgb(this.width / 2 - 202, y, 404, h, skl[i], i, false));
					y += h + 4;
				}
				String[] skt = { "Tło paneli R", "Tło paneli G", "Tło paneli B" };
				for (int i = 0; i < 3; i++) {
					this.addRenderableWidget(new SuwakRgb(this.width / 2 - 202, y, 404, h, skt[i], i, true));
					y += h + 4;
				}
				// Własne zestawy motywów: wpisz nazwę i zapisz; zapisane zestawy wczytujesz kliknięciem, X usuwa.
				net.minecraft.client.gui.components.EditBox pole = new net.minecraft.client.gui.components.EditBox(this.font, this.width / 2 - 202, y, 280, h, Component.literal("Nazwa zestawu"));
				pole.setMaxLength(16);
				pole.setValue(ostatniaNazwa);
				pole.setResponder(t -> ostatniaNazwa = t);
				this.addRenderableWidget(pole);
				this.addRenderableWidget(Button.builder(Component.literal("Zapisz zestaw"), b -> {
					Wyglad.zapiszZestaw(pole.getValue());
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 82, y, 120, h).build());
				y += h + 4;
				int zapisane = Wyglad.liczbaZestawow();
				for (int i = 0; i < zapisane; i++) {
					final int idx = i;
					int bx = this.width / 2 + (i % 2 == 0 ? -202 : 2);
					int by = y + (i / 2) * (h + 4);
					this.addRenderableWidget(Button.builder(Component.literal("Wczytaj: " + Wyglad.nazwaZestawu(idx)), b -> {
						Wyglad.wczytajZestaw(idx);
						this.rebuildWidgets();
					}).bounds(bx, by, 160, h).build());
					this.addRenderableWidget(Button.builder(Component.literal("X"), b -> {
						Wyglad.usunZestaw(idx);
						this.rebuildWidgets();
					}).bounds(bx + 164, by, 36, h).build());
				}
				y += ((zapisane + 1) / 2) * (h + 4);
				// Eksport/import motywu jako tekst (skopiuj z pola albo wklej cudzy kod i kliknij Importuj).
				net.minecraft.client.gui.components.EditBox kod = new net.minecraft.client.gui.components.EditBox(this.font, this.width / 2 - 202, y, 280, h, Component.literal("Kod motywu"));
				kod.setMaxLength(120);
				kod.setValue(ostatniKod);
				kod.setResponder(t -> ostatniKod = t);
				this.addRenderableWidget(kod);
				this.addRenderableWidget(Button.builder(Component.literal("Eksport"), b -> {
					ostatniKod = Wyglad.eksport();
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 82, y, 58, h).build());
				this.addRenderableWidget(Button.builder(Component.literal("Import"), b -> {
					if (Wyglad.importuj(kod.getValue())) {
						ostatniKod = "";
					} else {
						ostatniKod = "Nieprawidłowy kod";
					}
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 144, y, 58, h).build());
				y += h + 4;
				Button info = Button.builder(Component.literal("Czcionka i animacje menu: wkrótce"), b -> {
				}).bounds(this.width / 2 - 202, y, 404, h).build();
				info.active = false;
				this.addRenderableWidget(info);
				y += h + 4;
			}
		}
		if (aktualna == Modul.Zakladka.PROFILE) {
			cokolwiek = true;
			net.minecraft.client.gui.components.EditBox poleP = new net.minecraft.client.gui.components.EditBox(this.font, this.width / 2 - 202, y, 280, h, Component.literal("Nazwa profilu"));
			poleP.setMaxLength(16);
			poleP.setValue(ostatniaNazwaProfilu);
			poleP.setResponder(t -> ostatniaNazwaProfilu = t);
			this.addRenderableWidget(poleP);
			this.addRenderableWidget(Button.builder(Component.literal("Zapisz profil"), b -> {
				Profile.zapisz(poleP.getValue());
				this.rebuildWidgets();
			}).bounds(this.width / 2 + 82, y, 120, h).build());
			y += h + 4;
			int ilep = Profile.liczba();
			for (int i = 0; i < ilep; i++) {
				final int idx = i;
				int bx = this.width / 2 + (i % 2 == 0 ? -202 : 2);
				int by = y + (i / 2) * (h + 4);
				this.addRenderableWidget(Button.builder(Component.literal("Wczytaj: " + Profile.nazwa(idx)), b -> {
					Profile.wczytaj(idx);
					this.rebuildWidgets();
				}).bounds(bx, by, 92, h).build());
				this.addRenderableWidget(Button.builder(Component.literal("K"), b -> {
					Profile.duplikuj(idx);
					this.rebuildWidgets();
				}).bounds(bx + 96, by, 32, h).build());
				this.addRenderableWidget(Button.builder(Component.literal("N"), b -> {
					Profile.zmienNazwe(idx, poleP.getValue());
					this.rebuildWidgets();
				}).bounds(bx + 132, by, 32, h).build());
				this.addRenderableWidget(Button.builder(Component.literal("X"), b -> {
					Profile.usun(idx);
					this.rebuildWidgets();
				}).bounds(bx + 168, by, 32, h).build());
			}
			y += ((ilep + 1) / 2) * (h + 4);
			net.minecraft.client.gui.components.EditBox kodP = new net.minecraft.client.gui.components.EditBox(this.font, this.width / 2 - 202, y, 280, h, Component.literal("Kod profilu"));
			kodP.setMaxLength(30000);
			kodP.setValue(ostatniKodProfilu);
			kodP.setResponder(t -> ostatniKodProfilu = t);
			this.addRenderableWidget(kodP);
			this.addRenderableWidget(Button.builder(Component.literal("Eksport"), b -> {
				ostatniKodProfilu = Profile.eksport(poleP.getValue());
				this.rebuildWidgets();
			}).bounds(this.width / 2 + 82, y, 58, h).build());
			this.addRenderableWidget(Button.builder(Component.literal("Import"), b -> {
				ostatniKodProfilu = Profile.importuj(kodP.getValue()) ? "" : "Nieprawidłowy kod";
				this.rebuildWidgets();
			}).bounds(this.width / 2 + 144, y, 58, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Klawisz zmiany profilu (po kolei): " + (Skroty.przechwyt == -4 ? "naciśnij klawisz..." : Skroty.nazwaKlawisza(Skroty.klawiszProfilu()))), b -> {
				Skroty.przechwyt = Skroty.przechwyt == -4 ? -2 : -4;
				this.rebuildWidgets();
			}).bounds(this.width / 2 - 202, y, 404, h).build());
			y += h + 4;
			String klucz = Profile.serwer(this.minecraft);
			if (klucz == null) {
				Button brakS = Button.builder(Component.literal("Profil serwera: wejdź na serwer, by go przypisać"), b -> {
				}).bounds(this.width / 2 - 202, y, 404, h).build();
				brakS.active = false;
				this.addRenderableWidget(brakS);
			} else {
				String przyp = Profile.przypisany(klucz);
				this.addRenderableWidget(Button.builder(Component.literal("Ten serwer (" + klucz + ") ładuje profil: " + (przyp.isEmpty() ? "brak" : przyp)), b -> {
					int ile = Profile.liczba();
					int nast = -1;
					for (int k = 0; k < ile; k++) {
						if (Profile.nazwa(k).equals(Profile.przypisany(klucz))) {
							nast = k + 1;
						}
					}
					if (Profile.przypisany(klucz).isEmpty()) {
						nast = 0;
					}
					Profile.przypisz(klucz, nast >= 0 && nast < ile ? Profile.nazwa(nast) : "");
					this.rebuildWidgets();
				}).bounds(this.width / 2 - 202, y, 404, h).build());
			}
			y += h + 4;
			Button infoP = Button.builder(Component.literal("K = kopia, N = nazwa z pola wyżej, X = usuń. Profil zapisuje moduły, HUD, wygląd"), b -> {
			}).bounds(this.width / 2 - 202, y, 404, h).build();
			infoP.active = false;
			this.addRenderableWidget(infoP);
			y += h + 4;
		}
		if (aktualna == Modul.Zakladka.CELE) {
			cokolwiek = true;
			this.addRenderableWidget(Button.builder(Component.literal("Cel tygodniowy: " + Dodatki.tygCel() + " zabójstw (w tym tyg. " + Dodatki.tygZab() + ")"), b -> {
				Dodatki.nastepnyTygCel();
				b.setMessage(Component.literal("Cel tygodniowy: " + Dodatki.tygCel() + " zabójstw (w tym tyg. " + Dodatki.tygZab() + ")"));
			}).bounds(this.width / 2 - 202, y, 404, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Cel dzienny: " + Dodatki.dzienCel() + " zabójstw (dziś " + Dodatki.dzienZab() + ")"), b -> {
				Dodatki.nastepnyDzienCel();
				b.setMessage(Component.literal("Cel dzienny: " + Dodatki.dzienCel() + " zabójstw (dziś " + Dodatki.dzienZab() + ")"));
			}).bounds(this.width / 2 - 202, y, 404, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Typ celu: " + Cele.wybranyTyp.nazwa), b -> {
				Cele.nastepnyTyp();
				b.setMessage(Component.literal("Typ celu: " + Cele.wybranyTyp.nazwa));
			}).bounds(this.width / 2 - 202, y, 200, h).build());
			this.addRenderableWidget(Button.builder(Component.literal("Wartość: " + Cele.wybranaWartosc), b -> {
				Cele.nastepnaWartosc();
				b.setMessage(Component.literal("Wartość: " + Cele.wybranaWartosc));
			}).bounds(this.width / 2 + 2, y, 200, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Dodaj cel"), b -> {
				Cele.dodaj();
				this.rebuildWidgets();
			}).bounds(this.width / 2 - 202, y, 404, h).build());
			y += h + 4;
			var cele = Cele.lista();
			for (int i = 0; i < cele.size(); i++) {
				final int idx = i;
				Button opis = Button.builder(Component.literal(cele.get(i).opis()), b -> {
				}).bounds(this.width / 2 - 202, y, 364, h).build();
				opis.active = false;
				this.addRenderableWidget(opis);
				this.addRenderableWidget(Button.builder(Component.literal("X"), b -> {
					Cele.usun(idx);
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 166, y, 36, h).build());
				y += h + 4;
			}
		}
		if (aktualna == Modul.Zakladka.SKINY) {
			cokolwiek = true;
			net.minecraft.client.gui.components.EditBox pole = new net.minecraft.client.gui.components.EditBox(this.font, this.width / 2 - 202, y, 280, h, Component.literal("Nick skina"));
			pole.setMaxLength(16);
			pole.setValue(ostatniNickSkina);
			pole.setResponder(t -> ostatniNickSkina = t);
			this.addRenderableWidget(pole);
			this.addRenderableWidget(Button.builder(Component.literal("Edytuj skin"), b -> this.minecraft.setScreen(new SkinEditorScreen(pole.getValue())))
					.bounds(this.width / 2 + 82, y, 120, h).build());
			y += h + 4;
			Button infoSk = Button.builder(Component.literal("Skin widzisz tylko Ty. Pobieranie po nicku i zastosowanie: wkrótce"), b -> {
			}).bounds(this.width / 2 - 202, y, 404, h).build();
			infoSk.active = false;
			this.addRenderableWidget(infoSk);
			y += h + 4;
		}
		if (aktualna == Modul.Zakladka.SKROTY) {
			cokolwiek = true;
			this.addRenderableWidget(Button.builder(Component.literal("Klawisz otwierania menu: " + (Skroty.przechwyt == -3 ? "naciśnij klawisz..." : Skroty.nazwaKlawisza(Skroty.klawiszMenu()))), b -> {
				Skroty.przechwyt = Skroty.przechwyt == -3 ? -2 : -3;
				this.rebuildWidgets();
			}).bounds(this.width / 2 - 202, y, 404, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Moduł: " + Skroty.nowyModul.nazwa), b -> {
				Skroty.nastepnyModul();
				b.setMessage(Component.literal("Moduł: " + Skroty.nowyModul.nazwa));
			}).bounds(this.width / 2 - 202, y, 280, h).build());
			this.addRenderableWidget(Button.builder(Component.literal(Skroty.przechwyt == -1 ? "Naciśnij klawisz..." : "Dodaj skrót"), b -> {
				Skroty.przechwyt = Skroty.przechwyt == -1 ? -2 : -1;
				this.rebuildWidgets();
			}).bounds(this.width / 2 + 82, y, 120, h).build());
			y += h + 4;
			int iles = Skroty.liczba();
			for (int i = 0; i < iles; i++) {
				final int idx = i;
				String klaw = Skroty.przechwyt == idx ? "Naciśnij klawisz..." : Skroty.nazwaKlawisza(Skroty.klawisz(idx));
				Button nazwaB = Button.builder(Component.literal(Skroty.modul(idx).nazwa), b -> {
				}).bounds(this.width / 2 - 202, y, 220, h).build();
				nazwaB.active = false;
				this.addRenderableWidget(nazwaB);
				this.addRenderableWidget(Button.builder(Component.literal(klaw), b -> {
					Skroty.przechwyt = Skroty.przechwyt == idx ? -2 : idx;
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 22, y, 140, h).build());
				this.addRenderableWidget(Button.builder(Component.literal("X"), b -> {
					Skroty.usun(idx);
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 166, y, 36, h).build());
				y += h + 4;
			}
			for (int a = 0; a < Skroty.AKCJE.length; a++) {
				final int ak = a;
				Button nazwaA = Button.builder(Component.literal(Skroty.AKCJE[a]), b -> {
				}).bounds(this.width / 2 - 202, y, 220, h).build();
				nazwaA.active = false;
				this.addRenderableWidget(nazwaA);
				this.addRenderableWidget(Button.builder(Component.literal(Skroty.przechwyt == -20 - ak ? "Naciśnij klawisz..." : Skroty.nazwaKlawisza(Skroty.klawiszAkcji(ak))), b -> {
					Skroty.przechwyt = Skroty.przechwyt == -20 - ak ? -2 : -20 - ak;
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 22, y, 180, h).build());
				y += h + 4;
			}
			int ilep2 = Profile.liczba();
			for (int i = 0; i < ilep2; i++) {
				final int idx = i;
				Button nazwaP = Button.builder(Component.literal("Profil: " + Profile.nazwa(idx)), b -> {
				}).bounds(this.width / 2 - 202, y, 220, h).build();
				nazwaP.active = false;
				this.addRenderableWidget(nazwaP);
				this.addRenderableWidget(Button.builder(Component.literal(Skroty.przechwyt == -10 - idx ? "Naciśnij klawisz..." : Skroty.nazwaKlawisza(Skroty.klawiszProfilu(idx))), b -> {
					Skroty.przechwyt = Skroty.przechwyt == -10 - idx ? -2 : -10 - idx;
					this.rebuildWidgets();
				}).bounds(this.width / 2 + 22, y, 180, h).build());
				y += h + 4;
			}
			Button infoS = Button.builder(Component.literal("Kliknij klawisz skrótu, by go zmienić (Esc anuluje, klawisz menu jest zajęty)"), b -> {
			}).bounds(this.width / 2 - 202, y, 404, h).build();
			infoS.active = false;
			this.addRenderableWidget(infoS);
			y += h + 4;
		}
		if (!cokolwiek) {
			Button pusty = Button.builder(Component.literal("(pusto, wkrótce)"), b -> {
			}).bounds(x, y, w, h).build();
			pusty.active = false;
			this.addRenderableWidget(pusty);
			y += h + 4;
		}
		this.addRenderableWidget(Button.builder(Component.literal("Zamknij"), b -> this.onClose())
				.bounds(x, y + 8, w, h).build());
		// Przewijanie: zapamiętujemy zawartość (wszystko poza paskiem zakładek) i jej pierwotne położenie.
		tresc.clear();
		bazoweY.clear();
		int liczbaZakladek = zakladki.length;
		var dzieci = this.children();
		for (int i = liczbaZakladek; i < dzieci.size(); i++) {
			if (dzieci.get(i) instanceof net.minecraft.client.gui.components.AbstractWidget wd) {
				tresc.add(wd);
				bazoweY.add(wd.getY());
			}
		}
		gornaKrawedz = yZ + wiersze * 24 + 2;
		int dol = 0;
		for (int i = 0; i < tresc.size(); i++) {
			dol = Math.max(dol, bazoweY.get(i) + tresc.get(i).getHeight());
		}
		maxPrzesuniecie = Math.max(0, dol - (this.height - 8));
		przesuniecie = Math.max(0, Math.min(maxPrzesuniecie, przesuniecie));
		zastosujPrzesuniecie();
	}

	private final List<net.minecraft.client.gui.components.AbstractWidget> tresc = new ArrayList<>();
	private final List<Integer> bazoweY = new ArrayList<>();
	private int gornaKrawedz;
	private int maxPrzesuniecie;
	private static int przesuniecie;

	/** Przesuwa zawartość zakładki; elementy poza widocznym obszarem są ukrywane. */
	private void zastosujPrzesuniecie() {
		for (int i = 0; i < tresc.size(); i++) {
			var wd = tresc.get(i);
			int ny = bazoweY.get(i) - przesuniecie;
			wd.setY(ny);
			wd.visible = ny >= gornaKrawedz - 2 && ny + wd.getHeight() <= this.height - 2;
		}
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		if (maxPrzesuniecie > 0 && scrollY != 0) {
			przesuniecie = (int) Math.max(0, Math.min(maxPrzesuniecie, przesuniecie - Math.signum(scrollY) * 24));
			zastosujPrzesuniecie();
			return true;
		}
		return super.mouseScrolled(mx, my, scrollX, scrollY);
	}

	/** Suwak maksymalnej wysokości Y znaczników (-64 do 320). */
	private static final class SuwakY extends net.minecraft.client.gui.components.AbstractSliderButton {
		SuwakY(int x, int y, int w, int h) {
			super(x, y, w, h, Component.literal(""), (Swiat.maxY() + 64) / 384.0);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.literal("Maks. wysokość Y znacznika: " + (int) Math.round(this.value * 384 - 64)));
		}

		@Override
		protected void applyValue() {
			Konfiguracja.ustawLiczbe("wp.maxy", (int) Math.round(this.value * 384 - 64));
			Konfiguracja.zapisz();
		}
	}

	/** Suwak 0-255 dla jednej składowej koloru akcentu. */
	private static final class SuwakRgb extends net.minecraft.client.gui.components.AbstractSliderButton {
		private final String nazwa;
		private final int numer;

		private final boolean tlo;

		SuwakRgb(int x, int y, int w, int h, String nazwa, int numer, boolean tlo) {
			super(x, y, w, h, Component.literal(nazwa), (tlo ? Wyglad.tloSkladowa(numer) : Wyglad.akcentSkladowa(numer)) / 255.0);
			this.nazwa = nazwa;
			this.numer = numer;
			this.tlo = tlo;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.literal(nazwa + ": " + Math.round(this.value * 255)));
		}

		@Override
		protected void applyValue() {
			if (tlo) {
				Wyglad.ustawTloSkladowa(numer, (int) Math.round(this.value * 255));
			} else {
				Wyglad.ustawSkladowa(numer, (int) Math.round(this.value * 255));
			}
		}
	}
}
