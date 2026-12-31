package io.github.suhass3106.civilizations.sim.military.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Siege;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KnownVillagesTest {
	private static final Optional<Vec3d> FAR = Optional.of(new Vec3d(-90_000, 64, 0));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 10);
	private final Village town = scene.village(arden, 10);
	private final KnownVillages known = new KnownVillages();

	@BeforeEach
	void aPlayerRules() {
		arden.rulers.add(new PlayerRef(new UUID(0, 1)));
		town.food = 500;
		state.lastTick = 1000;
	}

	private void besiege() {
		state.military.records.sieges.put(town.id, new Siege(town.id, 99, 0, 5));
		update(known);
		town.food = 20;
		state.lastTick = 4000;
		update(known);
	}

	private void update(KnownVillages villages) {
		CutOffNews.step(state, state.lastTick);
		villages.update(state);
	}

	@Test
	void peaceIsLive() {
		update(known);
		assertSame(town, known.known(town, FAR));
		assertTrue(known.ticksWithoutNews(town, FAR, 1000).isEmpty());
	}

	@Test
	void besiegedSettlementShowsTheLastReport() {
		besiege();
		assertEquals(500, known.known(town, FAR).food);
		assertEquals(3000, known.ticksWithoutNews(town, FAR, 4000).orElseThrow());
	}

	@Test
	void playerAtThePlaceSeesTheTruth() {
		besiege();
		assertSame(town, known.known(town, Optional.of(NewsRoute.middle(town))));
	}

	@Test
	void playerInADifferentWorldSeesTheLastReport() {
		besiege();
		assertEquals(500, known.known(town, Optional.empty()).food);
	}

	@Test
	void settlementIsLiveAgainAfterTheSiege() {
		besiege();
		state.military.records.sieges.clear();
		update(known);
		assertSame(town, known.known(town, FAR));
	}

	@Test
	void reportSurvivesRestartAndUpdatesOnNewMessage() {
		besiege();
		KnownVillages afterRestart = new KnownVillages();
		update(afterRestart);
		assertEquals(500, afterRestart.known(town, FAR).food);
		assertEquals(3000, afterRestart.ticksWithoutNews(town, FAR, 4000).orElseThrow());
		town.food = 120;
		state.military.reports.put(town.id, Report.of(town, 3500));
		update(afterRestart);
		assertEquals(120, afterRestart.known(town, FAR).food);
		assertEquals(500, afterRestart.ticksWithoutNews(town, FAR, 4000).orElseThrow());
	}

	@Test
	void inspectReturnsSavedReportAndAgeWhenCutOffAndLiveInPeace() {
		KnownVillages.TownReport live = known.inspect(state, town, FAR);
		assertEquals(500, live.report().food());
		assertTrue(live.ageTicks().isEmpty());

		besiege();
		KnownVillages.TownReport cutOff = known.inspect(state, town, FAR);
		assertEquals(500, cutOff.report().food());
		assertEquals(3000, cutOff.ageTicks().orElseThrow());

		KnownVillages.TownReport atTown = known.inspect(state, town, Optional.of(NewsRoute.middle(town)));
		assertEquals(20, atTown.report().food());
		assertTrue(atTown.ageTicks().isEmpty());
	}
}
