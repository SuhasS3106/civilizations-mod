package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public final class TrainDispatch {
	public sealed interface PurchaseResult permits Bought, Refused {
	}

	public record Bought(int trainId) implements PurchaseResult {
	}

	public record Refused(String reason) implements PurchaseResult {
	}

	public static final double NODE_MARGIN = 8;

	private TrainDispatch() {
	}

	public static PurchaseResult buy(CivWorldState state, int villageId, int mainEdgeId, List<CarKind> cars) {
		RailNetwork network = state.rail;
		Optional<RailEdge> found = network.edge(mainEdgeId)
			.filter(e -> e.kind == EdgeKind.MAIN && e.status == EdgeStatus.ACTIVE && e.ownerVillageId == villageId);
		if (found.isEmpty()) {
			return new Refused("The line is not finished or not owned by this village");
		}
		RailEdge main = found.get();
		if (cars.isEmpty() || cars.get(0) != CarKind.LOCOMOTIVE || cars.stream().filter(c -> c == CarKind.LOCOMOTIVE).count() != 1) {
			return new Refused("A train needs exactly one locomotive, at the front");
		}
		double longest = longestTrain(network, main);
		double length = cars.stream().mapToDouble(CarKind::length).sum();
		if (longest <= 0) {
			return new Refused("A station on this line has no finished platform yet");
		}
		if (length > longest) {
			return new Refused(String.format(Locale.ROOT,
				"The train is %.1f blocks long. The longest train that fits the stations is %.1f blocks",
				length, longest));
		}
		long onLine = network.trains.stream().filter(t -> t.mainEdgeId == mainEdgeId).count();
		if (onLine >= RailRules.maxTrains(network, main)) {
			return new Refused("The line has the most trains that its stations allow");
		}
		Optional<RailEdge> platform = RailRules.freePlatform(network, main.fromNode);
		if (platform.isEmpty()) {
			return new Refused("The station has no free platform");
		}
		TrainState train = new TrainState(network.newId(), villageId, mainEdgeId, main.fromNode, cars);
		train.platformEdgeId = platform.get().id;
		network.edgeHolder.put(platform.get().id, train.id);
		network.trains.add(train);
		return new Bought(train.id);
	}

	public static double longestTrain(RailNetwork network, RailEdge main) {
		return Stream.concat(RailRules.platformEdges(network, main.fromNode).stream(),
				RailRules.platformEdges(network, main.toNode).stream())
			.mapToDouble(e -> e.length() - NODE_MARGIN)
			.min()
			.orElse(0);
	}

	public static int otherNode(RailEdge main, int node) {
		return main.fromNode == node ? main.toNode : main.fromNode;
	}

	public static boolean tryDepart(RailNetwork network, TrainState train) {
		Optional<RailEdge> main = network.edge(train.mainEdgeId);
		if (main.isEmpty() || main.get().status != EdgeStatus.ACTIVE || network.edgeHolder.containsKey(main.get().id)) {
			return false;
		}
		Optional<RailEdge> destination = RailRules.freePlatform(network, otherNode(main.get(), train.atNode));
		if (destination.isEmpty()) {
			return false;
		}
		network.edgeHolder.put(main.get().id, train.id);
		network.edgeHolder.put(destination.get().id, train.id);
		train.route = new ArrayList<>(List.of(
			new DirectedEdge(train.platformEdgeId, true),
			new DirectedEdge(main.get().id, train.atNode != main.get().fromNode),
			new DirectedEdge(destination.get().id, false)));
		train.distance = train.length();
		train.velocity = 0;
		train.phase = TrainPhase.DEPARTING;
		train.phaseTicks = 0;
		return true;
	}

	public static Optional<RouteChain> chain(RailNetwork network, List<DirectedEdge> route) {
		List<RailSpline> splines = new ArrayList<>();
		List<Boolean> reversed = new ArrayList<>();
		for (DirectedEdge part : route) {
			Optional<RailEdge> edge = network.edge(part.edgeId());
			if (edge.isEmpty()) {
				return Optional.empty();
			}
			splines.add(edge.get().spline());
			reversed.add(part.reversed());
		}
		return route.isEmpty() ? Optional.empty() : Optional.of(new RouteChain(splines, reversed));
	}

	public static void release(RailNetwork network, TrainState train, RouteChain chain) {
		double rear = train.distance - train.length();
		for (int part = 0; part < train.route.size() - 1; part++) {
			if (rear >= chain.startOf(part + 1)) {
				network.edgeHolder.remove(train.route.get(part).edgeId(), train.id);
			}
		}
	}

	public static List<CarKind> parseCars(String spec) {
		List<CarKind> cars = new ArrayList<>();
		for (String part : spec.split(",")) {
			switch (part.trim().toUpperCase()) {
				case "L" -> cars.add(CarKind.LOCOMOTIVE);
				case "W" -> cars.add(CarKind.WAGON);
				case "C" -> cars.add(CarKind.COACH);
				default -> throw new IllegalArgumentException("Unknown car: " + part);
			}
		}
		return cars;
	}
}
