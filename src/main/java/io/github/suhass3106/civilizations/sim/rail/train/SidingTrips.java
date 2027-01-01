package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailPaths.Leg;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Siding;
import io.github.suhass3106.civilizations.sim.rail.SidingOrders;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class SidingTrips {
	private SidingTrips() {
	}

	static boolean tryEnter(CivWorldState state, TrainState train, RailSettings settings) {
		if (train.siding != TrainState.NONE || train.driverNotch != TrainState.NONE || train.count(CarKind.COACH) > 0) {
			return false;
		}
		return Villages.byId(state, state.rail.villageOf(train.atNode))
			.filter(place -> place.id == train.service.previousStop()
				&& !TrainCargo.goodsToLoad(state, place, train, settings).isEmpty())
			.filter(place -> openSidings(state.rail, place).stream().anyMatch(siding -> enter(state.rail, train, siding)))
			.isPresent();
	}

	private static List<RailEdge> openSidings(RailNetwork network, Village place) {
		return network.sidings.stream().filter(siding -> isReady(siding, place))
			.flatMap(siding -> network.edge(siding.edgeId()).stream())
			.filter(edge -> edge.status == EdgeStatus.ACTIVE && network.villageOf(edge.toNode) == place.id).toList();
	}

	private static boolean isReady(Siding siding, Village place) {
		return place.building(siding.campId()).isPresent() && place.building(siding.platformId()).isPresent();
	}

	private static boolean enter(RailNetwork network, TrainState train, RailEdge siding) {
		DirectedEdge way = new DirectedEdge(siding.id, false, RailEdge.FIRST_TRACK);
		if (train.length() > siding.length() || !TrainSections.mayEnter(network, train, way)
				|| !TrainDispatch.start(network, train, new Leg(siding.id, false), RailEdge.FIRST_TRACK)) {
			return false;
		}
		TrainSections.enter(network, train, way);
		train.route.add(way);
		train.siding = siding.id;
		return true;
	}

	static boolean endsOnTheSiding(TrainState train) {
		return train.siding != TrainState.NONE && !train.route.isEmpty()
			&& train.route.getLast().edgeId() == train.siding;
	}

	static int load(CivWorldState state, TrainState train, SimConfig config, RailSettings settings) {
		return state.rail.edge(train.siding).flatMap(siding -> SidingOrders.place(state, siding))
			.map(place -> TrainCargo.load(state, place, train, config, settings)).orElse(0);
	}

	static void turnBack(RailNetwork network, TrainState train) {
		Optional<RailEdge> siding = network.edge(train.siding);
		Optional<RailEdge> track = network.edge(train.platformEdgeId);
		if (siding.isEmpty() || track.isEmpty()) {
			TrainRecovery.recover(network, train);
			return;
		}
		train.route = new ArrayList<>(List.of(new DirectedEdge(siding.get().id, true, RailEdge.FIRST_TRACK)));
		train.route.addAll(TrainDispatch.arrivalParts(network, track.get(),
			Gate.placeAt(siding.get(), RailEdge.FIRST_TRACK, siding.get().fromNode)));
		train.distance = train.length();
		train.phase = TrainPhase.ACCELERATING;
	}
}
