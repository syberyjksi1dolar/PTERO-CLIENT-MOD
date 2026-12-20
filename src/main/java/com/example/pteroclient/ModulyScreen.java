package com.example.pteroclient;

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

	private static String nazwaKoloruBloku() {
		int k = CelownikHud.kolorBlok();
		return k == 6 ? CelownikHud.JAK_ZWYKLY : CelownikHud.KOLORY_NAZWY[k];
	}

	@Override
	protected void init() {
		Modul.Zakladka[] zakladki = Modul.Zakladka.values();
		int szerZ = 70;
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
}
