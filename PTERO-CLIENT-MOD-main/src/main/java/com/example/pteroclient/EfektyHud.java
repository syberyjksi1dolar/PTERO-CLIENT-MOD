package com.example.pteroclient;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;

/** Panel aktywnych efektów: ikona, nazwa i poziom, czas do końca. Przesuwany i skalowany w edytorze. */
public final class EfektyHud {
	private static final int WIERSZ = 20;
	private static final int SZEROKOSC = 130;
	private static Method blit;
	private static Object pipeline;
	private static boolean probowano;

	private EfektyHud() {
	}

	private static String czas(MobEffectInstance e) {
		if (e.isInfiniteDuration()) {
			return "∞";
		}
		int s = e.getDuration() / 20;
		return String.format("%d:%02d", s / 60, s % 60);
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, boolean edytor) {
		boolean wl = Modul.EFEKTY_PANEL.wlaczony();
		List<MobEffectInstance> lista = new ArrayList<>(mc.player.getActiveEffects());
		int wiersze = Math.max(1, lista.size());
		Pozycje.BAZA_SZER[Pozycje.Element.EFEKTY.ordinal()] = SZEROKOSC;
		Pozycje.BAZA_WYS[Pozycje.Element.EFEKTY.ordinal()] = wiersze * WIERSZ;
		Pozycje.WLACZONY[Pozycje.Element.EFEKTY.ordinal()] = wl;
		if (!wl || (lista.isEmpty() && !edytor)) {
			return;
		}
		float skala = Pozycje.skala(Pozycje.Element.EFEKTY);
		int[] poz = Pozycje.pobierz(mc, Pozycje.Element.EFEKTY, Math.round(SZEROKOSC * skala), Math.round(wiersze * WIERSZ * skala));
		g.pose().pushMatrix();
		try {
			g.pose().translate((float) poz[0], (float) poz[1]);
			g.pose().scale(skala, skala);
			if (lista.isEmpty()) {
				Wyglad.panel(g, 0, 0, SZEROKOSC, WIERSZ, Wyglad.tlo(170));
				g.text(mc.font, "(brak efektów)", 4, 6, 0xFFAAAAAA, true);
			}
			int y = 0;
			for (MobEffectInstance e : lista) {
				Wyglad.panel(g, 0, y, SZEROKOSC, WIERSZ - 1, Wyglad.tlo(170));
				Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value());
				ikona(g, id, e, 2, y + 1);
				String nazwa = e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1);
				g.text(mc.font, nazwa, 22, y + 2, 0xFFFFFFFF, true);
				g.text(mc.font, czas(e), 22, y + 11, e.getDuration() < 200 && !e.isInfiniteDuration() ? 0xFFFF5555 : 0xFFAAAAAA, true);
				y += WIERSZ;
			}
		} finally {
			g.pose().popMatrix();
		}
	}

	/** Ikona efektu z atlasu GUI (sprite mob_effect/...). API rysowania sprite'ów szukamy w locie; brak = kolorowy kwadrat. */
	private static void ikona(GuiGraphicsExtractor g, Identifier id, MobEffectInstance e, int x, int y) {
		try {
			if (!probowano) {
				probowano = true;
				Class<?> rp = Class.forName("net.minecraft.client.renderer.RenderPipelines");
				pipeline = rp.getField("GUI_TEXTURED").get(null);
				for (Method m : g.getClass().getMethods()) {
					var t = m.getParameterTypes();
					if (m.getName().equals("blitSprite") && t.length == 6 && t[1] == Identifier.class && t[0].isInstance(pipeline)) {
						blit = m;
						break;
					}
				}
			}
			if (blit != null && id != null) {
				blit.invoke(g, pipeline, Identifier.fromNamespaceAndPath(id.getNamespace(), "mob_effect/" + id.getPath()), x, y, 18, 18);
				return;
			}
		} catch (ReflectiveOperationException | RuntimeException e2) {
			blit = null;
		}
		g.fill(x, y, x + 18, y + 18, 0xFF000000 | e.getEffect().value().getColor());
	}
}
