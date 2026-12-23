package com.example.pteroclient;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Znaczniki współrzędnych, minimapa, timer TNT, edytor scoreboardu i zoom. */
public final class Swiat {
	public static final String[] KOLORY_NAZWY = { "czerwony", "pomarańczowy", "żółty", "zielony", "cyjan", "niebieski", "fioletowy", "biały" };
	public static final int[] KOLORY = { 0xFFFF4444, 0xFFFF9933, 0xFFFFEE44, 0xFF55DD55, 0xFF44DDDD, 0xFF4488FF, 0xFFAA55FF, 0xFFFFFFFF };
	public static final int MAX_ZNACZNIKOW = 30;

	private Swiat() {
	}

	// ---------- refleksja ----------
	static Object refl(Object o, String nazwa, Object... arg) {
		if (o == null) {
			return null;
		}
		for (Method m : o.getClass().getMethods()) {
			if (m.getName().equals(nazwa) && m.getParameterCount() == arg.length) {
				try {
					return m.invoke(o, arg);
				} catch (ReflectiveOperationException | RuntimeException e) {
					// próbujemy kolejną metodę o tej nazwie
				}
			}
		}
		return null;
	}

	// ---------- znaczniki ----------
	public static int liczbaZnacznikow() {
		return Math.max(0, Math.min(MAX_ZNACZNIKOW, Konfiguracja.liczba("wp.n", 0)));
	}

	public static String zNazwa(int i) {
		return Konfiguracja.tekst("wp." + i + ".nazwa", "?");
	}

	public static int zX(int i) {
		return Konfiguracja.liczba("wp." + i + ".x", 0);
	}

	public static int zY(int i) {
		return Konfiguracja.liczba("wp." + i + ".y", 64);
	}

	public static int zZ(int i) {
		return Konfiguracja.liczba("wp." + i + ".z", 0);
	}

	public static int zKolor(int i) {
		return Math.max(0, Math.min(KOLORY.length - 1, Konfiguracja.liczba("wp." + i + ".kolor", 0)));
	}

	public static int maxY() {
		return Konfiguracja.liczba("wp.maxy", 320);
	}

	public static boolean zapiszZnacznik(int i, String nazwa, int x, int y, int z, int kolor) {
		int ile = liczbaZnacznikow();
		int idx = i < 0 ? ile : i;
		if (idx >= MAX_ZNACZNIKOW || idx > ile) {
			return false;
		}
		Konfiguracja.ustawTekst("wp." + idx + ".nazwa", nazwa == null || nazwa.isBlank() ? "Znacznik " + (idx + 1) : nazwa.trim());
		Konfiguracja.ustawLiczbe("wp." + idx + ".x", x);
		Konfiguracja.ustawLiczbe("wp." + idx + ".y", Math.min(y, maxY()));
		Konfiguracja.ustawLiczbe("wp." + idx + ".z", z);
		Konfiguracja.ustawLiczbe("wp." + idx + ".kolor", kolor);
		if (idx == ile) {
			Konfiguracja.ustawLiczbe("wp.n", ile + 1);
		}
		Konfiguracja.zapisz();
		return true;
	}

	public static void nastepnyKolorZnacznika(int i) {
		Konfiguracja.ustawLiczbe("wp." + i + ".kolor", (zKolor(i) + 1) % KOLORY.length);
		Konfiguracja.zapisz();
	}

	public static void usunZnacznik(int i) {
		int ile = liczbaZnacznikow();
		for (int k = i; k < ile - 1; k++) {
			Konfiguracja.ustawTekst("wp." + k + ".nazwa", zNazwa(k + 1));
			Konfiguracja.ustawLiczbe("wp." + k + ".x", zX(k + 1));
			Konfiguracja.ustawLiczbe("wp." + k + ".y", zY(k + 1));
			Konfiguracja.ustawLiczbe("wp." + k + ".z", zZ(k + 1));
			Konfiguracja.ustawLiczbe("wp." + k + ".kolor", zKolor(k + 1));
		}
		if (ile > 0) {
			Konfiguracja.ustawLiczbe("wp.n", ile - 1);
		}
		Konfiguracja.zapisz();
	}

