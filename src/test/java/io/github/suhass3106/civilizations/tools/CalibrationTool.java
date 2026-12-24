package io.github.suhass3106.civilizations.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.CalibrationCodec;
import io.github.suhass3106.civilizations.persist.WeaponCodecs;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.ClassValues;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.Values;
import io.github.suhass3106.civilizations.sim.military.battle.Ground;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

public final class CalibrationTool {
	private static final Path WEAPONS = Path.of("src/main/resources/data/civilizations/civ_weapon");
	private static final Map<String, WeaponClass> OLD_NAMES = Map.of("SWORD", WeaponClass.CLOSE_COMBAT);
	private static final int FEWEST_ATTACKS = 10;
	private static final double THOUSAND = 1000;
	private static final int BLOCKED = 6;
	private static final int STOPPED_BY_PROTECTION = 7;
	private static final int SHIELD = 8;

	private record Key(WeaponClass weaponClass, Ground ground) {
	}

	private static final class Count {
		private final int[] attacks = new int[Calibration.DISTANCES];
		private final int[] hits = new int[Calibration.DISTANCES];
		private int atShields;
		private int blocked;

		private void add(int distance, boolean hit) {
			attacks[distance]++;
			hits[distance] += hit ? 1 : 0;
		}

		private void addShield(String[] fields) {
			boolean stoppedByProtection = Boolean.parseBoolean(fields[STOPPED_BY_PROTECTION]);
			if (fields.length > SHIELD && Boolean.parseBoolean(fields[SHIELD]) && !stoppedByProtection) {
				atShields++;
				blocked += Boolean.parseBoolean(fields[BLOCKED]) ? 1 : 0;
			}
		}

		private double shieldShare(double before) {
			return atShields < FEWEST_ATTACKS ? before : Math.round(THOUSAND * blocked / atShields) / THOUSAND;
		}

		private List<Double> chances(List<Double> before) {
			List<Double> chances = new ArrayList<>();
			for (int i = 0; i < attacks.length; i++) {
				chances.add(attacks[i] < FEWEST_ATTACKS ? before.get(i)
					: Math.round(THOUSAND * hits[i] / attacks[i]) / THOUSAND);
			}
			return chances;
		}
	}

	private CalibrationTool() {
	}

	public static void main(String[] args) throws IOException {
		Path output = Path.of(args[1]);
		Files.writeString(output, calibrate(Path.of(args[0]), Files.readString(output)));
	}

	static String calibrate(Path csvFolder, String before) throws IOException {
		Map<WeaponClass, ClassValues> classes = new EnumMap<>(CalibrationCodec.CALIBRATION
			.parse(JsonOps.INSTANCE, JsonParser.parseString(before)).getOrThrow());
		counts(csvFolder).forEach((key, count) -> classes.computeIfPresent(key.weaponClass(),
			(weaponClass, values) -> measured(values, key.ground(), count)));
		JsonElement json = CalibrationCodec.CALIBRATION.encodeStart(JsonOps.INSTANCE, classes).getOrThrow();
		return new GsonBuilder().setPrettyPrinting().create().toJson(sorted(json)) + "\n";
	}

	private static ClassValues measured(ClassValues before, Ground ground, Count count) {
		Map<Ground, Values> grounds = new EnumMap<>(before.grounds());
		Values old = grounds.getOrDefault(ground, grounds.get(Ground.OPEN));
		grounds.put(ground, new Values(old.contact(), count.chances(old.hitChance()),
			count.shieldShare(old.shieldShare()), old.gapTicks(), old.blastCount(), old.closingTicks()));
		return new ClassValues(before.reaches(), grounds);
	}

	private static Map<Key, Count> counts(Path csvFolder) throws IOException {
		Map<WeaponClass, List<Double>> distances = distances();
		Map<Key, Count> counts = new HashMap<>();
		for (Path file : files(csvFolder, ".csv")) {
			List<String> lines = Files.readAllLines(file);
			for (String line : lines.subList(1, lines.size())) {
				String[] fields = line.split(",");
				WeaponClass weaponClass = OLD_NAMES.containsKey(fields[1]) ? OLD_NAMES.get(fields[1])
					: WeaponClass.valueOf(fields[1].toUpperCase(Locale.ROOT));
				Count count = counts.computeIfAbsent(new Key(weaponClass, Ground.valueOf(fields[3])), key -> new Count());
				count.add(nearest(distances.getOrDefault(weaponClass, List.of()), Double.parseDouble(fields[2])),
					Boolean.parseBoolean(fields[4]));
				count.addShield(fields);
			}
		}
		return counts;
	}

	private static Map<WeaponClass, List<Double>> distances() throws IOException {
		Map<WeaponClass, List<Double>> distances = new EnumMap<>(WeaponClass.class);
		for (Path file : files(WEAPONS, ".json")) {
			WeaponType weapon = WeaponCodecs.WEAPON.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file)))
				.getOrThrow();
			distances.putIfAbsent(weapon.weaponClass(), weapon.hitDistances());
		}
		return distances;
	}

	private static int nearest(List<Double> distances, double distance) {
		int nearest = 0;
		for (int i = 1; i < distances.size(); i++) {
			if (Math.abs(distances.get(i) - distance) < Math.abs(distances.get(nearest) - distance)) {
				nearest = i;
			}
		}
		return nearest;
	}

	private static List<Path> files(Path folder, String ending) throws IOException {
		try (Stream<Path> files = Files.list(folder)) {
			return files.filter(file -> file.toString().endsWith(ending)).sorted().toList();
		}
	}

	private static JsonElement sorted(JsonElement element) {
		if (!element.isJsonObject()) {
			return element;
		}
		JsonObject sorted = new JsonObject();
		element.getAsJsonObject().keySet().stream().sorted()
			.forEach(key -> sorted.add(key, sorted(element.getAsJsonObject().get(key))));
		return sorted;
	}
}
