package io.github.suhass3106.civilizations.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponChange;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;

public final class WeaponTuning {
	public static final String FILE_NAME = "civilizations-weapons.json";
	public static final Set<String> FIELDS = Set.of(
		"damage", "interval", "reach", "shots", "reload_ticks", "good_range", "spread_aimed");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private WeaponTuning() {
	}

	public static Map<String, WeaponChange> read(Path file, Consumer<String> error) {
		if (!Files.exists(file)) {
			try {
				if (file.getParent() != null) {
					Files.createDirectories(file.getParent());
				}
				Files.writeString(file, "{}\n", StandardCharsets.UTF_8);
			} catch (IOException e) {
				error.accept("Could not create weapon config " + file + ": " + e.getMessage());
			}
			return Map.of();
		}
		String raw;
		try {
			raw = Files.readString(file, StandardCharsets.UTF_8);
		} catch (IOException e) {
			error.accept("Could not read weapon config " + file + ": " + e.getMessage());
			return Map.of();
		}
		if (raw.isBlank()) {
			return Map.of();
		}
		JsonElement parsed;
		try {
			parsed = JsonParser.parseString(raw);
		} catch (JsonSyntaxException e) {
			error.accept("Invalid JSON in " + file.getFileName() + ": " + e.getMessage());
			return Map.of();
		}
		if (!parsed.isJsonObject()) {
			error.accept("Line 1: weapon config root must be a JSON object");
			return Map.of();
		}
		List<String> lines = raw.lines().toList();
		Map<String, WeaponChange> result = new LinkedHashMap<>();
		JsonObject root = parsed.getAsJsonObject();
		for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
			String weaponId = entry.getKey();
			int weaponLine = findLine(lines, "\"" + weaponId + "\"", 1);
			if (!entry.getValue().isJsonObject()) {
				error.accept("Line " + weaponLine + ": entry for " + weaponId + " must be an object");
				continue;
			}
			JsonObject obj = entry.getValue().getAsJsonObject();
			for (String key : obj.keySet()) {
				if (!FIELDS.contains(key)) {
					int keyLine = findLine(lines, "\"" + key + "\"", weaponLine);
					error.accept("Line " + keyLine + ": unknown field '" + key + "' for " + weaponId);
				}
			}
			OptionalDouble damage = readDouble(obj, "damage", 0.0, true, weaponId, lines, weaponLine, error);
			OptionalInt interval = readInt(obj, "interval", 1, weaponId, lines, weaponLine, error);
			OptionalDouble reach = readDouble(obj, "reach", 0.0, true, weaponId, lines, weaponLine, error);
			OptionalInt shots = readInt(obj, "shots", 1, weaponId, lines, weaponLine, error);
			OptionalInt reloadTicks = readInt(obj, "reload_ticks", 0, weaponId, lines, weaponLine, error);
			OptionalDouble goodRange = readDouble(obj, "good_range", 0.0, true, weaponId, lines, weaponLine, error);
			OptionalDouble spreadAimed = readDouble(obj, "spread_aimed", 0.0, false, weaponId, lines, weaponLine, error);
			WeaponChange change = new WeaponChange(damage, interval, reach, shots, reloadTicks, goodRange, spreadAimed);
			if (!change.isEmpty()) {
				result.put(weaponId, change);
			}
		}
		return result;
	}

	public static void validateKnown(Map<String, WeaponChange> changes, MilitaryCatalog catalog, Consumer<String> error) {
		for (String weaponId : changes.keySet()) {
			if (catalog.weapon(weaponId).isEmpty()) {
				error.accept("Unknown weapon in weapon config: " + weaponId);
			}
		}
	}

	public static void write(Path file, Map<String, WeaponChange> changes) throws IOException {
		JsonObject root = new JsonObject();
		for (Map.Entry<String, WeaponChange> entry : changes.entrySet()) {
			WeaponChange c = entry.getValue();
			if (c.isEmpty()) {
				continue;
			}
			JsonObject obj = new JsonObject();
			c.damage().ifPresent(v -> obj.addProperty("damage", v));
			c.interval().ifPresent(v -> obj.addProperty("interval", v));
			c.reach().ifPresent(v -> obj.addProperty("reach", v));
			c.shots().ifPresent(v -> obj.addProperty("shots", v));
			c.reloadTicks().ifPresent(v -> obj.addProperty("reload_ticks", v));
			c.goodRange().ifPresent(v -> obj.addProperty("good_range", v));
			c.spreadAimed().ifPresent(v -> obj.addProperty("spread_aimed", v));
			root.add(entry.getKey(), obj);
		}
		if (file.getParent() != null) {
			Files.createDirectories(file.getParent());
		}
		Files.writeString(file, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
	}

	private static OptionalDouble readDouble(JsonObject obj, String field, double min, boolean strict,
			String weaponId, List<String> lines, int fromLine, Consumer<String> error) {
		if (!obj.has(field)) {
			return OptionalDouble.empty();
		}
		JsonElement el = obj.get(field);
		int line = findLine(lines, "\"" + field + "\"", fromLine);
		if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
			error.accept("Line " + line + ": '" + field + "' for " + weaponId + " must be a number");
			return OptionalDouble.empty();
		}
		double value = el.getAsDouble();
		if (!Double.isFinite(value) || (strict ? value <= min : value < min)) {
			error.accept("Line " + line + ": '" + field + "' for " + weaponId + " has invalid value " + value);
			return OptionalDouble.empty();
		}
		return OptionalDouble.of(value);
	}

	private static OptionalInt readInt(JsonObject obj, String field, int min,
			String weaponId, List<String> lines, int fromLine, Consumer<String> error) {
		if (!obj.has(field)) {
			return OptionalInt.empty();
		}
		JsonElement el = obj.get(field);
		int line = findLine(lines, "\"" + field + "\"", fromLine);
		if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
			error.accept("Line " + line + ": '" + field + "' for " + weaponId + " must be a whole number");
			return OptionalInt.empty();
		}
		double raw = el.getAsDouble();
		if (!Double.isFinite(raw) || raw != Math.rint(raw) || raw < min) {
			error.accept("Line " + line + ": '" + field + "' for " + weaponId + " has invalid value " + raw);
			return OptionalInt.empty();
		}
		return OptionalInt.of((int) raw);
	}

	private static int findLine(List<String> lines, String needle, int fromLine) {
		for (int i = Math.max(0, fromLine - 1); i < lines.size(); i++) {
			if (lines.get(i).contains(needle)) {
				return i + 1;
			}
		}
		return Math.max(1, fromLine);
	}
}
