package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class Trains {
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
				step(state, train, config, settings, live);
			}
		}
	}

	private static void step(CivWorldState state, TrainState train, SimConfig config, RailSettings settings,
			boolean live) {
		RailNetwork network = state.rail;
		boolean held = live && train.driverNotch == 0;
		switch (train.phase) {
			case DOCKED -> {
				train.phaseTicks++;
				if (train.phaseTicks >= settings.dwellTicks() && !held) {
					TrainDispatch.tryDepart(network, train);
				}
			}
			case DEPARTING -> {
				if (train.phaseTicks == 0) {
					int loaded = load(state, train, config, settings);
					train.phaseTicks = settings.bellTicks() + loaded / settings.itemsPerDwellTick() + 1;
				}
				if (--train.phaseTicks <= 0) {
					train.phase = TrainPhase.ACCELERATING;
				}
			}
			case ACCELERATING, CRUISING, BRAKING -> move(network, train, settings, live);
			case ARRIVING -> {
				if (train.phaseTicks == 0) {
					int unloaded = unload(state, train);
					train.phaseTicks = settings.bellTicks() + unloaded / settings.itemsPerDwellTick() + 1;
				}
				if (--train.phaseTicks <= 0) {
					dock(network, train);
				}
			}
		}
	}

	private static void move(RailNetwork network, TrainState train, RailSettings settings, boolean live) {
		Optional<RouteChain> chain = TrainDispatch.chain(network, train.route);
		if (chain.isEmpty()) {
			turnBack(network, train);
			return;
		}
		TrainMotion.tick(train, chain.get().length(), settings, live);
		TrainDispatch.release(network, train, chain.get());
	}

	private static void turnBack(RailNetwork network, TrainState train) {
		Optional<RailEdge> origin = network.edge(train.route.get(0).edgeId());
		Optional<RailEdge> main = network.edge(train.route.get(1).edgeId());
		if (origin.isEmpty() || main.isEmpty()) {
			train.velocity = 0;
			return;
		}
		double back = origin.get().length() + main.get().length();
		network.edgeHolder.remove(train.route.get(2).edgeId(), train.id);
		RailEdge platform = RailRules.freePlatform(network, origin.get().fromNode).orElse(origin.get());
		network.edgeHolder.putIfAbsent(platform.id, train.id);
		network.edgeHolder.put(main.get().id, train.id);
		train.route = new ArrayList<>(List.of(
			new DirectedEdge(main.get().id, !train.route.get(1).reversed()),
			new DirectedEdge(platform.id, false)));
		train.distance = Math.max(0, Math.min(back, back - (train.distance - train.length())));
		train.velocity = 0;
		train.phase = TrainPhase.ACCELERATING;
	}

	private static Optional<Village> stationVillage(CivWorldState state, int edgeId) {
		return state.rail.edge(edgeId)
			.flatMap(e -> TrainPassengers.village(state, e.stationVillageId))
			.filter(v -> v.status == Village.Status.RULED);
	}

	private static int load(CivWorldState state, TrainState train, SimConfig config, RailSettings settings) {
		Optional<Village> origin = stationVillage(state, train.route.get(0).edgeId());
		Optional<Village> destination = stationVillage(state, train.route.get(train.route.size() - 1).edgeId());
		if (origin.isEmpty() || destination.isEmpty()) {
			return 0;
		}
		int boarded = TrainPassengers.board(origin.get(), destination.get(), train, settings);
		return TrainCargo.load(origin.get(), destination.get(), train, config, settings) + boarded;
	}

	private static int unload(CivWorldState state, TrainState train) {
		Optional<Village> destination = stationVillage(state, train.route.get(train.route.size() - 1).edgeId());
		if (destination.isPresent()) {
			return TrainCargo.unload(destination.get(), train) + TrainPassengers.alight(destination.get(), train);
		}
		Village gone = state.rail.edge(train.route.get(train.route.size() - 1).edgeId())
			.flatMap(e -> TrainPassengers.village(state, e.stationVillageId))
			.orElse(null);
		for (Passenger passenger : List.copyOf(train.passengers)) {
			Village home = gone == null
				? TrainPassengers.village(state, passenger.originVillageId()).orElse(null)
				: TrainPassengers.fallback(state, passenger, gone);
			if (home != null) {
				TrainState single = new TrainState(train.id, train.villageId, train.mainEdgeId, train.atNode, train.cars);
				single.passengers.add(passenger);
				TrainPassengers.alight(home, single);
				train.passengers.remove(passenger);
			}
		}
		return 0;
	}

	private static void dock(RailNetwork network, TrainState train) {
		DirectedEdge last = train.route.get(train.route.size() - 1);
		for (DirectedEdge part : train.route) {
			if (part != last) {
				network.edgeHolder.remove(part.edgeId(), train.id);
			}
		}
		network.edgeHolder.put(last.edgeId(), train.id);
		train.platformEdgeId = last.edgeId();
		network.edge(last.edgeId()).ifPresent(e -> train.atNode = e.fromNode);
		train.route = new ArrayList<>();
		train.distance = 0;
		train.velocity = 0;
		train.phase = TrainPhase.DOCKED;
		train.phaseTicks = 0;
	}
}
