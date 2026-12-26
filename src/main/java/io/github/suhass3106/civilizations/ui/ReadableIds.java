package io.github.suhass3106.civilizations.ui;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class ReadableIds {
	private ReadableIds() {
	}

	public static String shortId(String id) {
		int colon = id.indexOf(':');
		return colon < 0 ? id : id.substring(colon + 1);
	}

	public static String of(String id) {
		String words = shortId(id).replace('_', ' ').trim();
		if (words.isEmpty()) {
			return words;
		}
		return words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
	}

	public static Component unit(String unitId) {
		return Component.translatableWithFallback("civilizations.unit." + unitId.replace(':', '.'), of(unitId));
	}
}
