package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RefineryStepTest {
	private static final int REFINERY = 4;
	private static final long RESERVE = 64;

	private static Village refinery(int staffWorking) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		v.stockpile.setCapacity(256);
		v.buildings.add(new Building(REFINERY, "civilizations:refinery", 1, new Pos(8, 64, 8), 0, Set.of(), 0, 2));
		v.buildingEffects.put(REFINERY, new Effects(0, 2, 0, 0, false, 0, 2, null, 0, 24));
		for (int i = 0; i < staffWorking; i++) {
			Citizen c = new Citizen(v.newId(), "S", false, false);
			c.job = Job.STAFF;
			v.citizens.add(c);
		}
		Staffing.assign(v);
		return v;
	}

	private static long metal(Village v) {
		return v.stockpile.count(Goods.METAL);
	}

	@Test
	void oreAndWoodMakeMetal() {
		Village v = refinery(2);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, 100);
		RefineryStep.run(v, RESERVE);
		assertEquals(10, metal(v));
		assertEquals(0, v.stockpile.count(Goods.ORE));
		assertEquals(90, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void lavaIsUsedBeforeWood() {
		Village v = refinery(2);
		Energy.store(v, Energy.Source.LAVA_BUCKET);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, 100);
		RefineryStep.run(v, RESERVE);
		assertEquals(10, metal(v));
		assertEquals(56, v.energy);
		assertEquals(100, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void woodReserveStays() {
		Village v = refinery(2);
		v.stockpile.add(Goods.ORE, 100);
		v.stockpile.add(Goods.WOOD, 70);
		RefineryStep.run(v, RESERVE);
		assertEquals(6, metal(v));
		assertEquals(RESERVE, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void noEnergyStopsTheRefinery() {
		Village v = refinery(2);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, RESERVE);
		RefineryStep.run(v, RESERVE);
		assertEquals(0, metal(v));
	}

	@Test
	void halfStaffRefinesHalf() {
		Village v = refinery(1);
		v.stockpile.add(Goods.ORE, 100);
		v.stockpile.add(Goods.WOOD, 100);
		RefineryStep.run(v, RESERVE);
		assertEquals(12, metal(v));
	}

	@Test
	void fullStockpileStopsTheRefinery() {
		Village v = refinery(2);
		v.stockpile.setCapacity(10);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, 0);
		RefineryStep.run(v, RESERVE);
		assertEquals(0, metal(v));
	}

	@Test
	void energyIsCapped() {
		Village v = refinery(2);
		for (int i = 0; i < 200; i++) {
			Energy.store(v, Energy.Source.LAVA_BUCKET);
		}
		assertEquals(Energy.LIMIT, v.energy);
	}
}
