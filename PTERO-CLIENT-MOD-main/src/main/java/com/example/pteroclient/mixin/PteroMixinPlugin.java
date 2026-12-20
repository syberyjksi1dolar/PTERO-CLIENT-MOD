package com.example.pteroclient.mixin;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.objectweb.asm.tree.ClassNode;

/**
 * Zabezpieczenie: mixin ruchu miecza stosujemy tylko wtedy, gdy w klasie gry faktycznie jest oczekiwana metoda
 * (nazwa + opis). Jeśli nie ma, mixin jest pomijany (gra startuje normalnie) i w logu zostaje informacja.
 */
public class PteroMixinPlugin implements IMixinConfigPlugin {
	private static final String KLASA = "net/minecraft/client/renderer/ItemInHandRenderer.class";
	private static final String METODA = "applyItemArmAttackTransform";
	private static final String OPIS = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V";

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		try (InputStream in = PteroMixinPlugin.class.getClassLoader().getResourceAsStream(KLASA)) {
			if (in == null) {
				System.err.println("[PteroClientMod] Mixin ruchu miecza pominięty: nie znaleziono klasy ItemInHandRenderer.");
				return false;
			}
			byte[] bajty = in.readAllBytes();
			try {
				// Diagnostyka: wypisz do logu metody renderera ręki o interesujących nazwach (pomaga dopasować mixin do tej wersji gry).
				new org.objectweb.asm.ClassReader(bajty).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
					@Override
					public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exc) {
						String n = name.toLowerCase();
						if (n.contains("transform") || n.contains("attack") || n.contains("swing") || n.contains("renderarm") || n.contains("renderplayerarm")) {
							System.err.println("[PteroClientMod] ItemInHandRenderer metoda: " + name + desc);
						}
						return null;
					}
				}, org.objectweb.asm.ClassReader.SKIP_CODE);
			} catch (RuntimeException e) {
				System.err.println("[PteroClientMod] Diagnostyka ItemInHandRenderer nie powiodła się: " + e);
			}
			String tekst = new String(bajty, StandardCharsets.ISO_8859_1);
			boolean metoda = tekst.contains(METODA);
			boolean opis = tekst.contains(OPIS);
			if (!metoda || !opis) {
				System.err.println("[PteroClientMod] Mixin ruchu miecza pominięty: metoda " + METODA + " znaleziona=" + metoda + ", opis znaleziony=" + opis);
				return false;
			}
			return true;
		} catch (Exception e) {
			System.err.println("[PteroClientMod] Mixin ruchu miecza pominięty: " + e);
			return false;
		}
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
