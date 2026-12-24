package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

public class WeaponCodecsTest {
	private static JsonObject musketJson() {
		try (Reader reader = new InputStreamReader(
				WeaponCodecsTest.class.getResourceAsStream("/data/civilizations/civ_weapon/musket.json"),
				StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	public static GunStats musket() {
		return WeaponCodecs.WEAPON.parse(JsonOps.INSTANCE, musketJson()).getOrThrow().gun().orElseThrow();
	}

	@Test
	void musketFileLoads() {
		GunStats musket = musket();
		assertEquals("civilizations:musket", musket.id());
		assertEquals(14, musket.damage());
		assertEquals(1, musket.shots());
		assertEquals(60, musket.reloadTicks());
		assertEquals(60, musket.goodRange());
		assertEquals("civilizations:paper_cartridge", musket.ammunition());
		assertEquals(List.of("barrel", "sight", "stock"), musket.slots());
	}

	@Test
	void negativeDamageIsRefused() {
		JsonObject json = musketJson();
		json.addProperty("damage", -1);
		assertTrue(WeaponCodecs.WEAPON.parse(JsonOps.INSTANCE, json).isError());
	}

	@Test
	void bulletWithoutSpeedIsRefused() {
		JsonObject json = musketJson();
		json.getAsJsonObject("gun").addProperty("speed", 0);
		assertTrue(WeaponCodecs.WEAPON.parse(JsonOps.INSTANCE, json).isError());
	}
}
