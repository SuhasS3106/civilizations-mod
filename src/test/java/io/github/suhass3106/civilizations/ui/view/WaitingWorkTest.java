package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WaitingWorkTest {
	private static final ViewPart.GrowthRow GROWTH = new ViewPart.GrowthRow(true, Optional.empty(), Optional.empty(), 50);

	private static List<ViewPart.CostRow> wood(long amount, long have) {
		return List.of(new ViewPart.CostRow(Goods.WOOD, amount, have));
	}

	private static ViewPart.BuildingRow building(int id, String type, long amount, long have, int housesHave) {
		return new ViewPart.BuildingRow(id, type, 1, false, 0, 0, Optional.of(new ViewPart.NextLevel(wood(amount, have),
			List.of(new ViewPart.RequirementRow("house", 2, housesHave)), have >= amount, 0)), true, Optional.empty());
	}

	@Test
	void showsOnlyWorkThatLacksResourcesTheNearestFirst() {
		ViewPart.BuildPart part = new ViewPart.BuildPart(
			List.of(new ViewPart.CatalogueEntry("refinery", "industry", wood(60, 50), List.of(), false, Effects.NONE)),
			List.of(),
			List.of(building(1, "hall", 100, 50, 2), building(2, "hall", 100, 50, 2), building(3, "house", 10, 50, 2),
				building(4, "station", 100, 50, 0)),
			GROWTH);

		assertEquals(List.of(new WaitingWork("refinery", 1, wood(60, 50)), new WaitingWork("hall", 2, wood(100, 50))),
			WaitingWork.of(part, 4));
		assertEquals(1, WaitingWork.of(part, 1).size());
	}
}
