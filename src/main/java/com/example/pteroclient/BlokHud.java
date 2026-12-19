package com.example.pteroclient;

import java.awt.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Blok, na który celujesz, dostaje tęczowy obrys o grubości 3 pikseli (rysowany na ekranie, tylko widoczne krawędzie). */
public final class BlokHud {
	private static final int GRUBOSC = 3; // obrys bloku w pikselach

	private BlokHud() {
	}

	private static void linia(GuiGraphicsExtractor g, double x1, double y1, double x2, double y2, int kolor) {
		int kroki = (int) Math.max(1, Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)));
		for (int i = 0; i <= kroki; i++) {
			int x = (int) Math.round(x1 + (x2 - x1) * i / kroki);
			int y = (int) Math.round(y1 + (y2 - y1) * i / kroki);
			g.fill(x - GRUBOSC / 2, y - GRUBOSC / 2, x - GRUBOSC / 2 + GRUBOSC, y - GRUBOSC / 2 + GRUBOSC, kolor);
		}
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		if (!Modul.PODSWIETLENIE_BLOKU.wlaczony() || !(mc.hitResult instanceof BlockHitResult bhr) || bhr.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos pos = bhr.getBlockPos();
		AABB box;
		try {
			box = mc.level.getBlockState(pos).getShape(mc.level, pos).bounds().move(pos);
		} catch (RuntimeException e) {
			box = new AABB(pos);
		}
		double[] xs = { box.minX, box.maxX };
		double[] ys = { box.minY, box.maxY };
		double[] zs = { box.minZ, box.maxZ };
		Vec3 oko = mc.player.getEyePosition(pt);
		// czy ściana (oś, strona 0/1) jest zwrócona do gracza
		boolean[][] przod = new boolean[3][2];
		przod[0][0] = oko.x < box.minX;
		przod[0][1] = oko.x > box.maxX;
		przod[1][0] = oko.y < box.minY;
		przod[1][1] = oko.y > box.maxY;
		przod[2][0] = oko.z < box.minZ;
		przod[2][1] = oko.z > box.maxZ;
		float obrot = (System.currentTimeMillis() % 3000) / 3000.0F;
		int idx = 0;
		// krawędzie: oś a, a pozostałe dwie osie (b, c) przyjmują wartości 0/1
		for (int a = 0; a < 3; a++) {
			int b = (a + 1) % 3;
			int c = (a + 2) % 3;
			for (int vb = 0; vb < 2; vb++) {
				for (int vc = 0; vc < 2; vc++) {
					idx++;
					if (!przod[b][vb] && !przod[c][vc]) {
						continue;
					}
					double[] p1 = new double[3];
					double[] p2 = new double[3];
					for (int k = 0; k < 2; k++) {
						double[] p = k == 0 ? p1 : p2;
						p[a] = k == 0 ? (a == 0 ? xs[0] : a == 1 ? ys[0] : zs[0]) : (a == 0 ? xs[1] : a == 1 ? ys[1] : zs[1]);
						p[b] = b == 0 ? xs[vb] : b == 1 ? ys[vb] : zs[vb];
						p[c] = c == 0 ? xs[vc] : c == 1 ? ys[vc] : zs[vc];
					}
					var s1 = Projekcja.rzut(mc, new Vec3(p1[0], p1[1], p1[2]), pt);
					var s2 = Projekcja.rzut(mc, new Vec3(p2[0], p2[1], p2[2]), pt);
					if (!s1.przed() || !s2.przed()) {
						continue;
					}
					int kolor = Color.HSBtoRGB((idx / 12.0F + obrot) % 1.0F, 1.0F, 1.0F) | 0xFF000000;
					linia(g, s1.x(), s1.y(), s2.x(), s2.y(), kolor);
				}
			}
		}
	}
}
