package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ArmouredTrainWidthTest {
	private static final double BETWEEN_PLATFORMS = 3.0;
	private static final double PIXELS = 16;
	private static final Path MODEL = Path.of("blocksmith/entities/armoured_train.entity.json");

	private static double halfWidth(JsonObject bone) {
		double middle = bone.getAsJsonArray("pivot").get(0).getAsDouble();
		double most = 0;
		for (JsonElement cube : bone.getAsJsonArray("cubes")) {
			JsonArray origin = cube.getAsJsonObject().getAsJsonArray("origin");
			JsonArray size = cube.getAsJsonObject().getAsJsonArray("size");
			double left = middle + origin.get(0).getAsDouble();
			most = Math.max(most, Math.max(Math.abs(left), Math.abs(left + size.get(0).getAsDouble())));
		}
		return most;
	}

	@Test
	void bodyGoesBetweenTwoPlatforms() {
		double width = TestCatalogs.real().unit("civilizations:armoured_train").orElseThrow().body().width();
		assertTrue(width < BETWEEN_PLATFORMS, "width " + width);
	}

	@Test
	void modelIsNotWiderThanItsBody() throws IOException {
		double width = TestCatalogs.real().unit("civilizations:armoured_train").orElseThrow().body().width();
		JsonArray bones = JsonParser.parseString(Files.readString(MODEL)).getAsJsonObject().getAsJsonArray("bones");
		for (JsonElement bone : bones) {
			double wide = 2 * halfWidth(bone.getAsJsonObject()) / PIXELS;
			assertTrue(wide <= width + 1.0E-6, bone.getAsJsonObject().get("name") + " is " + wide + " blocks wide");
		}
	}
}
