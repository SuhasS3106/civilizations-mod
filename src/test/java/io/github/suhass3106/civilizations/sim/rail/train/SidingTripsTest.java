package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SidingTripsTest {
	private static final String LOG = "minecraft:oak_log";
	private static final long MUCH = 1_000_000;

	private final RailScene scene = new RailScene();
	private int camp;
	private int town;
	private RailEdge line;
	private long tick;

	@BeforeEach
	void setUp() {
		camp = scene.station(0, 0, 2);
		town = scene.station(900, 0, 2);
		line = scene.line(camp, town);
		village(camp).stockpile.add(LOG, MUCH);
	}

	private Village village(int id) {
		return scene.state.villages.get(id - 1);
	}

	private TrainState train(CarKind... wagons) {
		TrainState train = scene.train(camp, line);
		train.cars.clear();
		train.cars.add(CarKind.LOCOMOTIVE);
		train.cars.addAll(List.of(wagons));
		train.orders.put(LOG, 64L);
		return train;
	}

	private void step() {
		Trains.advance(scene.state, tick, ++tick, SimConfig.defaults(), RailSettings.defaults());
		for (TrainState train : scene.network.trains) {
			if (!train.route.isEmpty()) {
				assertTrue(TrainSections.holdsItsBody(scene.network, train,
					TrainDispatch.chain(scene.network, train.route).orElseThrow()), "tick " + tick + ": " + train.route);
			}
		}
	}

	private void runUntilItLeavesFor(TrainState train, RailEdge edge) {
		for (int i = 0; i < 20_000; i++) {
			step();
			if (train.route.stream().anyMatch(part -> part.edgeId() == edge.id)) {
				return;
			}
		}
		throw new AssertionError("the train did not go to line " + edge.id + ": " + train.phase + " " + train.route);
	}

	private void runUntilItMovesOn(TrainState train, RailEdge edge) {
		runUntilItLeavesFor(train, edge);
		for (int i = 0; i < 1_000 && train.phase == TrainPhase.DEPARTING; i++) {
			step();
		}
		assertEquals(TrainPhase.ACCELERATING, train.phase);
	}

	@Test
	void aGoodsTrainLoadsOnTheSidingAndThenGoesToTheTown() {
		RailEdge siding = scene.siding(camp, CardinalDir.WEST, 1);
		TrainState train = train(CarKind.WAGON);
		long stored = village(camp).stockpile.count(LOG);
		RailEdge track = scene.network.edge(train.platformEdgeId).orElseThrow();
		runUntilItLeavesFor(train, siding);
		assertEquals(0, train.cargo.size());
		for (int i = 0; i < 10_000 && !train.route.isEmpty(); i++) {
			assertFalse(RailRules.isFreeFor(scene.network, track, -5), "the train lost its station track");
			step();
		}
		assertEquals(TrainPhase.DOCKED, train.phase);
		assertEquals(64L, train.cargo.get(LOG));
		assertEquals(stored - 64, village(camp).stockpile.count(LOG));
		runUntilItLeavesFor(train, line);
		assertEquals(TrainState.NONE, train.siding);
	}

	@Test
	void aSidingOnTheSideOfTheLineWorksToo() {
		RailEdge siding = scene.siding(camp, CardinalDir.EAST, 1);
		TrainState train = train(CarKind.WAGON);
		runUntilItLeavesFor(train, siding);
		runUntilItLeavesFor(train, line);
		assertEquals(64L, train.cargo.get(LOG));
	}

	@Test
	void aTrainWithACoachLoadsAtTheStation() {
		RailEdge siding = scene.siding(camp, CardinalDir.WEST, 1);
		TrainState train = train(CarKind.WAGON, CarKind.COACH);
		runUntilItLeavesFor(train, line);
		assertTrue(scene.network.sectionHolder.keySet().stream().noneMatch(held -> held.edgeId() == siding.id));
	}

	@Test
	void aTrainWithNothingToLoadDoesNotGoToTheSiding() {
		RailEdge siding = scene.siding(camp, CardinalDir.WEST, 1);
		TrainState train = train(CarKind.WAGON);
		train.orders.clear();
		runUntilItLeavesFor(train, line);
		assertTrue(scene.network.sectionHolder.keySet().stream().noneMatch(held -> held.edgeId() == siding.id));
	}

	@Test
	void aTroopTrainDoesNotGoToTheSiding() {
		RailEdge siding = scene.siding(camp, CardinalDir.WEST, 1);
		TrainState train = train(CarKind.WAGON);
		train.troops = Optional.of(new TrainState.Troops(1, 0, List.of(), Optional.empty()));
		runUntilItMovesOn(train, line);
		assertTrue(scene.network.sectionHolder.keySet().stream().noneMatch(held -> held.edgeId() == siding.id));
		assertEquals(Map.of(), train.cargo);
	}

	@Test
	void aTrainLoadsAtTheStationWhenTheSidingIsBroken() {
		RailEdge siding = scene.siding(camp, CardinalDir.WEST, 1);
		siding.gaps.add(siding.length() / 2);
		TrainState train = train(CarKind.WAGON);
		runUntilItMovesOn(train, line);
		assertTrue(scene.network.sectionHolder.keySet().stream().noneMatch(held -> held.edgeId() == siding.id));
		assertEquals(64L, train.cargo.get(LOG));
	}

	@Test
	void aTrainGoesBackToItsTrackWhenTheSidingDisappears() {
		RailEdge siding = scene.siding(camp, CardinalDir.WEST, 1);
		TrainState train = train(CarKind.WAGON);
		runUntilItLeavesFor(train, siding);
		for (int i = 0; i < 5_000 && train.route.size() > 1; i++) {
			step();
		}
		assertEquals(List.of(siding.id), train.route.stream().map(part -> part.edgeId()).toList());
		scene.network.removeLine(siding);
		runUntilItLeavesFor(train, line);
	}

	@Test
	void twoTrainsWithOneSidingArriveAgainAndAgain() {
		RailEdge siding = scene.siding(camp, CardinalDir.WEST, 1);
		TrainState first = train(CarKind.WAGON);
		TrainState second = train(CarKind.WAGON);
		Map<Integer, Integer> trips = new HashMap<>();
		Set<Integer> onTheSiding = new HashSet<>();
		Map<Integer, Integer> lastStop = new HashMap<>();
		for (int i = 0; i < 60_000; i++) {
			step();
			for (TrainState train : List.of(first, second)) {
				Integer before = lastStop.put(train.id, train.service.next());
				if (before != null && before != train.service.next()) {
					trips.merge(train.id, 1, Integer::sum);
				}
				if (train.siding == siding.id) {
					onTheSiding.add(train.id);
				}
			}
		}
		assertTrue(trips.size() == 2 && trips.values().stream().allMatch(count -> count >= 6), "arrivals " + trips);
		assertEquals(2, onTheSiding.size());
	}
}
