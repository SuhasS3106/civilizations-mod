package io.github.suhass3106.civilizations.sim.rail.train;

import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.buy;
import static io.github.suhass3106.civilizations.sim.rail.train.TrainFixtures.state;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import org.junit.jupiter.api.Test;

class TrainsTest {
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final RailSettings SETTINGS = RailSettings.defaults();

	private static void tick(CivWorldState state, long from, long to) {
		Trains.advance(state, from, to, CONFIG, SETTINGS);
	}

	@Test
	void trainCompletesARoundTrip() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		int home = train.atNode;
		int changes = 0;
		int last = home;
		for (long t = 0; t < 20000 && changes < 2; t++) {
			tick(state, t, t + 1);
			if (train.atNode != last) {
				changes++;
				last = train.atNode;
			}
		}
		assertEquals(2, changes);
		assertEquals(home, train.atNode);
	}

	@Test
	void timeJumpEqualsNormalPlay() {
		CivWorldState a = state(1, 1);
		a.villages.forEach(v -> v.food = 500);
		a.rail.train(buy(a)).orElseThrow().orders.put("minecraft:oak_log", 20L);
		a.villages.get(0).stockpile.add("minecraft:oak_log", 100);
		CivWorldState b = a.copy();
		Simulation simulation = new Simulation(CONFIG, SETTINGS, KingdomSettings.defaults());
		simulation.advance(a, 24000);
		for (long t = 100; t <= 24000; t += 100) {
			simulation.advance(b, t);
		}
		assertEquals(a.rail, b.rail);
		assertEquals(a, b);
	}

	private static int departingTicks(boolean cargo) {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		if (cargo) {
			state.villages.get(0).stockpile.add("minecraft:oak_log", 200);
			train.orders.put("minecraft:oak_log", 200L);
		}
		long t = 0;
		while (train.phase != TrainPhase.DEPARTING) {
			tick(state, t, t + 1);
			t++;
		}
		int ticks = 0;
		while (train.phase == TrainPhase.DEPARTING) {
			tick(state, t, t + 1);
			t++;
			ticks++;
		}
		return ticks;
	}

	@Test
	void dockedTrainWaitsLongerWhenItLoadsMore() {
		assertTrue(departingTicks(true) > departingTicks(false));
	}

	@Test
	void trainReturnsWhenTheDestinationIsDemolished() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		train.food = 30;
		int home = train.atNode;
		long t = 0;
		while (train.distance < 100) {
			tick(state, t, t + 1);
			t++;
		}
		int destination = train.route.get(2).edgeId();
		state.rail.edges.removeIf(e -> e.id == destination);
		for (int i = 0; i < 3000 && train.phase != TrainPhase.DOCKED; i++) {
			tick(state, t, t + 1);
			t++;
		}
		assertEquals(TrainPhase.DOCKED, train.phase);
		assertEquals(home, train.atNode);
		assertTrue(state.rail.edge(train.platformEdgeId).filter(e -> e.kind == EdgeKind.THROAT).isPresent());
	}

	@Test
	void turnBackNearOriginStaysWithinNewRoute() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		long t = 0;
		while (train.phase != TrainPhase.ACCELERATING) {
			tick(state, t, t + 1);
			t++;
		}
		int destination = train.route.get(train.route.size() - 1).edgeId();
		state.rail.edges.removeIf(e -> e.id == destination);
		tick(state, t, t + 1);
		double chainLength = TrainDispatch.chain(state.rail, train.route).orElseThrow().length();
		assertTrue(train.distance >= 0 && train.distance <= chainLength,
			"distance=" + train.distance + " exceeded chainLength=" + chainLength);
	}

	@Test
	void missingDestinationUnloadsCargoHomeAndClearsLostPassengers() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		io.github.suhass3106.civilizations.sim.Village home = state.villages.get(0);
		io.github.suhass3106.civilizations.sim.Village dest = state.villages.get(1);
		long homeFoodBefore = home.food;
		train.food = 25;
		train.cargo.put("minecraft:oak_log", 40L);
		train.passengers.add(new Passenger(home.id,
			new io.github.suhass3106.civilizations.sim.Citizen(99, "Returner", false, false)));
		train.passengers.add(new Passenger(9999,
			new io.github.suhass3106.civilizations.sim.Citizen(100, "Stranded", false, false)));

		long t = 0;
		while (train.phase != TrainPhase.ACCELERATING) {
			tick(state, t, t + 1);
			t++;
		}
		state.villages.remove(dest);
		for (int i = 0; i < 3000 && train.phase != TrainPhase.ARRIVING; i++) {
			tick(state, t, t + 1);
			t++;
		}
		assertEquals(TrainPhase.ARRIVING, train.phase);
		int arrivingTicks = 0;
		while (train.phase == TrainPhase.ARRIVING && arrivingTicks < 500) {
			tick(state, t, t + 1);
			t++;
			arrivingTicks++;
		}
		assertEquals(TrainPhase.DOCKED, train.phase);
		assertTrue(arrivingTicks > SETTINGS.bellTicks() + 1);
		assertEquals(0, train.food);
		assertTrue(train.cargo.isEmpty());
		assertEquals(homeFoodBefore + 25, home.food);
		assertEquals(40L, home.stockpile.count("minecraft:oak_log"));
		assertTrue(train.passengers.isEmpty());
		assertTrue(home.citizens.stream().anyMatch(c -> c.name.equals("Returner")));
		assertTrue(home.citizens.stream().noneMatch(c -> c.name.equals("Stranded")));
	}

	@Test
	void dockedTrainWaitsForTheNotch() {
		CivWorldState state = state(1, 1);
		TrainState train = state.rail.train(buy(state)).orElseThrow();
		train.driverNotch = 0;
		for (long t = 0; t < SETTINGS.dwellTicks() + 20; t++) {
			Trains.advance(state, t, t + 1, CONFIG, SETTINGS, true);
		}
		assertEquals(TrainPhase.DOCKED, train.phase);
		train.driverNotch = 1;
		Trains.advance(state, 1000, 1001, CONFIG, SETTINGS, true);
		assertEquals(TrainPhase.DEPARTING, train.phase);
	}

	@Test
	void catchUpIgnoresTheNotch() {
		CivWorldState a = state(1, 1);
		buy(a);
		CivWorldState b = a.copy();
		b.rail.trains.get(0).driverNotch = 0;
		new Simulation(CONFIG, SETTINGS, KingdomSettings.defaults()).advance(a, 2000);
		new Simulation(CONFIG, SETTINGS, KingdomSettings.defaults()).advance(b, 2000);
		assertEquals(a.rail, b.rail);
	}

	@Test
	void stationLoadsSlowlyWithoutStaff() {
		CivWorldState staffed = state(1, 1);
		staffed.villages.get(0).stockpile.add("minecraft:oak_log", 256);
		TrainState fastTrain = staffed.rail.train(buy(staffed)).orElseThrow();
		fastTrain.orders.put("minecraft:oak_log", 256L);

		CivWorldState unstaffed = staffed.copy();
		io.github.suhass3106.civilizations.sim.Village origin = unstaffed.villages.get(0);
		origin.buildings.add(new io.github.suhass3106.civilizations.sim.Building(
			TrainFixtures.STATION_A, io.github.suhass3106.civilizations.sim.Building.TRAIN_STATION, 1,
			new io.github.suhass3106.civilizations.sim.Pos(0, 64, 0), 0, java.util.Set.of(), 0, 0));
		origin.buildingEffects.put(TrainFixtures.STATION_A,
			new io.github.suhass3106.civilizations.sim.construction.Effects(0, 0, 0, 0, false, 0, 2));

		int fastTicks = departingTicksFor(staffed, fastTrain);
		int slowTicks = departingTicksFor(unstaffed, unstaffed.rail.trains.get(0));
		assertTrue(slowTicks > fastTicks, "expected slower loading: slow=" + slowTicks + " fast=" + fastTicks);
		assertEquals((fastTicks - SETTINGS.bellTicks() - 1) * 4, slowTicks - SETTINGS.bellTicks() - 1);
	}

	private static int departingTicksFor(CivWorldState state, TrainState train) {
		long t = 0;
		while (train.phase != TrainPhase.DEPARTING) {
			tick(state, t, t + 1);
			t++;
		}
		int ticks = 0;
		while (train.phase == TrainPhase.DEPARTING) {
			tick(state, t, t + 1);
			t++;
			ticks++;
		}
		return ticks;
	}
}
