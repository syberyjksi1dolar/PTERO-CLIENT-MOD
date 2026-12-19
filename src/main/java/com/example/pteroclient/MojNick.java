package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Ikona PteroClient obok twojego nicku: nad głową, na liście graczy (TAB) i w czacie.
 * Robimy to klientowym "zespołem" z prefiksem (znak \uE000 to ikona z czcionki moda). Widzisz ją tylko Ty,
 * bo mod działa po stronie klienta; jeśli serwer przypisał Cię do własnego zespołu, nic nie zmieniamy.
 */
public final class MojNick {
	public static final String IKONA = "\uE000";
	private static final String NAZWA_ZESPOLU = "pteroclient_ja";

	private MojNick() {
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.player.tickCount % 20 != 0) {
			return;
		}
		try {
			Scoreboard sb = mc.level.getScoreboard();
			String nick = mc.player.getScoreboardName();
			PlayerTeam obecny = sb.getPlayersTeam(nick);
			if (obecny != null && !NAZWA_ZESPOLU.equals(obecny.getName())) {
				return; // serwer ma własny zespół gracza: nie ruszamy
			}
			PlayerTeam team = sb.getPlayerTeam(NAZWA_ZESPOLU);
			if (team == null) {
				team = sb.addPlayerTeam(NAZWA_ZESPOLU);
			}
			team.setPlayerPrefix(Component.literal(IKONA + " "));
			if (obecny == null) {
				sb.addPlayerToPlayerTeam(nick, team);
			}
		} catch (RuntimeException e) {
			System.err.println("[PteroClient] Ikona przy nicku: " + e);
		}
	}
}
