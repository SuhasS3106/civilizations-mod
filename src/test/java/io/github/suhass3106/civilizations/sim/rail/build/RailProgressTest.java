package io.github.suhass3106.civilizations.sim.rail.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RailProgressTest {
	private static final RailSettings SETTINGS = RailSettings.defaults();

	private CivWorldState state;
	private Village village;
	private RailEdge edge;

	@BeforeEach
	void setUp() {
		state = new CivWorldState();
		village = new Village(1, "V", new Pos(0, 64, 0), 1);
		for (int i = 0; i < 4; i++) {
			Citizen c = new Citizen(village.newId(), "B" + i, false, false);
			c.job = Job.BUILDER;
			village.citizens.add(c);
		}
		state.villages.add(village);
		edge = new RailEdge(state.rail.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(100, 64, 0))));
		edge.status = EdgeStatus.BUILDING;
		state.rail.edges.add(edge);
	}

	private List<Integer> railBuilderIds() {
		return village.citizens.stream().filter(Citizen::railBuilder).map(c -> c.id).toList();
	}

	@Test
	void assignTakesTheLowestTownBuilders() {
		village.citizens.get(0).striking = true;
		RailProgress.assign(village, edge, SETTINGS);
		assertEquals(List.of(2, 3), railBuilderIds());
	}

	@Test
	void railBuildersAdvanceTheEdge() {
		RailProgress.assign(village, edge, SETTINGS);
		for (int i = 0; i < 40; i++) {
			RailProgress.step(state, village, 1.0, SETTINGS);
		}
		assertEquals(2 * 40 * 1.0 / SETTINGS.labourPerBlock(), edge.builtDistance, 1e-9);
	}

	@Test
	void edgeBecomesActiveAtItsLength() {
		RailProgress.assign(village, edge, SETTINGS);
		for (int i = 0; i < 1000; i++) {
			RailProgress.step(state, village, 1.0, SETTINGS);
		}
		assertEquals(edge.length(), edge.builtDistance, 1e-9);
		assertEquals(EdgeStatus.ACTIVE, edge.status);
	}

	@Test
	void twoNewTracksTakeTwiceTheWorkAndThenAreOpen() {
		edge.status = EdgeStatus.ACTIVE;
		edge.tracks = 3;
		edge.laying = 2;
		RailProgress.assign(village, edge, SETTINGS);
		RailProgress.step(state, village, 1.0, SETTINGS);
		assertEquals(1.0 / SETTINGS.labourPerBlock(), edge.builtDistance, 1e-9);
		assertEquals(List.of(0), edge.openLanes());
		for (int i = 0; i < 1000; i++) {
			RailProgress.step(state, village, 1.0, SETTINGS);
		}
		assertEquals(List.of(0, 1, 2), edge.openLanes());
		assertEquals(EdgeStatus.ACTIVE, edge.status);
	}

	@Test
	void assignmentIsClearedWhenTheEdgeIsActive() {
		RailProgress.assign(village, edge, SETTINGS);
		edge.status = EdgeStatus.ACTIVE;
		RailProgress.release(state);
		assertEquals(List.of(), railBuilderIds());
	}

	@Test
	void assignmentIsClearedWhenTheEdgeIsBlocked() {
		RailProgress.assign(village, edge, SETTINGS);
		edge.status = EdgeStatus.BLOCKED;
		RailProgress.release(state);
		assertEquals(List.of(), railBuilderIds());
	}

	@Test
	void assignmentIsClearedWhenTheEdgeIsGone() {
		RailProgress.assign(village, edge, SETTINGS);
		state.rail.edges.clear();
		RailProgress.release(state);
		assertNull(village.citizens.get(0).railEdgeId);
	}

	@Test
	void assignmentStaysWhileBuilding() {
		RailProgress.assign(village, edge, SETTINGS);
		RailProgress.release(state);
		assertEquals(List.of(1, 2), railBuilderIds());
	}

	@Test
	void aLineWithoutBuildersGetsThemWhenTheyAreFree() {
		edge.ownerVillageId = village.id;
		village.citizens.forEach(c -> c.job = Job.IDLE);
		RailProgress.assign(village, edge, SETTINGS);
		RailProgress.assignMissing(state, SETTINGS);
		assertTrue(railBuilderIds().isEmpty());
		village.citizens.forEach(c -> c.job = Job.BUILDER);
		RailProgress.assignMissing(state, SETTINGS);
		assertEquals(List.of(1, 2), railBuilderIds());
	}

	@Test
	void aLineThatHasABuilderTakesNoMore() {
		edge.ownerVillageId = village.id;
		village.citizens.get(3).railEdgeId = edge.id;
		RailProgress.assignMissing(state, SETTINGS);
		assertEquals(List.of(4), railBuilderIds());
	}

	@Test
	void theSimulationGivesABuilderToAPaidLine() {
		edge.ownerVillageId = village.id;
		village.citizens.forEach(c -> c.jobOverride = Job.BUILDER);
		new Simulation(SimConfig.defaults()).advance(state, 2 * Time.DAY);
		assertTrue(edge.builtDistance > 0);
	}
}
