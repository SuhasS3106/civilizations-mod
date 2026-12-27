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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class SeatPlaces {
	private static final String FILE = "/data/civilizations/craft_seats.json";
	private static final Map<String, Map<String, SeatPlace>> BY_MODEL = load();

	public enum Pose {
		SITS,
		STANDS,
		LIES
	}

	public record SeatPlace(Vec3d place, double yaw, Pose pose, boolean inside) {
	}

	private SeatPlaces() {
	}

	public static Optional<SeatPlace> of(String model, String seat) {
		if (model == null || seat == null) {
			return Optional.empty();
		}
		return Optional.ofNullable(BY_MODEL.getOrDefault(model, Map.of()).get(seat));
	}

	private static Map<String, Map<String, SeatPlace>> load() {
		try (InputStream file = SeatPlaces.class.getResourceAsStream(FILE)) {
			if (file == null) {
				throw new IllegalStateException("missing " + FILE);
			}
			Map<String, Map<String, SeatPlace>> read = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
				.forEach(model -> {
					Map<String, SeatPlace> seats = new HashMap<>();
					model.getValue().getAsJsonObject().entrySet().forEach(entry ->
						seats.put(entry.getKey(), seatPlace(entry.getValue().getAsJsonObject())));
					read.put(model.getKey(), Map.copyOf(seats));
				});
			return Map.copyOf(read);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static SeatPlace seatPlace(JsonObject json) {
		JsonArray numbers = json.getAsJsonArray("place");
		Vec3d place = new Vec3d(numbers.get(0).getAsDouble(), numbers.get(1).getAsDouble(), numbers.get(2).getAsDouble());
		double yaw = json.has("yaw") ? json.get("yaw").getAsDouble() : 0;
		Pose pose = Pose.valueOf(json.get("pose").getAsString().toUpperCase(Locale.ROOT));
		boolean inside = json.has("inside") && json.get("inside").getAsBoolean();
		return new SeatPlace(place, yaw, pose, inside);
	}
}
