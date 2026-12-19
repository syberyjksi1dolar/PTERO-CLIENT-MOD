package com.example.pteroclient;

import java.awt.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Tęczowe koło wokół uderzonego bytu (3 s) i czerwone podświetlenie bytu, na którego celujesz. */
public final class Efekty {
	public static final long KOLO_MS = 3000;
	private static final int GRUBOSC = 3; // ani za chude, ani za grube
	private static long ostatnieUderzenie = 0;
	private static Entity uderzony;
	private static Entity podswietlony;

	private Efekty() {
	}

	public static void uderzenie(Entity cel) {
		ostatnieUderzenie = System.currentTimeMillis();
		uderzony = cel;
	}

	/** Koło wokół bytu: obraca się, a po 3 sekundach od uderzenia znika. */
	public static void rysujKolo(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		long wiek = System.currentTimeMillis() - ostatnieUderzenie;
		if (!Modul.TECZOWE_KOLO.wlaczony() || uderzony == null || wiek > KOLO_MS || uderzony.isRemoved()) {
			return;
		}
		// Koło tylko wokół żywego, widocznego bytu w pobliżu (nie wokół kogoś za ścianą, daleko albo niewidzialnego).
		if (!uderzony.isAlive() || uderzony == mc.player || uderzony.isInvisible() || uderzony.distanceTo(mc.player) > 10.0F
				|| !mc.player.hasLineOfSight(uderzony)) {
			return;
		}
		Vec3 pos = uderzony.getPosition(pt);
		double h = uderzony.getBbHeight();
		var srodek = Projekcja.rzut(mc, pos.add(0, h / 2.0, 0), pt);
		var gora = Projekcja.rzut(mc, pos.add(0, h, 0), pt);
		var dol = Projekcja.rzut(mc, pos, pt);
		if (!srodek.przed() || !gora.przed() || !dol.przed()) {
			return;
		}
		double promien = Math.max(14.0, Math.abs(dol.y() - gora.y()) / 2.0 * 1.15);
		int segmenty = (int) Math.max(60, Math.min(240, promien * 2.5));
		float obrot = (System.currentTimeMillis() % 2000) / 2000.0F;
		for (int i = 0; i < segmenty; i++) {
			double kat = 2 * Math.PI * i / segmenty;
			int x = (int) Math.round(srodek.x() + Math.cos(kat) * promien);
			int y = (int) Math.round(srodek.y() + Math.sin(kat) * promien);
			int rgb = Color.HSBtoRGB(((float) i / segmenty + obrot) % 1.0F, 1.0F, 1.0F) | 0xFF000000;
			g.fill(x - GRUBOSC / 2, y - GRUBOSC / 2, x - GRUBOSC / 2 + GRUBOSC, y - GRUBOSC / 2 + GRUBOSC, rgb);
		}
	}

	/** Byt na celowniku świeci na czerwono (podświetlenie po stronie klienta); po zejściu z celu wraca do normy. */
	public static void tickCel(Minecraft mc) {
		Entity cel = Modul.CZERWONY_CEL.wlaczony() ? mc.crosshairPickEntity : null;
		if (cel == podswietlony) {
			return;
		}
		try {
			if (podswietlony != null) {
				podswietlony.setGlowingTag(false);
			}
			if (cel != null) {
				cel.setGlowingTag(true);
			}
		} catch (RuntimeException e) {
			System.err.println("[PteroClientMod] Czerwony cel: " + e);
		}
		podswietlony = cel;
	}
}
