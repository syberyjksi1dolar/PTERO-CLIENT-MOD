package com.example.pteroclient;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Edytor skinu: płótno 64x64 (płaska tekstura skina), pędzel, gumka, cofanie i zapis do PNG w config/pteroclient_skiny/.
 * Prawy przycisk myszy otwiera paletę kolorów z odcieniami wybranego koloru. Płótno rysuje EkranyHook (po narysowaniu ekranu).
 */
public class SkinEditorScreen extends Screen {
	private static final int ROZMIAR = 64;
	private static final int[] BAZOWE = { 0xFF0000, 0xFF8000, 0xFFFF00, 0x80FF00, 0x00FF00, 0x00FF80, 0x00FFFF, 0x0080FF, 0x0000FF, 0x8000FF, 0xFF00FF, 0xFF0080,
			0x000000, 0x808080, 0xFFFFFF, 0xC89870 };
	private static final int ODCIENI = 9;

	private final String nick;
	private final int[] piksele = new int[ROZMIAR * ROZMIAR]; // ARGB, 0 = przezroczysty
	private final Deque<int[]> cofnij = new ArrayDeque<>();
	private int kolor = 0xFFC89870;
	private boolean gumka;
	private int tryb; // 0 pędzel/gumka, 2 wiaderko, 3 pipeta
	private boolean lustro;
	private int rozmiarPedzla = 1;
	private boolean maluje;
	private String komunikat = "";

	// układ płótna
	private int komorka;
	private int x0;
	private int y0;

	// paleta
	private boolean paleta;
	private int paletaX;
	private int paletaY;
	private int bazowy = -1;

	public static SkinEditorScreen otwarty;

	public SkinEditorScreen(String nick) {
		super(Component.literal("Edytor skina"));
		this.nick = nick.isBlank() ? "moj_skin" : nick.replaceAll("[^A-Za-z0-9_]", "_");
		wczytaj();
	}

	private Path plik() {
		return FabricLoader.getInstance().getConfigDir().resolve("pteroclient_skiny").resolve(nick + ".png");
	}

	private void wczytaj() {
		try {
			Path f = plik();
			if (Files.exists(f)) {
				BufferedImage img = javax.imageio.ImageIO.read(f.toFile());
				for (int y = 0; y < Math.min(ROZMIAR, img.getHeight()); y++) {
					for (int x = 0; x < Math.min(ROZMIAR, img.getWidth()); x++) {
						int p = img.getRGB(x, y);
						piksele[y * ROZMIAR + x] = (p >>> 24) < 8 ? 0 : p;
					}
				}
				komunikat = "Wczytano zapisany skin: " + nick;
			}
		} catch (IOException | RuntimeException e) {
			komunikat = "Nie udało się wczytać pliku: " + e.getMessage();
		}
	}

	private void zapisz() {
		try {
			Path f = plik();
			Files.createDirectories(f.getParent());
			BufferedImage img = new BufferedImage(ROZMIAR, ROZMIAR, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < ROZMIAR; y++) {
				for (int x = 0; x < ROZMIAR; x++) {
					img.setRGB(x, y, piksele[y * ROZMIAR + x]);
				}
			}
			javax.imageio.ImageIO.write(img, "png", f.toFile());
			komunikat = "Zapisano: config/pteroclient_skiny/" + nick + ".png";
		} catch (IOException | RuntimeException e) {
			komunikat = "Błąd zapisu: " + e.getMessage();
		}
	}

