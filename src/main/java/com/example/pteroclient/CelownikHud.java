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
		boolean niskieHp = Modul.CEL_NISKIE_HP.wlaczony() && mc.crosshairPickEntity instanceof net.minecraft.world.entity.LivingEntity le
				&& le.getHealth() <= le.getMaxHealth() * 0.3F;
		boolean naCelu = (Modul.NIEBIESKI_CELOWNIK.wlaczony() && mc.crosshairPickEntity != null) || niskieHp;
		boolean naBloku = !naCelu && mc.crosshairPickEntity == null && kolorBlok() != 6 && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult
				&& mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
		if ((!Modul.WLASNY_CELOWNIK.wlaczony() && !naCelu) || mc.screen != null) {
			return;
		}
		int idx = niskieHp ? 1 : naCelu ? kolorCel() : naBloku ? kolorBlok() : kolorIdx(); // 1 = czerwony
		int cx = mc.getWindow().getGuiScaledWidth() / 2;
		int cy = mc.getWindow().getGuiScaledHeight() / 2;
		int r = rozmiar() + Dodatki2.skokCelownika();
		int t = grubosc();
		int a = t / 2;          // przesunięcie, żeby kreska była wyśrodkowana
		int c = kolor(idx, 0);
		if (Modul.CELOWNIK_HP.wlaczony() && mc.player != null && !naCelu) {
			c = Dodatki2.kolorHp(mc.player.getHealth(), mc.player.getMaxHealth());
		}
		int stylAkt = styl();
		if (Modul.CELOWNIK_RUCH.wlaczony() && mc.player != null) {
			if (!mc.player.onGround()) {
				stylAkt = 4; // skok: kwadrat
			} else if (mc.player.isSprinting()) {
				stylAkt = 3; // sprint: okrąg
			}
		}
		if (Modul.OBRYS_CELOWNIKA.wlaczony()) {
			for (int ox = -1; ox <= 1; ox++) {
				for (int oy = -1; oy <= 1; oy++) {
					if (ox != 0 || oy != 0) {
						ksztalt(g, cx + ox, cy + oy, r, t, a, 0xFF000000, stylAkt, true, idx);
					}
				}
			}
		}
		ksztalt(g, cx, cy, r, t, a, c, stylAkt, naCelu || naBloku, idx);
	}

	private static void ksztalt(GuiGraphicsExtractor g, int cx, int cy, int r, int t, int a, int c, int stylAkt, boolean jednolity, int idx) {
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
					g.fill(x, y, x + t, y + t, jednolity ? c : kolor(idx, (float) i / seg));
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

	// --- Wybór obrazu z dysku: okno wyboru pliku (domyślnie folder Pobrane), wycięcie tła, zapis do config ---
	public static volatile String statusObrazu = "";
	private static volatile boolean wyborTrwa;

	public static void wybierzObraz() {
		if (wyborTrwa) {
			return;
		}
		wyborTrwa = true;
		statusObrazu = "Wybierz plik w oknie (może być za grą)...";
		Thread t = new Thread(() -> {
			try {
				java.io.File start = new java.io.File(System.getProperty("user.home"), "Downloads");
				if (!start.isDirectory()) {
					start = new java.io.File(System.getProperty("user.home"), "Pobrane");
				}
				javax.swing.JFileChooser fc = new javax.swing.JFileChooser(start.isDirectory() ? start : null);
				fc.setDialogTitle("Wybierz obraz celownika");
				fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Obrazy (png, jpg, gif)", "png", "jpg", "jpeg", "gif"));
				if (fc.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
					statusObrazu = importuj(fc.getSelectedFile());
				} else {
					statusObrazu = "Anulowano";
				}
			} catch (Throwable e) {
				statusObrazu = "Błąd okna wyboru: " + e.getClass().getSimpleName();
				System.err.println("[PteroClientMod] Wybór obrazu celownika: " + e);
			} finally {
				wyborTrwa = false;
			}
		}, "PteroClient-wybor-obrazu");
		t.setDaemon(true);
		t.start();
	}

	private static String importuj(java.io.File plik) {
		try {
			java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(plik);
			if (src == null) {
				return "To nie jest obraz";
			}
			int w = src.getWidth();
			int h = src.getHeight();
			java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
			img.getGraphics().drawImage(src, 0, 0, null);
			boolean maPrzezroczystosc = false;
			for (int y = 0; y < h && !maPrzezroczystosc; y++) {
				for (int x = 0; x < w; x++) {
					if ((img.getRGB(x, y) >>> 24) < 250) {
						maPrzezroczystosc = true;
						break;
					}
				}
			}
			if (!maPrzezroczystosc) {
				wytnijTlo(img);
			}
			// przytnij do zawartości
			int minX = w, minY = h, maxX = -1, maxY = -1;
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					if ((img.getRGB(x, y) >>> 24) > 16) {
						minX = Math.min(minX, x);
						maxX = Math.max(maxX, x);
						minY = Math.min(minY, y);
						maxY = Math.max(maxY, y);
					}
				}
			}
			if (maxX < 0) {
				return "Po wycięciu tła nic nie zostało";
			}
			java.awt.image.BufferedImage kadr = img.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
			int cw = kadr.getWidth();
			int ch = kadr.getHeight();
			double skala = Math.min(1.0, 32.0 / Math.max(cw, ch));
			int nw = Math.max(1, (int) Math.round(cw * skala));
			int nh = Math.max(1, (int) Math.round(ch * skala));
			java.awt.image.BufferedImage wynik = new java.awt.image.BufferedImage(nw, nh, java.awt.image.BufferedImage.TYPE_INT_ARGB);
			java.awt.Graphics2D g2 = wynik.createGraphics();
			g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.drawImage(kadr, 0, 0, nw, nh, null);
			g2.dispose();
			java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pteroclient_celownik.png");
			javax.imageio.ImageIO.write(wynik, "png", f.toFile());
			obrazOstatniaProba = 0;
			obrazPlikZmieniony = -1;
			Modul.OBRAZ_CELOWNIKA.ustaw(true);
			return "Ustawiono celownik " + nw + "x" + nh + " (tło wycięte)";
		} catch (java.io.IOException | RuntimeException e) {
			return "Błąd: " + e.getMessage();
		}
	}

	/** Wycina tło: wypełnianie od krawędzi pikselami podobnymi do koloru narożników (tolerancja). */
	private static void wytnijTlo(java.awt.image.BufferedImage img) {
		int w = img.getWidth();
		int h = img.getHeight();
		int[] rogi = { img.getRGB(0, 0), img.getRGB(w - 1, 0), img.getRGB(0, h - 1), img.getRGB(w - 1, h - 1) };
		int tlo = rogi[0];
		int najlepiej = -1;
		for (int a : rogi) { // kolor tła = najczęstszy z narożników
			int ile = 0;
			for (int b : rogi) {
				if (odleglosc(a, b) < 30) {
					ile++;
				}
			}
			if (ile > najlepiej) {
				najlepiej = ile;
				tlo = a;
			}
		}
		boolean[] odwiedzone = new boolean[w * h];
		java.util.ArrayDeque<int[]> kolejka = new java.util.ArrayDeque<>();
		for (int x = 0; x < w; x++) {
			kolejka.add(new int[] { x, 0 });
			kolejka.add(new int[] { x, h - 1 });
		}
		for (int y = 0; y < h; y++) {
			kolejka.add(new int[] { 0, y });
			kolejka.add(new int[] { w - 1, y });
		}
		while (!kolejka.isEmpty()) {
			int[] p = kolejka.poll();
			int x = p[0];
			int y = p[1];
			if (x < 0 || y < 0 || x >= w || y >= h || odwiedzone[y * w + x]) {
				continue;
			}
			odwiedzone[y * w + x] = true;
			if (odleglosc(img.getRGB(x, y), tlo) > 60) {
				continue;
			}
			img.setRGB(x, y, 0);
			kolejka.add(new int[] { x + 1, y });
			kolejka.add(new int[] { x - 1, y });
			kolejka.add(new int[] { x, y + 1 });
			kolejka.add(new int[] { x, y - 1 });
		}
	}

	private static int odleglosc(int a, int b) {
		return Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)) + Math.abs((a & 255) - (b & 255));
	}
}
