package com.example.pteroclient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** GUI z zakładkami (PvP, Celownik, Pomocniki, Niebo): kliknij przycisk, aby włączyć lub wyłączyć moduł. */
public class ModulyScreen extends Screen {
	private static Modul.Zakladka aktualna = Modul.Zakladka.PVP; // pamięta ostatnio otwartą zakładkę

	public ModulyScreen() {
		super(Component.literal("PteroClient mod"));
	}

	private static Component etykieta(Modul m) {
		return Component.literal(m.nazwa + ": " + (m.wlaczony() ? "WŁĄCZONY" : "wyłączony"));
	}

	private record Opcja(Supplier<String> etykieta, Runnable akcja) {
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
			o.add(new Opcja(() -> "Próg niskiego HP: " + Powiadomienia.progHp() + " serc", () -> Powiadomienia.nastepna(Powiadomienia.PROGI_HP, "pow.prog_hp", 5)));
			o.add(new Opcja(() -> "Próg trwałości zbroi: " + Powiadomienia.progZbroi() + "%", () -> Powiadomienia.nastepna(Powiadomienia.PROGI_ZBROI, "pow.prog_zbroi", 25)));
		} else if (z == Modul.Zakladka.WYGLAD) {
			o.add(new Opcja(() -> "Zestaw motywu: " + (Konfiguracja.ma("wyglad.zestaw") ? Wyglad.ZESTAWY_NAZWY[Wyglad.zestaw()] : "(kliknij)"), Wyglad::nastepnyZestaw));
			o.add(new Opcja(() -> "Kolor motywu: " + Wyglad.MOTYWY_NAZWY[Wyglad.motyw()], Wyglad::nastepnyMotyw));
			o.add(new Opcja(() -> "Kolor akcentów: " + Wyglad.AKCENTY_NAZWY[Wyglad.akcentIdx()], Wyglad::nastepnyAkcent));
			o.add(new Opcja(() -> "Przezroczystość paneli: " + Wyglad.przezroczystosc() + "%", Wyglad::nastepnaPrzezroczystosc));
			o.add(new Opcja(() -> "Zaokrąglenie paneli: " + Wyglad.zaokraglenie() + " px", Wyglad::nastepneZaokraglenie));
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
		int szerZ = Math.min(70, (this.width - 16) / zakladki.length - 4);
		int odstep = 4;
		int xZ = this.width / 2 - (zakladki.length * (szerZ + odstep) - odstep) / 2;
		int yZ = Math.max(4, this.height / 6 - 26);
		for (int i = 0; i < zakladki.length; i++) {
			Modul.Zakladka z = zakladki[i];
			String nazwa = z == aktualna ? "> " + z.nazwa + " <" : z.nazwa;
			this.addRenderableWidget(Button.builder(Component.literal(nazwa), b -> {
				aktualna = z;
				this.rebuildWidgets();
			}).bounds(xZ + i * (szerZ + odstep), yZ, szerZ, 20).build());
		}
		int w = 220;
		int h = 20;
		int x = this.width / 2 - w / 2;
		int y = yZ + 26;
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
		}
		if (aktualna == Modul.Zakladka.PRZESUWANIE) {
			cokolwiek = true;
			this.addRenderableWidget(Button.builder(Component.literal("Edytor pozycji (przeciągnij elementy)"), b -> this.minecraft.setScreen(new PrzesuwanieScreen()))
					.bounds(x, y, w, h).build());
			y += h + 4;
			this.addRenderableWidget(Button.builder(Component.literal("Resetuj pozycje"), b -> Pozycje.resetuj())
					.bounds(x, y, w, h).build());
			y += h + 4;
		}
		List<Opcja> opcje = opcjeZakladki(aktualna);
		if (!opcje.isEmpty()) {
			cokolwiek = true;
			int w2 = 200;
			for (int i = 0; i < opcje.size(); i++) {
				Opcja op = opcje.get(i);
				int bx = this.width / 2 + (i % 2 == 0 ? -w2 - 2 : 2);
				int by = y + (i / 2) * (h + 4);
				this.addRenderableWidget(Button.builder(Component.literal(op.etykieta().get()), b -> {
					op.akcja().run();
					b.setMessage(Component.literal(op.etykieta().get()));
					if (aktualna == Modul.Zakladka.WYGLAD) {
						this.rebuildWidgets(); // suwaki RGB muszą pokazać nowy kolor
					}
				}).bounds(bx, by, w2, h).build());
			}
			y += ((opcje.size() + 1) / 2) * (h + 4);
			if (aktualna == Modul.Zakladka.WYGLAD) {
				String[] skl = { "Akcent R", "Akcent G", "Akcent B" };
				for (int i = 0; i < 3; i++) {
					this.addRenderableWidget(new SuwakRgb(this.width / 2 - 202, y, 404, h, skl[i], i));
					y += h + 4;
				}
				Button info = Button.builder(Component.literal("Czcionka i animacje menu: wkrótce"), b -> {
				}).bounds(this.width / 2 - 202, y, 404, h).build();
				info.active = false;
				this.addRenderableWidget(info);
				y += h + 4;
			}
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
	}

	/** Suwak 0-255 dla jednej składowej koloru akcentu. */
	private static final class SuwakRgb extends net.minecraft.client.gui.components.AbstractSliderButton {
		private final String nazwa;
		private final int numer;

		SuwakRgb(int x, int y, int w, int h, String nazwa, int numer) {
			super(x, y, w, h, Component.literal(nazwa), Wyglad.akcentSkladowa(numer) / 255.0);
			this.nazwa = nazwa;
			this.numer = numer;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.literal(nazwa + ": " + Math.round(this.value * 255)));
		}

		@Override
		protected void applyValue() {
			Wyglad.ustawSkladowa(numer, (int) Math.round(this.value * 255));
		}
	}
}
