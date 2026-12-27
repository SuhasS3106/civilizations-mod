package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.CraftOrder;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProductionTest {
	private static final String TANK = "testpack:test_tank";
	private static final int WORKS = 900;
	private static final int WORKERS = 5;
	private static final int DAYS_FOR_ONE = 8;
	private static final MilitaryCatalog CATALOG = TestCatalogs.withTestPack(error -> { });
	private static final TopicTree NO_TOPICS = new TopicTree(List.of(), era -> null);

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 40);
	private final Village home = scene.capital(arden);

	private void works(int parking) {
		home.buildings.add(new Building(WORKS, "testpack:works", 1, home.centre, 0, Set.of(), 0, 0));
		home.buildingEffects.put(WORKS, Effects.workshop(WORKERS, parking));
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.METAL, 100);
		home.citizens.stream().filter(Citizen::civilianAdult).limit(WORKERS).forEach(citizen -> {
			citizen.job = Job.STAFF;
			citizen.workplaceId = WORKS;
		});
	}

	private Production.Result order() {
		return Production.order(scene.state, CATALOG, NO_TOPICS, home.id, WORKS, TANK);
	}

	private void days(int count) {
		for (int day = 0; day < count; day++) {
			Production.daily(scene.state, CATALOG);
		}
	}

	private List<CraftOrder> orders() {
		return scene.state.military.records.craftOrders;
	}

	private static String reason(Production.Result result) {
		return assertInstanceOf(Production.Refused.class, result).reasonKey();
	}

	@Test
	void craftNeedsLabourAndGoods() {
		works(4);
		assertInstanceOf(Production.Accepted.class, order());
		assertEquals(60, home.stockpile.count(Goods.METAL));
		days(DAYS_FOR_ONE - 1);
		assertTrue(scene.state.military.crafts.isEmpty());
		days(1);
		Craft craft = scene.state.military.crafts.getFirst();
		assertEquals(TANK, craft.typeId);
		assertEquals(arden.id, craft.kingdomId);
		assertEquals(home.id, craft.homeVillageId);
		assertEquals(Set.of("body", "engine", "weapon"), craft.partHealth.keySet());
		assertTrue(orders().isEmpty());
	}

	@Test
	void emptyStaffMakesNothing() {
		works(4);
		order();
		home.citizens.forEach(citizen -> citizen.workplaceId = null);
		days(DAYS_FOR_ONE * 2);
		assertEquals(400, orders().getFirst().labourLeft());
	}

	@Test
	void oneWorkshopMakesOneCraftAfterTheOther() {
		works(4);
		order();
		order();
		days(DAYS_FOR_ONE);
		assertEquals(1, scene.state.military.crafts.size());
		assertEquals(400, orders().getFirst().labourLeft());
		days(DAYS_FOR_ONE);
		assertEquals(2, scene.state.military.crafts.size());
	}

	@Test
	void ordersAreRefusedWithAReason() {
		assertEquals(Production.NO_WORKSHOP, reason(order()));
		assertEquals(Recruitment.UNKNOWN_UNIT, reason(Production.order(scene.state, CATALOG, NO_TOPICS, home.id, WORKS,
			ArmyScene.SWORDSMAN)));
		works(4);
		home.stockpile.remove(Goods.METAL, 61);
		assertEquals(Recruitment.NO_GOODS, reason(order()));
	}

	@Test
	void parkingPlacesLimitTheCraft() {
		works(1);
		order();
		assertEquals(Production.NO_PARKING, reason(order()));
		days(DAYS_FOR_ONE);
		assertEquals(Production.NO_PARKING, reason(order()));
	}

	@Test
	void lostWorkshopGivesTheGoodsBack() {
		works(4);
		order();
		home.buildings.removeIf(building -> building.id() == WORKS);
		days(1);
		assertTrue(orders().isEmpty());
		assertEquals(100, home.stockpile.count(Goods.METAL));
	}

	@Test
	void lostWorkshopGivesTheGoodsBackToAFullStockpile() {
		works(4);
		order();
		home.stockpile.setCapacity(home.stockpile.total());
		home.buildings.removeIf(building -> building.id() == WORKS);
		days(1);
		assertEquals(100, home.stockpile.count(Goods.METAL));
	}
}
