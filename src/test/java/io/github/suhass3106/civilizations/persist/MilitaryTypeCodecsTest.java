package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.LoadedCatalog;
import io.github.suhass3106.civilizations.sim.military.type.OrderType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MilitaryTypeCodecsTest {
	private static final Path SWORDSMAN = Path.of("src/main/resources/data/civilizations/civ_unit/swordsman.json");
	private static final Set<String> ORDERS = Set.of("move", "hold", "attack", "retreat", "follow", "patrol", "escort",
		"besiege", "cut_road", "strike", "intercept", "support", "scout", "transport", "land", "bombard", "blockade");

	@Test
	void realFilesLoad() throws IOException {
		List<String> errors = new ArrayList<>();
		LoadedCatalog catalog = TestCatalogs.real(errors::add);
		assertEquals(List.of(), errors);
		Set<String> files;
		try (Stream<Path> paths = Files.list(SWORDSMAN.getParent())) {
			files = paths.map(path -> "civilizations:" + path.getFileName().toString().replace(".json", ""))
				.collect(Collectors.toSet());
		}
		assertEquals(files, catalog.units().stream().map(UnitType::id).collect(Collectors.toSet()));
		assertEquals(ORDERS, TestCatalogs.orders().stream().map(OrderType::id).collect(Collectors.toSet()));
		assertEquals(5, TestCatalogs.eras().size());
	}

	@Test
	void everyUnitSurvivesARoundTrip() {
		for (UnitType unit : TestCatalogs.withTestPack(error -> { }).units()) {
			JsonElement json = MilitaryTypeCodecs.UNIT.encodeStart(JsonOps.INSTANCE, unit).getOrThrow();
			assertEquals(unit, MilitaryTypeCodecs.UNIT.parse(JsonOps.INSTANCE, json).getOrThrow());
		}
	}

	@Test
	void unitWithAnUnknownBehaviourLoadsAndHolds() {
		List<String> errors = new ArrayList<>();
		LoadedCatalog catalog = TestCatalogs.withTestPack(errors::add);
		assertTrue(catalog.unit("testpack:test_dreamer").isPresent());
		assertEquals(1, errors.size());
		Squad squad = new Squad(1, "testpack:test_dreamer", Order.of("attack", new OrderTarget.Place(ArmyScene.PLACE),
			Order.Giver.NOBODY, 5));
		assertEquals(Order.HOLD, catalog.behaviour(squad.unitId).next(squad).type());
		assertEquals("attack", catalog.behaviour(ArmyScene.SWORDSMAN).next(squad).type());
	}

	@Test
	void unitWithAnUnknownWeaponIsSkippedWithAnError() {
		List<String> errors = new ArrayList<>();
		LoadedCatalog catalog = new LoadedCatalog(TestCatalogs.testUnits(), List.of(), TestCatalogs.orders(),
			TestCatalogs.eras(), errors::add);
		assertTrue(catalog.unit("testpack:test_tank").isEmpty());
		assertTrue(catalog.unit("testpack:test_dreamer").isPresent());
		assertTrue(errors.stream().anyMatch(e -> e.contains("testpack:test_tank") && e.contains("test_cannon")));
	}

	@Test
	void impossibleSquadSizeIsRefused() {
		JsonObject json = TestCatalogs.json(SWORDSMAN);
		json.getAsJsonObject("squad").addProperty("maximum", 13);
		assertTrue(MilitaryTypeCodecs.UNIT.parse(JsonOps.INSTANCE, json).isError());
	}

	@Test
	void erasAreComparedByOrderOnly() {
		LoadedCatalog catalog = TestCatalogs.real();
		assertTrue(catalog.era("machine").reaches(catalog.era("industrial")));
		assertFalse(catalog.era("medieval").reaches(catalog.era("gunpowder")));
		assertTrue(new EraType("a", 3, "", "", 1, EraType.NO_GARRISON)
			.reaches(new EraType("z", 3, "", "", 1, EraType.NO_GARRISON)));
	}

	@Test
	void unknownEraIsTheFirstEra() {
		assertEquals("medieval", TestCatalogs.real().era("space").id());
		assertEquals(EraType.UNKNOWN, LoadedCatalog.EMPTY.era("medieval"));
	}
}
