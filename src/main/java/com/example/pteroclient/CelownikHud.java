package com.example.pteroclient;

import java.awt.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Własny celownik (kolor, rozmiar, styl). Rysowany na środku ekranu; ustawienia w zakładce Celownik. */
public final class CelownikHud {
	public static final String[] KOLORY_NAZWY = { "biały", "czerwony", "zielony", "niebieski", "żółty", "tęczowy" };
	public static final String JAK_ZWYKLY = "jak zwykły";
	private static final int[] KOLORY = { 0xFFFFFFFF, 0xFFFF3333, 0xFF33FF33, 0xFF3377FF, 0xFFFFEE33, 0 };
	public static final String[] STYLE_NAZWY = { "plus", "kropka", "krzyż X", "okrąg", "kwadrat" };

	private CelownikHud() {
	}

	public static int kolorIdx() {
		return Konfiguracja.liczba("celownik.kolor", 0) % KOLORY.length;
	}

	public static int rozmiar() {
		return Math.max(2, Math.min(14, Konfiguracja.liczba("celownik.rozmiar", 6)));
	}

	public static int styl() {
		return Konfiguracja.liczba("celownik.styl", 0) % STYLE_NAZWY.length;
	}

	public static void nastepnyKolor() {
		Konfiguracja.ustawLiczbe("celownik.kolor", (kolorIdx() + 1) % KOLORY.length);
		Konfiguracja.zapisz();
	}

	public static void nastepnyRozmiar() {
		int r = rozmiar() + 1;
		Konfiguracja.ustawLiczbe("celownik.rozmiar", r > 14 ? 2 : r);
		Konfiguracja.zapisz();
	}

	public static void nastepnyStyl() {
		Konfiguracja.ustawLiczbe("celownik.styl", (styl() + 1) % STYLE_NAZWY.length);
		Konfiguracja.zapisz();
	}

	public static int grubosc() {
		return Math.max(1, Math.min(4, Konfiguracja.liczba("celownik.grubosc", 1)));
	}

	public static void nastepnaGrubosc() {
		int g = grubosc() + 1;
		Konfiguracja.ustawLiczbe("celownik.grubosc", g > 4 ? 1 : g);
		Konfiguracja.zapisz();
	}

	/** Kolor na bycie/graczu (domyślnie niebieski). */
	public static int kolorCel() {
		return Konfiguracja.liczba("celownik.kolorCel", 3) % KOLORY.length;
	}

	public static void nastepnyKolorCel() {
		Konfiguracja.ustawLiczbe("celownik.kolorCel", (kolorCel() + 1) % KOLORY.length);
		Konfiguracja.zapisz();
	}

	/** Kolor na bloku: 0..5 = kolor z listy, 6 = bez zmiany (jak zwykły). */
	public static int kolorBlok() {
		return Math.max(0, Math.min(6, Konfiguracja.liczba("celownik.kolorBlok", 6)));
	}

	public static void nastepnyKolorBlok() {
		Konfiguracja.ustawLiczbe("celownik.kolorBlok", (kolorBlok() + 1) % 7);
		Konfiguracja.zapisz();
	}

	private static int kolor(int idx, float faza) {
		if (KOLORY[idx] != 0) {
			return KOLORY[idx];
		}
		return Color.HSBtoRGB(((System.currentTimeMillis() % 2000) / 2000.0F + faza) % 1.0F, 1.0F, 1.0F) | 0xFF000000;
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc) {
		if (Modul.OBRAZ_CELOWNIKA.wlaczony() && mc.screen == null && rysujObraz(g, mc)) {
			return;
		}
		boolean naCelu = Modul.NIEBIESKI_CELOWNIK.wlaczony() && mc.crosshairPickEntity != null;
		boolean naBloku = !naCelu && mc.crosshairPickEntity == null && kolorBlok() != 6 && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult
				&& mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
		if ((!Modul.WLASNY_CELOWNIK.wlaczony() && !naCelu) || mc.screen != null) {
			return;
		}
		int idx = naCelu ? kolorCel() : naBloku ? kolorBlok() : kolorIdx();
		int cx = mc.getWindow().getGuiScaledWidth() / 2;
		int cy = mc.getWindow().getGuiScaledHeight() / 2;
		int r = rozmiar();
		int t = grubosc();
		int a = t / 2;          // przesunięcie, żeby kreska była wyśrodkowana
		int c = kolor(idx, 0);
		int stylAkt = styl();
		if (Modul.CELOWNIK_RUCH.wlaczony() && mc.player != null) {
			if (!mc.player.onGround()) {
				stylAkt = 4; // skok: kwadrat
			} else if (mc.player.isSprinting()) {
				stylAkt = 3; // sprint: okrąg
			}
		}
		switch (stylAkt) {
			case 0 -> { // plus z przerwą pośrodku
				g.fill(cx - r, cy - a, cx - 2, cy - a + t, c);
				g.fill(cx + 2, cy - a, cx + r + 1, cy - a + t, c);
				g.fill(cx - a, cy - r, cx - a + t, cy - 2, c);
				g.fill(cx - a, cy + 2, cx - a + t, cy + r + 1, c);
			}
			case 1 -> g.fill(cx - 1 - a, cy - 1 - a, cx + 2 + a, cy + 2 + a, c);
			case 2 -> {
				for (int i = 2; i <= r; i++) {
					g.fill(cx - i, cy - i, cx - i + t, cy - i + t, c);
					g.fill(cx + i, cy - i, cx + i + t, cy - i + t, c);
					g.fill(cx - i, cy + i, cx - i + t, cy + i + t, c);
					g.fill(cx + i, cy + i, cx + i + t, cy + i + t, c);
				}
			}
			case 4 -> { // pusty kwadrat
				g.fill(cx - r, cy - r, cx + r + 1, cy - r + t, c);
				g.fill(cx - r, cy + r + 1 - t, cx + r + 1, cy + r + 1, c);
				g.fill(cx - r, cy - r, cx - r + t, cy + r + 1, c);
				g.fill(cx + r + 1 - t, cy - r, cx + r + 1, cy + r + 1, c);
			}
			default -> {
				int seg = 48;
				for (int i = 0; i < seg; i++) {
					double an = 2 * Math.PI * i / seg;
					int x = cx + (int) Math.round(Math.cos(an) * r);
					int y = cy + (int) Math.round(Math.sin(an) * r);
					g.fill(x, y, x + t, y + t, (naCelu || naBloku) ? c : kolor(idx, (float) i / seg));
				}
			}
		}
	}

