package com.example.pteroclient;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Pusty ekran edytora pozycji: elementy HUD są rysowane z ramkami w PteroClientModClient.
 * Przeciągnij element, aby go przesunąć; najedź na obrys i przeciągnij, aby zmienić rozmiar; ESC zamyka.
 */
public class PrzesuwanieScreen extends Screen {
	public PrzesuwanieScreen() {
		super(Component.literal("Przesuwanie elementów"));
	}

	@Override
	public void onClose() {
		Konfiguracja.zapisz();
		super.onClose();
	}
}
