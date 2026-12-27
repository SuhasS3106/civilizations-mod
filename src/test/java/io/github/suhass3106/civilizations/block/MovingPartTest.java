package io.github.suhass3106.civilizations.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.construction.PartShape;
import io.github.suhass3106.civilizations.show.StructureSound;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.PartBudget;
import io.github.suhass3106.civilizations.sim.show.PartClock;
import io.github.suhass3106.civilizations.sim.show.PartMove.Cause;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class MovingPartTest {
	private static final int SOLID_FACES = 6;

	@Test
	void onlyTheListedPartsAreConstant() {
		Set<MovingPart> constant = Arrays.stream(MovingPart.values())
			.filter(part -> part.move().cause() == Cause.CONSTANT)
			.collect(Collectors.toCollection(() -> EnumSet.noneOf(MovingPart.class)));
		assertEquals(EnumSet.of(MovingPart.RADAR_DISH, MovingPart.WATER_WHEEL), constant);
	}

	@Test
	void anIdleBuildingMakesNoSoundOfWork() {
		PartClock clock = new PartClock();
		Set<MovingPart> heard = Arrays.stream(MovingPart.values())
			.filter(part -> part.move().cause() != Cause.CONSTANT)
			.filter(part -> part.voices().stream().anyMatch(voice -> voice.sounds().test(BuildingShow.IDLE, clock)))
			.collect(Collectors.toCollection(() -> EnumSet.noneOf(MovingPart.class)));
		assertEquals(EnumSet.of(MovingPart.FOUNTAIN_NOISE), heard);
	}

	@Test
	void eachPartHasAShapeOrAVoice() {
		for (MovingPart part : MovingPart.values()) {
			assertEquals(part.hasAShape(), !PartShape.of(part).all().isEmpty(), part + " has a shape file");
			assertTrue(part.hasAShape() || !part.voices().isEmpty(), part + " does something");
		}
	}

	@Test
	void eachShapeStaysInTheFaceBudget() {
		for (MovingPart part : MovingPart.values()) {
			assertTrue(PartShape.of(part).all().size() * SOLID_FACES <= PartBudget.MAX_FACES, part + " is small enough");
		}
	}

	@Test
	void eachSoundHasASubtitle() {
		JsonObject texts = read("/assets/civilizations/lang/en_us.json");
		JsonObject sounds = read("/assets/civilizations/sounds.json");
		for (StructureSound sound : StructureSound.values()) {
			String subtitle = sounds.getAsJsonObject(sound.event().location().getPath()).get("subtitle").getAsString();
			assertTrue(texts.has(subtitle), subtitle);
		}
	}

	private static JsonObject read(String file) {
		return JsonParser.parseReader(new InputStreamReader(MovingPartTest.class.getResourceAsStream(file),
			StandardCharsets.UTF_8)).getAsJsonObject();
	}
}
