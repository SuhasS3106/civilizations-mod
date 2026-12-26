package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TownWorkTest {
	private static final int CAMP = 90;

	private static Village town(int idle, int farmers) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		v.stockpile.setCapacity(256);
		for (int i = 0; i < idle + farmers; i++) {
			Citizen c = new Citizen(i + 1, "C" + i, false, false);
			c.job = i < idle ? Job.IDLE : Job.FARMER;
			v.citizens.add(c);
		}
		return v;
	}

	private static void camp(Village v, int id, String good, long perDay) {
		v.buildings.add(new Building(id, "civilizations:camp", 1, new Pos(8, 64, 8), 0, Set.of(), 0, 4));
		v.buildingEffects.put(id, new Effects(0, 4, 0, 0, false, 0, 0, good, perDay));
	}

	@Test
	void busyTownStillGathersWood() {
		assertEquals(Map.of(Goods.WOOD, TownWork.BASE_WOOD), TownWork.output(town(0, 5)));
	}

	@Test
	void eachIdleAdultGathersOneMore() {
		assertEquals(Map.of(Goods.WOOD, TownWork.BASE_WOOD + 6), TownWork.output(town(6, 5)));
	}

	@Test
	void emptyTownGathersNothing() {
		assertEquals(Map.of(), TownWork.output(town(0, 0)));
	}

	@Test
	void gatheringStopsAtHalfOfTheStorage() {
		Village v = town(6, 0);
		v.stockpile.add(Goods.WOOD, 125);
		TownWork.daily(v);
		assertEquals(128, v.stockpile.count(Goods.WOOD));
		TownWork.daily(v);
		assertEquals(128, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void woolStopsAt5PercentOfTheStorageAndLeavesRoomForWood() {
		Village v = town(0, 5);
		v.stockpile.setCapacity(400);
		v.buildings.add(new Building(CAMP, Building.LARGE_FIELD, 1, new Pos(8, 64, 8), 0, Set.of(), 0, 4));
		for (int day = 0; day < 400; day++) {
			TownWork.daily(v);
		}
		assertEquals(20, v.stockpile.count(Goods.WOOL));
		assertEquals(200, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void campsInATownWorkAtHalfSpeedWithIdleAdults() {
		Village v = town(5, 0);
		camp(v, CAMP, Goods.ORE, 24);
		assertEquals(Map.of(Goods.ORE, 12L, Goods.WOOD, TownWork.BASE_WOOD + 1), TownWork.output(v));
	}

	@Test
	void theFirstCampTakesItsWorkersFirst() {
		Village v = town(6, 0);
		camp(v, CAMP + 1, Goods.WOOD, 40);
		camp(v, CAMP, Goods.ORE, 24);
		assertEquals(Map.of(Goods.ORE, 12L, Goods.WOOD, TownWork.BASE_WOOD + 10), TownWork.output(v));
	}
}
