package io.github.suhass3106.civilizations.sim.military.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Siege;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CutOffNewsTest {
	private static final Optional<Vec3d> FAR = Optional.of(new Vec3d(-90_000, 64, 0));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 10);
	private final Village town = scene.village(arden, 10);

	@BeforeEach
	void aPlayerRulesABesiegedTown() {
		arden.rulers.add(new PlayerRef(new UUID(0, 1)));
		town.food = 500;
		state.lastTick = 1000;
		state.military.records.sieges.put(town.id, new Siege(town.id, 99, 0, 5));
	}

	@Test
	void theReportHasTheTimeOfTheCut() {
		CutOffNews.step(state, 1000);
		town.food = 20;
		CutOffNews.step(state, 4000);
		assertEquals(1000, state.military.reports.get(town.id).tick());
		assertEquals(500, state.military.reports.get(town.id).food());
	}

	@Test
	void theReportGoesAwayAfterTheSiege() {
		CutOffNews.step(state, 1000);
		state.military.records.sieges.clear();
		CutOffNews.step(state, 1020);
		assertTrue(state.military.reports.isEmpty());
	}

	@Test
	void aSettlementOfAComputerKingNeedsNoReport() {
		arden.rulers.clear();
		CutOffNews.step(state, 1000);
		assertTrue(state.military.reports.isEmpty());
	}

	@Test
	void theSimulationWritesTheReportWithNoScreen() {
		new Simulation(SimConfig.defaults()).advance(state, 1200);
		assertEquals(1020, state.military.reports.get(town.id).tick());
	}

	@Test
	void lookingDoesNotChangeTheState() {
		CivWorldState before = state.copy();
		KnownVillages known = new KnownVillages();
		known.update(state);
		known.inspect(state, town, FAR);
		assertEquals(before, state);
	}
}