	private static void rysujZnaczniki(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		if (!Modul.ZNACZNIKI.wlaczony()) {
			return;
		}
		Vec3 oko = mc.player.getEyePosition(pt);
		for (int i = 0; i < liczbaZnacznikow(); i++) {
			Vec3 poz = new Vec3(zX(i) + 0.5, Math.min(zY(i), maxY()), zZ(i) + 0.5);
			int kolor = KOLORY[zKolor(i)];
			// pionowa smuga nad znacznikiem
			for (int k = 0; k <= 16; k++) {
				var pk = Projekcja.rzut(mc, poz.add(0, k * 2.5, 0), pt);
				if (pk.przed()) {
					g.fill((int) pk.x(), (int) pk.y(), (int) pk.x() + 1, (int) pk.y() + 2, (0x66 << 24) | (kolor & 0xFFFFFF));
				}
			}
			var p = Projekcja.rzut(mc, poz, pt);
			if (!p.przed()) {
				continue;
			}
			int px = (int) p.x();
			int py = (int) p.y();
			for (int dy = -5; dy <= 5; dy++) {
				int pol = 5 - Math.abs(dy);
				g.fill(px - pol, py + dy, px + pol + 1, py + dy + 1, kolor);
			}
			String nazwa = zNazwa(i);
			String dyst = Math.round(oko.distanceTo(poz)) + " m";
			g.text(mc.font, nazwa, px - mc.font.width(nazwa) / 2, py - 18, kolor, true);
			g.text(mc.font, dyst, px - mc.font.width(dyst) / 2, py + 9, 0xFFFFFFFF, true);
		}
	}

	// ---------- timer TNT ----------
	public static String nazwaTnt() {
		return Konfiguracja.tekst("tnt.nazwa", "TNT");
	}

	public static void ustawNazweTnt(String n) {
		Konfiguracja.ustawTekst("tnt.nazwa", n == null || n.isBlank() ? "TNT" : n);
		Konfiguracja.zapisz();
	}