	/** Pasek ładowania ataku (pod celownikiem) i dystans do namierzonego bytu (obok celownika). */
	public static void rysujDodatki(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		if (mc.screen != null || mc.player == null) {
			return;
		}
		int cx = mc.getWindow().getGuiScaledWidth() / 2;
		int cy = mc.getWindow().getGuiScaledHeight() / 2;
		if (Modul.PASEK_ATAKU.wlaczony()) {
			float p = Math.max(0.0F, Math.min(1.0F, mc.player.getAttackStrengthScale(pt)));
			if (p < 1.0F) {
				int szer = 30;
				int y = cy + rozmiar() + 6;
				g.fill(cx - szer / 2 - 1, y - 1, cx + szer / 2 + 1, y + 4, 0xAA000000);
				g.fill(cx - szer / 2, y, cx - szer / 2 + Math.round(szer * p), y + 3, Wyglad.akcent());
			}
		}
		if (Modul.DYSTANS.wlaczony() && mc.crosshairPickEntity != null && mc.hitResult != null) {
			double d = mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition(pt));
			String t = String.format("%.1f m", d);
			g.text(mc.font, t, cx + rozmiar() + 6, cy - 4, 0xFFFFFFFF, true);
		}
	}

	// --- Własny obraz celownika: plik config/pteroclient_celownik.png (do 64x64 px), rysowany piksel po pikselu ---
	private static int[][] obraz;
	private static int obrazSzer;
	private static int obrazWys;
	private static long obrazPlikZmieniony = -1;
	private static long obrazOstatniaProba;

	private static void wczytajObraz() {
		long teraz = System.currentTimeMillis();
		if (teraz - obrazOstatniaProba < 2000) {
			return;
		}
		obrazOstatniaProba = teraz;
		java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pteroclient_celownik.png");
		try {
			if (!java.nio.file.Files.exists(f)) {
				obraz = null;
				return;
			}
			long zm = java.nio.file.Files.getLastModifiedTime(f).toMillis();
			if (zm == obrazPlikZmieniony && obraz != null) {
				return;
			}
			java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(f.toFile());
			if (img == null) {
				return;
			}
			int w = Math.min(64, img.getWidth());
			int h = Math.min(64, img.getHeight());
			int[][] piksele = new int[h][w];
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					piksele[y][x] = img.getRGB(x, y);
				}
			}
			obraz = piksele;
			obrazSzer = w;
			obrazWys = h;
			obrazPlikZmieniony = zm;
		} catch (java.io.IOException | RuntimeException e) {
			obraz = null;
			System.err.println("[PteroClientMod] Nie udało się wczytać celownika z pliku: " + e);
		}
	}

	/** Zwraca true, jeśli narysowano obraz (wtedy zwykły celownik jest pomijany). */
	private static boolean rysujObraz(GuiGraphicsExtractor g, Minecraft mc) {
		wczytajObraz();
		if (obraz == null) {
			return false;
		}
		int x0 = mc.getWindow().getGuiScaledWidth() / 2 - obrazSzer / 2;
		int y0 = mc.getWindow().getGuiScaledHeight() / 2 - obrazWys / 2;
		for (int y = 0; y < obrazWys; y++) {
			for (int x = 0; x < obrazSzer; x++) {
				int argb = obraz[y][x];
				if ((argb >>> 24) < 16) {
					continue;
				}
				g.fill(x0 + x, y0 + y, x0 + x + 1, y0 + y + 1, argb);
			}
		}
		return true;
	}
}
