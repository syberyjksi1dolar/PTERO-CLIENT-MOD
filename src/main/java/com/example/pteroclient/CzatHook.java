package com.example.pteroclient;

import java.lang.reflect.Proxy;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Dźwięk, gdy ktoś napisze na czacie Twój nick. Zdarzenia czatu Fabric podłączamy refleksją (jak logo w EkranyHook),
 * żeby ewentualna zmiana sygnatury nie psuła kompilacji; w razie niepowodzenia po prostu nie będzie dźwięku.
 */
public final class CzatHook {
	private static final String BAZA = "net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents";

	private CzatHook() {
	}

	public static void initialize() {
		for (String n : new String[] { "Game", "Chat" }) {
			try {
				Class<?> ev = Class.forName(BAZA);
				Class<?> iface = Class.forName(BAZA + "$" + n);
				Object event = ev.getField(n.toUpperCase()).get(null);
				Object proxy = Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[] { iface }, (p, m, a) -> {
					if (m.getDeclaringClass() == Object.class) {
						return switch (m.getName()) {
							case "toString" -> "PteroCzat";
							case "hashCode" -> System.identityHashCode(p);
							case "equals" -> p == a[0];
							default -> null;
						};
					}
					if (a != null && a.length > 0 && a[0] instanceof Component c) {
						sprawdz(c);
					}
					return null;
				});
				net.fabricmc.fabric.api.event.Event.class.getMethod("register", Object.class).invoke(event, proxy);
			} catch (ReflectiveOperationException | RuntimeException e) {
				System.err.println("[PteroClientMod] Nie udało się podłączyć czatu (" + n + "): " + e);
			}
		}
	}

	private static void sprawdz(Component c) {
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc.getUser() == null) {
				return;
			}
			String nick = mc.getUser().getName().toLowerCase();
			String t = c.getString().toLowerCase();
			int sep = t.indexOf('>');
			int dwukropek = t.indexOf(':');
			if (sep < 0 || (dwukropek >= 0 && dwukropek < sep)) {
				sep = dwukropek;
			}
			if (sep >= 0 && t.indexOf(nick, sep + 1) >= 0) { // nick w treści wiadomości, nie w nagłówku nadawcy
				mc.execute(() -> Dzwieki.zagraj(Dzwieki.Zdarzenie.WZMIANKA));
			}
		} catch (RuntimeException e) {
			// dźwięk jest dodatkiem
		}
	}
}
