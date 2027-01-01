package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class Trains {
	private static final int TICKS_BETWEEN_TRIES = 20;
	private static final double PASS_REACH = 64;
	private static final double SIGNAL_MARGIN = 16;
	private static final Comparator<TrainState> LONGEST_WAIT_FIRST =
		Comparator.comparing((TrainState train) -> train.troops.isEmpty())
			.thenComparingInt(train -> -train.phaseTicks).thenComparingInt(train -> train.id);

	private Trains() {
	}

	public static void advance(CivWorldState state, long fromTick, long toTick, SimConfig config, RailSettings settings) {
		advance(state, fromTick, toTick, config, settings, false);
	}

	public static void advance(CivWorldState state, long fromTick, long toTick, SimConfig config, RailSettings settings,
			boolean live) {
		if (state.rail.trains.isEmpty()) {
			return;
		}
		List<TrainState> trains = state.rail.trains.stream().sorted(Comparator.comparingInt(t -> t.id)).toList();
		for (long tick = fromTick + 1; tick <= toTick; tick++) {
			for (TrainState train : trains) {
				BorderWatch.watch(state, train, settings, tick);
				step(state, train, config, settings, live);
			}
			depart(state, trains, settings, live);
		}
	}

	private static void depart(CivWorldState state, List<TrainState> trains, RailSettings settings, boolean live) {
		List<TrainState> ready = trains.stream()
			.filter(train -> train.phase == TrainPhase.DOCKED && !waitsForItsDriver(train, live))
			.filter(train -> train.troops.isEmpty() || train.service.next() != 0)
			.filter(train -> train.phaseTicks >= settings.dwellTicks()
				&& (train.phaseTicks - settings.dwellTicks()) % TICKS_BETWEEN_TRIES == 0)
			.sorted(LONGEST_WAIT_FIRST).toList();
		ready.stream().filter(train -> !SidingTrips.tryEnter(state, train, settings))
			.forEach(train -> TrainDispatch.tryDepart(state.rail, train));
	}

	private static boolean waitsForItsDriver(TrainState train, boolean live) {
		return live && train.driverNotch == 0;
	}

	private static void step(CivWorldState state, TrainState train, SimConfig config, RailSettings settings,
			boolean live) {
		RailNetwork network = state.rail;
		if (train.troops.isEmpty() && !waitsForItsDriver(train, live)) {
			train.serviceTicks++;
			if (train.phase == TrainPhase.DOCKED && train.phaseTicks >= settings.dwellTicks()
					|| train.phase == TrainPhase.BRAKING && train.velocity == 0) {
				train.waitingTicks++;
			}
		}
		switch (train.phase) {
			case DOCKED -> {
				if (!waitsForItsDriver(train, live) || train.phaseTicks < settings.dwellTicks() - 1) {
					train.phaseTicks++;
				}
			}
			case DEPARTING -> {
				if (train.phaseTicks == 0) {
					int loaded = train.troops.isPresent() || SidingTrips.endsOnTheSiding(train) ? 0
						: load(state, train, config, settings);
					double rate = settings.itemsPerDwellTick() * Math.max(0.25, stationRatio(state, train));
					train.phaseTicks = settings.bellTicks() + (int) Math.floor(loaded / rate) + 1;
				}
				if (--train.phaseTicks <= 0) {
					train.phase = TrainPhase.ACCELERATING;
				}
			}
			case ACCELERATING, CRUISING, BRAKING -> move(state, train, settings, live);
			case ARRIVING -> {
				if (train.phaseTicks == 0) {
					int moved = train.troops.isPresent() ? 0 : moveGoods(state, train, config, settings);
					train.phaseTicks = settings.bellTicks() + moved / settings.itemsPerDwellTick() + 1;
				}
				if (--train.phaseTicks <= 0) {
					leaveTheEnd(network, train);
				}
			}
		}
	}

	private static int moveGoods(CivWorldState state, TrainState train, SimConfig config, RailSettings settings) {
		if (SidingTrips.endsOnTheSiding(train)) {
			return SidingTrips.load(state, train, config, settings);
		}
		return train.siding == TrainState.NONE ? unload(state, train, config, settings) : 0;
	}

	private static void leaveTheEnd(RailNetwork network, TrainState train) {
		if (SidingTrips.endsOnTheSiding(train)) {
			SidingTrips.turnBack(network, train);
			return;
		}
		RailTraffic.track(network, train).ifPresentOrElse(near -> TrainDispatch.dock(network, train, near),
			() -> TrainRecovery.recover(network, train));
	}

	private static void move(CivWorldState state, TrainState train, RailSettings settings, boolean live) {
		RailNetwork network = state.rail;
		Optional<RouteChain> known = TrainDispatch.chain(network, train.route);
		if (known.isEmpty()) {
			TrainRecovery.recover(network, train);
			return;
		}
		if (passesTheNextStation(network, train, known.get())) {
			TrainDispatch.tryPass(network, train);
		}
		RouteChain chain = TrainDispatch.chain(network, train.route).orElseThrow();
		double reach = TrainMotion.brakingDistance(train.velocity, settings) + SIGNAL_MARGIN;
		TrainSections.take(network, train, chain, reach);
		double limit = Math.min(TrainSections.signal(network, train, chain),
			Math.min(Lookahead.gap(network, train.route, chain, train.distance), BorderWatch.limit(state, train, chain)));
		TrainMotion.tick(train, new Way(TrainDispatch.stopDistance(network, train, chain),
			limit, PassingSpeed.slowParts(network, train, chain)), settings, live);
		TrainSections.release(network, train, chain, reach);
		dropPassedParts(train, chain);
	}

	private static boolean passesTheNextStation(RailNetwork network, TrainState train, RouteChain chain) {
		return train.siding == TrainState.NONE
			&& TrainDispatch.stopDistance(network, train, chain) - train.distance < PASS_REACH
			&& endVillage(network, train) != train.service.nextStop();
	}

	private static void dropPassedParts(TrainState train, RouteChain chain) {
		double rear = train.distance - train.length();
		int passed = rear < 0 ? 0 : chain.partAt(rear);
		if (passed > 0) {
			double start = chain.startOf(passed);
			train.route = new ArrayList<>(train.route.subList(passed, train.route.size()));
			train.distance -= start;
			train.maxDistance -= start;
		}
	}

	private static int endVillage(RailNetwork network, TrainState train) {
		return RailTraffic.track(network, train).map(near -> network.villageOf(near.fromNode)).orElse(RailEdge.NONE);
	}

	private static Optional<Village> stationVillage(CivWorldState state, int edgeId) {
		return state.rail.edge(edgeId)
			.flatMap(e -> Villages.byId(state, e.stationVillageId));
	}

	private static double stationRatio(CivWorldState state, TrainState train) {
		if (train.route.isEmpty()) {
			return 1.0;
		}
		return state.rail.edge(train.route.get(0).edgeId())
			.flatMap(edge -> Villages.byId(state, edge.stationVillageId)
				.map(village -> Staffing.ratio(village, edge.stationBuildingId)))
			.orElse(1.0);
	}

	private static int load(CivWorldState state, TrainState train, SimConfig config, RailSettings settings) {
		Optional<Village> origin = stationVillage(state, train.route.get(0).edgeId())
			.filter(village -> village.id == train.service.previousStop());
		Optional<Village> destination = Villages.byId(state, train.service.nextStop());
		if (origin.isEmpty() || destination.isEmpty()) {
			return 0;
		}
		int boarded = TrainPassengers.boardAt(state, origin.get(), destination.get(), train, settings);
		return TrainCargo.load(state, origin.get(), train, config, settings) + boarded;
	}

	private static int unload(CivWorldState state, TrainState train, SimConfig config, RailSettings settings) {
		Optional<Village> destination = stationVillage(state, train.route.get(train.route.size() - 1).edgeId());
		if (destination.isPresent()) {
			return train.service.isAt(destination.get().id)
				? TrainCargo.unload(state, destination.get(), train, config)
					+ TrainPassengers.arrive(state, destination.get(), train, settings) : 0;
		}
		Optional<Village> trainHome = Villages.byId(state, train.villageId);
		int unloaded = trainHome.map(home -> TrainCargo.unloadEverything(home, train)).orElse(0);
		for (Passenger passenger : List.copyOf(train.passengers)) {
			Village home = Villages.byId(state, passenger.originVillageId()).orElse(null);
			if (home != null) {
				TrainState single = new TrainState(train.id, train.villageId, train.service, train.atNode, train.cars);
				single.passengers.add(passenger);
				unloaded += TrainPassengers.alight(home, single);
			} else {
				trainHome.ifPresent(v -> v.log("lost passenger " + passenger.citizen().name + " with missing home village"));
			}
			train.passengers.remove(passenger);
		}
		return unloaded;
	}
}
