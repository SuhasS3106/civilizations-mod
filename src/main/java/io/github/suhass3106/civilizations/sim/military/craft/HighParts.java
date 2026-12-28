package io.github.suhass3106.civilizations.sim.military.craft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HighParts {
	private static final String FILE = "/data/civilizations/craft_solids.json";
	private static final Map<String, List<Part>> BY_MODEL = load();

	public record Part(double back, double front, double left, double right, double bottom, double top) {
		boolean isAt(DeckSpot spot, double halfWidth) {
			return spot.along() > back - halfWidth && spot.along() < front + halfWidth
				&& spot.across() > left - halfWidth && spot.across() < right + halfWidth;
		}

		boolean isBetween(double feet, double head) {
			return feet < top && head > bottom;
		}
	}

	private HighParts() {
	}

	public static List<Part> of(String model) {
		return BY_MODEL.getOrDefault(model, List.of());
	}

	private static Map<String, List<Part>> load() {
		try (InputStream file = HighParts.class.getResourceAsStream(FILE)) {
			if (file == null) {
				throw new IllegalStateException("missing " + FILE);
			}
			Map<String, List<Part>> read = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
				.forEach(model -> {
					List<Part> parts = new ArrayList<>();
					for (JsonElement part : model.getValue().getAsJsonArray()) {
						parts.add(part(part.getAsJsonObject()));
					}
					read.put(model.getKey(), List.copyOf(parts));
				});
			return Map.copyOf(read);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Part part(JsonObject json) {
		return new Part(json.get("back").getAsDouble(), json.get("front").getAsDouble(), json.get("left").getAsDouble(),
			json.get("right").getAsDouble(), json.get("bottom").getAsDouble(), json.get("top").getAsDouble());
	}
}
