package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.PublicServices.Service;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PublicServicesTest {
	private static Village village(int citizens) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		for (int i = 0; i < citizens; i++) {
			v.citizens.add(new Citizen(v.newId(), "C", false, false));
		}
		return v;
	}

	private static void house(Village v) {
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), 4, 0));
	}

	@Test
	void eachLimitIsExact() {
		int[] counts = {19, 20, 39, 40, 69, 70, 99, 100};
		int[] sizes = {1, 2, 2, 3, 3, 4, 4, 6};
		for (int i = 0; i < counts.length; i++) {
			Village v = village(counts[i]);
			assertEquals(sizes[i], PublicServices.expected(v, true, 20).size(), "citizens " + counts[i]);
		}
	}

	@Test
	void twentyCitizensExpectAWarehouse() {
		assertEquals(List.of(Service.FOOD_FIELDS), PublicServices.expected(village(19), true, 0));
		assertEquals(List.of(Service.FOOD_FIELDS, Service.WAREHOUSE), PublicServices.expected(village(20), true, 0));
	}

	@Test
	void housesDoNotCount() {
		Village v = village(40);
		for (int i = 0; i < 50; i++) {
			house(v);
		}
		List<Service> missing = PublicServices.missing(v, SimConfig.defaults(), true, 0, false);
		assertTrue(missing.contains(Service.WAREHOUSE));
		assertTrue(missing.contains(Service.TOWN_HALL_2));
	}

	@Test
	void railLineHasTwentyDays() {
		Village v = village(100);
		assertFalse(PublicServices.expected(v, true, 19).contains(Service.RAIL_LINE));
		assertTrue(PublicServices.expected(v, true, 20).contains(Service.RAIL_LINE));
	}

	@Test
	void npcKingdomExpectsNoRail() {
		Village v = village(100);
		assertFalse(PublicServices.expected(v, false, 100).contains(Service.RAIL_LINE));
	}

	@Test
	void outpostExpectsNothing() {
		Village v = village(100);
		v.kind = VillageKind.OUTPOST;
		assertTrue(PublicServices.expected(v, true, 100).isEmpty());
	}

	@Test
	void scoreIsOneWhenNothingIsMissing() {
		assertEquals(1.0, PublicServices.score(List.of(Service.WAREHOUSE), List.of()));
		assertEquals(0.5, PublicServices.score(List.of(Service.WAREHOUSE, Service.TOWN_HALL_2), List.of(Service.TOWN_HALL_2)));
	}
}
