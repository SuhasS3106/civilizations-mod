package io.github.suhass3106.civilizations.military.craft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel.Mount;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class GunPlaces {
	private static final String FILE = "/data/civilizations/craft_guns.json";
	private static final Map<String, List<Barrel>> BY_MODEL = load();

	private GunPlaces() {
	}

	public static List<Barrel> of(String model) {
		return BY_MODEL.getOrDefault(model, List.of());
	}

	public static List<Barrel> of(String model, String weapon) {
		List<Barrel> own = of(model).stream().filter(barrel -> barrel.isFor(weapon)).toList();
		return own.isEmpty() ? of(model).stream().filter(barrel -> barrel.weapon().isEmpty()).toList() : own;
	}

	public static Optional<Barrel> main(String model) {
		return of(model).stream().filter(barrel -> barrel.mount().moves()).findFirst();
	}

	public static boolean turnsWithTheBody(String model) {
		return main(model).filter(barrel -> barrel.mount() == Mount.CARRIAGE).isPresent();
	}

	private static Map<String, List<Barrel>> load() {
		try (InputStream file = GunPlaces.class.getResourceAsStream(FILE)) {
			if (file == null) {
				throw new IllegalStateException("missing " + FILE);
			}
			Map<String, List<Barrel>> read = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
				.forEach(model -> read.put(model.getKey(), model.getValue().getAsJsonArray().asList().stream()
					.map(JsonElement::getAsJsonObject).map(GunPlaces::barrel).toList()));
			return Map.copyOf(read);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Barrel barrel(JsonObject json) {
		return new Barrel(Optional.ofNullable(json.get("weapon")).map(JsonElement::getAsString),
			Mount.valueOf(json.get("mount").getAsString().toUpperCase(Locale.ROOT)),
			json.has("turret") ? place(json.get("turret")) : Vec3d.ZERO, number(json, "turret_yaw"),
			place(json.get("pivot")), number(json, "rest"), number(json, "highest"), number(json, "lowest"),
			number(json, "turn_speed"), json.getAsJsonArray("ends").asList().stream().map(GunPlaces::place).toList(),
			Optional.ofNullable(json.get("sight")).map(GunPlaces::place));
	}

	private static double number(JsonObject json, String key) {
		return json.has(key) ? json.get(key).getAsDouble() : 0;
	}

	private static Vec3d place(JsonElement json) {
		JsonArray numbers = json.getAsJsonArray();
		return new Vec3d(numbers.get(0).getAsDouble(), numbers.get(1).getAsDouble(), numbers.get(2).getAsDouble());
	}
}
