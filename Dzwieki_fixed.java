package com.example.pteroclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Własne dźwięki: po zabiciu, przy uderzeniu i przy niskim HP (każdy ze swoim wyborem dźwięku i głośnością). */
public final class Dzwieki {
    public enum Zdarzenie {
        ZABICIE("Po zabiciu"),
        UDERZENIE("Przy uderzeniu"),
        NISKIE_HP("Przy niskim HP");

        public final String nazwa;

        Zdarzenie(String nazwa) {
            this.nazwa = nazwa;
        }

        String klucz(String pole) {
            return "dz." + name().toLowerCase() + "." + pole;
        }
    }

    public static final String[] NAZWY = { "wył", "kliknięcie", "orb", "dzwonek", "level up", "trafienie" };
    public static final int[] GLOSNOSCI = { 25, 50, 75, 100 };

    private Dzwieki() {
    }

    public static int typ(Zdarzenie z) {
        return Math.max(0, Math.min(NAZWY.length - 1, Konfiguracja.liczba(z.klucz("typ"), 0)));
    }

    public static int glosnosc(Zdarzenie z) {
        return Konfiguracja.liczba(z.klucz("glosnosc"), 100);
    }

    public static void nastepnyTyp(Zdarzenie z) {
        Konfiguracja.ustawLiczbe(z.klucz("typ"), (typ(z) + 1) % NAZWY.length);
        Konfiguracja.zapisz();
        zagraj(z); // próbka od razu po zmianie
    }

    public static void nastepnaGlosnosc(Zdarzenie z) {
        int i = 0;
        for (int k = 0; k < GLOSNOSCI.length; k++) {
            if (GLOSNOSCI[k] == glosnosc(z)) {
                i = k;
            }
        }
        Konfiguracja.ustawLiczbe(z.klucz("glosnosc"), GLOSNOSCI[(i + 1) % GLOSNOSCI.length]);
        Konfiguracja.zapisz();
        zagraj(z);
    }

    public static void zagraj(Zdarzenie z) {
        int t = typ(z);
        if (t == 0) {
            return;
        }
        float vol = glosnosc(z) / 100.0F;
        try {
            var gestor = Minecraft.getInstance().getSoundManager();
            switch (t) {
                case 1 -> gestor.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, vol));
                case 2 -> gestor.play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, vol));
                case 3 -> gestor.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0F, vol));
                case 4 -> gestor.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F, vol));
                default -> gestor.play(SimpleSoundInstance.forUI(SoundEvents.ARROW_HIT_PLAYER, 1.0F, vol));
            }
        } catch (RuntimeException e) {
            // dźwięk jest dodatkiem, brak nie przeszkadza
        }
    }
}
