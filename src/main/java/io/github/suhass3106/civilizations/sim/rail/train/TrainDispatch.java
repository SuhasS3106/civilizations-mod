package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailPaths.Leg;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.rail.train.RailTraffic.Clearance;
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
			.filter(e -> e.kind == EdgeKind.MAIN && e.open() && (e.ownerVillageId == villageId
				|| RailDeals.isPartnerLine(state, e, villageId) && (network.villageOf(e.fromNode) == villageId
					|| network.villageOf(e.toNode) == villageId)));
		if (found.isEmpty()) {
			return new Refused("The line is not finished or not owned by this village");
		}
		if (found.get().isASiding()) {
			return new Refused("A siding has no trains of its own. Buy the train on a line of the station");
		}
		RailEdge main = found.get();
		if (refusesCoaches(state, cars, List.of(network.villageOf(main.fromNode), network.villageOf(main.toNode)))) {
			return new Refused("A passenger train needs a passenger station at each stop");
		}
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
		int start = network.villageOf(main.fromNode) != villageId && network.villageOf(main.toNode) == villageId
			? main.toNode : main.fromNode;
		Optional<RailEdge> platform = RailRules.freePlatform(network, start);
		if (platform.isEmpty()) {
			return new Refused("The station has no free platform");
		}
		if (!RailTraffic.hasRoom(network, main)) {
			return new Refused("The line has the most trains that its stations allow");
		}
		long cost = price(cars, locomotivePrice, carPrice);
		Optional<Village> buyer = Villages.byId(state, villageId);
		if (cost > 0 && buyer.isPresent()) {
			if (buyer.get().treasury.balance() < cost) {
				return new Refused("The settlement needs " + cost + " crowns to buy this train");
			}
			buyer.get().treasury.withdrawUpTo(cost);
		}
		Service service = Service.from(network.villageOf(start), RailTraffic.service(network, main).stops());
		TrainState train = new TrainState(network.newId(), villageId, service, start, cars);
		train.platformEdgeId = platform.get().id;
		train.turn = RailTraffic.nextTurn(network);
		RailRules.hold(network, platform.get(), train.id);
		network.trains.add(train);
		return new Bought(train.id);
	}

	public static double longestTrain(RailNetwork network, RailEdge main) {
		double locomotive = CarKind.LOCOMOTIVE.length();
		return Math.max(0, Stream.concat(RailRules.tracks(network, main.fromNode).stream(),
				RailRules.tracks(network, main.toNode).stream())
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
			? List.of(new DirectedEdge(far.get().id, false, Gate.MIDDLE), new DirectedEdge(near.get().id, true, train.exitPlace))
			: List.of(new DirectedEdge(near.get().id, true, train.exitPlace));
	}

	public static List<DirectedEdge> arrivalParts(RailNetwork network, RailEdge near, int entryPlace) {
		Optional<RailEdge> far = RailRules.farThroat(network, near);
		return far.isPresent()
			? List.of(new DirectedEdge(near.id, false, entryPlace), new DirectedEdge(far.get().id, true, Gate.MIDDLE))
			: List.of(new DirectedEdge(near.id, false, entryPlace));
	}

	public static double dockedFront(RailNetwork network, TrainState train) {
		return network.edge(train.platformEdgeId)
			.flatMap(near -> RailRules.farThroat(network, near))
			.map(far -> far.length() + train.dockOffset())
			.orElse(train.length());
	}

	public static double stopDistance(RailNetwork network, TrainState train, RouteChain chain) {
		return stopDistance(network, train, train.route, chain);
	}

	static double stopDistance(RailNetwork network, TrainState train, List<DirectedEdge> route, RouteChain chain) {
		int last = route.size() - 1;
		boolean docksCentred = route.get(last).reversed()
			&& network.edge(route.get(last).edgeId()).filter(e -> e.kind == EdgeKind.THROAT).isPresent();
		return docksCentred ? Math.min(chain.length(), chain.startOf(last) + train.dockOffset()) : chain.length();
	}

	static void dock(RailNetwork network, TrainState train, RailEdge near) {
		network.releaseAll(train.id);
		RailRules.hold(network, near, train.id);
		train.atNode = near.fromNode;
		train.platformEdgeId = near.id;
		train.route = new ArrayList<>();
		train.distance = 0;
		train.velocity = 0;
		train.phase = TrainPhase.DOCKED;
		train.phaseTicks = 0;
		if (network.villageOf(train.atNode) == train.service.nextStop()) {
			train.service = train.service.advance();
		}
		faceNextLine(network, train);
	}

	private static boolean refusesCoaches(CivWorldState state, List<CarKind> cars, List<Integer> stops) {
		return cars.contains(CarKind.COACH) && stops.stream().flatMap(id -> Villages.byId(state, id).stream())
			.anyMatch(town -> !Stations.in(town).isEmpty() && !Stations.has(town, Stop.PASSENGERS));
	}

	public static Optional<String> setStops(CivWorldState state, TrainState train, List<Integer> stops) {
		RailNetwork network = state.rail;
		if (refusesCoaches(state, train.cars, stops)) {
			return Optional.of("A passenger train needs a passenger station at each stop");
		}
		Optional<String> refusal = Service.refusal(network, stops);
		if (refusal.isPresent()) {
			return refusal;
		}
		int at = train.route.isEmpty() ? network.villageOf(train.atNode) : Service.NOWHERE;
		Service service = Service.from(at, stops);
		if (!RailTraffic.canComeTo(network, train, service.nextStop())) {
			return Optional.of("No line goes from the train to its next stop");
		}
		if (RailTraffic.everyoneArrives(network) && !RailTraffic.hasRoom(network, train, service)) {
			return Optional.of("The stations on this way do not have sufficient tracks for all trains");
		}
		train.service = service;
		faceNextLine(network, train);
		return Optional.empty();
	}

	public static boolean tryDepart(RailNetwork network, TrainState train) {
		Optional<Leg> leg = RailTraffic.nextLeg(network, train);
		Optional<Clearance> clear = leg.flatMap(next -> RailTraffic.clearance(network, train, next));
		if (clear.isEmpty() || !start(network, train, leg.get(), clear.get().lane())) {
			return false;
		}
		train.siding = TrainState.NONE;
		append(network, train, leg.get(), clear.get());
		return true;
	}

	static boolean start(RailNetwork network, TrainState train, Leg leg, int lane) {
		if (!face(network, train, leg, lane)) {
			return false;
		}
		Section inTheGate = Section.way(network.edge(train.platformEdgeId).orElseThrow(), train.exitPlace);
		if (!network.mayTake(inTheGate, train.id)) {
			return false;
		}
		network.sectionHolder.put(inTheGate, train.id);
		train.route = new ArrayList<>(dockedParts(network, train));
		train.distance = dockedFront(network, train);
		train.velocity = 0;
		train.phase = TrainPhase.DEPARTING;
		train.phaseTicks = 0;
		return true;
	}

	public static void tryPass(RailNetwork network, TrainState train) {
		int arrival = RailTraffic.track(network, train).map(near -> near.fromNode).orElse(RailEdge.NONE);
		RailTraffic.nextLeg(network, train)
			.filter(leg -> startNode(network, leg) != arrival && train.route.getLast().reversed())
			.ifPresent(leg -> RailTraffic.clearance(network, train, leg)
				.ifPresent(clear -> append(network, train, leg, clear)));
	}

	private static void append(RailNetwork network, TrainState train, Leg leg, Clearance clear) {
		train.turn = RailTraffic.nextTurn(network);
		DirectedEdge way = new DirectedEdge(leg.edgeId(), leg.reversed(), clear.lane());
		TrainSections.enter(network, train, way);
		RailRules.hold(network, clear.track(), train.id);
		aimAt(network, train, leg, clear.lane());
		train.route.add(way);
		RailEdge line = network.edge(leg.edgeId()).orElseThrow();
		train.route.addAll(
			arrivalParts(network, clear.track(), Gate.placeAt(line, clear.lane(), clear.track().fromNode)));
		RailTraffic.nextLeg(network, train).filter(next -> train.route.getLast().reversed())
			.ifPresent(next -> aimAt(network, train, next, RailTraffic.bestLane(network, next)));
	}

	private static void aimAt(RailNetwork network, TrainState train, Leg leg, int lane) {
		network.edge(train.route.getLast().edgeId()).filter(throat -> throat.fromNode == startNode(network, leg))
			.ifPresent(throat -> train.route.set(train.route.size() - 1,
				train.route.getLast().onLane(exitPlace(network, leg, lane))));
	}

	private static int exitPlace(RailNetwork network, Leg leg, int lane) {
		return network.edge(leg.edgeId()).map(line -> Gate.placeAt(line, lane, leg.startNode(line))).orElseThrow();
	}

	public static void faceNextLine(RailNetwork network, TrainState train) {
		if (train.route.isEmpty()) {
			RailTraffic.nextLeg(network, train)
				.ifPresent(leg -> face(network, train, leg, RailTraffic.bestLane(network, leg)));
		}
	}

	private static int startNode(RailNetwork network, Leg leg) {
		return network.edge(leg.edgeId()).map(leg::startNode).orElseThrow();
	}

	private static boolean face(RailNetwork network, TrainState train, Leg leg, int lane) {
		int exit = startNode(network, leg);
		train.exitPlace = exitPlace(network, leg, lane);
		if (train.atNode == exit) {
			return true;
		}
		Optional<RailEdge> other = network.edge(train.platformEdgeId)
			.flatMap(near -> RailRules.farThroat(network, near)).filter(far -> far.fromNode == exit);
		other.ifPresent(far -> {
			train.platformEdgeId = far.id;
			train.atNode = far.fromNode;
		});
		return other.isPresent();
	}

	public static Optional<RouteChain> chain(RailNetwork network, TrainState train) {
		return chain(network, train.route.isEmpty() ? dockedParts(network, train) : train.route);
	}

	public static double front(RailNetwork network, TrainState train) {
		return train.route.isEmpty() ? dockedFront(network, train) : train.distance;
	}

	public static double carCentre(RailNetwork network, TrainState train, int car) {
		return train.carCentre(car) + (front(network, train) - train.distance);
	}

	public static Optional<RouteChain> chain(RailNetwork network, List<DirectedEdge> route) {
		List<RailSpline> splines = new ArrayList<>();
		List<Boolean> reversed = new ArrayList<>();
		for (DirectedEdge part : route) {
			Optional<RailEdge> edge = network.edge(part.edgeId());
			if (edge.isEmpty()) {
				return Optional.empty();
			}
			splines.add(edge.get().spline(part.lane()));
			reversed.add(part.reversed());
		}
		return route.isEmpty() ? Optional.empty() : Optional.of(new RouteChain(splines, reversed));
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
