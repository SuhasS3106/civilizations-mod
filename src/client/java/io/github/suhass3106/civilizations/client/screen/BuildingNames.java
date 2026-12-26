package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.ui.ReadableIds;
import net.minecraft.network.chat.Component;

public final class BuildingNames {
	private BuildingNames() {
	}

	public static Component of(String definitionId) {
		return Component.translatableWithFallback(key(definitionId), readable(definitionId));
	}

	public static String key(String definitionId) {
		return "civilizations.building." + shortId(definitionId);
	}

	public static String shortId(String definitionId) {
		return ReadableIds.shortId(definitionId);
	}

	public static String readable(String definitionId) {
		return ReadableIds.of(definitionId);
	}
}