	private static void rysujTnt(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		if (!Modul.TNT_TIMER.wlaczony()) {
			return;
		}
		var okolica = mc.player.getBoundingBox().inflate(64.0);
		for (var tnt : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.PrimedTnt.class, okolica)) {
			var p = Projekcja.rzut(mc, tnt.position().add(0, tnt.getBbHeight() + 0.6, 0), pt);
			if (!p.przed()) {
				continue;
			}
			int fuse = tnt.getFuse();
			String t = nazwaTnt() + " " + String.format("%.1f s", Math.max(0, fuse - pt) / 20.0);
			int kolor = fuse < 20 ? 0xFFFF5555 : fuse < 50 ? 0xFFFFAA33 : 0xFFFFFFFF;
			g.text(mc.font, t, (int) p.x() - mc.font.width(t) / 2, (int) p.y(), kolor, true);
		}
	}

	// ---------- minimapa ----------
	private static final int ROZ = 64;
	private static final int[] MAPA = new int[ROZ * ROZ];
	private static final int[] WYS = new int[ROZ * ROZ];
	private static int mapaTyk;
	private static Field poleKolor;

	public static int kolorStrzalki() {
		return Math.max(0, Math.min(KOLORY.length - 1, Konfiguracja.liczba("mapa.strzalka", 0)));
	}

	public static void nastepnyKolorStrzalki() {
		Konfiguracja.ustawLiczbe("mapa.strzalka", (kolorStrzalki() + 1) % KOLORY.length);
		Konfiguracja.zapisz();
	}

	private static int kolorBloku(Minecraft mc, BlockPos pos) {
		try {
			var stan = mc.level.getBlockState(pos);
			Object mapColor = stan.getMapColor(mc.level, pos);
			if (poleKolor == null) {
				poleKolor = mapColor.getClass().getField("col");
			}
			return 0xFF000000 | ((Integer) poleKolor.get(mapColor));
		} catch (ReflectiveOperationException | RuntimeException e) {
			return 0xFF555555;
		}
	}

	private static void odswiezMape(Minecraft mc) {
		BlockPos gracz = mc.player.blockPosition();
		boolean nether = mc.level.dimension().toString().toLowerCase().contains("nether");
		int minY = mc.level.getMinY();
		for (int j = 0; j < ROZ; j++) {
			for (int i = 0; i < ROZ; i++) {
				int wx = gracz.getX() - ROZ / 2 + i;
				int wz = gracz.getZ() - ROZ / 2 + j;
				Object ma = refl(mc.level.getChunkSource(), "hasChunk", wx >> 4, wz >> 4);
				boolean zaladowany = ma instanceof Boolean b ? b : true;
				if (!zaladowany) {
					MAPA[j * ROZ + i] = 0;
					WYS[j * ROZ + i] = minY;
					continue;
				}
				int y = nether ? gracz.getY() + 2 : mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
				BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos(wx, y, wz);
				while (y > minY && mc.level.getBlockState(mp.set(wx, y, wz)).isAir()) {
					y--;
				}
				int c = kolorBloku(mc, mp.set(wx, y, wz));
				WYS[j * ROZ + i] = y;
				if (j > 0) {
					int d = y - WYS[(j - 1) * ROZ + i];
					float m = d > 0 ? 1.15F : d < 0 ? 0.8F : 1.0F;
					int r = Math.min(255, (int) (((c >> 16) & 255) * m));
					int gg = Math.min(255, (int) (((c >> 8) & 255) * m));
					int b = Math.min(255, (int) ((c & 255) * m));
					c = 0xFF000000 | (r << 16) | (gg << 8) | b;
				}
				MAPA[j * ROZ + i] = c;
			}
		}
	}

	private static void rysujMinimape(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		int e = Pozycje.Element.MINIMAPA.ordinal();
		Pozycje.BAZA_SZER[e] = ROZ + 2;
		Pozycje.BAZA_WYS[e] = ROZ + 2;
		Pozycje.WLACZONY[e] = Modul.MINIMAPA.wlaczony();
		if (!Modul.MINIMAPA.wlaczony()) {
			return;
		}
		float s = Pozycje.skala(Pozycje.Element.MINIMAPA);
		int[] p = Pozycje.pobierz(mc, Pozycje.Element.MINIMAPA, Math.round((ROZ + 2) * s), Math.round((ROZ + 2) * s));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) p[0], (float) p[1]);
			g.pose().scale(s, s);
			g.fill(0, 0, ROZ + 2, ROZ + 2, 0xFF000000);
			for (int j = 0; j < ROZ; j++) {
				int i = 0;
				while (i < ROZ) {
					int c = MAPA[j * ROZ + i];
					int k = i + 1;
					while (k < ROZ && MAPA[j * ROZ + k] == c) {
						k++;
					}
					if (c != 0) {
						g.fill(1 + i, 1 + j, 1 + k, 2 + j, c);
					}
					i = k;
				}
			}
			// strzałka kierunku patrzenia (mapa: północ u góry)
			double rad = Math.toRadians(mc.player.getYRot());
			double dx = -Math.sin(rad);
			double dz = Math.cos(rad);
			int kolor = KOLORY[kolorStrzalki()];
			double cx = 1 + ROZ / 2.0;
			double cy = 1 + ROZ / 2.0;
			double tx = cx + dx * 6;
			double ty = cy + dz * 6;
			for (int k = 0; k <= 12; k++) {
				double t = k / 12.0;
				g.fill((int) (cx + (tx - cx) * t) - 1, (int) (cy + (ty - cy) * t) - 1, (int) (cx + (tx - cx) * t) + 1, (int) (cy + (ty - cy) * t) + 1, kolor);
			}
			for (int skrzydlo = -1; skrzydlo <= 1; skrzydlo += 2) {
				double wx = tx - dx * 4 + (-dz) * 3 * skrzydlo;
				double wz = ty - dz * 4 + dx * 3 * skrzydlo;
				for (int k = 0; k <= 8; k++) {
					double t = k / 8.0;
					g.fill((int) (tx + (wx - tx) * t), (int) (ty + (wz - ty) * t), (int) (tx + (wx - tx) * t) + 2, (int) (ty + (wz - ty) * t) + 2, kolor);
				}
			}
		} finally {
			g.pose().popMatrix();
		}
	}

	// ---------- scoreboard ----------
	public static boolean scoreboardUkryty() {
		return Konfiguracja.liczba("sb.ukryty", 0) != 0;
	}

	public static void przelaczScoreboard() {
		Konfiguracja.ustawLiczbe("sb.ukryty", scoreboardUkryty() ? 0 : 1);
		Konfiguracja.zapisz();
	}

	private static Method metodaHud;

	private static void wywolajOryginal(Object original, GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker dt) {
		try {
			if (metodaHud == null) {
				for (Method m : HudElement.class.getMethods()) {
					if (Modifier.isAbstract(m.getModifiers()) && m.getParameterCount() == 2) {
						metodaHud = m;
					}
				}
			}
			metodaHud.invoke(original, g, dt);
		} catch (ReflectiveOperationException | RuntimeException e) {
			// scoreboard pozostanie niewidoczny tylko przy błędzie wywołania
		}
	}

	private static void rysujScoreboard(Object original, GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!Modul.SCOREBOARD_EDYTOR.wlaczony() || mc.player == null) {
			wywolajOryginal(original, g, dt);
			return;
		}
		if (scoreboardUkryty()) {
			return;
		}
		int e = Pozycje.Element.SCOREBOARD.ordinal();
		float s = Pozycje.skala(Pozycje.Element.SCOREBOARD);
		int[] p = Pozycje.pobierz(mc, Pozycje.Element.SCOREBOARD, Math.round(Pozycje.BAZA_SZER[e] * s), Math.round(Pozycje.BAZA_WYS[e] * s));
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		float prawa = p[0] + Pozycje.BAZA_SZER[e] * s + 6;
		float srodek = p[1] + Pozycje.BAZA_WYS[e] * s / 2.0F;
		g.pose().pushMatrix();
		try {
			g.pose().translate(prawa, srodek);
			g.pose().scale(s, s);
			g.pose().translate((float) -sw, (float) -sh / 2.0F);
			wywolajOryginal(original, g, dt);
		} finally {
			g.pose().popMatrix();
		}
	}

	/** Podmienia wbudowany element HUD scoreboardu na wersję z przesunięciem i skalą (refleksja: nazwy w Fabric API mogą się różnić). */
	public static void zainicjujScoreboard() {
		try {
			Object id = null;
			for (Field f : net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.class.getFields()) {
				if (f.getName().contains("SCORE") && Modifier.isStatic(f.getModifiers())) {
					id = f.get(null);
				}
			}
			if (id == null) {
				System.err.println("[PteroClientMod] Nie znaleziono elementu HUD scoreboardu; edytor scoreboardu nie zadziała.");
				return;
			}
			java.util.function.Function<Object, Object> fun = original -> {
				HudElement w = (g, dt) -> rysujScoreboard(original, g, dt);
				return w;
			};
			for (Method m : net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.class.getMethods()) {
				if (m.getName().equals("replaceElement") && m.getParameterCount() == 2) {
					m.invoke(null, id, fun);
					return;
				}
			}
			System.err.println("[PteroClientMod] Brak metody replaceElement w Fabric API; edytor scoreboardu nie zadziała.");
		} catch (ReflectiveOperationException | RuntimeException e) {
			System.err.println("[PteroClientMod] Edytor scoreboardu: " + e);
		}
	}

	// ---------- zoom ----------
	public static final double[] POZIOMY_ZOOMU = { 2, 3, 4, 6, 8 };
	private static boolean zoomAktywny;
	private static double zoomBaza;
	private static double zoomBiezacy;
	private static volatile boolean klawiszZoomuWcisniety;

	public static int klawiszZoomu() {
		return Konfiguracja.liczba("zoom.klawisz", 82); // R
	}

	public static double poziomZoomu() {
		return Math.max(1.2, Math.min(8.0, Konfiguracja.liczba("zoom.poziom", 300) / 100.0));
	}

	public static void ustawPoziomZoomu(double p) {
		Konfiguracja.ustawLiczbe("zoom.poziom", (int) Math.round(Math.max(1.2, Math.min(8.0, p)) * 100));
		Konfiguracja.zapisz();
	}

	public static void nastepnyPoziomZoomu() {
		int i = 0;
		for (int k = 0; k < POZIOMY_ZOOMU.length; k++) {
			if (Math.abs(POZIOMY_ZOOMU[k] - poziomZoomu()) < 0.01) {
				i = k;
			}
		}
		ustawPoziomZoomu(POZIOMY_ZOOMU[(i + 1) % POZIOMY_ZOOMU.length]);
	}

	/** Kółko myszy zmienia poziom zoomu, gdy zoom jest aktywny; w innym razie przekazujemy zdarzenie grze. */
	public static void zainicjujScroll(Minecraft mc) {
		try {
			Object okno = mc.getWindow();
			Object h = refl(okno, "handle");
			if (!(h instanceof Long)) {
				h = refl(okno, "getWindow");
			}
			if (!(h instanceof Long uchwyt)) {
				System.err.println("[PteroClientMod] Nie udało się pobrać uchwytu okna; kółko myszy nie zmieni zoomu.");
				return;
			}
			org.lwjgl.glfw.GLFWScrollCallback poprzedni = GLFW.glfwSetScrollCallback(uchwyt, null);
			GLFW.glfwSetScrollCallback(uchwyt, (w, x, y) -> {
				if (klawiszZoomuWcisniety && zoomAktywny && Modul.ZOOM.wlaczony() && y != 0) {
					ustawPoziomZoomu(poziomZoomu() * (y > 0 ? 1.15 : 1 / 1.15));
				} else if (FreeLook.aktywny() && y != 0) {
					FreeLook.zmienDystans(y);
				} else if (poprzedni != null) {
					poprzedni.invoke(w, x, y);
				}
			});
		} catch (RuntimeException | LinkageError e) {
			System.err.println("[PteroClientMod] Scroll zoomu: " + e);
		}
	}

	public static void przywrocZoom() {
		if (zoomAktywny) {
			try {
				Minecraft.getInstance().options.fov().set((int) Math.round(zoomBaza));
			} catch (RuntimeException e) {
				// ignorujemy
			}
			zoomAktywny = false;
		}
	}

	private static void tickZoom(Minecraft mc) {
		boolean wcisniety = Modul.ZOOM.wlaczony() && mc.screen == null && InputConstants.isKeyDown(mc.getWindow(), klawiszZoomu());
		klawiszZoomuWcisniety = wcisniety;
		if (wcisniety && !zoomAktywny) {
			zoomBaza = mc.options.fov().get();
			zoomBiezacy = zoomBaza;
			zoomAktywny = true;
		}
		if (!zoomAktywny) {
			return;
		}
		double docel = wcisniety ? Math.max(30.0, Math.min(zoomBaza, zoomBaza / poziomZoomu())) : zoomBaza;
		zoomBiezacy += (docel - zoomBiezacy) * 0.4;
		mc.options.fov().set((int) Math.round(zoomBiezacy));
		if (!wcisniety && Math.abs(zoomBiezacy - zoomBaza) < 1.0) {
			mc.options.fov().set((int) Math.round(zoomBaza));
			zoomAktywny = false;
		}
	}

	// ---------- tick i rysowanie ----------
	public static void tick(Minecraft mc) {
		tickZoom(mc);
		FreeLook.tick(mc);
		if (mc.player == null || mc.level == null) {
			return;
		}
		mapaTyk++;
		if (Modul.MINIMAPA.wlaczony() && mapaTyk % 5 == 0) {
			try {
				odswiezMape(mc);
			} catch (RuntimeException e) {
				System.err.println("[PteroClientMod] Minimapa: " + e);
			}
		}
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		int es = Pozycje.Element.SCOREBOARD.ordinal();
		Pozycje.BAZA_SZER[es] = 100;
		Pozycje.BAZA_WYS[es] = 80;
		Pozycje.WLACZONY[es] = Modul.SCOREBOARD_EDYTOR.wlaczony() && !scoreboardUkryty();
		rysujMinimape(g, mc, pt);
		rysujZnaczniki(g, mc, pt);
		rysujTnt(g, mc, pt);
	}
}
