package io.github.suhass3106.civilizations;

import net.minecraft.resources.Identifier;

public final class CivIds {
	private CivIds() {
	}

	public static Identifier of(String path) {
		return Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, path);
	}

	public static String text(String path) {
		return of(path).toString();
	}

	public static Identifier entityTexture(String name) {
		return of("textures/entity/" + name + ".png");
	}
}
