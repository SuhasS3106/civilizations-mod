package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.suhass3106.civilizations.config.CivConfigModel;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.List;
import org.junit.jupiter.api.Test;

class SettlementRoadsTest {
	private static final int LAST = SettlementSites.CELL - 1;

	private static WorldPlan world(boolean settlementRoads) {
		return new WorldPlan(1, new FakeSampler(), new TestShapes(), true, KingdomSettings.defaults(),
			GreenerySettings.DEFAULT, settlementRoads);
	}

	@Test
	void roadsAreOffInTheDefaultConfig() {
		assertFalse(new CivConfigModel().settlementRoads);
	}

	@Test
	void settlementsHaveNoRoadsBetweenThemWhenRoadsAreOff() {
		WorldPlan world = world(false);
		assertFalse(world.sites().inCell(0, 0).size() < 2);
		assertEquals(List.of(), world.roads(0, 0));
		assertEquals(List.of(), world.roadColumns(0, 0, LAST, LAST));
	}

	@Test
	void settlementsHaveRoadsBetweenThemWhenRoadsAreOn() {
		WorldPlan world = world(true);
		assertEquals(world.sites().inCell(0, 0).size() - 1, world.roads(0, 0).size());
		assertFalse(world.roadColumns(0, 0, LAST, LAST).isEmpty());
	}
}