	@Override
	protected void init() {
		otwarty = this;
		komorka = Math.max(2, Math.min(7, (this.height - 50) / ROZMIAR));
		x0 = this.width / 2 - (ROZMIAR * komorka) / 2 + 40;
		y0 = 24;
		int bx = 8;
		int by = 24;
		int w = 100;
		int hh = 16;
		int st = 18;
		this.addRenderableWidget(Button.builder(Component.literal("Pędzel"), b -> {
			tryb = 0;
			gumka = false;
		}).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Gumka"), b -> {
			tryb = 0;
			gumka = true;
		}).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Wiaderko"), b -> tryb = 2).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Pipeta"), b -> tryb = 3).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Rozmiar: " + rozmiarPedzla), b -> {
			rozmiarPedzla = rozmiarPedzla % 4 + 1;
			b.setMessage(Component.literal("Rozmiar: " + rozmiarPedzla));
		}).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Lustro: " + (lustro ? "WŁ" : "wył")), b -> {
			lustro = !lustro;
			b.setMessage(Component.literal("Lustro: " + (lustro ? "WŁ" : "wył")));
		}).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Cofnij"), b -> {
			if (!cofnij.isEmpty()) {
				System.arraycopy(cofnij.pop(), 0, piksele, 0, piksele.length);
			}
		}).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Wyczyść"), b -> {
			zapamietaj();
			java.util.Arrays.fill(piksele, 0);
		}).bounds(bx, by, w, hh).build());
		by += st + 6;
		this.addRenderableWidget(Button.builder(Component.literal("Importuj PNG..."), b -> importuj()).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Zapisz"), b -> zapisz()).bounds(bx, by, w, hh).build());
		by += st;
		this.addRenderableWidget(Button.builder(Component.literal("Zamknij"), b -> this.onClose()).bounds(bx, by, w, hh).build());
	}

	@Override
	public void removed() {
		if (otwarty == this) {
			otwarty = null;
		}
		super.removed();
	}

	private volatile boolean importTrwa;

	/** Wczytuje PNG z dysku (okno wyboru pliku, domyślnie Pobrane) do płótna; poprawiasz go potem pędzlem. */
	private void importuj() {
		if (importTrwa) {
			return;
		}
		importTrwa = true;
		komunikat = "Wybierz plik w oknie (może być za grą)...";
		Thread t = new Thread(() -> {
			try {
				java.io.File start = new java.io.File(System.getProperty("user.home"), "Downloads");
				if (!start.isDirectory()) {
					start = new java.io.File(System.getProperty("user.home"), "Pobrane");
				}
				javax.swing.JFileChooser fc = new javax.swing.JFileChooser(start.isDirectory() ? start : null);
				fc.setDialogTitle("Wybierz skin (PNG)");
				fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Obrazy PNG", "png"));
				if (fc.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
					BufferedImage img = javax.imageio.ImageIO.read(fc.getSelectedFile());
					if (img == null) {
						komunikat = "To nie jest obraz";
					} else {
						zapamietaj();
						java.util.Arrays.fill(piksele, 0);
						for (int y = 0; y < Math.min(ROZMIAR, img.getHeight()); y++) {
							for (int x = 0; x < Math.min(ROZMIAR, img.getWidth()); x++) {
								int p = img.getRGB(x, y);
								piksele[y * ROZMIAR + x] = (p >>> 24) < 8 ? 0 : p;
							}
						}
						komunikat = "Zaimportowano " + img.getWidth() + "x" + img.getHeight() + (img.getWidth() == 64 && img.getHeight() == 64 ? "" : " (skin powinien mieć 64x64)");
					}
				} else {
					komunikat = "Anulowano";
				}
			} catch (Throwable e) {
				komunikat = "Błąd importu: " + e.getClass().getSimpleName();
			} finally {
				importTrwa = false;
			}
		}, "PteroClient-import-skina");
		t.setDaemon(true);
		t.start();
	}

	private void zapamietaj() {
		cofnij.push(piksele.clone());
		while (cofnij.size() > 30) {
			cofnij.removeLast();
		}
	}

	private void ustawPiksel(int x, int y, int c) {
		piksele[y * ROZMIAR + x] = c;
		if (lustro) {
			int[] m = lustroPunkt(x, y);
			if (m != null) {
				piksele[m[1] * ROZMIAR + m[0]] = c;
			}
		}
	}

	/** Lustro działa na przodach głowy, tułowia, rąk i nóg (lewa strona odbija się na prawą i odwrotnie). */
	private int[] lustroPunkt(int x, int y) {
		if (x >= 8 && x <= 15 && y >= 8 && y <= 15) {
			return new int[] { 23 - x, y };
		}
		if (x >= 20 && x <= 27 && y >= 20 && y <= 31) {
			return new int[] { 47 - x, y };
		}
		if (x >= 44 && x <= 47 && y >= 20 && y <= 31) {
			return new int[] { 83 - x, y + 32 };
		}
		if (x >= 36 && x <= 39 && y >= 52 && y <= 63) {
			return new int[] { 83 - x, y - 32 };
		}
		if (x >= 4 && x <= 7 && y >= 20 && y <= 31) {
			return new int[] { 27 - x, y + 32 };
		}
		if (x >= 20 && x <= 23 && y >= 52 && y <= 63) {
			return new int[] { 27 - x, y - 32 };
		}
		return null;
	}

	private void wypelnij(int sx, int sy) {
		if (sx < 0 || sy < 0 || sx >= ROZMIAR || sy >= ROZMIAR) {
			return;
		}
		int cel = piksele[sy * ROZMIAR + sx];
		int nowy = gumka ? 0 : kolor;
		if (cel == nowy) {
			return;
		}
		ArrayDeque<int[]> q = new ArrayDeque<>();
		q.add(new int[] { sx, sy });
		while (!q.isEmpty()) {
			int[] p = q.poll();
			if (p[0] < 0 || p[1] < 0 || p[0] >= ROZMIAR || p[1] >= ROZMIAR || piksele[p[1] * ROZMIAR + p[0]] != cel) {
				continue;
			}
			ustawPiksel(p[0], p[1], nowy);
			q.add(new int[] { p[0] + 1, p[1] });
			q.add(new int[] { p[0] - 1, p[1] });
			q.add(new int[] { p[0], p[1] + 1 });
			q.add(new int[] { p[0], p[1] - 1 });
		}
	}

	private String nazwaTrybu() {
		return tryb == 2 ? "  [WIADERKO]" : tryb == 3 ? "  [PIPETA]" : gumka ? "  [GUMKA]" : "  [PĘDZEL]";
	}

	private void maluj(double mx, double my) {
		int cx = (int) Math.floor((mx - x0) / komorka);
		int cy = (int) Math.floor((my - y0) / komorka);
		int r = rozmiarPedzla - 1;
		for (int dy = -r / 2; dy <= r - r / 2; dy++) {
			for (int dx = -r / 2; dx <= r - r / 2; dx++) {
				int x = cx + dx;
				int y = cy + dy;
				if (x >= 0 && y >= 0 && x < ROZMIAR && y < ROZMIAR) {
					ustawPiksel(x, y, gumka ? 0 : kolor);
				}
			}
		}
	}

	private boolean naPłótnie(double mx, double my) {
		return mx >= x0 && my >= y0 && mx < x0 + ROZMIAR * komorka && my < y0 + ROZMIAR * komorka;
	}

	private int odcien(int baza, int i) {
		float[] hsb = Color.RGBtoHSB((baza >> 16) & 255, (baza >> 8) & 255, baza & 255, null);
		float t = i / (float) (ODCIENI - 1); // 0 = ciemny, 1 = jasny
		float v = Math.max(0.15F, Math.min(1.0F, hsb[2] * (0.25F + 1.1F * t)));
		float s = Math.max(0.0F, Math.min(1.0F, hsb[1] * (1.15F - 0.5F * t)));
		return Color.HSBtoRGB(hsb[0], s, v) | 0xFF000000;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent ev, boolean podwojne) {
		double mx = ev.x();
		double my = ev.y();
		if (paleta) { // kliknięcie w paletę wybiera kolor lub ją zamyka
			for (int i = 0; i < BAZOWE.length; i++) {
				int px = paletaX + (i % 4) * 14;
				int py = paletaY + (i / 4) * 14;
				if (mx >= px && mx < px + 12 && my >= py && my < py + 12) {
					bazowy = i;
					return true;
				}
			}
			if (bazowy >= 0) {
				for (int i = 0; i < ODCIENI; i++) {
					int px = paletaX + 4 * 14 + 8;
					int py = paletaY + i * 14;
					if (mx >= px && mx < px + 24 && my >= py && my < py + 12) {
						kolor = odcien(BAZOWE[bazowy], i);
						gumka = false;
						paleta = false;
						return true;
					}
				}
			}
			paleta = false;
			return true;
		}
		if (ev.button() == 1 && naPłótnie(mx, my)) { // prawy przycisk: paleta kolorów
			paleta = true;
			bazowy = -1;
			paletaX = (int) Math.min(mx, this.width - 140);
			paletaY = (int) Math.min(my, this.height - ODCIENI * 14 - 4);
			return true;
		}
		if (ev.button() == 0 && naPłótnie(mx, my)) {
			int px = (int) Math.floor((mx - x0) / komorka);
			int py = (int) Math.floor((my - y0) / komorka);
			if (tryb == 3) {
				int c = piksele[py * ROZMIAR + px];
				if ((c >>> 24) > 8) {
					kolor = c | 0xFF000000;
					gumka = false;
				}
				tryb = 0;
				return true;
			}
			zapamietaj();
			if (tryb == 2) {
				wypelnij(px, py);
				return true;
			}
			maluje = true;
			maluj(mx, my);
			return true;
		}
		return super.mouseClicked(ev, podwojne);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent ev, double dx, double dy) {
		if (maluje && naPłótnie(ev.x(), ev.y())) {
			maluj(ev.x(), ev.y());
			return true;
		}
		return super.mouseDragged(ev, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent ev) {
		if (maluje) {
			maluje = false;
			return true;
		}
		return super.mouseReleased(ev);
	}

	private void czesc(GuiGraphicsExtractor g, int sx, int sy, int tx, int ty, int tw, int th, int s) {
		g.fill(sx, sy, sx + tw * s, sy + th * s, 0xFF444444);
		for (int y = 0; y < th; y++) {
			for (int x = 0; x < tw; x++) {
				int c = piksele[(ty + y) * ROZMIAR + tx + x];
				if ((c >>> 24) > 8) {
					g.fill(sx + x * s, sy + y * s, sx + (x + 1) * s, sy + (y + 1) * s, c | 0xFF000000);
				}
			}
		}
	}

	/** Podgląd postaci z przodu, składany z aktualnie rysowanego skina. */
	private void podglad(GuiGraphicsExtractor g) {
		int s = 3;
		int px = x0 + ROZMIAR * komorka + 16;
		int py = y0 + 12;
		if (px + 16 * s + 4 > this.width) {
			px = 120;
			py = 275;
		}
		g.text(this.minecraft.font, "Podgląd", px, py - 12, 0xFFFFFFFF, true);
		czesc(g, px + 4 * s, py, 8, 8, 8, 8, s);
		czesc(g, px + 4 * s, py + 8 * s, 20, 20, 8, 12, s);
		czesc(g, px, py + 8 * s, 44, 20, 4, 12, s);
		czesc(g, px + 12 * s, py + 8 * s, 36, 52, 4, 12, s);
		czesc(g, px + 4 * s, py + 20 * s, 4, 20, 4, 12, s);
		czesc(g, px + 8 * s, py + 20 * s, 20, 52, 4, 12, s);
	}

	/** Rysowanie płótna i palety (wywoływane przez EkranyHook po narysowaniu przycisków). */
	public void rysuj(GuiGraphicsExtractor g) {
		var font = this.minecraft.font;
		g.text(font, "Skin: " + nick + nazwaTrybu() + "   LPM = rysuj, PPM = kolory", 8, 8, 0xFFFFFFFF, true);
		for (int y = 0; y < ROZMIAR; y++) {
			for (int x = 0; x < ROZMIAR; x++) {
				int px = x0 + x * komorka;
				int py = y0 + y * komorka;
				boolean szachownica = ((x + y) & 1) == 0;
				g.fill(px, py, px + komorka, py + komorka, szachownica ? 0xFF3A3A3A : 0xFF2C2C2C);
				int c = piksele[y * ROZMIAR + x];
				if (c != 0) {
					g.fill(px, py, px + komorka, py + komorka, c);
				}
			}
		}
		for (int i = 0; i <= ROZMIAR; i += 8) { // linie co 8 pikseli (granice części skina)
			g.fill(x0 + i * komorka, y0, x0 + i * komorka + 1, y0 + ROZMIAR * komorka, 0x55FFFFFF);
			g.fill(x0, y0 + i * komorka, x0 + ROZMIAR * komorka, y0 + i * komorka + 1, 0x55FFFFFF);
		}
		podglad(g);
		g.fill(8, 234, 108, 252, 0xFF000000 | kolor);
		g.text(font, "Kolor", 114, 239, 0xFFFFFFFF, true);
		if (!komunikat.isEmpty()) {
			g.text(font, komunikat, 8, this.height - 12, 0xFFFFFF55, true);
		}
		if (paleta) {
			g.fill(paletaX - 4, paletaY - 4, paletaX + 4 * 14 + 40, paletaY + ODCIENI * 14 + 2, 0xEE000000);
			for (int i = 0; i < BAZOWE.length; i++) {
				int px = paletaX + (i % 4) * 14;
				int py = paletaY + (i / 4) * 14;
				g.fill(px, py, px + 12, py + 12, 0xFF000000 | BAZOWE[i]);
				if (i == bazowy) {
					g.fill(px - 1, py - 1, px + 13, py, 0xFFFFFFFF);
					g.fill(px - 1, py + 12, px + 13, py + 13, 0xFFFFFFFF);
				}
			}
			if (bazowy >= 0) {
				for (int i = 0; i < ODCIENI; i++) {
					int px = paletaX + 4 * 14 + 8;
					int py = paletaY + i * 14;
					g.fill(px, py, px + 24, py + 12, odcien(BAZOWE[bazowy], i));
				}
			}
		}
	}
}
