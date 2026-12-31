package io.github.suhass3106.civilizations.sim.rail.train;

import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.STATION_A;
import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.STATION_B;
import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.buy;
import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.main;
import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.state;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Section;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class TrainDispatchTest {
	@Test
	void buyRefusesAbandonedEdge() {
		CivWorldState state = state(1, 1);
		RailEdge edge = main(state);
		edge.status = EdgeStatus.ABANDONED;
		assertInstanceOf(TrainDispatch.Refused.class,
			TrainDispatch.buy(state, TrainFixtures.A, edge.id, List.of(CarKind.LOCOMOTIVE)));
		assertTrue(state.rail.trains.isEmpty());
	}

	@Test
	void lineLimitRefusesTheSecondTrain() {
		CivWorldState state = state(1, 1);
		buy(state);
		assertInstanceOf(TrainDispatch.Refused.class, TrainDispatch.buy(state, TrainFixtures.A, main(state).id,
			List.of(CarKind.LOCOMOTIVE)));
	}

	@Test
	void trainLongerThanTheThroatIsRefused() {
		CivWorldState state = state(1, 1);
		TrainDispatch.PurchaseResult result = TrainDispatch.buy(state, TrainFixtures.A, main(state).id,
			List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.COACH, CarKind.COACH));
		TrainDispatch.Refused refused = assertInstanceOf(TrainDispatch.Refused.class, result);
		assertTrue(refused.reason().contains("47.0"), refused.reason());
		assertTrue(state.rail.trains.isEmpty());
	}

	@Test
	void onePlusTwoPlatformsAllowTwoTrains() {
		CivWorldState state = state(2, 1);
		buy(state);
		buy(state);
		assertEquals(2, state.rail.trains.size());
	}

	@Test
	void carsNeedOneLocomotiveAtTheFront() {
		CivWorldState state = state(2, 2);
		assertInstanceOf(TrainDispatch.Refused.class, TrainDispatch.buy(state, TrainFixtures.A, main(state).id,
			List.of(CarKind.WAGON, CarKind.LOCOMOTIVE)));
		assertEquals(List.of(CarKind.LOCOMOTIVE, CarKind.WAGON, CarKind.COACH), TrainDispatch.parseCars("L,w, C"));
		assertThrows(IllegalArgumentException.class, () -> TrainDispatch.parseCars("L,X"));
	}

	@Test
	void departReservesAllOrNothing() {
		CivWorldState state = state(2, 1);
		TrainState first = state.rail.train(buy(state)).orElseThrow();
		TrainState second = state.rail.train(buy(state)).orElseThrow();
		assertTrue(TrainDispatch.tryDepart(state.rail, first));
		Map<Section, Integer> before = new TreeMap<>(state.rail.sectionHolder);
		assertFalse(TrainDispatch.tryDepart(state.rail, second));
		assertEquals(before, state.rail.sectionHolder);
		assertEquals(TrainPhase.DOCKED, second.phase);
	}

	@Test
	void departReservesMainAndDestinationThroat() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		assertTrue(TrainDispatch.tryDepart(state.rail, train));
		assertEquals(3, train.route.size());
		train.route.forEach(part -> assertTrue(state.rail.isHeldBy(part.edgeId(), train.id)));
		assertFalse(train.route.get(1).reversed());
		assertTrue(train.route.get(0).reversed());
	}

	@Test
	void rearPassingReleasesTheOriginThroat() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		TrainDispatch.tryDepart(state.rail, train);
		RouteChain chain = TrainDispatch.chain(state.rail, train.route).orElseThrow();
		int origin = train.route.get(0).edgeId();
		train.distance = chain.startOf(1) + train.length() - 0.5;
		TrainSections.release(state.rail, train, chain, 0);
		assertTrue(state.rail.isHeld(origin));
		train.distance = chain.startOf(1) + train.length();
		TrainSections.release(state.rail, train, chain, 0);
		assertFalse(state.rail.isHeld(origin));
		train.distance = chain.length();
		TrainSections.release(state.rail, train, chain, 0);
		assertTrue(state.rail.isHeld(train.route.get(2).edgeId()));
	}

	@Test
	void stationBusyWhileDocked() {
		CivWorldState state = state(1, 1);
		assertFalse(RailRules.stationBusy(state.rail, TrainFixtures.A, STATION_A));
		buy(state);
		assertTrue(RailRules.stationBusy(state.rail, TrainFixtures.A, STATION_A));
		assertFalse(RailRules.stationBusy(state.rail, TrainFixtures.B, STATION_B));
	}

	@Test
	void stationBusyWhileATrainHoldsItsThroat() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		TrainDispatch.tryDepart(state.rail, train);
		assertTrue(RailRules.stationBusy(state.rail, TrainFixtures.B, STATION_B));
	}

	@Test
	void noDeadlockWithTheLimitOver100000Ticks() {
		CivWorldState two = state(2, 1);
		TrainState first = two.rail.train(buy(two)).orElseThrow();
		TrainState second = two.rail.train(buy(two)).orElseThrow();
		Map<Integer, Integer> arrivals = new TreeMap<>();
		int[] lastNode = {first.atNode, second.atNode};
		for (long tick = 0; tick < 100000; tick += 100) {
			Trains.advance(two, tick, tick + 100, SimConfig.defaults(), RailSettings.defaults());
			TrainState[] trains = {first, second};
			for (int i = 0; i < 2; i++) {
				if (trains[i].atNode != lastNode[i]) {
					arrivals.merge(i, 1, Integer::sum);
					lastNode[i] = trains[i].atNode;
				}
			}
		}
		assertTrue(arrivals.getOrDefault(0, 0) >= 5, "first train trips " + arrivals);
		assertTrue(arrivals.getOrDefault(1, 0) >= 5, "second train trips " + arrivals);
	}
}
