package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Rzutowanie punktu ze świata na ekran (widok z oczu gracza), żeby rysować elementy HUD przy bytach i blokach. */
public final class Projekcja {
	/** Wynik: współrzędne na ekranie (w pikselach GUI) i czy punkt jest przed graczem. */
	public record Punkt(double x, double y, boolean przed) {
	}

	private Projekcja() {
	}

	public static Punkt rzut(Minecraft mc, Vec3 swiat, float pt) {
		var p = mc.player;
		Vec3 oko = p.getEyePosition(pt);
		Vec3 przod = p.getViewVector(pt).normalize();
		Vec3 prawo = przod.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 gora = prawo.cross(przod);
		Vec3 v = swiat.subtract(oko);
		double z = v.dot(przod);
		if (z < 0.05) {
			return new Punkt(0, 0, false);
		}
		double w = mc.getWindow().getGuiScaledWidth();
		double h = mc.getWindow().getGuiScaledHeight();
		double tan = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
		double ndcX = (v.dot(prawo) / z) / (tan * (w / h));
		double ndcY = (v.dot(gora) / z) / tan;
		return new Punkt(w / 2.0 + ndcX * w / 2.0, h / 2.0 - ndcY * h / 2.0, true);
	}
}
