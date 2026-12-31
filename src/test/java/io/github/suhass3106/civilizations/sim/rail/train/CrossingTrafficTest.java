package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.FlatCrossing;
import io.github.suhass3106.civilizations.sim.rail.FlatCrossing.Range;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.train.Signals.Signal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CrossingTrafficTest {
	private static final int TICKS = 60_000;
	private static final int OTHER_TRAIN = 999;

	private final RailScene scene = new RailScene();
	private final int west = scene.station(0, 0, 1);
	private final int east = scene.station(1000, 0, 1);
	private final int north = scene.station(300, -500, 1);
	private final int south = scene.station(700, 500, 1);
	private final RailEdge level = scene.line(west, east);
	private final RailEdge steep = scene.line(north, south);

	@BeforeEach
	void markCrossings() {
		scene.markCrossings();
	}

	private FlatCrossing crossing() {
		assertEquals(1, scene.network.crossings.size());
		return scene.network.crossings.getFirst();
	}

	private boolean isOnTheCrossing(TrainState train) {
		if (train.route.isEmpty()) {
			return false;
		}
		RouteChain chain = TrainDispatch.chain(scene.network, train.route).orElseThrow();
		for (int part = 0; part < train.route.size(); part++) {
			DirectedEdge way = train.route.get(part);
			Range range = crossing().range(way.edgeId(), way.lane()).orElse(null);
			if (range != null) {
				double length = scene.network.edge(way.edgeId()).orElseThrow().spline(way.lane()).length();
				double start = chain.startOf(part) + (way.reversed() ? length - range.end() : range.start());
				double end = start + range.end() - range.start();
				return start < train.distance && end > train.distance - train.length();
			}
		}
		return false;
	}

	@Test
	void twoTrainsAreNeverOnOneCrossingAndNoTrainStopsOnIt() {
		List<TrainState> trains = List.of(scene.train(west, level), scene.train(north, steep));
		Map<Integer, Integer> passes = new HashMap<>();
		Map<Integer, Boolean> before = new HashMap<>();
		for (long tick = 0; tick < TICKS; tick++) {
			Trains.advance(scene.state, tick, tick + 1, SimConfig.defaults(), RailSettings.defaults());
			assertFalse(trains.stream().allMatch(this::isOnTheCrossing), "both trains are on the crossing at " + tick);
			for (TrainState train : trains) {
				boolean isOn = isOnTheCrossing(train);
				assertTrue(!isOn || train.velocity > 0, "train " + train.id + " stands on the crossing at " + tick);
				if (isOn && !before.getOrDefault(train.id, false)) {
					passes.merge(train.id, 1, Integer::sum);
				}
				before.put(train.id, isOn);
			}
		}
		assertTrue(trains.stream().allMatch(train -> passes.getOrDefault(train.id, 0) > 3), passes.toString());
	}

	@Test
	void aTrainWaitsBeforeACrossingThatADifferentTrainHolds() {
		scene.network.sectionHolder.put(crossing().section(), OTHER_TRAIN);
		TrainState train = scene.train(west, level);
		for (long tick = 0; tick < TICKS / 4; tick++) {
			Trains.advance(scene.state, tick, tick + 1, SimConfig.defaults(), RailSettings.defaults());
			assertFalse(isOnTheCrossing(train), "the train is on the crossing at " + tick);
		}
		assertEquals(0, train.velocity);
	}

	@Test
	void aLampStandsInFrontOfTheCrossingOnEachWay() {
		List<Signal> lamps = Signals.of(scene.network, level).stream()
			.filter(signal -> signal.section().equals(crossing().section())).toList();
		assertEquals(2, lamps.size());
		assertTrue(lamps.stream().noneMatch(lamp -> Signals.isRed(scene.network, lamp)));
		scene.network.sectionHolder.put(crossing().section(), OTHER_TRAIN);
		assertTrue(lamps.stream().allMatch(lamp -> Signals.isRed(scene.network, lamp)));
	}
}
