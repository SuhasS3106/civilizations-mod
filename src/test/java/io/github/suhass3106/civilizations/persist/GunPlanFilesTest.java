package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.military.gun.GunPlan;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class GunPlanFilesTest {
	private static final Path PLANS = Path.of("src/main/resources/data/civilizations/civ_gun_plan");
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();

	private static GunPlan plan(Path file) {
		try {
			return AttachmentCodecs.PLAN.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file)))
				.getOrThrow(error -> new AssertionError(file + ": " + error));
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	@Test
	void eachGunPlanLoadsAndMakesAGun() throws IOException {
		List<GunPlan> plans;
		try (Stream<Path> files = Files.list(PLANS)) {
			plans = files.map(GunPlanFilesTest::plan).toList();
		}
		assertTrue(plans.size() >= 6);
		plans.forEach(plan -> assertTrue(CATALOG.weapon(plan.weaponId()).flatMap(weapon -> weapon.gun()).isPresent(),
			plan.weaponId()));
	}
}
