package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.client.craft.GunnerView.Sight;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftSight;
import io.github.suhass3106.civilizations.network.CraftPayloads.Load;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class GunnerDisplayTest {
	private static final Path PACK = Path.of("src/main/resources/data/civilizations");
	private static final Path LANGUAGE = Path.of("src/main/resources/assets/civilizations/lang/en_us.json");
	private static final String RAM = "civilizations:ram";

	private static Sight sight(Vec3 before, Vec3 now) {
		return new Sight(new CraftSight(1, Optional.of(now), 2, List.of()), Optional.of(before), 100);
	}

	@Test
	void barFillsWhileTheGunLoads() {
		assertEquals(0, GunnerHud.loaded(new Load("gun", 80, 80, 5, false)));
		assertEquals(0.5, GunnerHud.loaded(new Load("gun", 40, 80, 5, false)));
		assertEquals(1, GunnerHud.loaded(new Load("gun", 0, 80, 5, false)));
	}

	@Test
	void markerMovesSmoothlyBetweenTwoMessages() {
		Sight sight = sight(new Vec3(0, 0, 0), new Vec3(4, 0, 0));
		assertEquals(2, ImpactMarker.place(sight, 101, 0).orElseThrow().x, 1e-6);
		assertEquals(4, ImpactMarker.place(sight, 105, 0).orElseThrow().x, 1e-6);
	}

	@Test
	void markerJumpsToAFarPlace() {
		assertEquals(90, ImpactMarker.place(sight(Vec3.ZERO, new Vec3(90, 0, 0)), 100, 0).orElseThrow().x, 1e-6);
	}

	@Test
	void ringHasTheRadiusOfTheBlast() {
		List<Vec3> lines = ImpactMarker.lines(Vec3.ZERO, 3);
		assertEquals(0, lines.size() % 2);
		assertEquals(3, lines.getFirst().length(), 1e-6);
	}

	@Test
	void gunTurnsToTheLookByTheShortWay() {
		assertEquals(1, CraftInput.turnToTheLook(170, 3));
		assertEquals(-1, CraftInput.turnToTheLook(190, 3));
		assertEquals(0.5, CraftInput.turnToTheLook(1.5F, 3), 1e-6);
	}

	@Test
	void eachWeaponOfACraftHasAName() throws IOException {
		JsonObject names = JsonParser.parseString(Files.readString(LANGUAGE)).getAsJsonObject();
		List<String> missing = TestCatalogs.units(PACK).stream()
			.filter(unit -> !unit.crew().seats().isEmpty() && !unit.id().equals(RAM))
			.flatMap(unit -> unit.weapons().stream()).distinct()
			.filter(weapon -> !names.has("civilizations.weapon." + weapon.replaceFirst("^.*:", ""))).toList();
		assertEquals(List.of(), missing);
		assertTrue(names.has("civilizations.gunner.ready"));
	}
}
