package io.github.suhass3106.civilizations.sim.rail.train;

import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.buy;
import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.centredState;
import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.main;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import java.util.List;
import org.junit.jupiter.api.Test;

class CentredDockTest {
	private static final double EPSILON = 1e-6;
	private static final List<CarKind> SHORT = List.of(CarKind.LOCOMOTIVE, CarKind.WAGON, CarKind.COACH);
	private static final List<CarKind> LONG = List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.COACH, CarKind.COACH);

	private static RailEdge near(CivWorldState state, int node) {
		return RailRules.tracks(state.rail, node).get(0);
	}

	private static TrainState docked(CivWorldState state) {
		return state.rail.train(buy(state)).orElseThrow();
	}

	@Test
	void farThroatIsTheSiblingOfTheSameTrack() {
		CivWorldState state = centredState(2, 1);
		RailEdge near = near(state, main(state).fromNode);
		RailEdge far = RailRules.farThroat(state.rail, near).orElseThrow();
		assertEquals(near.platformTrack, far.platformTrack);
		assertEquals(near.stationBuildingId, far.stationBuildingId);
		assertTrue(far.id != near.id);
		assertTrue(far.fromNode != near.fromNode);
		assertEquals(near, RailRules.farThroat(state.rail, far).orElseThrow());
	}

	@Test
	void farThroatIsMissingForAThroatWithoutASibling() {
		CivWorldState state = TrainFixtures.state(1, 1);
		assertTrue(RailRules.farThroat(state.rail, near(state, main(state).fromNode)).isEmpty());
	}

	@Test
	void platformIsFreeOnlyWhenBothHalvesAreFree() {
		CivWorldState state = centredState(1, 1);
		RailEdge near = near(state, main(state).fromNode);
		RailEdge far = RailRules.farThroat(state.rail, near).orElseThrow();
		assertTrue(RailRules.freePlatform(state.rail, near.fromNode).isPresent());
		state.rail.hold(far, 99);
		assertTrue(RailRules.freePlatform(state.rail, near.fromNode).isEmpty());
		state.rail.releaseEdge(far.id, 99);
		state.rail.hold(near, 99);
		assertTrue(RailRules.freePlatform(state.rail, near.fromNode).isEmpty());
	}

	@Test
	void dockOffsetIsTheLocomotiveAndHalfTheCoaches() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		double rest = CarKind.WAGON.length() + CarKind.COACH.length();
		assertEquals(rest, train.coachesLength(), EPSILON);
		assertEquals(CarKind.LOCOMOTIVE.length() + rest / 2, train.dockOffset(), EPSILON);
	}

	@Test
	void buyHoldsBothHalvesOfThePlatform() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		RailEdge near = state.rail.edge(train.platformEdgeId).orElseThrow();
		RailEdge far = RailRules.farThroat(state.rail, near).orElseThrow();
		assertTrue(state.rail.isHeldBy(near.id, train.id));
		assertTrue(state.rail.isHeldBy(far.id, train.id));
	}

	@Test
	void dockedCoachesAreCentredOnThePlatformMiddle() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		RailEdge near = state.rail.edge(train.platformEdgeId).orElseThrow();
		RailEdge far = RailRules.farThroat(state.rail, near).orElseThrow();
		double front = TrainDispatch.dockedFront(state.rail, train);
		assertEquals(far.length() + train.dockOffset(), front, EPSILON);
		double coachesStart = front - CarKind.LOCOMOTIVE.length() - train.coachesLength();
		assertEquals(far.length(), coachesStart + train.coachesLength() / 2, EPSILON);
		RouteChain chain = TrainDispatch.chain(state.rail, TrainDispatch.dockedParts(state.rail, train)).orElseThrow();
		assertEquals(far.length(), chain.startOf(1), EPSILON);
	}

	@Test
	void departureRouteRunsThroughBothPlatformHalvesAtBothEnds() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		RailEdge near = state.rail.edge(train.platformEdgeId).orElseThrow();
		RailEdge far = RailRules.farThroat(state.rail, near).orElseThrow();
		assertTrue(TrainDispatch.tryDepart(state.rail, train));
		assertEquals(5, train.route.size());
		assertEquals(new DirectedEdge(far.id, false, Gate.MIDDLE), train.route.get(0));
		assertEquals(new DirectedEdge(near.id, true, Gate.MIDDLE), train.route.get(1));
		assertEquals(main(state).id, train.route.get(2).edgeId());
		assertFalse(train.route.get(3).reversed());
		assertTrue(train.route.get(4).reversed());
		assertEquals(far.length() + train.dockOffset(), train.distance, EPSILON);
		train.route.forEach(part -> assertTrue(state.rail.isHeldBy(part.edgeId(), train.id)));
	}

	@Test
	void arrivalStopsTheLocomotiveBeyondThePlatformMiddle() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		TrainDispatch.tryDepart(state.rail, train);
		RouteChain chain = TrainDispatch.chain(state.rail, train.route).orElseThrow();
		double stop = TrainDispatch.stopDistance(state.rail, train, chain);
		assertEquals(chain.startOf(4) + train.dockOffset(), stop, EPSILON);
		assertTrue(stop < chain.length());
	}

	@Test
	void oldStyleRouteStopsAtTheChainEnd() {
		CivWorldState state = TrainFixtures.state(1, 1);
		TrainState train = docked(state);
		TrainDispatch.tryDepart(state.rail, train);
		RouteChain chain = TrainDispatch.chain(state.rail, train.route).orElseThrow();
		assertEquals(chain.length(), TrainDispatch.stopDistance(state.rail, train, chain), EPSILON);
		assertEquals(train.length(), TrainDispatch.dockedFront(state.rail, train), EPSILON);
	}

	@Test
	void trainDocksAtTheFarStationWithCoachesOnThePlatform() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		int home = train.atNode;
		long t = 0;
		while (train.phase != TrainPhase.ARRIVING && t < 20000) {
			Trains.advance(state, t, t + 1, SimConfig.defaults(), RailSettings.defaults());
			t++;
		}
		assertEquals(TrainPhase.ARRIVING, train.phase);
		RouteChain chain = TrainDispatch.chain(state.rail, train.route).orElseThrow();
		assertEquals(chain.startOf(chain.parts() - 1) + train.dockOffset(), train.distance, EPSILON);
		while (train.phase != TrainPhase.DOCKED && t < 40000) {
			Trains.advance(state, t, t + 1, SimConfig.defaults(), RailSettings.defaults());
			t++;
		}
		assertEquals(TrainPhase.DOCKED, train.phase);
		assertTrue(train.atNode != home);
		RailEdge near = state.rail.edge(train.platformEdgeId).orElseThrow();
		assertEquals(train.atNode, near.fromNode);
		RailEdge far = RailRules.farThroat(state.rail, near).orElseThrow();
		assertTrue(state.rail.isHeldBy(near.id, train.id));
		assertTrue(state.rail.isHeldBy(far.id, train.id));
		assertEquals(2, state.rail.sectionHolder.size());
	}

	@Test
	void trainRunsManyTripsAndReleasesEveryEdge() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		int changes = 0;
		int last = train.atNode;
		for (long t = 0; t < 40000 && changes < 4; t++) {
			Trains.advance(state, t, t + 1, SimConfig.defaults(), RailSettings.defaults());
			if (train.atNode != last) {
				changes++;
				last = train.atNode;
			}
		}
		assertEquals(4, changes);
		assertTrue(state.rail.sectionHolder.size() <= 5);
	}

	@Test
	void trainLongerThanTheCombinedPlatformIsRefused() {
		CivWorldState state = centredState(1, 1);
		double longest = TrainDispatch.longestTrain(state.rail, main(state));
		assertEquals(CarKind.LOCOMOTIVE.length() + 2 * TrainFixtures.PLATFORM_HALF, longest, EPSILON);
		TrainDispatch.PurchaseResult result = TrainDispatch.buy(state, TrainFixtures.A, main(state).id, LONG);
		assertInstanceOf(TrainDispatch.Refused.class, result);
		assertTrue(state.rail.trains.isEmpty());
		assertInstanceOf(TrainDispatch.Bought.class, TrainDispatch.buy(state, TrainFixtures.A, main(state).id, SHORT));
	}

	@Test
	void shortThroatLimitsTheTrainThroughTheNodeMargin() {
		CivWorldState state = centredState(1, 1);
		RailEdge near = near(state, main(state).fromNode);
		RailEdge far = RailRules.farThroat(state.rail, near).orElseThrow();
		double margin = TrainDispatch.NODE_MARGIN;
		double expected = 2 * (Math.min(near.length(), far.length()) - margin) - CarKind.LOCOMOTIVE.length();
		assertTrue(expected > CarKind.LOCOMOTIVE.length());
		assertTrue(TrainDispatch.longestTrain(state.rail, main(state)) <= expected + EPSILON);
	}

	@Test
	void turnBackKeepsBothPlatformHalves() {
		CivWorldState state = centredState(1, 1);
		TrainState train = docked(state);
		int home = train.atNode;
		long t = 0;
		while (train.distance < 150 || train.route.isEmpty()) {
			Trains.advance(state, t, t + 1, SimConfig.defaults(), RailSettings.defaults());
			t++;
		}
		int destinationNear = train.route.get(train.route.size() - 2).edgeId();
		state.rail.edges.removeIf(e -> e.id == destinationNear);
		for (int i = 0; i < 6000 && train.phase != TrainPhase.DOCKED; i++) {
			Trains.advance(state, t, t + 1, SimConfig.defaults(), RailSettings.defaults());
			t++;
		}
		assertEquals(TrainPhase.DOCKED, train.phase);
		assertEquals(home, train.atNode);
		assertEquals(2, state.rail.sectionHolder.size());
	}
}
