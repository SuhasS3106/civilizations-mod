package io.github.suhass3106.civilizations.client.gun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;

class GunViewTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/civilizations");
	private static final Map<String, GunView> VIEWS =
		GunView.read(TestCatalogs.json(ASSETS.resolve("gun_views.json")).getAsJsonObject());
	private static final double[] ARM = {0.56, -0.52, -0.72};
	private static final double HALF_PIXEL = 0.5 * 0.9 / 16;
	private static final int MOST_ELEMENTS = 110;

	private static JsonObject model(String gun) {
		return TestCatalogs.json(ASSETS.resolve("models/item/" + gun + ".json")).getAsJsonObject();
	}

	private static double seen(JsonObject model, int axis, double pixels) {
		JsonObject hold = model.getAsJsonObject("display").getAsJsonObject("firstperson_righthand");
		return ARM[axis] + (hold.getAsJsonArray("translation").get(axis).getAsDouble()
			+ hold.getAsJsonArray("scale").get(axis).getAsDouble() * (pixels - 8)) / 16;
	}

	private static JsonArray corner(JsonObject model, String element, String end) {
		return StreamSupport.stream(model.getAsJsonArray("elements").spliterator(), false).map(JsonElement::getAsJsonObject)
			.filter(part -> part.get("name").getAsString().equals(element)).findFirst().orElseThrow().getAsJsonArray(end);
	}

	@Test
	void frontSightOfEachGunIsAtTheHeightOfTheEye() {
		for (String gun : new String[] {"musket", "blunderbuss", "pistol", "rifle", "revolver", "submachine_gun",
				"machine_gun"}) {
			JsonObject model = model(gun);
			double top = seen(model, 1, corner(model, "front_sight", "to").get(1).getAsDouble());
			assertEquals(top, VIEWS.get(gun).ironSight(), 0.005, gun);
		}
	}

	@Test
	void muzzleOfEachGunIsAtTheEndOfItsBarrel() {
		for (String gun : VIEWS.keySet()) {
			if (gun.equals("rocket_launcher")) {
				continue;
			}
			JsonObject model = model(gun);
			double end = seen(model, 2, corner(model, "bore_0", "from").get(2).getAsDouble());
			assertEquals(end, VIEWS.get(gun).muzzle().z, HALF_PIXEL, gun);
		}
	}

	@Test
	void eachGunIsSmallEnoughForABattle() {
		for (String gun : VIEWS.keySet()) {
			assertTrue(model(gun).getAsJsonArray("elements").size() <= MOST_ELEMENTS, gun);
		}
	}
}
