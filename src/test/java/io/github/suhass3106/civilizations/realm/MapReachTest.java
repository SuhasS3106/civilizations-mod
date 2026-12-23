package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.ExploredChunks;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.ui.view.ViewPart.Rect;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MapReachTest {
	private static final int MARGIN = MapReach.MARGIN;

	private static Village village(CivWorldState state, int id, int kingdomId, int x, int z) {
		Village village = new Village(id, "Village " + id, new Pos(x, 64, z), 1L);
		state.villages.add(village);
		state.kingdoms.stream().filter(k -> k.id == kingdomId).findFirst().orElseGet(() -> {
			Kingdom created = new Kingdom(kingdomId);
			state.kingdoms.add(created);
			return created;
		}).villageIds.add(id);
		return village;
	}

	@Test
	void onlyTheVillagesOfTheOwnKingdomWidenTheMap() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, 1, 0, 0);
		village(state, 2, 1, 3000, -500);
		village(state, 3, 2, -9000, 9000);
		assertEquals(new Rect(-MARGIN, -500 - MARGIN, 3000 + MARGIN, MARGIN),
			MapReach.of(state, own, new ExploredChunks(Set.of())));
	}

	@Test
	void exploredLandWidensTheMap() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, 1, 0, 0);
		ExploredChunks explored = new ExploredChunks(Set.of());
		explored.revealAround(-200, 0);
		Rect reach = MapReach.of(state, own, explored);
		assertTrue(reach.minX() <= -208 * 16 - MARGIN && reach.minX() > -240 * 16 - MARGIN);
		assertEquals(MARGIN, reach.maxX());
	}

	@Test
	void aDistrictFromAnOlderSaveWidensTheMap() {
		CivWorldState state = new CivWorldState();
		Village own = village(state, 1, 1, 0, 0);
		Rect reach = MapReach.of(state, own, new ExploredChunks(Set.of("s:2:0:1", "r:-50:0")));
		assertTrue(reach.maxX() > 2 * 1536 + MARGIN);
		assertEquals(-MARGIN, reach.minX());
	}
}
