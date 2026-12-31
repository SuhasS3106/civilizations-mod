package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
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
					double rate = settings.itemsPerDwellTick() * Math.max(0.25, stationRatio(state, train));
					train.phaseTicks = settings.bellTicks() + (int) Math.floor(loaded / rate) + 1;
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
		TrainMotion.tick(train, TrainDispatch.stopDistance(network, train, chain.get()), settings, live);
		TrainDispatch.release(network, train, chain.get());
	}

	private static void turnBack(RailNetwork network, TrainState train) {
		int mainIndex = mainIndex(train);
		if (mainIndex < 1 || network.edge(train.mainEdgeId).isEmpty()) {
			train.velocity = 0;
			return;
		}
		List<RailEdge> origins = new ArrayList<>();
		for (DirectedEdge part : train.route.subList(0, mainIndex)) {
			network.edge(part.edgeId()).ifPresent(origins::add);
		}
		if (origins.size() != mainIndex) {
			train.velocity = 0;
			return;
		}
		RailEdge main = network.edge(train.mainEdgeId).get();
		RailEdge originNear = origins.get(origins.size() - 1);
		double originsLength = origins.stream().mapToDouble(RailEdge::length).sum();
		train.route.subList(mainIndex + 1, train.route.size())
			.forEach(part -> network.edgeHolder.remove(part.edgeId(), train.id));
		boolean ownPlatform = RailRules.isFreeFor(network, originNear, train.id);
		RailEdge platform = ownPlatform ? originNear
			: RailRules.freePlatform(network, originNear.fromNode).orElse(originNear);
		origins.forEach(e -> network.edgeHolder.remove(e.id, train.id));
		network.edgeHolder.put(main.id, train.id);
		RailRules.holdIfAbsent(network, platform, train.id);
		List<DirectedEdge> route = new ArrayList<>();
		route.add(new DirectedEdge(main.id, !train.route.get(mainIndex).reversed()));
		route.addAll(TrainDispatch.arrivalParts(network, platform));
		train.route = route;
		double newChainLength = TrainDispatch.chain(network, route)
			.map(RouteChain::length)
			.orElse(main.length());
		double reversed = main.length() - (train.distance - originsLength - train.length());
		train.distance = Math.max(0, Math.min(newChainLength, reversed));
		train.velocity = 0;
		train.phase = TrainPhase.ACCELERATING;
	}

	private static int mainIndex(TrainState train) {
		for (int i = 0; i < train.route.size(); i++) {
			if (train.route.get(i).edgeId() == train.mainEdgeId) {
				return i;
			}
		}
		return -1;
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
		Optional<Village> trainHome = Villages.byId(state, train.villageId);
		int unloaded = trainHome.map(home -> TrainCargo.unload(home, train)).orElse(0);
		for (Passenger passenger : List.copyOf(train.passengers)) {
			Village home = Villages.byId(state, passenger.originVillageId()).orElse(null);
			if (home != null) {
				TrainState single = new TrainState(train.id, train.villageId, train.mainEdgeId, train.atNode, train.cars);
				single.passengers.add(passenger);
				unloaded += TrainPassengers.alight(home, single);
			} else {
				trainHome.ifPresent(v -> v.log("lost passenger " + passenger.citizen().name + " with missing home village"));
			}
			train.passengers.remove(passenger);
		}
		return unloaded;
	}

	private static int nearPlatformId(RailNetwork network, TrainState train) {
		int size = train.route.size();
		DirectedEdge last = train.route.get(size - 1);
		if (size >= 2 && last.reversed()) {
			DirectedEdge before = train.route.get(size - 2);
			boolean beforeIsThroat = network.edge(before.edgeId()).filter(e -> e.kind == EdgeKind.THROAT).isPresent();
			if (beforeIsThroat && !before.reversed()) {
				return before.edgeId();
			}
		}
		return last.edgeId();
	}

	private static void dock(RailNetwork network, TrainState train) {
		DirectedEdge last = train.route.get(train.route.size() - 1);
		int nearId = nearPlatformId(network, train);
		for (DirectedEdge part : train.route) {
			network.edgeHolder.remove(part.edgeId(), train.id);
		}
		network.edge(nearId).ifPresent(near -> {
			RailRules.hold(network, near, train.id);
			train.atNode = near.fromNode;
		});
		network.edgeHolder.put(last.edgeId(), train.id);
		train.platformEdgeId = nearId;
		train.route = new ArrayList<>();
		train.distance = 0;
		train.velocity = 0;
		train.phase = TrainPhase.DOCKED;
		train.phaseTicks = 0;
	}
}
