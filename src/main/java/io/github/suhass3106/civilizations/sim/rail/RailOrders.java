package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import io.github.suhass3106.civilizations.sim.rail.build.RailProgress;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.sim.rail.plan.TrackWork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

public final class RailOrders {
	private static final double ROUNDING_SLACK = 1e-6;

	private RailOrders() {
	}

	public sealed interface OrderResult permits Ordered, Refused {
	}

	public record Ordered(int edgeId) implements OrderResult {
	}

	public record Refused(String reason) implements OrderResult {
	}

	public static OrderResult order(CivWorldState state, int villageId, int fromNode, int toNode) {
		RailNetwork network = state.rail;
		Optional<RailNode> from = network.node(fromNode);
		Optional<RailNode> to = network.node(toNode);
		if (from.isEmpty() || to.isEmpty()) {
			return new Refused("Unknown rail node");
		}
		if (fromNode == toNode) {
			return new Refused("A line needs two different nodes");
		}
		if (from.get().stationBuildingId() == RailNode.NO_STATION || to.get().stationBuildingId() == RailNode.NO_STATION) {
			return new Refused("A line can connect only nodes with a station");
		}
		Optional<Village> owner = Villages.byId(state, villageId);
		if (owner.isEmpty() || !Kingdoms.playerRules(state, owner.get())) {
			return new Refused("The village is not ruled");
		}
		if (!sameKingdom(state, villageId, from.get().villageId(), to.get().villageId())) {
			return new Refused("A line can connect only stations of one kingdom");
		}
		List<RailEdge> existing = network.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && connects(e, fromNode, toNode)).toList();
		if (existing.stream().anyMatch(e -> !e.status.isDead())) {
			return new Refused("These nodes already have a line");
		}
		Optional<Gate.Places> places = Gate.choose(network, fromNode, toNode);
		if (places.isEmpty()) {
			return new Refused("The gate of a station is full");
		}
		network.edges.removeAll(existing.stream().filter(e -> e.status == EdgeStatus.FAILED).toList());
		RailEdge edge = new RailEdge(network.newId(), EdgeKind.MAIN, fromNode, toNode, List.of());
		edge.fromPlace = places.get().from();
		edge.toPlace = places.get().to();
		edge.side = places.get().side();
		edge.ownerVillageId = villageId;
		network.edges.add(edge);
		return new Ordered(edge.id);
	}

	public static OrderResult orderBetween(CivWorldState state, int ownerVillageId, int fromVillageId,
			int toVillageId) {
		if (fromVillageId == toVillageId) {
			return new Refused("A line needs two different villages");
		}
		if (hasDirectLine(state, fromVillageId, toVillageId)) {
			return new Refused("These villages already have a line");
		}
		List<RailNode> from = stationNodes(state, fromVillageId);
		List<RailNode> to = stationNodes(state, toVillageId);
		if (from.isEmpty() || to.isEmpty()) {
			return new Refused("Both villages need a train station");
		}
		Set<Integer> busy = busyNodes(state);
		List<NodePair> pairs = new ArrayList<>();
		for (RailNode a : from) {
			for (RailNode b : to) {
				int used = (busy.contains(a.id()) ? 1 : 0) + (busy.contains(b.id()) ? 1 : 0);
				pairs.add(new NodePair(a.id(), b.id(), used, a.position().subtract(b.position()).length()));
			}
		}
		NodePair best = pairs.stream()
			.min(Comparator.comparingInt(NodePair::busy).thenComparingDouble(NodePair::distance))
			.orElseThrow();
		return order(state, ownerVillageId, best.from(), best.to());
	}

	private record NodePair(int from, int to, int busy, double distance) {
	}

	private static boolean hasDirectLine(CivWorldState state, int villageA, int villageB) {
		return state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && !e.status.isDead())
			.anyMatch(e -> {
				int a = state.rail.villageOf(e.fromNode);
				int b = state.rail.villageOf(e.toNode);
				return a == villageA && b == villageB || a == villageB && b == villageA;
			});
	}

	public static List<RailNode> stationNodes(CivWorldState state, int villageId) {
		return state.rail.nodes.stream()
			.filter(n -> n.villageId() == villageId && n.stationBuildingId() != RailNode.NO_STATION)
			.toList();
	}

	private static Set<Integer> busyNodes(CivWorldState state) {
		Set<Integer> busy = new HashSet<>();
		state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && !e.status.isDead())
			.forEach(e -> {
				busy.add(e.fromNode);
				busy.add(e.toNode);
			});
		return busy;
	}

	public sealed interface ConfirmResult permits Confirmed, CannotPay, NotQuoted {
	}

	public record Confirmed(long cost) implements ConfirmResult {
	}

	public record CannotPay(long cost, long balance) implements ConfirmResult {
	}

	public record NotQuoted() implements ConfirmResult {
	}

	public static void planned(CivWorldState state, int edgeId, FitResult fit, RailSettings settings, long now) {
		Optional<RailEdge> found = planningEdge(state, edgeId);
		if (found.isEmpty()) {
			return;
		}
		RailEdge edge = found.get();
		edge.quotes = quotes(fit.work(), 0, mostTracks(state, edge), settings, now);
		LineQuote quote = edge.quotes.getFirst();
		edge.cost = quote.total();
		edge.setSegments(fit.segments());
		edge.bridges = fit.bridges();
		ChunkIndex.reindex(edge);
		edge.status = EdgeStatus.QUOTED;
		Villages.byId(state, edge.ownerVillageId).ifPresent(v -> v.log("Line " + lineName(state, edge) + " planned: "
			+ quote.total() + " crowns. Open the Rail panel to build it."));
	}

	public static int mostTracks(CivWorldState state, RailEdge edge) {
		int atTheStations = IntStream.of(edge.fromNode, edge.toNode).map(node -> tracksOfStation(state, node)).min()
			.orElseThrow();
		return Math.max(edge.tracks, Math.min(atTheStations, Gate.tracksWithRoom(state.rail, edge)));
	}

	private static int tracksOfStation(CivWorldState state, int nodeId) {
		return state.rail.node(nodeId)
			.flatMap(node -> Villages.byId(state, node.villageId())
				.flatMap(village -> village.building(node.stationBuildingId())))
			.map(station -> Gate.tracksAtLevel(station.level())).orElse(1);
	}

	public static boolean offerTracks(CivWorldState state, int edgeId, List<TrackWork> work, RailSettings settings,
			long now) {
		Optional<RailEdge> found = state.rail.edge(edgeId).filter(RailOrders::canGrow);
		found.ifPresent(edge -> edge.quotes = quotes(work, edge.tracks, mostTracks(state, edge), settings, now));
		return found.filter(edge -> !edge.quotes.isEmpty()).isPresent();
	}

	public static boolean canGrow(RailEdge edge) {
		return edge.kind == EdgeKind.MAIN && edge.status == EdgeStatus.ACTIVE && edge.laying == 0;
	}

	public static ConfirmResult confirm(CivWorldState state, int edgeId, int tracks, RailSettings settings, long now) {
		Optional<RailEdge> found = state.rail.edge(edgeId).filter(e -> e.status == EdgeStatus.QUOTED || canGrow(e))
			.filter(e -> tracks <= mostTracks(state, e));
		Optional<LineQuote> quote = found.flatMap(e -> e.quote(tracks, now));
		Optional<Village> owner = found.flatMap(e -> Villages.byId(state, e.ownerVillageId));
		if (quote.isEmpty() || owner.isEmpty()) {
			return new NotQuoted();
		}
		RailEdge edge = found.get();
		long price = quote.get().total();
		CoinsCost payment = new CoinsCost(price);
		if (!payment.canPay(owner.get())) {
			return new CannotPay(price, owner.get().treasury.balance());
		}
		payment.pay(owner.get());
		edge.cost = price;
		edge.quotes = List.of();
		startWork(edge, tracks);
		markCrossings(state, edge);
		RailProgress.assign(owner.get(), edge, settings);
		owner.get().log("Line " + lineName(state, edge) + " paid: " + price + " crowns");
		return new Confirmed(price);
	}

	private static void startWork(RailEdge edge, int tracks) {
		boolean isOpen = edge.status == EdgeStatus.ACTIVE;
		edge.laying = isOpen ? tracks - edge.tracks : 0;
		edge.tracks = tracks;
		edge.builtDistance = 0;
		edge.status = isOpen && edge.bridges.isEmpty() ? EdgeStatus.ACTIVE : EdgeStatus.BUILDING;
		edge.stampedTo.clear();
		ChunkIndex.reindex(edge);
	}

	public static List<RailEdge> expireQuotes(CivWorldState state, long now) {
		List<RailEdge> expired = state.rail.edges.stream().filter(e -> e.hasExpiredQuotes(now)).toList();
		for (RailEdge edge : expired) {
			Villages.byId(state, edge.ownerVillageId)
				.ifPresent(v -> v.log("The quote for the line " + lineName(state, edge) + " expired"));
			dropQuotes(state, edge);
		}
		if (!expired.isEmpty()) {
			RailProgress.release(state);
		}
		return expired;
	}

	private static void dropQuotes(CivWorldState state, RailEdge edge) {
		edge.quotes = List.of();
		if (edge.status == EdgeStatus.QUOTED) {
			state.rail.removeLine(edge);
		}
	}

	private static void markCrossings(CivWorldState state, RailEdge edge) {
		state.rail.setCrossings(edge.id, LineCrossings.of(state.rail, edge.id).flat(edge));
	}

	private static List<LineQuote> quotes(List<TrackWork> work, int built, int most, RailSettings settings, long now) {
		return IntStream.rangeClosed(built + 1, Math.min(most, work.size()))
			.mapToObj(tracks -> quote(tracks, TrackWork.sum(work.subList(built, tracks)), settings, now)).toList();
	}

	private static LineQuote quote(int tracks, TrackWork work, RailSettings settings, long now) {
		long track = rounded(work.length() * settings.coinsPerBlock());
		long earthwork = rounded(work.earthwork() * settings.coinsPerEarthworkBlock());
		long bridges = rounded(work.bridgeLength() * settings.coinsPerBridgeBlock());
		long cantilevers = rounded(work.cantileverLength() * settings.coinsPerCantileverBlock());
		long drift = cost(work, settings) - (track + earthwork + bridges + cantilevers);
		return new LineQuote(tracks, track + drift, earthwork, bridges, cantilevers, now);
	}

	private static long rounded(double coins) {
		return (long) Math.ceil(coins - ROUNDING_SLACK);
	}

	public static String lineName(CivWorldState state, RailEdge edge) {
		return villageName(state, edge.fromNode) + " → " + villageName(state, edge.toNode);
	}

	private static String villageName(CivWorldState state, int nodeId) {
		return state.rail.node(nodeId)
			.flatMap(n -> Villages.byId(state, n.villageId()))
			.map(v -> v.name)
			.orElse("?");
	}

	public static void failed(CivWorldState state, int edgeId, String reason) {
		planningEdge(state, edgeId).ifPresent(edge -> {
			edge.status = EdgeStatus.FAILED;
			Villages.byId(state, edge.ownerVillageId).ifPresent(v -> v.log("Line failed: " + reason));
		});
	}

	public static boolean canCancel(RailEdge edge) {
		return edge.kind == EdgeKind.MAIN && edge.status != EdgeStatus.ABANDONED
			&& (edge.status != EdgeStatus.ACTIVE || edge.laying > 0 || !edge.quotes.isEmpty());
	}

	private static long keepTheOldTracks(CivWorldState state, RailEdge edge) {
		long refund = edge.laying > 0 && edge.builtDistance <= 0 ? edge.cost : 0;
		edge.tracks -= edge.laying;
		edge.laying = 0;
		edge.quotes = List.of();
		edge.blockedAt = null;
		edge.status = EdgeStatus.ACTIVE;
		edge.builtDistance = edge.length();
		ChunkIndex.reindex(edge);
		ChunkIndex.markStamped(edge);
		markCrossings(state, edge);
		Villages.byId(state, edge.ownerVillageId).ifPresent(v -> {
			new CoinsCost(refund).giveBack(v);
			v.log("The line " + lineName(state, edge) + " keeps its old tracks");
		});
		RailProgress.release(state);
		return refund;
	}

	public static long cancel(CivWorldState state, int edgeId) {
		Optional<RailEdge> found = state.rail.edge(edgeId).filter(RailOrders::canCancel);
		if (found.isEmpty()) {
			return 0;
		}
		RailEdge edge = found.get();
		if (edge.laying > 0 || edge.status == EdgeStatus.ACTIVE) {
			return keepTheOldTracks(state, edge);
		}
		boolean paid = edge.status == EdgeStatus.BUILDING || edge.status == EdgeStatus.BLOCKED;
		if (!paid || edge.builtDistance <= 0) {
			long refund = paid ? edge.cost : 0;
			Villages.byId(state, edge.ownerVillageId).ifPresent(v -> {
				new CoinsCost(refund).giveBack(v);
				v.log(refund > 0 ? "Line cancelled: " + refund + " crowns came back" : "Line cancelled");
			});
			state.rail.removeLine(edge);
			RailProgress.release(state);
			return refund;
		}
		Villages.byId(state, edge.ownerVillageId).ifPresent(v -> v.log("Line cancelled"));
		double cutDistance = edge.builtDistance;
		edge.bridges = edge.bridges.stream().filter(b -> b.sStart() < cutDistance).toList();
		edge.setSegments(cutAt(edge.spline(), cutDistance));
		ChunkIndex.reindex(edge);
		edge.ownerVillageId = RailEdge.NONE;
		edge.status = EdgeStatus.ABANDONED;
		edge.builtDistance = edge.length();
		edge.blockedAt = null;
		markCrossings(state, edge);
		RailProgress.release(state);
		return 0;
	}

	public static long cost(TrackWork work, RailSettings settings) {
		double total = work.length() * settings.coinsPerBlock()
			+ work.earthwork() * settings.coinsPerEarthworkBlock()
			+ work.bridgeLength() * settings.coinsPerBridgeBlock()
			+ work.cantileverLength() * settings.coinsPerCantileverBlock();
		return (long) Math.ceil(total - ROUNDING_SLACK);
	}

	private static Optional<RailEdge> planningEdge(CivWorldState state, int edgeId) {
		return state.rail.edge(edgeId).filter(e -> e.status == EdgeStatus.PLANNING);
	}

	private static boolean connects(RailEdge edge, int a, int b) {
		return edge.fromNode == a && edge.toNode == b || edge.fromNode == b && edge.toNode == a;
	}

	private static boolean sameKingdom(CivWorldState state, int... villageIds) {
		Optional<Kingdom> first = Kingdoms.of(state, villageIds[0]);
		if (first.isEmpty()) {
			return false;
		}
		for (int id : villageIds) {
			if (!first.get().villageIds.contains(id)) {
				return false;
			}
		}
		return true;
	}

	private static List<CubicBezier3D> cutAt(RailSpline spline, double distance) {
		if (distance >= spline.length()) {
			return spline.segments();
		}
		RailSpline.Location at = spline.locate(distance);
		List<CubicBezier3D> result = new ArrayList<>(spline.segments().subList(0, at.segment()));
		result.add(spline.segments().get(at.segment()).splitAt(at.t()));
		return result;
	}
}
