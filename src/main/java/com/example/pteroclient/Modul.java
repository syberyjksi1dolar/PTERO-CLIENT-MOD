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
	PODSUMOWANIE_WALKI("Podsumowanie po walce", Zakladka.PVP),
	CELNOSC("Celność ataków (%)", Zakladka.PVP),
	WLASNY_CELOWNIK("Własny celownik", Zakladka.CELOWNIK),
	CZERWONY_CEL("Czerwony cel", Zakladka.CELOWNIK),
	NIEBIESKI_CELOWNIK("Niebieski celownik na celu", Zakladka.CELOWNIK),
	PODSWIETLENIE_BLOKU("Podświetlenie bloku (tęcza)", Zakladka.CELOWNIK),
	PASEK_ATAKU("Pasek ładowania ataku pod celownikiem", Zakladka.CELOWNIK),
	DYSTANS("Dystans do celu przy celowniku", Zakladka.CELOWNIK),
	CELOWNIK_RUCH("Celownik zmienia kształt (sprint/skok)", Zakladka.CELOWNIK),
	OBRAZ_CELOWNIKA("Własny obraz celownika (PNG)", Zakladka.CELOWNIK),
	CEL_NISKIE_HP("Czerwony celownik, gdy cel ma mało HP", Zakladka.CELOWNIK),
	PIKSELE("Piksele (efekt umierania)", Zakladka.EFEKTY),
	PIKSELE_ODRADZANIE("Piksele (efekt odradzania)", Zakladka.EFEKTY),
	ROZPAD("Rozpad (efekt umierania)", Zakladka.EFEKTY),
	SLUP_SWIATLA("Słup światła (efekt odradzania)", Zakladka.EFEKTY),
	ZAMROZENIE("Zamrożenie (efekt umierania)", Zakladka.EFEKTY),
	TELEPORT("Teleport (efekt odradzania)", Zakladka.EFEKTY),
	OGIEN("Ogień (efekt umierania)", Zakladka.EFEKTY),
	GLITCH("Glitch (efekt umierania)", Zakladka.EFEKTY),
	GWIAZDY("Gwiazdy (efekt odradzania)", Zakladka.EFEKTY),
	PIORUN("Piorun (efekt umierania)", Zakladka.EFEKTY),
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
	PING("Ping do serwera", Zakladka.POMOCNIKI),
	LICZNIK_STRZAL("Licznik strzał i mikstur", Zakladka.POMOCNIKI),
	SMIERC_KIERUNEK("Kierunek do ostatniej śmierci", Zakladka.POMOCNIKI),
	CELE_HUD("Pokaż cele na ekranie", Zakladka.CELE),
	HITMARKER("Hitmarker (X po trafieniu)", Zakladka.PVP),
	CELOWNIK_ATAK("Celownik reaguje na atak (pulsuje)", Zakladka.CELOWNIK),
	CZERWONE_BRZEGI("Czerwone brzegi ekranu po obrażeniach", Zakladka.EFEKTY),
	PREDKOSCIOMIERZ("Prędkościomierz (m/s)", Zakladka.POMOCNIKI),
	SIATKA_EDYTORA("Siatka pomocnicza w edytorze", Zakladka.PRZESUWANIE),
	ANIMACJA_MENU("Płynne pojawianie się menu", Zakladka.WYGLAD),
	STATYSTYKI_HUD("K/D i czas sesji na ekranie", Zakladka.STATYSTYKI),
	OSTATNI_BIL("Kto Cię ostatnio uderzył (na ekranie)", Zakladka.HISTORIA),
	CELE_PASEK("Pasek postępu celów na ekranie", Zakladka.CELE),
	STRZALKA_OBRAZEN("Strzałka: skąd oberwałem", Zakladka.PVP),
	OBRYS_CELOWNIKA("Czarny obrys celownika", Zakladka.CELOWNIK),
	KONFETTI("Konfetti przy zabiciu gracza", Zakladka.EFEKTY),
	TRWALOSC_REKA("Trwałość przedmiotu w ręce", Zakladka.POMOCNIKI),
	CEL_DZIENNY("Cel dzienny na ekranie", Zakladka.CELE),
	DPS("DPS (obrażenia na sekundę)", Zakladka.PVP),
	NAPIS_COMBO("Duży napis przy combo 5, 10, 15...", Zakladka.PVP),
	EKRAN_SMIERCI("Podsumowanie po śmierci", Zakladka.PVP),
	CELOWNIK_HP("Kolor celownika wg Twojego HP", Zakladka.CELOWNIK),
	NICK_POD_CELOWNIKIEM("Nick gracza pod celownikiem", Zakladka.CELOWNIK),
	CELOWNIK_ZABICIE("Celownik rośnie po zabiciu", Zakladka.CELOWNIK),
	FALA("Fala uderzeniowa po zabiciu", Zakladka.EFEKTY),
	FAJERWERKI("Fajerwerki przy serii 5 zabójstw", Zakladka.EFEKTY),
	BLYSK_COMBO("Błysk ekranu przy combo 10", Zakladka.EFEKTY),
	NETHER_KOORD("Współrzędne Nether/Overworld", Zakladka.POMOCNIKI),
	BIOM_CZAS("Biom i pora dnia", Zakladka.POMOCNIKI),
	GLOD_HUD("Głód i nasycenie", Zakladka.POMOCNIKI),
	WYKRES("Mini wykresy HP i CPS", Zakladka.STATYSTYKI),
	CEL_TYGODNIOWY("Cel tygodniowy na ekranie", Zakladka.CELE),
	ANIMACJA_ZAMKNIECIA("Płynne zamknięcie menu", Zakladka.WYGLAD),
	ZNACZNIKI("Znaczniki współrzędnych w świecie", Zakladka.ZNACZNIKI),
	MINIMAPA("Minimapa", Zakladka.SWIAT),
	TNT_TIMER("Timer TNT", Zakladka.SWIAT),
	SCOREBOARD_EDYTOR("Edytor scoreboardu (przesuwanie i skala)", Zakladka.SWIAT),
	ZOOM("Zoom (przytrzymaj klawisz)", Zakladka.SWIAT),
	FREELOOK("FreeLook (przytrzymaj klawisz, domyślnie V)", Zakladka.SWIAT);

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
		PROFILE("Profile"),
		CELE("Cele"),
		SKROTY("Skróty"),
		SKINY("Skiny"),
		DZWIEKI("Dźwięki"),
		ZNACZNIKI("Znaczniki"),
		SWIAT("Świat");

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
