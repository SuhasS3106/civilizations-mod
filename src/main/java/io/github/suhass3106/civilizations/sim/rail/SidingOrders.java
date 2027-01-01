package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Ids;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingPlan;
import java.util.List;
import java.util.Optional;

public final class SidingOrders {
	private SidingOrders() {
	}

	public static int want(CivWorldState state, Village place, int ownerId, int gateNode, Building camp) {
		RailNetwork network = state.rail;
		RailNode end = new RailNode(network.newId(), camp.origin().middle(), CardinalDir.NORTH, place.id,
			RailNode.NO_STATION);
		network.nodes.add(end);
		RailEdge edge = siding(network.newId(), gateNode, end.id(), ownerId, List.of());
		network.edges.add(edge);
		network.sidings.add(Siding.wanted(edge.id, camp.id(), camp.origin()));
		return edge.id;
	}

	private static RailEdge siding(int id, int gateNode, int endNode, int ownerId, List<CubicBezier3D> segments) {
		RailEdge edge = new RailEdge(id, EdgeKind.MAIN, gateNode, endNode, segments);
		edge.ownerVillageId = ownerId;
		edge.fromPlace = Gate.NO_GATE;
		edge.toPlace = Gate.NO_GATE;
		return edge;
	}

	public static void offer(CivWorldState state, int edgeId, SidingPlan plan, long platformPrice,
			RailSettings settings, long now) {
		RailNetwork network = state.rail;
		Optional<RailEdge> order = RailOrders.planningEdge(state, edgeId);
		Optional<RailNode> end = order.flatMap(edge -> network.node(edge.toNode));
		if (order.isEmpty() || end.isEmpty()) {
			return;
		}
		RailEdge edge = siding(edgeId, plan.gateNode(), end.get().id(), order.get().ownerVillageId, plan.fit().segments());
		edge.fromPlace = plan.gatePlace();
		edge.bridges = plan.fit().bridges();
		edge.quotes = List.of(RailOrders.quote(1, plan.fit().total(), Joints.NONE, RailEdge.NARROWEST_BRIDGE, settings, now)
			.withExtra(platformPrice));
		edge.cost = edge.quotes.getFirst().total();
		edge.status = EdgeStatus.QUOTED;
		ChunkIndex.reindex(edge);
		network.edges.set(network.edges.indexOf(order.get()), edge);
		network.replaceNode(new RailNode(end.get().id(), plan.end().position(), plan.end().outward(), end.get().villageId(),
			RailNode.NO_STATION));
		network.reservedByNode.put(end.get().id(), plan.land());
		network.siding(edgeId).ifPresent(siding ->
			network.replaceSiding(siding.withPlatformAt(plan.platform(), plan.rotation())));
		Villages.byId(state, edge.ownerVillageId).ifPresent(owner -> owner.log("Siding " + RailOrders.lineName(state, edge)
			+ " planned: " + edge.cost + " crowns. Open the Rail panel to build it."));
	}

	static void refuse(CivWorldState state, RailEdge edge) {
		edge.quotes = List.of();
		edge.status = EdgeStatus.FAILED;
		state.rail.reservedByNode.remove(edge.toNode);
		Villages.byId(state, edge.ownerVillageId)
			.ifPresent(owner -> owner.log("Siding " + RailOrders.lineName(state, edge) + " refused"));
	}

	public static List<RailEdge> closeLost(CivWorldState state) {
		List<RailEdge> lost = state.rail.sidings.stream().filter(siding -> !isComplete(state, siding))
			.flatMap(siding -> state.rail.edge(siding.edgeId()).stream()).toList();
		lost.forEach(edge -> RailOrders.close(state, edge));
		return lost;
	}

	private static boolean isComplete(CivWorldState state, Siding siding) {
		RailNetwork network = state.rail;
		Optional<RailEdge> edge = network.edge(siding.edgeId());
		boolean hasAStation = edge.flatMap(line -> network.node(line.fromNode))
			.filter(node -> node.stationBuildingId() != RailNode.NO_STATION).isPresent();
		return hasAStation && place(state, edge.get()).filter(village -> village.building(siding.campId()).isPresent()
			&& (siding.platformId() == Siding.NO_PLATFORM || village.building(siding.platformId()).isPresent()
				|| village.constructionQueue.stream().anyMatch(job -> job.target.id() == siding.platformId()))).isPresent();
	}

	public static Optional<Village> place(CivWorldState state, RailEdge siding) {
		return Villages.byId(state, state.rail.villageOf(siding.toNode));
	}

	public static String campOf(CivWorldState state, RailEdge edge) {
		return state.rail.siding(edge.id)
			.flatMap(siding -> place(state, edge).flatMap(village -> village.building(siding.campId())))
			.map(Building::definitionId).orElse("");
	}

	static String readableCamp(CivWorldState state, RailEdge edge) {
		return Ids.path(campOf(state, edge)).replace('_', ' ');
	}
}
