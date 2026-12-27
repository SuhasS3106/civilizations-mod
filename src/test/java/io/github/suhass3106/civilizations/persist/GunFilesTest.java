package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.military.gun.GunNumber;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class GunFilesTest {
	private static final Path DATA = Path.of("src/main/resources/data/civilizations");
	private static final Path ASSETS = Path.of("src/main/resources/assets/civilizations");
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String SNIPER_RIFLE = "civilizations:sniper_rifle";

	private static JsonObject json(Path file) {
		return TestCatalogs.json(file).getAsJsonObject();
	}

	private static List<String> plannedGuns() throws IOException {
		try (Stream<Path> files = Files.list(DATA.resolve("civ_gun_plan"))) {
			return files.map(file -> json(file).get("gun").getAsString()).toList();
		}
	}

	private static GunStats gun(String id) {
		return CATALOG.weapon(id).flatMap(WeaponType::gun).orElseThrow();
	}

	@Test
	void eachPlannedGunHasItsItemFilesAndAName() throws IOException {
		JsonObject names = json(ASSETS.resolve("lang/en_us.json"));
		List<String> enchantable = json(DATA.resolve("tags/item/enchantable/gun.json")).getAsJsonArray("values").asList()
			.stream().map(JsonElement::getAsString).toList();
		for (String id : plannedGuns()) {
			String name = id.substring(id.indexOf(':') + 1);
			assertTrue(Files.exists(ASSETS.resolve("items/" + name + ".json")), name);
			assertTrue(Files.exists(ASSETS.resolve("models/item/" + name + ".json")), name);
			assertTrue(names.has("item.civilizations." + name), name);
			assertTrue(enchantable.contains(id), name);
		}
	}

	@Test
	void sniperRifleHasAScopeWithAStrongZoom() {
		GunStats sniper = gun(SNIPER_RIFLE);
		double zoom = 1 / sniper.handling().aimedView();
		assertTrue(sniper.handling().scope());
		assertTrue(zoom >= 4 && zoom <= 6, "zoom " + zoom);
		assertFalse(gun("civilizations:rifle").handling().scope());
	}

	@Test
	void changedNumbersKeepTheScope() {
		assertTrue(gun(SNIPER_RIFLE).times(Map.of(GunNumber.AIM_TICKS, 1.25)).handling().scope());
	}

	@Test
	void scopeStaysInTheFile() {
		WeaponType sniper = CATALOG.weapon(SNIPER_RIFLE).orElseThrow();
		JsonElement written = WeaponCodecs.WEAPON.encodeStart(JsonOps.INSTANCE, sniper).getOrThrow();
		assertEquals(sniper, WeaponCodecs.WEAPON.parse(JsonOps.INSTANCE, written).getOrThrow());
	}

	@Test
	void sniperIsStrongerForEachShotButNotForEachSecond() {
		WeaponType sniper = CATALOG.weapon(SNIPER_RIFLE).orElseThrow();
		WeaponType rifle = CATALOG.weapon("civilizations:rifle").orElseThrow();
		assertTrue(sniper.damage() > rifle.damage());
		assertTrue(sniper.damage() / sniper.interval() <= rifle.damage() / rifle.interval());
		assertEquals(List.of(SNIPER_RIFLE), CATALOG.unit("civilizations:sniper").orElseThrow().weapons());
	}
}
