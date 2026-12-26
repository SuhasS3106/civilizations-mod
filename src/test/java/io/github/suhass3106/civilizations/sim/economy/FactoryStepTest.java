package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FactoryStepTest {
	private static final int FIRST = 4;
	private static final int SECOND = 7;
	private static final long RESERVE = 64;
	private static final String LAVA_BUCKET = "minecraft:lava_bucket";
	private static final String TEST_FUEL = "testpack:test_fuel";
	private static final Effects REFINERY = new Effects(0, 2, 0, 0, false, 0, 2, null, 0, 24);
	private static final Effects POWDER_FACTORY = new Effects(0, 2, 0, 0, false, 0, 2, null, 0, 0, 24);

	private static Village village(int staffWorking) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		v.stockpile.setCapacity(256);
		for (int i = 0; i < staffWorking; i++) {
			Citizen c = new Citizen(v.newId(), "S", false, false);
			c.job = Job.STAFF;
			v.citizens.add(c);
		}
		return v;
	}

	private static Village add(Village v, int id, Effects effects) {
		v.buildings.add(new Building(id, "civilizations:factory_" + id, 1, new Pos(8, 64, 8), 0, Set.of(), 0, 2));
		v.buildingEffects.put(id, effects);
		Staffing.assign(v);
		return v;
	}

	private static Village refinery(int staffWorking) {
		return add(village(staffWorking), FIRST, REFINERY);
	}

	private static Village powderFactory(int staffWorking) {
		Village v = add(village(staffWorking), FIRST, POWDER_FACTORY);
		v.stockpile.add(Goods.ORE, 100);
		v.stockpile.add(Goods.WOOD, 100);
		return v;
	}

	@Test
	void fabricStopsAt5PercentOfTheStorageAndKeepsTheWool() {
		Village v = refinery(2);
		v.stockpile.setCapacity(400);
		v.stockpile.add(Goods.WOOL, 60);
		FactoryStep.run(v, RESERVE);
		FactoryStep.run(v, RESERVE);
		assertEquals(20, v.stockpile.count(Goods.FABRIC));
		assertEquals(20, v.stockpile.count(Goods.WOOL));
	}

	private static long metal(Village v) {
		return v.stockpile.count(Goods.METAL);
	}

	private static long powder(Village v) {
		return v.stockpile.count(Goods.POWDER);
	}

	@Test
	void oreAndWoodMakeMetal() {
		Village v = refinery(2);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, 100);
		FactoryStep.run(v, RESERVE);
		assertEquals(10, metal(v));
		assertEquals(0, v.stockpile.count(Goods.ORE));
		assertEquals(90, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void lavaIsUsedBeforeWood() {
		Village v = refinery(2);
		Energy.store(v, TestCatalogs.energySources(), LAVA_BUCKET);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, 100);
		FactoryStep.run(v, RESERVE);
		assertEquals(10, metal(v));
		assertEquals(56, v.energy);
		assertEquals(100, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void woodAndLavaGiveTheSameEnergyAsBefore() {
		assertEquals(1, TestCatalogs.energySources().units(Goods.WOOD));
		assertEquals(66, TestCatalogs.energySources().units(LAVA_BUCKET));
	}

	@Test
	void lavaFromTheStockpileIsBurntOnlyWhenNecessary() {
		Village v = refinery(2);
		v.stockpile.add(LAVA_BUCKET, 3);
		v.stockpile.add(Goods.ORE, 100);
		FactoryStep.run(v, RESERVE, TestCatalogs.energySources());
		assertEquals(24, metal(v));
		assertEquals(2, v.stockpile.count(LAVA_BUCKET));
		assertEquals(42, v.energy);
		FactoryStep.run(v, RESERVE, TestCatalogs.energySources());
		assertEquals(48, metal(v));
		assertEquals(2, v.stockpile.count(LAVA_BUCKET));
		assertEquals(18, v.energy);
	}

	@Test
	void noOreBurnsNoFuel() {
		Village v = refinery(2);
		v.stockpile.add(LAVA_BUCKET, 3);
		FactoryStep.run(v, RESERVE, TestCatalogs.energySources());
		assertEquals(3, v.stockpile.count(LAVA_BUCKET));
		assertEquals(0, v.energy);
	}

	@Test
	void fuelOfAnotherPackIsBurntWithoutACodeChange() {
		Village v = refinery(2);
		v.stockpile.add(TEST_FUEL, 2);
		v.stockpile.add(Goods.ORE, 100);
		FactoryStep.run(v, RESERVE, TestCatalogs.energySourcesWithTestPack());
		assertEquals(16, metal(v));
		assertEquals(0, v.stockpile.count(TEST_FUEL));
		assertEquals(0, v.energy);
	}

	@Test
	void woodReserveStays() {
		Village v = refinery(2);
		v.stockpile.add(Goods.ORE, 100);
		v.stockpile.add(Goods.WOOD, 70);
		FactoryStep.run(v, RESERVE);
		assertEquals(6, metal(v));
		assertEquals(RESERVE, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void noEnergyStopsTheRefinery() {
		Village v = refinery(2);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, RESERVE);
		FactoryStep.run(v, RESERVE);
		assertEquals(0, metal(v));
	}

	@Test
	void halfStaffRefinesHalf() {
		Village v = refinery(1);
		v.stockpile.add(Goods.ORE, 100);
		v.stockpile.add(Goods.WOOD, 100);
		FactoryStep.run(v, RESERVE);
		assertEquals(12, metal(v));
	}

	@Test
	void fullStockpileStopsTheRefinery() {
		Village v = refinery(2);
		v.stockpile.setCapacity(10);
		v.stockpile.add(Goods.ORE, 10);
		FactoryStep.run(v, 0);
		assertEquals(0, metal(v));
	}

	@Test
	void energyIsCapped() {
		Village v = refinery(2);
		for (int i = 0; i < 200; i++) {
			Energy.store(v, TestCatalogs.energySources(), LAVA_BUCKET);
		}
		assertEquals(Energy.LIMIT, v.energy);
	}

	@Test
	void fullStaffMakes24() {
		Village v = powderFactory(2);
		FactoryStep.run(v, RESERVE);
		assertEquals(24, powder(v));
	}

	@Test
	void halfStaffMakes12() {
		Village v = powderFactory(1);
		FactoryStep.run(v, RESERVE);
		assertEquals(12, powder(v));
	}

	@Test
	void oneWoodAndOneOreMakeTwoPowder() {
		Village v = powderFactory(2);
		v.stockpile.remove(Goods.ORE, 99);
		FactoryStep.run(v, RESERVE);
		assertEquals(2, powder(v));
		assertEquals(0, v.stockpile.count(Goods.ORE));
		assertEquals(99, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void noEnergyIsUsed() {
		Village v = powderFactory(2);
		Energy.store(v, TestCatalogs.energySources(), LAVA_BUCKET);
		long before = v.energy;
		FactoryStep.run(v, RESERVE);
		assertEquals(before, v.energy);
		assertEquals(88, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void fullWarehouseStopsIt() {
		Village v = powderFactory(2);
		v.stockpile.setCapacity(200);
		FactoryStep.run(v, RESERVE);
		assertEquals(0, powder(v));
	}

	@Test
	void refineryAndFactoryShareTheOreById() {
		Village refineryFirst = add(add(village(4), FIRST, REFINERY), SECOND, POWDER_FACTORY);
		refineryFirst.stockpile.add(Goods.ORE, 30);
		refineryFirst.stockpile.add(Goods.WOOD, 200);
		FactoryStep.run(refineryFirst, RESERVE);
		assertEquals(24, metal(refineryFirst));
		assertEquals(12, powder(refineryFirst));

		Village factoryFirst = add(add(village(4), SECOND, REFINERY), FIRST, POWDER_FACTORY);
		factoryFirst.stockpile.add(Goods.ORE, 30);
		factoryFirst.stockpile.add(Goods.WOOD, 200);
		FactoryStep.run(factoryFirst, RESERVE);
		assertEquals(18, metal(factoryFirst));
		assertEquals(24, powder(factoryFirst));
	}
}
