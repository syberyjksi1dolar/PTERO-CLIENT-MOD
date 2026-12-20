package com.example.pteroclient;

/** Moduły, które można włączać i wyłączać w GUI (każdy należy do jednej zakładki). */
public enum Modul {
	CPS("Licznik CPS", Zakladka.PVP),
	TECZOWE_KOLO("Tęczowe koło po uderzeniu", Zakladka.PVP),
	INFO_CELU("Informacje o celu nad bytem", Zakladka.PVP),
	NIEBIESKIE_KWADRATY("Niebieskie kwadraty po uderzeniu", Zakladka.PVP),
	ANIMACJA_MIECZA("Miecz chowa się po uderzeniu", Zakladka.PVP),
	RUCH_MIECZA("Własny ruch miecza (1 osoba)", Zakladka.PVP),
	LICZNIK_COMBO("Licznik combo", Zakladka.PVP),
	OBRAZENIA("Liczby obrażeń nad bytem", Zakladka.PVP),
	LICZNIK_ZABOJSTW("Licznik zabójstw (sesja)", Zakladka.PVP),
	OSTATNI_ZABITY("Nick ostatnio zabitego", Zakladka.PVP),
	CELNOSC("Celność ataków (%)", Zakladka.PVP),
	WLASNY_CELOWNIK("Własny celownik", Zakladka.CELOWNIK),
	CZERWONY_CEL("Czerwony cel", Zakladka.CELOWNIK),
	NIEBIESKI_CELOWNIK("Niebieski celownik na celu", Zakladka.CELOWNIK),
	PODSWIETLENIE_BLOKU("Podświetlenie bloku (tęcza)", Zakladka.CELOWNIK),
	PASEK_ATAKU("Pasek ładowania ataku pod celownikiem", Zakladka.CELOWNIK),
	DYSTANS("Dystans do celu przy celowniku", Zakladka.CELOWNIK),
	CELOWNIK_RUCH("Celownik zmienia kształt (sprint/skok)", Zakladka.CELOWNIK),
	OBRAZ_CELOWNIKA("Własny obraz celownika (PNG)", Zakladka.CELOWNIK),
	PIKSELE("Piksele (efekt umierania)", Zakladka.EFEKTY),
	PIKSELE_ODRADZANIE("Piksele (efekt odradzania)", Zakladka.EFEKTY),
	ROZPAD("Rozpad (efekt umierania)", Zakladka.EFEKTY),
	SLUP_SWIATLA("Słup światła (efekt odradzania)", Zakladka.EFEKTY),
	ZAMROZENIE("Zamrożenie (efekt umierania)", Zakladka.EFEKTY),
	TELEPORT("Teleport (efekt odradzania)", Zakladka.EFEKTY),
	OGIEN("Ogień (efekt umierania)", Zakladka.EFEKTY),
	GLITCH("Glitch (efekt umierania)", Zakladka.EFEKTY),
	GWIAZDY("Gwiazdy (efekt odradzania)", Zakladka.EFEKTY),
	FPS("Licznik FPS", Zakladka.POMOCNIKI),
	KOORDYNATY("Koordynaty", Zakladka.POMOCNIKI),
	ZBROJA("Stan zbroi", Zakladka.POMOCNIKI),
	TOGGLE_SPRINT("Toggle Sprint", Zakladka.POMOCNIKI),
	KLAWIATURA("Klawiatura", Zakladka.POMOCNIKI),
	MYSZ("Mysz", Zakladka.POMOCNIKI),
	EKWIPUNEK("Ekwipunek na ekranie", Zakladka.POMOCNIKI),
	PERLA("Ikona Ender Pearl (w rękach)", Zakladka.POMOCNIKI),
	EFEKTY_PANEL("Panel aktywnych efektów", Zakladka.POMOCNIKI),
	LICZNIK_ITEMOW("Licznik totemów, perł i złotych jabłek", Zakladka.POMOCNIKI),
	KOMPAS("Kompas (kierunek świata)", Zakladka.POMOCNIKI),
	ZEGAR("Zegar czasu gry", Zakladka.POMOCNIKI),
	PING("Ping do serwera", Zakladka.POMOCNIKI);

	public enum Zakladka {
		PVP("PvP"),
		CELOWNIK("Celownik"),
		EFEKTY("Efekty"),
		POMOCNIKI("Pomocniki"),
		PRZESUWANIE("Przesuwanie"),
		POWIADOMIENIA("Powiadomienia"),
		WYGLAD("Wygląd"),
		STATYSTYKI("Statystyki"),
		HISTORIA("Historia"),
		DZWIEKI("Dźwięki");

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
		Powiadomienia.modul(this, this.wlaczony);
		Konfiguracja.zapisz();
	}
}
