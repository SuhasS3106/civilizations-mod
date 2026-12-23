package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.ExploredChunks;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import io.github.suhass3106.civilizations.ui.view.ViewPart.SightPart;
import io.github.suhass3106.civilizations.world.TerritoryRegion;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MapSightTest {
	private static final PlayerRef RULER = new PlayerRef(new UUID(0, 1));
	private static final PlayerRef OTHER = new PlayerRef(new UUID(0, 2));
	private static final MapWindow WINDOW = MapWindow.around(0, 0);

	private final TerritoryRegion region =
		new TerritoryRegion(new Area(WINDOW.minChunkX(), WINDOW.minChunkZ(), MapWindow.CHUNKS));

	private static CivWorldState ruledState() {
		CivWorldState state = new CivWorldState();
		state.villages.add(new Village(1, "Home", new Pos(0, 64, 0), 1L));
		Kingdom kingdom = new Kingdom(1);
		kingdom.villageIds.add(1);
		kingdom.rulers.add(RULER);
		state.kingdoms.add(kingdom);
		return state;
	}

	private SightPart sight(MapSight sight, CivWorldState state, PlayerRef player) {
		return sight.update(state, player, Set.of(), region, WINDOW);
	}

	@Test
	void theRulerSeesTheHomeAndNothingElse() {
		SightPart sight = sight(new MapSight(), ruledState(), RULER);
		assertTrue(sight.sees(0, 0));
		assertTrue(sight.sees(ExploredChunks.REVEAL_RADIUS, 0));
		assertFalse(sight.sees(ExploredChunks.REVEAL_RADIUS + 1, 0));
	}

	@Test
	void eachPlayerSeesOnlyTheOwnJourney() {
		CivWorldState state = ruledState();
		MapSight mapSight = new MapSight();
		SightPart before = sight(mapSight, state, RULER);
		KingdomKnowledge.revealAround(state, OTHER, -40, 30);
		assertSame(before, sight(mapSight, state, RULER));
		KingdomKnowledge.revealAround(state, RULER, 40, 30);
		SightPart after = sight(mapSight, state, RULER);
		assertTrue(after.sees(40, 30));
		assertFalse(after.sees(-40, 30));
	}

	@Test
	void aTileIsSeenWhenOneChunkIsSeen() {
		SightPart sight = sight(new MapSight(), ruledState(), RULER);
		assertTrue(MapSight.seesTile(sight, new TileKey(-1, -1)));
		assertFalse(MapSight.seesTile(sight, new TileKey(1, 1)));
	}

	@Test
	void aTileUnderTheEdgeOfTheFogIsSent() {
		CivWorldState state = ruledState();
		KingdomKnowledge.revealAround(state, RULER, 40 - ExploredChunks.REVEAL_RADIUS, 40);
		SightPart sight = sight(new MapSight(), state, RULER);
		assertFalse(sight.sees(48, 40));
		assertTrue(MapSight.seesTile(sight, new TileKey(2, 2)));
		assertFalse(MapSight.seesTile(sight, new TileKey(3, 2)));
		KingdomKnowledge.revealAround(state, RULER, 44 - ExploredChunks.REVEAL_RADIUS, 40);
		assertTrue(MapSight.seesTile(sight(new MapSight(), state, RULER), new TileKey(3, 2)));
	}

	@Test
	void aPlayerFromAnOlderSaveKeepsTheKnownDistricts() {
		CivWorldState state = ruledState();
		KingdomKnowledge.markExplored(state, RULER, "s:0:0:1");
		KingdomKnowledge.revealAround(state, RULER, 0, 0);
		KingdomKnowledge.markExplored(state, RULER, "s:0:0:2");
		assertEquals(Set.of("s:0:0:1"), KingdomKnowledge.exploredChunks(state, RULER).districts());
	}
}
