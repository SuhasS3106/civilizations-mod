package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.Signals.Signal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SignalsTest {
	private static final double HALF_A_BLOCK_ACROSS = Math.sqrt(0.5);

	private final RailScene scene = new RailScene();
	private final int a = scene.station(0, 0, 2);
	private final RailEdge line = scene.line(a, scene.station(1000, 400, 2));

	private Signal signal(int index, boolean reversed) {
		return Signals.of(scene.network, line).stream()
			.filter(signal -> signal.section().index() == index && signal.way().reversed() == reversed).findFirst().orElseThrow();
	}

	@Test
	void aSignalIsAtEachSection() {
		assertEquals(2 * Section.count(line), Signals.of(scene.network, line).size());
		assertEquals(CardinalDir.WEST, signal(0, false).facing());
		assertEquals(CardinalDir.EAST, signal(0, true).facing());
		assertTrue(signal(0, false).lamp().z() > line.spline().sampleAt(2).z());
		assertTrue(signal(0, true).lamp().z() < line.spline().sampleAt(Section.of(line).getFirst().end(line) - 2).z());
	}

	@Test
	void aSignalDoesNotTouchATrain() {
		for (Signal signal : Signals.of(scene.network, line)) {
			double nearest = Double.MAX_VALUE;
			for (double s = 0; s < line.length(); s += 0.25) {
				nearest = Math.min(nearest, line.spline().sampleAt(s).horizontalDistance(signal.lamp().middle()));
			}
			assertTrue(nearest - HALF_A_BLOCK_ACROSS > CarKind.HALF_WIDTH, signal + " is " + nearest + " from the track");
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {2, 3, 4, 5})
	void theSignalsOfALineWithMoreTracksStandBesideTheOuterTracks(int tracks) {
		RailEdge wide = scene.wideLine(scene.station(0, 3000, 1), scene.station(1000, 3400, 1), tracks);
		List<Signal> signals = Signals.of(scene.network, wide);
		assertEquals(2 * ((tracks + 1) / 2) * Section.count(wide), signals.size());
		assertEquals(signals.size(), signals.stream().map(signal -> signal.lamp().column()).distinct().count());
		for (Signal signal : signals) {
			for (RailSpline track : wide.curves()) {
				double along = track.distanceNear(signal.lamp().middle());
				Vec3d away = signal.lamp().middle().subtract(track.sampleAt(along));
				boolean isOnTheRight = away.dot(track.right(along)) > 0;
				assertEquals(!signal.way().reversed(), isOnTheRight, signal.toString());
				assertTrue(track.sampleAt(along).horizontalDistance(signal.lamp().middle()) - HALF_A_BLOCK_ACROSS
					> CarKind.HALF_WIDTH, signal.toString());
			}
		}
	}

	@Test
	void aHeldSectionIsRed() {
		assertTrue(Signals.of(scene.network, line).stream().noneMatch(signal -> Signals.isRed(scene.network, signal)));
		TrainState train = scene.train(a, line);
		for (int tick = 0; tick < 20_000 && train.distance < 400; tick++) {
			Trains.advance(scene.state, tick, tick + 1, SimConfig.defaults(), RailSettings.defaults());
		}
		int below = Section.at(line, 0, train.distance - scene.network.edge(train.route.getFirst().edgeId())
			.filter(first -> first != line).map(RailEdge::length).orElse(0.0)).index();
		assertTrue(Signals.isRed(scene.network, signal(below, false)));
		assertTrue(Signals.isRed(scene.network, signal(below, true)));
	}

	@Test
	void aTrainSeesGreenOnItsOwnWay() {
		TrainState train = scene.train(a, line);
		TrainDispatch.tryDepart(scene.network, train);
		assertFalse(Signals.isRed(scene.network, signal(0, false)));
		assertTrue(Signals.isRed(scene.network, signal(0, true)));
	}

	@Test
	void aClosedLineIsRedAndAStationTrackHasNoSignal() {
		line.status = EdgeStatus.ABANDONED;
		assertTrue(Signals.of(scene.network, line).stream().allMatch(signal -> Signals.isRed(scene.network, signal)));
		assertEquals(List.of(), Signals.of(scene.network, scene.network.edges.getFirst()));
	}
}
