package io.github.suhass3106.civilizations.client.input;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class CivKeys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "main"));

	public static final KeyMapping ROTATE = register("rotate", RawKeys.ROTATE);
	public static final KeyMapping CONFIRM = register("confirm", RawKeys.CONFIRM);
	public static final KeyMapping CANCEL = register("cancel", RawKeys.CANCEL);

	public static final KeyMapping ROYAL = register("royal", RawKeys.ROYAL);
	public static final KeyMapping RELOAD = register("reload", RawKeys.RELOAD);
	public static final KeyMapping SQUAD_STATS = register("squad_stats", RawKeys.SQUAD_STATS);

	private CivKeys() {
	}

	private static KeyMapping register(String name, int defaultKey) {
		return KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key." + CivilizationsMod.MOD_ID + "." + name, defaultKey, CATEGORY));
	}

	public static void load() {
	}
}
