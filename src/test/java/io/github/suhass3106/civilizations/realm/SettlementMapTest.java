package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.realm.WorldForecast.PlannedSettlement;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SettlementMapTest {
	private static final MapWindow WINDOW = MapWindow.around(0, 0);

	private static Village village(CivWorldState state, int id, String name, int x, String kingdomName) {
		Village village = new Village(id, name, new Pos(x, 64, 0), 1L);
		village.buildings.add(new Building(1, "civilizations:house", 1, new Pos(x, 64, 4), 0,
			Set.of(new Pos(x, 64, 4), new Pos(x + 5, 64, 9)), 0, 0));
		Kingdom kingdom = new Kingdom(id);
		kingdom.name = kingdomName;
		kingdom.colour = id;
		kingdom.capitalId = id;
		kingdom.villageIds.add(id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return village;
	}

	private static PlannedSettlement planned(int index, int x) {
		SettlementSite site = new SettlementSite(new SiteKey(0, 0, index), index == 0, x, 0, 64, "minecraft:plains", 5L);
		return new PlannedSettlement(site, 5L, List.of(new ViewPart.Rect(x, 0, x + 9, 4)),
			List.of(new ViewPart.Outline(0, "civilizations:house", x, 6, x + 6, 12, false)));
	}

	@Test
	void showsTheBuildingsOfOtherKingdomsButNotTheViewedOnes() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, "Home", 0, "Arden");
		village(state, 2, "Rival", 600, "Brask");
		List<ViewPart.SettlementShape> shapes = SettlementMap.shapes(state, List.of(), WINDOW, own);
		assertEquals(List.of("Home", "Rival"), shapes.stream().map(ViewPart.SettlementShape::name).toList());
		assertTrue(shapes.getFirst().buildings().isEmpty());
		assertEquals(new ViewPart.Outline(1, "civilizations:house", 600, 4, 605, 9, false),
			shapes.getLast().buildings().getFirst());
		assertEquals("Brask", shapes.getLast().kingdom());
		assertEquals(2, shapes.getLast().colour());
	}

	@Test
	void aPlannedSettlementShowsUntilTheRealOneExists() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, "Home", 0, "Arden");
		List<PlannedSettlement> planned = List.of(planned(0, 700), planned(1, 900));
		List<ViewPart.SettlementShape> before = SettlementMap.shapes(state, planned, WINDOW, own);
		assertEquals(List.of(0, 700, 900), before.stream().map(ViewPart.SettlementShape::x).toList());
		assertTrue(before.get(1).capital());
		assertEquals(before.get(1).kingdom(), before.get(2).kingdom());
		village(state, 2, "Real", 700, "Brask").siteKey = new SiteKey(0, 0, 0).text();
		List<ViewPart.SettlementShape> after = SettlementMap.shapes(state, planned, WINDOW, own);
		assertEquals(List.of("Home", "Real"), after.stream().limit(2).map(ViewPart.SettlementShape::name).toList());
		assertEquals(3, after.size());
		assertEquals(planned.getFirst().streets(), after.get(1).streets());
	}

	@Test
	void aSettlementOutsideTheWindowIsNotSent() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, "Home", 0, "Arden");
		village(state, 2, "Far", 5000, "Brask");
		assertEquals(1, SettlementMap.shapes(state, List.of(planned(0, -4000)), WINDOW, own).size());
	}
}
