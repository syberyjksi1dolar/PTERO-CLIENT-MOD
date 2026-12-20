package com.example.pteroclient;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

/**
 * Rysuje logo na wierzchu każdego ekranu. Nazwa zdarzenia "po narysowaniu ekranu" zmieniała się między wersjami,
 * więc szukamy go w locie (bez tego mod mógłby się nie skompilować); gdyby się nie udało, logo po prostu się nie pokaże.
 */
public final class EkranyHook {
	private EkranyHook() {
	}

	public static void initialize() {
		ScreenEvents.AFTER_INIT.register((client, screen, szer, wys) -> podlacz(screen));
	}

	private static void podlacz(Object screen) {
		try {
			for (Method m : ScreenEvents.class.getDeclaredMethods()) {
				String n = m.getName().toLowerCase();
				if (!n.startsWith("after") || !(n.contains("render") || n.contains("extract") || n.contains("draw"))
						|| m.getParameterCount() != 1 || !java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
					continue;
				}
				Object event = m.invoke(null, screen);
				Class<?> iface = null;
				for (Class<?> c : ScreenEvents.class.getDeclaredClasses()) {
					String cn = c.getSimpleName().toLowerCase();
					if (c.isInterface() && cn.startsWith("after") && (cn.contains("render") || cn.contains("extract") || cn.contains("draw"))) {
						iface = c;
						break;
					}
				}
				if (event == null || iface == null) {
					continue;
				}
				Object proxy = Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[] { iface }, (p, method, args) -> {
					if (method.getDeclaringClass() == Object.class) {
						return method.getName().equals("toString") ? "PteroLogo" : null;
					}
					for (Object a : args) {
						if (a != null && a.getClass().getSimpleName().contains("GuiGraphics")) {
							Logo.rysuj((net.minecraft.client.gui.GuiGraphicsExtractor) a);
							break;
						}
					}
					return null;
				});
				// Metodę bierzemy z publicznego interfejsu Event (klasa implementacji jest niepubliczna i wywołanie by się nie udało).
				net.fabricmc.fabric.api.event.Event.class.getMethod("register", Object.class).invoke(event, proxy);
				return;
			}
			System.err.println("[PteroClient] Nie znaleziono zdarzenia rysowania ekranu; logo się nie pokaże.");
		} catch (ReflectiveOperationException | RuntimeException e) {
			System.err.println("[PteroClient] Nie udało się podłączyć logo do ekranów: " + e);
		}
	}
}
