package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.ui.view.ViewPart.Rect;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MapReachTest {
	private static final int MARGIN = MapReach.MARGIN;

	private static Village village(CivWorldState state, int id, int x, int z) {
		Village village = new Village(id, "Village " + id, new Pos(x, 64, z), 1L);
		Kingdom kingdom = new Kingdom(id);
		kingdom.villageIds.add(id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return village;
	}

	@Test
	void discoveredKingdomsWidenTheMapAndUnknownOnesDoNot() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, 0, 0);
		village(state, 2, 3000, -500);
		village(state, 3, -9000, 9000);
		assertEquals(new Rect(-MARGIN, -MARGIN, MARGIN, MARGIN), MapReach.of(state, own, Set.of(1), Set.of()));
		assertEquals(new Rect(-MARGIN, -500 - MARGIN, 3000 + MARGIN, MARGIN),
			MapReach.of(state, own, Set.of(1, 2), Set.of()));
	}

	@Test
	void aDiscoveredSiteWithoutAVillageWidensTheMap() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, 0, 0);
		Rect reach = MapReach.of(state, own, Set.of(1), Set.of("s:2:0:1", "r:-50:0"));
		assertTrue(reach.maxX() > 2 * 1536 + MARGIN);
		assertEquals(-MARGIN, reach.minX());
	}
}
