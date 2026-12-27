package io.github.suhass3106.civilizations.military.craft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record Exhausts(double radius, List<Vec3d> places) {
	private static final String FILE = "/data/civilizations/craft_exhausts.json";
	private static final Map<String, Exhausts> BY_MODEL = load();

	public static Optional<Exhausts> of(String model) {
		return Optional.ofNullable(BY_MODEL.get(model));
	}

	private static Map<String, Exhausts> load() {
		try (InputStream file = Exhausts.class.getResourceAsStream(FILE)) {
			if (file == null) {
				throw new IllegalStateException("missing " + FILE);
			}
			Map<String, Exhausts> read = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
				.forEach(model -> read.put(model.getKey(), exhausts(model.getValue().getAsJsonObject())));
			return Map.copyOf(read);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Exhausts exhausts(JsonObject json) {
		return new Exhausts(json.get("radius").getAsDouble(),
			json.getAsJsonArray("places").asList().stream().map(Exhausts::place).toList());
	}

	private static Vec3d place(JsonElement json) {
		JsonArray numbers = json.getAsJsonArray();
		return new Vec3d(numbers.get(0).getAsDouble(), numbers.get(1).getAsDouble(), numbers.get(2).getAsDouble());
	}
}
