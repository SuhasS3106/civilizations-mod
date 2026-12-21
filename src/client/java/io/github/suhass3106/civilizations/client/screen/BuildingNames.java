package io.github.suhass3106.civilizations.client.screen;

import java.util.Locale;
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
		int colon = definitionId.indexOf(':');
		return colon < 0 ? definitionId : definitionId.substring(colon + 1);
	}

	public static String readable(String definitionId) {
		String words = shortId(definitionId).replace('_', ' ').trim();
		if (words.isEmpty()) {
			return words;
		}
		return words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
	}
}
