package com.example.pteroclient;

/** Moduły, które można włączać i wyłączać w GUI (każdy należy do jednej zakładki). */
public enum Modul {
	CPS("Licznik CPS", Zakladka.PVP),
	TECZOWE_KOLO("Tęczowe koło po uderzeniu", Zakladka.PVP),
	INFO_CELU("Informacje o celu nad bytem", Zakladka.PVP),
	NIEBIESKIE_KWADRATY("Niebieskie kwadraty po uderzeniu", Zakladka.PVP),
	WLASNY_CELOWNIK("Własny celownik", Zakladka.CELOWNIK),
	CZERWONY_CEL("Czerwony cel", Zakladka.CELOWNIK),
	NIEBIESKI_CELOWNIK("Niebieski celownik na celu", Zakladka.CELOWNIK),
	PODSWIETLENIE_BLOKU("Podświetlenie bloku (tęcza)", Zakladka.CELOWNIK),
	PIKSELE("Piksele (efekt umierania)", Zakladka.EFEKTY),
	PIKSELE_ODRADZANIE("Piksele (efekt odradzania)", Zakladka.EFEKTY),
	FPS("Licznik FPS", Zakladka.POMOCNIKI),
	KOORDYNATY("Koordynaty", Zakladka.POMOCNIKI),
	ZBROJA("Stan zbroi", Zakladka.POMOCNIKI),
	TOGGLE_SPRINT("Toggle Sprint", Zakladka.POMOCNIKI),
	KLAWIATURA("Klawiatura", Zakladka.POMOCNIKI),
	MYSZ("Mysz", Zakladka.POMOCNIKI),
	EKWIPUNEK("Ekwipunek na ekranie", Zakladka.POMOCNIKI),
	PERLA("Ikona Ender Pearl (w rękach)", Zakladka.POMOCNIKI),
	EFEKTY_PANEL("Panel aktywnych efektów", Zakladka.POMOCNIKI);

	public enum Zakladka {
		PVP("PvP"),
		CELOWNIK("Celownik"),
		EFEKTY("Efekty"),
		POMOCNIKI("Pomocniki"),
		PRZESUWANIE("Przesuwanie");

		public final String nazwa;

		Zakladka(String nazwa) {
			this.nazwa = nazwa;
		}
	}

	public final String nazwa;
	public final Zakladka zakladka;
	private boolean wlaczony;

	Modul(String nazwa, Zakladka zakladka) {
		this.nazwa = nazwa;
		this.zakladka = zakladka;
	}

	public boolean wlaczony() {
		return wlaczony;
	}

	public void ustaw(boolean v) {
		this.wlaczony = v;
	}

	public void przelacz() {
		this.wlaczony = !this.wlaczony;
		Konfiguracja.zapisz();
	}
}
