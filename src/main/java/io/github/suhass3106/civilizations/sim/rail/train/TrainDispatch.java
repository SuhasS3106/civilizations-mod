package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Section;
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
	public static final long LOCOMOTIVE_PRICE = 200;
	public static final long CAR_PRICE = 50;

	private TrainDispatch() {
	}

	public static long price(List<CarKind> cars, long locomotivePrice, long carPrice) {
		if (cars.isEmpty()) {
			return 0;
		}
		return locomotivePrice + Math.max(0, cars.size() - 1) * carPrice;
	}

	public static PurchaseResult buy(CivWorldState state, int villageId, int mainEdgeId, List<CarKind> cars) {
		return buy(state, villageId, mainEdgeId, cars, LOCOMOTIVE_PRICE, CAR_PRICE);
	}

	public static PurchaseResult buy(CivWorldState state, int villageId, int mainEdgeId, List<CarKind> cars,
			long locomotivePrice, long carPrice) {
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
				"The train is %.1f blocks long. The longest train that fits the platforms is %.1f blocks",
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
		long cost = price(cars, locomotivePrice, carPrice);
		Optional<Village> buyer = Villages.byId(state, villageId);
		if (cost > 0 && buyer.isPresent()) {
			if (buyer.get().treasury.balance() < cost) {
				return new Refused("The settlement needs " + cost + " crowns to buy this train");
			}
			buyer.get().treasury.withdrawUpTo(cost);
		}
		TrainState train = new TrainState(network.newId(), villageId, mainEdgeId, main.fromNode, cars);
		train.platformEdgeId = platform.get().id;
		RailRules.hold(network, platform.get(), train.id);
		network.trains.add(train);
		return new Bought(train.id);
	}

	public static double longestTrain(RailNetwork network, RailEdge main) {
		double locomotive = CarKind.LOCOMOTIVE.length();
		return Math.max(0, Stream.concat(RailRules.platformEdges(network, main.fromNode).stream(),
				RailRules.platformEdges(network, main.toNode).stream())
			.mapToDouble(near -> RailRules.farThroat(network, near)
				.map(far -> Math.min(locomotive + RailRules.platformLength(near) + RailRules.platformLength(far),
					2 * (Math.min(near.length(), far.length()) - NODE_MARGIN) - locomotive))
				.orElse(near.length() - NODE_MARGIN))
			.min()
			.orElse(0));
	}

	public static List<DirectedEdge> dockedParts(RailNetwork network, TrainState train) {
		Optional<RailEdge> near = network.edge(train.platformEdgeId);
		if (near.isEmpty()) {
			return List.of();
		}
		Optional<RailEdge> far = RailRules.farThroat(network, near.get());
		return far.isPresent()
			? List.of(new DirectedEdge(far.get().id, false), new DirectedEdge(near.get().id, true))
			: List.of(new DirectedEdge(near.get().id, true));
	}

	public static List<DirectedEdge> arrivalParts(RailNetwork network, RailEdge near) {
		Optional<RailEdge> far = RailRules.farThroat(network, near);
		return far.isPresent()
			? List.of(new DirectedEdge(near.id, false), new DirectedEdge(far.get().id, true))
			: List.of(new DirectedEdge(near.id, false));
	}

	public static double dockedFront(RailNetwork network, TrainState train) {
		return network.edge(train.platformEdgeId)
			.flatMap(near -> RailRules.farThroat(network, near))
			.map(far -> far.length() + train.dockOffset())
			.orElse(train.length());
	}

	public static double stopDistance(RailNetwork network, TrainState train, RouteChain chain) {
		int last = train.route.size() - 1;
		boolean docksCentred = train.route.get(last).reversed()
			&& network.edge(train.route.get(last).edgeId()).filter(e -> e.kind == EdgeKind.THROAT).isPresent();
		return docksCentred ? Math.min(chain.length(), chain.startOf(last) + train.dockOffset()) : chain.length();
	}

	public static int otherNode(RailEdge main, int node) {
		return main.fromNode == node ? main.toNode : main.fromNode;
	}

	public static boolean tryDepart(RailNetwork network, TrainState train) {
		Optional<RailEdge> main = network.edge(train.mainEdgeId);
		if (main.isEmpty() || main.get().status != EdgeStatus.ACTIVE || network.isHeld(main.get().id)) {
			return false;
		}
		Optional<RailEdge> destination = RailRules.freePlatform(network, otherNode(main.get(), train.atNode));
		if (destination.isEmpty()) {
			return false;
		}
		network.hold(main.get(), train.id);
		RailRules.hold(network, destination.get(), train.id);
		List<DirectedEdge> route = new ArrayList<>(dockedParts(network, train));
		route.add(new DirectedEdge(main.get().id, train.atNode != main.get().fromNode));
		route.addAll(arrivalParts(network, destination.get()));
		train.route = route;
		train.distance = dockedFront(network, train);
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
			DirectedEdge directed = train.route.get(part);
			double start = chain.startOf(part);
			network.edge(directed.edgeId()).ifPresent(edge -> Section.of(edge).stream()
				.filter(section -> rear >= start + endAlong(edge, section, directed.reversed()))
				.forEach(section -> network.release(section, train.id)));
		}
	}

	private static double endAlong(RailEdge edge, Section section, boolean reversed) {
		return reversed ? edge.length() - section.start(edge) : section.end(edge);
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
