package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class KingSitesTest {
	private static final int CAPITALS = 50;

	private static SettlementPlan capital(long seed) {
		return SettlementPlanner.plan(new SettlementSite(new SiteKey(0, 0, 0), true, 1000, -2000, GrowingWorld.Y,
			"minecraft:plains", seed), GrowingWorld.SHAPES);
	}

	private static Optional<SiteSearch.Site> site(SettlementPlan plan, String definitionId) {
		CivWorldState state = new CivWorldState();
		Founding.found(state, List.of(plan), GrowingWorld.SHAPES, TestDefinitions::level, GrowingWorld.CONFIG);
		return GrowingWorld.site(state.villages.getFirst(), plan, definitionId, GrowingWorld.streets(plan));
	}

	@ParameterizedTest
	@ValueSource(strings = {Building.ARMY_CAMP, Knowledge.LIBRARY})
	void eachCapitalHasRoomBesideItsWall(String definitionId) {
		int found = 0;
		int inTheWall = 0;
		for (long seed = 0; seed < CAPITALS; seed++) {
			SettlementPlan plan = capital(seed);
			Optional<SiteSearch.Site> site = site(plan, definitionId);
			Set<Pos> wall = plan.wallColumns(GrowingWorld.SHAPES);
			found += site.isPresent() ? 1 : 0;
			inTheWall += site.filter(s -> s.placed().footprint().stream()
				.anyMatch(pos -> wall.contains(new Pos(pos.x(), 0, pos.z())))).isPresent() ? 1 : 0;
		}
		assertEquals("50 found, 0 in the wall", found + " found, " + inTheWall + " in the wall");
	}
}
