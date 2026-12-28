package io.github.suhass3106.civilizations.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.network.CraftPayloads.Load;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CraftSoundTest {
	private static final Path PACK = Path.of("src/main/resources/data/civilizations");
	private static final Path DOCUMENT = Path.of("docs/sound-sources.md");
	private static final String OWN = "civilizations:";
	private static final int CHANNELS_AT = 39;

	private static JsonObject read(String file) {
		return JsonParser.parseReader(new InputStreamReader(CraftSoundTest.class.getResourceAsStream(file),
			StandardCharsets.UTF_8)).getAsJsonObject();
	}

	private static CraftSound shot(String weapon) {
		return CraftSound.shotOf(TestCatalogs.weapons(PACK).stream().filter(type -> type.id().equals(OWN + weapon))
			.findFirst().orElseThrow());
	}

	@Test
	void everySoundHasAFileASubtitleAndItsRange() throws IOException {
		JsonObject sounds = read("/assets/civilizations/sounds.json");
		JsonObject texts = read("/assets/civilizations/lang/en_us.json");
		String sources = Files.readString(DOCUMENT);
		for (CraftSound sound : CraftSound.values()) {
			JsonObject entry = sounds.getAsJsonObject(sound.event().location().getPath());
			assertNotNull(entry, sound + " has an entry");
			assertTrue(texts.has(entry.get("subtitle").getAsString()), sound + " has a subtitle");
			JsonObject file = entry.getAsJsonArray("sounds").get(0).getAsJsonObject();
			assertEquals(sound.range(), file.get("attenuation_distance").getAsInt(), sound + " has the same range");
			String name = file.get("name").getAsString();
			if (name.startsWith(OWN)) {
				String path = name.substring(OWN.length());
				assertMono(path);
				assertTrue(sources.contains("`" + path.substring("craft/".length()) + ".ogg`"), path + " has a source");
			}
		}
	}

	private static void assertMono(String path) throws IOException {
		try (InputStream file = CraftSoundTest.class.getResourceAsStream("/assets/civilizations/sounds/" + path + ".ogg")) {
			assertNotNull(file, path + " exists");
			assertEquals(1, file.readNBytes(CHANNELS_AT + 1)[CHANNELS_AT], path + " has one channel");
		}
	}

	@Test
	void everyCraftHasAnEngineEntry() {
		for (UnitType unit : TestCatalogs.units(PACK)) {
			if (!unit.crew().seats().isEmpty()) {
				assertTrue(CraftEngine.knows(unit.body().model()), unit.id());
			}
		}
		assertEquals(Optional.of(CraftSound.ENGINE_TRACKS), CraftEngine.of("civilizations:tank").sound());
		assertTrue(CraftEngine.of("civilizations:cannon").sound().isEmpty());
		assertFalse(CraftEngine.of("civilizations:galley").metal());
	}

	@Test
	void eachWeaponHasItsOwnKindOfShot() {
		assertEquals(CraftSound.SHOT_CANNON, shot("battle_tank_gun"));
		assertEquals(CraftSound.SHOT_HEAVY, shot("coast_gun"));
		assertEquals(CraftSound.SHOT_HEAVY, shot("howitzer"));
		assertEquals(CraftSound.SHOT_AUTOCANNON, shot("anti_air_gun"));
		assertEquals(CraftSound.SHOT_MACHINE_GUN, shot("machine_gun"));
		assertEquals(CraftSound.SHOT_MACHINE_GUN, shot("aircraft_gun"));
		assertEquals(CraftSound.SHOT_MACHINE_GUN, shot("drone_gun"));
		assertEquals(CraftSound.SHOT_MISSILE, shot("guided_missile"));
		assertEquals(CraftSound.SHOT_MISSILE, shot("rocket_salvo"));
		assertEquals(CraftSound.SHOT_CATAPULT, shot("catapult"));
		assertEquals(CraftSound.SHOT_WATER, shot("torpedo"));
		assertEquals(CraftSound.SHOT_WATER, shot("depth_charge"));
		assertEquals(CraftSound.BOMB_RELEASE, shot("bomb"));
	}

	@Test
	void farPlayersHearTheFarSound() {
		assertEquals(Optional.of(CraftSound.EXPLOSION), CraftSound.explosionAt(20));
		assertEquals(Optional.of(CraftSound.FAR_EXPLOSION), CraftSound.explosionAt(200));
		assertEquals(Optional.empty(), CraftSound.explosionAt(400));
	}

	@Test
	void onlyASlowWeaponSoundsWhenItIsReady() {
		assertTrue(load("cannon", 0, 80, 5).isReadyAfter(load("cannon", 2, 80, 5)));
		assertFalse(load("cannon", 0, 80, 5).isReadyAfter(load("cannon", 0, 80, 5)));
		assertFalse(load("cannon", 0, 80, 0).isReadyAfter(load("cannon", 2, 80, 1)));
		assertFalse(load("machine_gun", 0, 4, 90).isReadyAfter(load("machine_gun", 2, 4, 91)));
		assertFalse(load("cannon", 0, 80, 5).isReadyAfter(load("missile", 2, 80, 5)));
	}

	private static Load load(String weapon, int ticksLeft, int interval, int shots) {
		return new Load(weapon, ticksLeft, interval, shots, false);
	}

	@Test
	void theJetsAndTheMissileHaveExhausts() {
		assertEquals(List.of(2, 4, 1), List.of("jet_fighter", "jet_bomber", "missile").stream()
			.map(model -> Exhausts.of(OWN + model).orElseThrow().places().size()).toList());
		assertTrue(Exhausts.of("civilizations:fighter").isEmpty());
	}

	@Test
	void everyWeaponHasAShot() {
		for (WeaponType weapon : TestCatalogs.weapons(PACK)) {
			assertNotNull(CraftSound.shotOf(weapon), weapon.id());
		}
	}
}
