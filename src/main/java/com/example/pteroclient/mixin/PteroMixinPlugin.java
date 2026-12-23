package com.example.pteroclient.mixin;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Zabezpieczenie: każdy mixin stosujemy tylko wtedy, gdy w klasie gry faktycznie jest oczekiwana metoda (nazwa + opis).
 * Jeśli nie ma, mixin jest pomijany (gra startuje normalnie) i w logu zostaje informacja.
 * Dodatkowo zapisujemy do config/pteroclient_dump.txt listę metod ważnych klas gry (do dopasowania mixinów do tej wersji).
 */
public class PteroMixinPlugin implements IMixinConfigPlugin {
	private static final String[] KLASY_DO_ZRZUTU = {
			"net/minecraft/client/renderer/ItemInHandRenderer", "net/minecraft/client/Camera", "net/minecraft/client/renderer/GameRenderer",
			"net/minecraft/client/renderer/LevelRenderer", "net/minecraft/client/MouseHandler", "net/minecraft/client/player/LocalPlayer",
			"net/minecraft/client/renderer/fog/FogRenderer", "net/minecraft/client/renderer/FogRenderer", "net/minecraft/client/renderer/ScreenEffectRenderer",
			"net/minecraft/client/renderer/entity/player/AvatarRenderer", "net/minecraft/client/renderer/entity/player/PlayerRenderer",
			"net/minecraft/client/renderer/block/LiquidBlockRenderer", "net/minecraft/client/renderer/PostChain", "net/minecraft/world/entity/Entity" };

	private static byte[] bajty(String klasa) {
		try (InputStream in = PteroMixinPlugin.class.getClassLoader().getResourceAsStream(klasa + ".class")) {
			return in == null ? null : in.readAllBytes();
		} catch (Exception e) {
			return null;
		}
	}

	private static boolean maMetode(String klasa, String nazwa, String opis) {
		byte[] b = bajty(klasa);
		if (b == null) {
			System.err.println("[PteroClientMod] Nie znaleziono klasy " + klasa);
			return false;
		}
		boolean[] znaleziono = { false };
		new ClassReader(b).accept(new ClassVisitor(Opcodes.ASM9) {
			@Override
			public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exc) {
				if (name.equals(nazwa) && desc.equals(opis)) {
					znaleziono[0] = true;
				}
				return null;
			}
		}, ClassReader.SKIP_CODE);
		return znaleziono[0];
	}

	private static void zrzut() {
		try {
			StringBuilder sb = new StringBuilder("Zrzut klas gry dla PteroClient mod (wyślij ten plik, żeby dopasować mixiny)\n\n");
			for (String k : KLASY_DO_ZRZUTU) {
				byte[] b = bajty(k);
				if (b == null) {
					sb.append("BRAK ").append(k).append('\n');
					continue;
				}
				boolean entity = k.endsWith("/Entity");
				ClassReader cr = new ClassReader(b);
				sb.append("KLASA ").append(k).append(" super=").append(cr.getSuperName()).append('\n');
				cr.accept(new ClassVisitor(Opcodes.ASM9) {
					@Override
					public FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
						if (!entity) {
							sb.append("  F ").append(name).append(' ').append(desc).append('\n');
						}
						return null;
					}

					@Override
					public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exc) {
						if (!entity || name.toLowerCase().contains("turn") || name.toLowerCase().contains("setrot")) {
							sb.append("  M ").append(name).append(desc).append('\n');
						}
						return null;
					}
				}, ClassReader.SKIP_CODE);
				sb.append('\n');
			}
			java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
			java.nio.file.Files.writeString(dir.resolve("pteroclient_dump.txt"), sb.toString(), StandardCharsets.UTF_8);
		} catch (Throwable e) {
			System.err.println("[PteroClientMod] Nie udało się zapisać zrzutu klas: " + e);
		}
	}

	@Override
	public void onLoad(String mixinPackage) {
		zrzut();
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		try {
			if (mixinClassName.endsWith("CameraMixin")) {
				boolean ok = maMetode("net/minecraft/client/Camera", "setRotation", "(FF)V");
				System.setProperty("pteroclient.freelook.camera", ok ? "1" : "0");
				System.err.println("[PteroClientMod] Mixin kamery (FreeLook): " + (ok ? "zastosowany" : "pominięty (brak setRotation(FF)V)"));
				return ok;
			}
			if (mixinClassName.endsWith("CameraDystansMixin")) {
				boolean ok = maMetode("net/minecraft/client/Camera", "getMaxZoom", "(F)F");
				System.setProperty("pteroclient.freelook.dystans", ok ? "1" : "0");
				System.err.println("[PteroClientMod] Mixin dystansu kamery: " + (ok ? "zastosowany" : "pominięty (brak getMaxZoom(F)F)"));
				return ok;
			}
			if (mixinClassName.endsWith("EntityMixin")) {
				boolean ok = maMetode("net/minecraft/world/entity/Entity", "turn", "(DD)V");
				System.setProperty("pteroclient.freelook.turn", ok ? "1" : "0");
				System.err.println("[PteroClientMod] Mixin obrotu (FreeLook): " + (ok ? "zastosowany" : "pominięty (brak turn(DD)V)"));
				return ok;
			}
			// ItemInHandRendererMixin
			byte[] b = bajty("net/minecraft/client/renderer/ItemInHandRenderer");
			if (b == null) {
				System.err.println("[PteroClientMod] Mixin ruchu miecza pominięty: nie znaleziono klasy ItemInHandRenderer.");
				return false;
			}
			boolean ok = maMetode("net/minecraft/client/renderer/ItemInHandRenderer", "applyItemArmAttackTransform",
					"(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V");
			if (!ok) {
				System.err.println("[PteroClientMod] Mixin ruchu miecza pominięty: brak applyItemArmAttackTransform(PoseStack, HumanoidArm, float). Szczegóły w pteroclient_dump.txt");
			}
			return ok;
		} catch (Throwable e) {
			System.err.println("[PteroClientMod] Mixin " + mixinClassName + " pominięty: " + e);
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
