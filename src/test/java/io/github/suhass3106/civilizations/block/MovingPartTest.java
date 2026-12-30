package io.github.suhass3106.civilizations.block;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.construction.PartShape;
import io.github.suhass3106.civilizations.show.StructureSound;
import io.github.suhass3106.civilizations.sim.show.Activity;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.PartBudget;
import io.github.suhass3106.civilizations.sim.show.PartClock;
import io.github.suhass3106.civilizations.sim.show.PartMove.Cause;
import io.github.suhass3106.civilizations.sim.show.PartPlace;
import io.github.suhass3106.civilizations.tools.PartsBaker;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MovingPartTest {
	private static final int SOLID_FACES = 6;
	private static final double EXACT = 1e-9;
	private static final double QUIETEST_FILE = 0.2;
	private static final long FIRST_TICK = 40000;
	private static final long NOON = 6000;

	@Test
	void onlyTheListedPartsAreConstant() {
		Set<MovingPart> constant = Arrays.stream(MovingPart.values())
			.filter(part -> part.move().cause() == Cause.CONSTANT)
			.collect(Collectors.toCollection(() -> EnumSet.noneOf(MovingPart.class)));
		assertEquals(EnumSet.of(MovingPart.RADAR_DISH, MovingPart.WATER_WHEEL, MovingPart.PUMP_BEAM, MovingPart.PUMP_ROD,
			MovingPart.PUMP_CRANK, MovingPart.PUMP_ARM, MovingPart.MAST_LIGHT, MovingPart.PORTAL_CRYSTAL), constant);
	}

	@Test
	void anIdleBuildingMakesNoSoundOfWork() {
		PartClock clock = new PartClock();
		Set<MovingPart> heard = Arrays.stream(MovingPart.values())
			.filter(part -> part.move().cause() != Cause.CONSTANT)
			.filter(part -> part.voices().stream().anyMatch(voice -> voice.sounds().test(BuildingShow.IDLE, clock)))
			.collect(Collectors.toCollection(() -> EnumSet.noneOf(MovingPart.class)));
		assertEquals(EnumSet.of(MovingPart.FOUNTAIN_NOISE, MovingPart.CLOCK, MovingPart.PUMP_JACK), heard);
	}

	@Test
	void aPartOfWorkRestsInAnIdleBuilding() {
		for (MovingPart part : MovingPart.values()) {
			if (part.move().cause() == Cause.WORK) {
				PartPlace early = placeAfter(part, 100);
				PartPlace late = placeAfter(part, 1700);
				assertEquals(early.drawn(), late.drawn(), part + " does not appear");
				assertArrayEquals(numbers(early), numbers(late), EXACT, part + " does not move");
			}
		}
	}

	private static double[] numbers(PartPlace place) {
		return new double[] {place.turnX(), place.turnY(), place.turnZ(), place.moveX(), place.moveY(), place.moveZ()};
	}

	@Test
	void eachPartIsInAStructure() throws IOException {
		Set<MovingPart> used = EnumSet.noneOf(MovingPart.class);
		try (Stream<Path> files = Files.walk(Path.of("src/main/templates"))) {
			for (Path template : files.filter(PartsBaker::isTemplate).toList()) {
				PartsBaker.partsOf(template)
					.forEach(line -> used.add(MovingPart.valueOf(line.part().toUpperCase(Locale.ROOT))));
			}
		}
		Set<MovingPart> limbs = EnumSet.noneOf(MovingPart.class);
		used.forEach(part -> part.limbs().forEach(limb -> limbs.add(limb.part())));
		used.addAll(limbs);
		assertEquals(EnumSet.allOf(MovingPart.class), used);
	}

	private static PartPlace placeAfter(MovingPart part, int ticks) {
		PartClock clock = new PartClock();
		for (int i = 0; i < ticks; i++) {
			clock.tick(part.move(), BuildingShow.IDLE, FIRST_TICK + i);
		}
		return part.move().place().apply(clock.at(1, NOON, 0, 0));
	}

	@Test
	void theRailOfALoadedMissileRisesOnlyForATarget() {
		BuildingShow loaded = new BuildingShow(Activity.IDLE, 0, 1);
		BuildingShow aims = new BuildingShow(Activity.WORKING, BuildingShow.FULL_PACE, 1);
		PartClock clock = new PartClock();
		clock.tick(MovingPart.RAIL_FIRST.move(), loaded, FIRST_TICK);
		assertEquals(60, turnX(MovingPart.RAIL_FIRST, clock));
		assertTrue(MovingPart.MISSILE_FIRST.move().place().apply(clock.at(1, NOON, 0, 0)).drawn());
		assertFalse(MovingPart.MISSILE_SECOND.move().place().apply(clock.at(1, NOON, 0, 0)).drawn());
		for (int i = 1; i <= 119; i++) {
			clock.tick(MovingPart.RAIL_FIRST.move(), aims, FIRST_TICK + i);
		}
		assertTrue(turnX(MovingPart.RAIL_FIRST, clock) > 0);
		clock.tick(MovingPart.RAIL_FIRST.move(), aims, FIRST_TICK + 120);
		clock.tick(MovingPart.RAIL_FIRST.move(), aims, FIRST_TICK + 121);
		assertEquals(0, turnX(MovingPart.RAIL_FIRST, clock));
	}

	@Test
	void theFireBowlBurnsOnlyInAnAlarm() {
		assertFalse(flameBurns(BuildingShow.IDLE));
		assertFalse(flameBurns(BuildingShow.DAMAGED));
		assertTrue(flameBurns(new BuildingShow(Activity.ALARM, 0, 0)));
	}

	private static boolean flameBurns(BuildingShow show) {
		PartClock clock = new PartClock();
		for (int i = 0; i < 100; i++) {
			clock.tick(MovingPart.FIRE_BOWL_FLAME.move(), show, FIRST_TICK + i);
		}
		return MovingPart.FIRE_BOWL_FLAME.move().place().apply(clock.at(1, NOON, 0, 0)).drawn();
	}

	private static double turnX(MovingPart part, PartClock clock) {
		return part.move().place().apply(clock.at(1, NOON, 0, 0)).turnX();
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

	@Test
	void eachSoundFileIsLoudAndCarriesToTheRangeOfItsSound() {
		JsonObject sounds = read("/assets/civilizations/sounds.json");
		for (StructureSound sound : StructureSound.values()) {
			for (JsonElement one : sounds.getAsJsonObject(sound.event().location().getPath()).getAsJsonArray("sounds")) {
				JsonObject file = one.getAsJsonObject();
				assertFalse(file.has("type"), sound + " names a file, because an event brings its own range");
				assertEquals(sound.range(), file.get("attenuation_distance").getAsFloat(), sound + " carries to its range");
				double volume = file.has("volume") ? file.get("volume").getAsDouble() : 1;
				assertTrue(volume >= QUIETEST_FILE && volume <= 1, sound + " has the volume " + volume);
			}
		}
		assertEquals(StructureSound.values().length,
			sounds.keySet().stream().filter(name -> name.startsWith("structure.")).count());
	}

	private static JsonObject read(String file) {
		return JsonParser.parseReader(new InputStreamReader(MovingPartTest.class.getResourceAsStream(file),
			StandardCharsets.UTF_8)).getAsJsonObject();
	}
}
