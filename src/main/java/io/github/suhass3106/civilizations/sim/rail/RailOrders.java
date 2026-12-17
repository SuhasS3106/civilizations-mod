package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import io.github.suhass3106.civilizations.sim.rail.build.RailProgress;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
		if (owner.isEmpty() || owner.get().status != Village.Status.RULED) {
			return new Refused("The village is not ruled");
		}
		if (!sameKingdom(state, villageId, from.get().villageId(), to.get().villageId())) {
			return new Refused("A line can connect only stations of one kingdom");
		}
		Optional<RailEdge> existing = network.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && connects(e, fromNode, toNode))
			.findFirst();
		if (existing.isPresent() && existing.get().status != EdgeStatus.FAILED) {
			return new Refused("These nodes already have a line");
		}
		existing.ifPresent(network.edges::remove);
		RailEdge edge = new RailEdge(network.newId(), EdgeKind.MAIN, fromNode, toNode, List.of());
		edge.ownerVillageId = villageId;
		network.edges.add(edge);
		return new Ordered(edge.id);
	}

	public static OrderResult orderBetween(CivWorldState state, int ownerVillageId, int fromVillageId,
			int toVillageId) {
		if (fromVillageId == toVillageId) {
			return new Refused("A line needs two different villages");
		}
		if (linked(state, fromVillageId, toVillageId)) {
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

	public static boolean linked(CivWorldState state, int villageA, int villageB) {
		return state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status != EdgeStatus.FAILED && e.status != EdgeStatus.ABANDONED)
			.anyMatch(e -> {
				int a = villageOf(state, e.fromNode);
				int b = villageOf(state, e.toNode);
				return a == villageA && b == villageB || a == villageB && b == villageA;
			});
	}

	public static List<RailNode> stationNodes(CivWorldState state, int villageId) {
		return state.rail.nodes.stream()
			.filter(n -> n.villageId() == villageId && n.stationBuildingId() != RailNode.NO_STATION)
			.toList();
	}

	private static int villageOf(CivWorldState state, int nodeId) {
		return state.rail.node(nodeId).map(RailNode::villageId).orElse(RailEdge.NONE);
	}

	private static Set<Integer> busyNodes(CivWorldState state) {
		Set<Integer> busy = new HashSet<>();
		state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status != EdgeStatus.FAILED && e.status != EdgeStatus.ABANDONED)
			.forEach(e -> {
				busy.add(e.fromNode);
				busy.add(e.toNode);
			});
		return busy;
	}

	public static void planned(CivWorldState state, int edgeId, FitResult fit, RailSettings settings) {
		Optional<RailEdge> found = planningEdge(state, edgeId);
		if (found.isEmpty()) {
			return;
		}
		RailEdge edge = found.get();
		Optional<Village> owner = Villages.byId(state, edge.ownerVillageId);
		long cost = cost(fit, settings);
		CoinsCost payment = new CoinsCost(cost);
		if (owner.isEmpty() || !payment.canPay(owner.get())) {
			state.rail.edges.remove(edge);
			owner.ifPresent(v -> v.log("Cannot pay " + cost + " coins for the line"));
			return;
		}
		payment.pay(owner.get());
		edge.cost = cost;
		edge.setSegments(fit.segments());
		edge.bridges = fit.bridges();
		ChunkIndex.reindex(edge);
		edge.status = EdgeStatus.BUILDING;
		RailProgress.assign(owner.get(), edge, settings);
		owner.get().log("Line planned for " + cost + " coins");
	}

	public static void failed(CivWorldState state, int edgeId, String reason) {
		planningEdge(state, edgeId).ifPresent(edge -> {
			edge.status = EdgeStatus.FAILED;
			Villages.byId(state, edge.ownerVillageId).ifPresent(v -> v.log("Line failed: " + reason));
		});
	}

	public static void cancel(CivWorldState state, int edgeId) {
		Optional<RailEdge> found = state.rail.edge(edgeId)
			.filter(e -> e.kind == EdgeKind.MAIN && e.status != EdgeStatus.ACTIVE && e.status != EdgeStatus.ABANDONED);
		if (found.isEmpty()) {
			return;
		}
		RailEdge edge = found.get();
		Villages.byId(state, edge.ownerVillageId).ifPresent(v -> v.log("Line cancelled"));
		boolean started = edge.status == EdgeStatus.BUILDING || edge.status == EdgeStatus.BLOCKED;
		if (!started || edge.builtDistance <= 0) {
			state.rail.edges.remove(edge);
			RailProgress.release(state);
			return;
		}
		double cutDistance = edge.builtDistance;
		edge.bridges = edge.bridges.stream().filter(b -> b.sStart() < cutDistance).toList();
		edge.setSegments(cutAt(edge.spline(), cutDistance));
		ChunkIndex.reindex(edge);
		edge.ownerVillageId = RailEdge.NONE;
		edge.status = EdgeStatus.ABANDONED;
		edge.builtDistance = edge.length();
		edge.blockedAt = null;
		RailProgress.release(state);
	}

	public static long cost(FitResult fit, RailSettings settings) {
		double total = fit.length() * settings.coinsPerBlock()
			+ fit.earthwork() * settings.coinsPerEarthworkBlock()
			+ fit.bridgeLength() * settings.coinsPerBridgeBlock()
			+ fit.cantileverLength() * settings.coinsPerCantileverBlock();
		return (long) Math.ceil(total - ROUNDING_SLACK);
	}

	private static Optional<RailEdge> planningEdge(CivWorldState state, int edgeId) {
		return state.rail.edge(edgeId).filter(e -> e.status == EdgeStatus.PLANNING);
	}

	private static boolean connects(RailEdge edge, int a, int b) {
		return edge.fromNode == a && edge.toNode == b || edge.fromNode == b && edge.toNode == a;
	}

	private static boolean sameKingdom(CivWorldState state, int... villageIds) {
		Optional<Kingdom> first = kingdomOf(state, villageIds[0]);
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

	private static Optional<Kingdom> kingdomOf(CivWorldState state, int villageId) {
		return state.kingdoms.stream().filter(k -> k.villageIds.contains(villageId)).findFirst();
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
