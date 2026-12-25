package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class CraftFuelTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final UnitType IRONCLAD = CATALOG.unit("civilizations:ironclad").orElseThrow();
	private static final UnitType CATAPULT = CATALOG.unit("civilizations:catapult").orElseThrow();
	private static final int STEP = 20;

	private final Craft ship = craft(IRONCLAD);

	private static Craft craft(UnitType type) {
		return new Craft(1, "", type.id(), 1, CraftMotion.at(Vec3d.ZERO, 0));
	}

	private void sail(double blocks) {
		ship.motion = CraftMotion.at(ship.motion.position().add(new Vec3d(blocks, 0, 0)), 0);
		CraftFuel.burn(IRONCLAD, ship, STEP);
	}

	@Test
	void ironcladUsesCoal() {
		ship.fuel = 10;
		sail(0);
		sail(10);
		assertEquals(10 - 10 * IRONCLAD.supply().fuelPerBlock(), ship.fuel, 1e-9);
	}

	@Test
	void shipWithoutCoalIsSlowButStillMoves() {
		assertTrue(CraftFuel.isEmpty(IRONCLAD, ship));
		double empty = CraftFuel.speedFactor(IRONCLAD, ship);
		ship.fuel = 1;
		assertEquals(CraftFuel.speedFactor(IRONCLAD, ship) * CraftFuel.SPEED_WITHOUT_FUEL, empty, 1e-9);
		assertTrue(empty > 0);
	}

	@Test
	void townFillsTheTankFromItsStore() {
		Stockpile stock = new Stockpile(10_000);
		stock.add(Goods.COAL, 50);
		CraftFuel.load(IRONCLAD, ship, stock);
		assertEquals(50, ship.fuel);
		assertEquals(0, stock.count(Goods.COAL));
		stock.add(Goods.COAL, 500);
		CraftFuel.load(IRONCLAD, ship, stock);
		assertEquals(IRONCLAD.supply().tank(), ship.fuel);
	}

	@Test
	void craftWithNoTankNeedsNoFuel() {
		assertFalse(CraftFuel.isEmpty(CATAPULT, craft(CATAPULT)));
	}
}
