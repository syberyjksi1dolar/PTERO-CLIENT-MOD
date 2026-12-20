package com.example.pteroclient;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Nad bytem, na którego celujesz: głowa skina (gracze), nick albo id bytu, serca (teraz/maks.), zbroja i itemy w rękach. */
public final class InfoCelu {
	private record Linia(String tekst, int kolor, ItemStack ikona) {
		Linia(String tekst, int kolor) {
			this(tekst, kolor, ItemStack.EMPTY);
		}

		int wysokosc() {
			return ikona.isEmpty() ? 10 : 17;
		}
	}

	private InfoCelu() {
	}

	private static String wytrzymalosc(ItemStack s) {
		if (s.isEmpty()) {
			return "-";
		}
		String nazwa = s.getHoverName().getString();
		if (s.getMaxDamage() > 0) {
			return nazwa + " " + (s.getMaxDamage() - s.getDamageValue()) + "/" + s.getMaxDamage();
		}
		return nazwa;
	}

	public static void rysuj(GuiGraphicsExtractor g, Minecraft mc, float pt) {
		Entity cel = mc.crosshairPickEntity;
		if (!Modul.INFO_CELU.wlaczony() || cel == null || cel.isRemoved()) {
			return;
		}
		boolean gracz = cel instanceof AbstractClientPlayer;
		String nick = gracz ? cel.getName().getString() : BuiltInRegistries.ENTITY_TYPE.getKey(cel.getType()).toString();
		List<Linia> linie = new ArrayList<>();
		linie.add(new Linia(nick, 0xFFFFFFFF));
		if (cel instanceof LivingEntity le) {
			linie.add(new Linia(String.format("Serca: %.1f / %.1f", le.getHealth() / 2.0F, le.getMaxHealth() / 2.0F), 0xFFFF5555));
			String[] nazwy = { "Hełm", "Napierśnik", "Spodnie", "Buty" };
			EquipmentSlot[] sloty = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
			for (int i = 0; i < sloty.length; i++) {
				ItemStack s = le.getItemBySlot(sloty[i]);
				if (!s.isEmpty()) {
					linie.add(new Linia(wytrzymalosc(s), 0xFFAAAAAA, s));
				}
			}
			if (!le.getMainHandItem().isEmpty()) {
				linie.add(new Linia(wytrzymalosc(le.getMainHandItem()), 0xFFFFFF55, le.getMainHandItem()));
			}
			if (!le.getOffhandItem().isEmpty()) {
				linie.add(new Linia(wytrzymalosc(le.getOffhandItem()) + " (2. ręka)", 0xFFFFFF55, le.getOffhandItem()));
			}
		}
		Vec3 pos = cel.getPosition(pt);
		var gora = Projekcja.rzut(mc, pos.add(0, cel.getBbHeight() + 0.3, 0), pt);
		if (!gora.przed()) {
			return;
		}
		int szer = 0;
		for (Linia l : linie) {
			szer = Math.max(szer, mc.font.width(l.tekst()) + (l.ikona().isEmpty() ? 0 : 18));
		}
		int glowa = gracz ? 18 : 0;
		szer += 8 + glowa;
		int wys = 6;
		for (Linia l : linie) {
			wys += l.wysokosc();
		}
		if (gracz) {
			wys += 6;
		}
		int x = (int) gora.x() - szer / 2;
		int y = (int) gora.y() - wys;
		Wyglad.panel(g, x, y, szer, wys, Wyglad.tlo(170));
		if (gracz) {
			glowa(g, (AbstractClientPlayer) cel, x + 3, y + 3, 14);
		}
		int ty = y + 4;
		for (int i = 0; i < linie.size(); i++) {
			Linia l = linie.get(i);
			if (!l.ikona().isEmpty()) {
				g.item(l.ikona(), x + 3, ty);
				g.text(mc.font, l.tekst(), x + 22, ty + 4, l.kolor(), true);
			} else {
				g.text(mc.font, l.tekst(), x + 4 + (i == 0 ? glowa : 0), i == 0 && gracz ? ty + 3 : ty, l.kolor(), true);
			}
			ty += l.wysokosc();
			if (i == 0 && gracz) {
				ty += 6; // pod głową
			}
		}
	}

	/** Głowa skina. API do rysowania twarzy zmienia się między wersjami, więc szukamy go w locie; brak = bez głowy. */
	private static boolean glowaProbowana;
	private static Method glowaMetoda;

	private static void glowa(GuiGraphicsExtractor g, AbstractClientPlayer p, int x, int y, int rozmiar) {
		try {
			if (!glowaProbowana) {
				glowaProbowana = true;
				for (String nazwaKlasy : new String[] { "net.minecraft.client.gui.components.PlayerFaceExtractor",
						"net.minecraft.client.gui.components.PlayerFaceRenderer" }) {
					try {
						for (Method m : Class.forName(nazwaKlasy).getDeclaredMethods()) {
							var t = m.getParameterTypes();
							if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) && t.length == 5 && t[0].isAssignableFrom(g.getClass())
									&& t[1].getSimpleName().equals("PlayerSkin") && t[2] == int.class && t[3] == int.class && t[4] == int.class) {
								m.setAccessible(true);
								glowaMetoda = m;
								break;
							}
						}
					} catch (ClassNotFoundException e) {
						// próbujemy następnej nazwy
					}
					if (glowaMetoda != null) {
						break;
					}
				}
			}
			if (glowaMetoda != null) {
				glowaMetoda.invoke(null, g, p.getSkin(), x, y, rozmiar);
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			glowaMetoda = null;
		}
	}
}
