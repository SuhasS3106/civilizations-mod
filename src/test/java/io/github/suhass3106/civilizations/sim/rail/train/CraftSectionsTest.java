package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections.Place;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections.Red;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CraftSectionsTest {
	private static final int CRAFT = 7;
	private static final int OTHER = 8;
	private static final double LENGTH = 18;

	private final RailScene scene = new RailScene();
	private final int a = scene.station(0, 0, 2);
	private final RailEdge line = scene.line(a, scene.station(1200, 0, 2));

	private Place at(double distance, double speed) {
		return new Place(line.spline().sampleAt(distance), line.spline().tangentAt(distance), LENGTH, speed, 26);
	}

	private boolean isHeldByTheCraft(int index) {
		return scene.network.sectionHolder.getOrDefault(new Section(line.id, 0, index), 0) == CraftSections.key(CRAFT);
	}

	private void run(int ticks) {
		Trains.advance(scene.state, 0, ticks, SimConfig.defaults(), RailSettings.defaults());
	}

	@Test
	void aStandingCraftHoldsOnlyTheSectionBelowIt() {
		CraftSections.update(scene.network, CRAFT, at(300, 0));
		assertEquals(1, scene.network.sectionHolder.size());
		assertTrue(isHeldByTheCraft(Section.at(line, 0, 300).index()));
	}

	@Test
	void aCraftOnTheSecondTrackLeavesTheFirstTrackFree() {
		line.tracks = 2;
		RailSpline second = line.spline(1);
		CraftSections.update(scene.network, CRAFT,
			new Place(second.sampleAt(300), second.tangentAt(300), LENGTH, 0, 26));
		assertEquals(Set.of(Section.at(line, 1, 300)), scene.network.sectionHolder.keySet());
	}

	@Test
	void aMovingCraftTakesTheNextSectionAndGivesTheOldOneBack() {
		double border = Section.of(line).get(1).start(line);
		assertEquals(Red.NONE, CraftSections.update(scene.network, CRAFT, at(border - 20, 0.65)));
		assertTrue(isHeldByTheCraft(0) && isHeldByTheCraft(1));
		CraftSections.update(scene.network, CRAFT, at(border + 20, 0.65));
		assertFalse(isHeldByTheCraft(0));
	}

	@Test
	void aHeldSectionIsRedAheadButNotBehind() {
		double border = Section.of(line).get(1).start(line);
		CraftSections.update(scene.network, OTHER, at(border + 40, 0));
		assertEquals(new Red(true, false), CraftSections.update(scene.network, CRAFT, at(border - 20, 0.65)));
		assertFalse(isHeldByTheCraft(1));
	}

	@Test
	void aLineWithATrainThatComesTowardIsRed() {
		scene.train(a, line);
		run(1_500);
		assertTrue(scene.network.isHeld(line.id), "the train did not depart");
		RailEdge track = scene.network.edges.stream()
			.filter(edge -> edge.fromNode == line.toNode && edge.toNode == line.toNode && !scene.network.isHeld(edge.id))
			.findFirst().orElseThrow();
		Vec3d toTheGate = track.spline().tangentAt(0).scale(-1);
		Place beforeTheGate = new Place(track.spline().sampleAt(LENGTH), toTheGate, LENGTH, 0.65, 26);
		assertTrue(CraftSections.update(scene.network, CRAFT, beforeTheGate).ahead());
	}

	@Test
	void aTrainDoesNotStartWhileACraftIsOnTheLine() {
		TrainState train = scene.train(a, line);
		CraftSections.update(scene.network, CRAFT, at(600, 0));
		run(3_000);
		assertEquals(TrainPhase.DOCKED, train.phase);
		CraftSections.retain(scene.network, Set.of());
		run(3_000);
		assertFalse(train.route.isEmpty());
	}

	@Test
	void aTrainStopsInFrontOfACraftInItsOwnSection() {
		TrainState train = scene.train(a, line);
		run(700);
		double start = TrainDispatch.chain(scene.network, train.route).orElseThrow()
			.startOf(train.route.indexOf(new DirectedEdge(line.id, false, 0)));
		double limit = CraftSections.limit(scene.network, train, List.of(at(900, 0)));
		assertEquals(start + 900 - LENGTH / 2 - 1, limit, 0.5);
	}
}
