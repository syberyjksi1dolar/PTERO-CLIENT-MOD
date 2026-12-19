package com.example.pteroclient;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Edytor pozycji: elementy HUD są rysowane z ramkami (w PteroClientModClient), a przeciągasz je myszą. */
public class PrzesuwanieScreen extends Screen {
	public PrzesuwanieScreen() {
		super(Component.literal("Przesuwanie elementów"));
	}

	@Override
	protected void init() {
		int w = 160;
		int x = this.width / 2 - w / 2;
		int y = this.height / 2 - 24;
		this.addRenderableWidget(Button.builder(Component.literal("Gotowe"), b -> {
			Konfiguracja.zapisz();
			this.minecraft.setScreen(new ModulyScreen());
		}).bounds(x, y, w, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Resetuj pozycje"), b -> Pozycje.resetuj())
				.bounds(x, y + 24, w, 20).build());
	}
}
