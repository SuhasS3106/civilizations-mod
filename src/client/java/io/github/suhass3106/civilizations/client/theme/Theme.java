package io.github.suhass3106.civilizations.client.theme;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.wispforest.owo.ui.core.Color;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class Theme {
	private static final String DEFAULT_ERA = EraType.START;
	private static final int FALLBACK = 0xFFFF00FF;
	private static final Map<String, Theme> CACHE = new HashMap<>();

	private final Map<String, Integer> colours;

	private Theme(Map<String, Integer> colours) {
		this.colours = colours;
	}

	public static Theme forEra(String era) {
		Theme known = CACHE.get(era);
		if (known != null) {
			return known;
		}
		Theme loaded = load(era);
		CACHE.put(era, loaded);
		return loaded;
	}

	public static Theme current() {
		return forEra(ClientRealm.get().view().map(view -> view.header().era()).orElse(DEFAULT_ERA));
	}

	public static void clearCache() {
		CACHE.clear();
	}

	public int colour(String token) {
		return colours.getOrDefault(token, FALLBACK);
	}

	public Color color(String token) {
		return Color.ofArgb(colour(token));
	}

	private static Theme load(String era) {
		Theme theme = read(era);
		return theme != null ? theme : era.equals(DEFAULT_ERA) ? new Theme(Map.of()) : forEra(DEFAULT_ERA);
	}

	private static Theme read(String era) {
		Identifier id = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "themes/" + era + ".json");
		var resource = Minecraft.getInstance().getResourceManager().getResource(id);
		if (resource.isEmpty()) {
			return null;
		}
		try (Reader reader = resource.get().openAsReader()) {
			JsonObject colours = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("colours");
			Map<String, Integer> parsed = new HashMap<>();
			colours.entrySet().forEach(e -> parsed.put(e.getKey(), parse(e.getValue().getAsString())));
			return new Theme(parsed);
		} catch (IOException e) {
			return null;
		}
	}

	static int parse(String hex) {
		String digits = hex.startsWith("#") ? hex.substring(1) : hex;
		long value = Long.parseLong(digits, 16);
		return digits.length() <= 6 ? (int) (0xFF000000L | value) : (int) value;
	}
}
