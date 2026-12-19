package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.Ordered;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.Refused;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RailOrdersBetweenTest {
	private CivWorldState state;

	@BeforeEach
	void setUp() {
		state = new CivWorldState();
		Kingdom home = new Kingdom(1);
		home.villageIds.addAll(List.of(1, 2, 3));
		home.rulers.add(new PlayerRef(new UUID(0, 1)));
		state.kingdoms.add(home);
		for (int id = 1; id <= 3; id++) {
			Village village = new Village(id, "V" + id, new Pos(id * 1000, 64, 0), id);
			state.villages.add(village);
		}
	}

	private int node(int villageId, double x, int stationId) {
		int id = state.rail.newId();
		state.rail.nodes.add(new RailNode(id, new Vec3d(x, 64, 0), CardinalDir.EAST, villageId, stationId));
		return id;
	}

	private RailEdge edge(RailOrders.OrderResult result) {
		return state.rail.edge(((Ordered) result).edgeId()).orElseThrow();
	}

	@Test
	void theClosestStationNodesAreJoined() {
		node(1, 990, 10);
		int east = node(1, 1010, 10);
		int west = node(2, 1990, 20);
		node(2, 2010, 20);
		RailEdge edge = edge(RailOrders.orderBetween(state, 1, 1, 2));
		assertEquals(east, edge.fromNode);
		assertEquals(west, edge.toNode);
		assertEquals(1, edge.ownerVillageId);
	}

	@Test
	void nodesWithoutAStationAreSkipped() {
		node(1, 1010, RailNode.NO_STATION);
		int station = node(1, 990, 10);
		node(2, 1990, 20);
		assertEquals(station, edge(RailOrders.orderBetween(state, 1, 1, 2)).fromNode);
	}

	@Test
	void aFreeNodeIsPreferredToABusyNode() {
		int busy = node(1, 1010, 10);
		int free = node(1, 990, 10);
		int other = node(3, 3000, 30);
		int target = node(2, 1990, 20);
		RailOrders.order(state, 1, busy, other);
		assertEquals(free, edge(RailOrders.orderBetween(state, 1, 1, 2)).fromNode);
		assertEquals(target, state.rail.edges.getLast().toNode);
	}

	@Test
	void villagesThatHaveALineAreRefused() {
		node(1, 1010, 10);
		node(1, 990, 10);
		node(2, 1990, 20);
		node(2, 2010, 20);
		RailOrders.orderBetween(state, 1, 1, 2);
		assertInstanceOf(Refused.class, RailOrders.orderBetween(state, 1, 2, 1));
	}

	@Test
	void aVillageWithoutAStationIsRefused() {
		node(1, 1010, 10);
		assertInstanceOf(Refused.class, RailOrders.orderBetween(state, 1, 1, 2));
	}

	@Test
	void aFailedLineCanBeOrderedAgain() {
		node(1, 1010, 10);
		node(2, 1990, 20);
		RailEdge first = edge(RailOrders.orderBetween(state, 1, 1, 2));
		first.status = EdgeStatus.FAILED;
		assertInstanceOf(Ordered.class, RailOrders.orderBetween(state, 1, 1, 2));
	}
}
