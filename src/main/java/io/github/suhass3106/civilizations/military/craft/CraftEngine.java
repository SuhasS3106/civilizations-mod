package io.github.suhass3106.civilizations.military.craft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public record CraftEngine(Optional<CraftSound> sound, float pitch, boolean metal) {
	private static final String FILE = "/data/civilizations/craft_engines.json";
	private static final CraftEngine NONE = new CraftEngine(Optional.empty(), 1, true);
	private static final Map<String, CraftEngine> BY_MODEL = load();

	public static CraftEngine of(String model) {
		return BY_MODEL.getOrDefault(model, NONE);
	}

	public static boolean knows(String model) {
		return BY_MODEL.containsKey(model);
	}

	private static Map<String, CraftEngine> load() {
		try (InputStream file = CraftEngine.class.getResourceAsStream(FILE)) {
			if (file == null) {
				throw new IllegalStateException("missing " + FILE);
			}
			Map<String, CraftEngine> read = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
				.forEach(model -> read.put(model.getKey(), engine(model.getValue().getAsJsonObject())));
			return Map.copyOf(read);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static CraftEngine engine(JsonObject json) {
		return new CraftEngine(Optional.ofNullable(json.get("engine")).map(JsonElement::getAsString)
			.map(name -> CraftSound.valueOf(name.toUpperCase(Locale.ROOT))),
			json.has("pitch") ? json.get("pitch").getAsFloat() : 1, !json.has("metal") || json.get("metal").getAsBoolean());
	}
}
