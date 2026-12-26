package io.github.suhass3106.civilizations.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.Aim;
import io.github.suhass3106.civilizations.sim.military.type.LoadedCatalog;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponChange;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WeaponTuningTest {
	private static WeaponType sampleSmg() {
		GunStats gun = new GunStats("civilizations:submachine_gun", 5.0, 1, 30, 40, 3, 36.0, 8.0, 0.03,
			1.5, 4.0, 1.0, 0.0, "civilizations:cartridge", List.of(), GunStats.Handling.USUAL);
		return new WeaponType("civilizations:submachine_gun", WeaponClass.FIREARM, 5.0, 3, 48.0,
			List.of(24.0, 48.0), Optional.of(gun), Optional.empty(), "civilizations:cartridge", 1,
			Aim.USUAL, Optional.empty());
	}

	@Test
	void missingFieldKeepsTheValue() {
		WeaponChange change = new WeaponChange(OptionalDouble.of(2.5), OptionalInt.empty(), OptionalDouble.empty(),
			OptionalInt.empty(), OptionalInt.empty(), OptionalDouble.empty(), OptionalDouble.empty());
		WeaponType applied = change.applyTo(sampleSmg());
		assertEquals(2.5, applied.damage(), 1e-6);
		assertEquals(3, applied.interval());
		assertEquals(48.0, applied.reach(), 1e-6);
		assertEquals(30, applied.gun().orElseThrow().shots());
	}

	@Test
	void hitDistancesFollowTheReach() {
		WeaponChange change = new WeaponChange(OptionalDouble.empty(), OptionalInt.empty(), OptionalDouble.of(32.0),
			OptionalInt.empty(), OptionalInt.empty(), OptionalDouble.empty(), OptionalDouble.empty());
		WeaponType applied = change.applyTo(sampleSmg());
		assertEquals(32.0, applied.reach(), 1e-6);
		assertEquals(List.of(16.0, 32.0), applied.hitDistances());
	}

	@Test
	void wrongNumberKeepsTheDataValueAndReportsTheLine(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("weapons.json");
		Files.writeString(file, "{\n  \"civilizations:submachine_gun\": {\n    \"damage\": -4,\n    \"reach\": 32\n  }\n}\n",
			StandardCharsets.UTF_8);
		List<String> errors = new ArrayList<>();
		Map<String, WeaponChange> changes = WeaponTuning.read(file, errors::add);
		assertTrue(errors.stream().anyMatch(e -> e.contains("Line 3")));
		WeaponType applied = changes.get("civilizations:submachine_gun").applyTo(sampleSmg());
		assertEquals(5.0, applied.damage(), 1e-6);
		assertEquals(32.0, applied.reach(), 1e-6);
	}

	@Test
	void unknownWeaponIsReported() {
		MilitaryCatalog catalog = new LoadedCatalog(List.of(), List.of(sampleSmg()), List.of(), List.of(), e -> { });
		List<String> errors = new ArrayList<>();
		WeaponTuning.validateKnown(Map.of("civilizations:does_not_exist", WeaponChange.NONE), catalog, errors::add);
		assertFalse(errors.isEmpty());
	}

	@Test
	void emptyFileChangesNothing(@TempDir Path dir) {
		Path file = dir.resolve("missing-weapons.json");
		List<String> errors = new ArrayList<>();
		Map<String, WeaponChange> changes = WeaponTuning.read(file, errors::add);
		assertTrue(errors.isEmpty());
		assertTrue(changes.isEmpty());
		assertTrue(Files.exists(file));
	}

	@Test
	void soldiersUseTheNewDamageAfterAReload() {
		MilitaryCatalog base = new LoadedCatalog(List.of(), List.of(sampleSmg()), List.of(), List.of(), e -> { });
		MilitaryCatalog tuned = base.with(Map.of("civilizations:submachine_gun",
			new WeaponChange(OptionalDouble.of(2.5), OptionalInt.empty(), OptionalDouble.empty(),
				OptionalInt.empty(), OptionalInt.empty(), OptionalDouble.empty(), OptionalDouble.empty())));
		assertEquals(2.5, tuned.weapon("civilizations:submachine_gun").orElseThrow().damage(), 1e-6);
		assertEquals(2.5, tuned.weapon("civilizations:submachine_gun").orElseThrow().gun().orElseThrow().damage(), 1e-6);
	}
}
