package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

final class LeatherFabricRecruitmentTest {
	private static CivWorldState worldWithCamp() {
		CivWorldState state = new CivWorldState();
		Village village = new Village(1, "Oakhaven", new Pos(0, 64, 0), 1L);
		for (int i = 1; i <= 20; i++) {
			village.citizens.add(new Citizen(i, "C" + i, false, false));
		}
		Building camp = new Building(1, Building.ARMY_CAMP, 1, new Pos(0, 64, 0), 0, Set.of(new Pos(0, 64, 0)), 0, 0, "");
		village.buildings.add(camp);
		village.buildingEffects.put(camp.id(), new Effects(0, 0, 0, 0, false, 0, 0, null, 0, 0, 0, 0, 10, 0, 0, 0));
		state.villages.add(village);
		Kingdom kingdom = new Kingdom(1);
		kingdom.capitalId = village.id;
		kingdom.villageIds.add(village.id);
		state.kingdoms.add(kingdom);
		return state;
	}

	@Test
	void leatherArmourUnitCostsOneFabricPerPartAndNotLeather() {
		MilitaryCatalog catalog = TestCatalogs.real();
		UnitType leatherUnit = catalog.units().stream()
			.filter(u -> !u.isCraft() && u.cost().madeIn().equals(Building.ARMY_CAMP))
			.filter(u -> u.equipment().values().stream().filter(v -> v.contains("leather_")).count() == 2)
			.findFirst()
			.orElseThrow();

		Map<String, Integer> cost = Recruitment.equipment(leatherUnit);
		assertEquals(2, cost.getOrDefault(Goods.FABRIC, 0));
		assertFalse(cost.containsKey("minecraft:leather"));

		CivWorldState state = worldWithCamp();
		Village village = state.villages.getFirst();
		leatherUnit.cost().goods().forEach((g, amount) -> village.stockpile.add(g, amount * 5L));

		Recruitment.Result withoutFabric = Recruitment.order(state, catalog, TopicTree.EMPTY, village.id,
			leatherUnit.id(), 2);
		assertEquals(new Recruitment.Refused(Recruitment.NO_GOODS), withoutFabric);

		village.stockpile.add(Goods.FABRIC, 4);
		Recruitment.Result withFabric = Recruitment.order(state, catalog, TopicTree.EMPTY, village.id,
			leatherUnit.id(), 2);
		assertInstanceOf(Recruitment.Accepted.class, withFabric);
		assertEquals(0, village.stockpile.count(Goods.FABRIC));
	}

	@Test
	void fabricShortageNeverStopsMilitiaRecruitment() {
		MilitaryCatalog catalog = TestCatalogs.real();
		UnitType militia = catalog.units().stream()
			.filter(u -> !u.isCraft() && u.cost().madeIn().equals(Building.ARMY_CAMP))
			.filter(u -> u.equipment().values().stream().noneMatch(v -> v.contains("leather_")))
			.filter(u -> u.npcShare() == 0)
			.findFirst()
			.orElseThrow();

		CivWorldState state = worldWithCamp();
		Village village = state.villages.getFirst();
		militia.cost().goods().forEach((g, amount) -> village.stockpile.add(g, amount * 5L));
		assertEquals(0, village.stockpile.count(Goods.FABRIC));

		Recruitment.Result result = Recruitment.order(state, catalog, TopicTree.EMPTY, village.id, militia.id(), 2);
		assertInstanceOf(Recruitment.Accepted.class, result);
	}
}
