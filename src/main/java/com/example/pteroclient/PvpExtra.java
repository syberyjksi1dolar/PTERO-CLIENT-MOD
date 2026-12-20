package com.example.pteroclient;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Licznik combo (trafienia z rzędu, zeruje się po otrzymaniu obrażeń) i liczby obrażeń unoszące się nad uderzonym bytem. */
public final class PvpExtra {
	private record Wpis(double x, double y, double z, String tekst, long start) {
	}

	private static final long CZAS_MS = 1000;
	private static final List<Wpis> WPISY = new ArrayList<>();
	private static int combo;
	private static float poprzednieZdrowie = -1;
	private static LivingEntity cel;
	private static float zdrowieCelu;
	private static int tykiSledzenia;

	private PvpExtra() {
	}

	public static int combo() {
		return combo;
	}

	/** Wywoływane przy uderzeniu bytu. */
	public static void uderzenie(Entity e) {
		if (Modul.LICZNIK_COMBO.wlaczony()) {
			combo++;
		}
		if (Modul.OBRAZENIA.wlaczony() && e instanceof LivingEntity le) {
			cel = le;
			zdrowieCelu = le.getHealth();
			tykiSledzenia = 10; // przez 10 tyków sprawdzamy, czy zdrowie celu spadło
		}
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			combo = 0;
			poprzednieZdrowie = -1;
			return;
		}
		float zdrowie = mc.player.getHealth();
		if (poprzednieZdrowie >= 0 && zdrowie < poprzednieZdrowie - 0.01F) {
			combo = 0; // oberwałeś: combo się kończy
		}
		if (mc.player.isDeadOrDying()) {
			combo = 0;
		}
		poprzednieZdrowie = zdrowie;
		if (tykiSledzenia > 0 && cel != null) {
			tykiSledzenia--;
			float teraz = cel.getHealth();
			if (teraz < zdrowieCelu - 0.01F) {
				Vec3 p = cel.position();
				WPISY.add(new Wpis(p.x, p.y + cel.getBbHeight() + 0.2, p.z, String.format("-%.1f", zdrowieCelu - teraz), System.currentTimeMillis()));
				zdrowieCelu = teraz;
			} else if (teraz > zdrowieCelu) {
				zdrowieCelu = teraz;
			}
		}
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		long teraz = System.currentTimeMillis();
		WPISY.removeIf(w -> teraz - w.start() > CZAS_MS);
		if (!Modul.OBRAZENIA.wlaczony() || mc.player == null) {
			return;
		}
		for (Wpis w : WPISY) {
			double t = (teraz - w.start()) / (double) CZAS_MS;
			var p = Projekcja.rzut(mc, new Vec3(w.x(), w.y() + t * 0.6, w.z()), pt);
			if (!p.przed()) {
				continue;
			}
			int a = (int) (255 * Math.min(1.0, (1.0 - t) * 2.0));
			if (a < 8) {
				continue;
			}
			int sz = mc.font.width(w.tekst());
			g.text(mc.font, w.tekst(), (int) p.x() - sz / 2, (int) p.y(), (a << 24) | 0xFF5555, true);
		}
	}
}
