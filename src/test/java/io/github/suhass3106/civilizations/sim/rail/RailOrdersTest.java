package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.Ordered;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.Refused;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RailOrdersTest {
	private static final RailSettings SETTINGS = RailSettings.defaults();
	private static final long NOW = 5000L;

	private CivWorldState state;
	private int nodeA;
	private int nodeB;
	private int nodeFar;

	private static Village village(int id, long coins) {
		Village village = new Village(id, "V" + id, new Pos(id * 1000, 64, 0), id);
		village.treasury.deposit(coins);
		return village;
	}

	private static FitResult fit(double length, double earthwork, double bridge) {
		CubicBezier3D line = CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(length, 64, 0));
		return new FitResult(List.of(line), earthwork, bridge);
	}

	@BeforeEach
	void setUp() {
		state = new CivWorldState();
		Kingdom home = new Kingdom(1);
		home.villageIds.addAll(List.of(1, 2));
		home.rulers.add(new PlayerRef(new UUID(0, 1)));
		Kingdom other = new Kingdom(2);
		other.villageIds.add(3);
		state.kingdoms.addAll(List.of(home, other));
		state.villages.addAll(List.of(village(1, 1000), village(2, 1000), village(3, 1000)));
		nodeA = addNode(1, 10);
		nodeB = addNode(2, 11);
		nodeFar = addNode(3, 12);
	}

	private int addNode(int villageId, int stationId) {
		int id = state.rail.newId();
		state.rail.nodes.add(new RailNode(id, new Vec3d(id * 100, 64, 0), CardinalDir.EAST, villageId, stationId));
		return id;
	}

	private int order() {
		return ((Ordered) RailOrders.order(state, 1, nodeA, nodeB)).edgeId();
	}

	private Village village(int id) {
		return state.villages.stream().filter(v -> v.id == id).findFirst().orElseThrow();
	}

	@Test
	void orderMakesAPlanningEdge() {
		RailEdge edge = state.rail.edge(order()).orElseThrow();
		assertEquals(EdgeStatus.PLANNING, edge.status);
		assertEquals(EdgeKind.MAIN, edge.kind);
		assertEquals(1, edge.ownerVillageId);
	}

	@Test
	void aNewLineHasItsOwnPlacesAtTheTwoGates() {
		RailEdge edge = state.rail.edge(order()).orElseThrow();
		assertEquals(List.of(-2, 2, 1), List.of(edge.fromPlace, edge.toPlace, edge.side));
	}

	@Test
	void aGateWithFiveLinesTakesNoOther() {
		for (int place = -Gate.OUTERMOST; place <= Gate.OUTERMOST; place++) {
			RailEdge line = new RailEdge(state.rail.newId(), EdgeKind.MAIN, nodeA, nodeFar, List.of());
			line.fromPlace = place;
			line.status = EdgeStatus.ACTIVE;
			state.rail.edges.add(line);
		}
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeA, nodeB));
	}

	@Test
	void orderChargesNothing() {
		order();
		assertEquals(1000, village(1).treasury.balance());
	}

	@Test
	void otherKingdomIsRefused() {
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeA, nodeFar));
		assertTrue(state.rail.edges.isEmpty());
	}

	@Test
	void villageOfAnNpcKingdomIsRefused() {
		state.kingdoms.get(0).rulers.clear();
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeA, nodeB));
	}

	@Test
	void nodesWithoutAStationAreRefused() {
		state.rail.replaceNode(state.rail.node(nodeB).orElseThrow().withoutStation());
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeA, nodeB));
	}

	@Test
	void sameNodeTwiceIsRefused() {
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeA, nodeA));
	}

	@Test
	void unknownNodeIsRefused() {
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeA, 999));
	}

	@Test
	void secondOrderForTheSameNodesIsRefused() {
		order();
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeB, nodeA));
		assertEquals(1, state.rail.edges.size());
	}

	@Test
	void failedEdgeCanBeOrderedAgain() {
		int id = order();
		RailOrders.failed(state, id, "no land route");
		assertInstanceOf(Ordered.class, RailOrders.order(state, 1, nodeA, nodeB));
		assertEquals(1, state.rail.edges.size());
	}

	@Test
	void plannedEdgeIsQuotedAndNotPaid() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
		RailEdge edge = state.rail.edge(id).orElseThrow();
		assertEquals(EdgeStatus.QUOTED, edge.status);
		assertFalse(edge.segments.isEmpty());
		assertEquals(new LineQuote(200, 30, 40, 0, NOW), edge.quote);
		assertEquals(270, edge.cost);
		assertEquals(1000, village(1).treasury.balance());
		assertTrue(village(1).chronicle.getLast().contains("270"));
	}

	@Test
	void confirmPaysAndStartsBuilding() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
		assertEquals(new RailOrders.Confirmed(270), RailOrders.confirm(state, id, SETTINGS, NOW));
		assertEquals(EdgeStatus.BUILDING, state.rail.edge(id).orElseThrow().status);
		assertEquals(1000 - 270, village(1).treasury.balance());
	}

	@Test
	void confirmTwicePaysOnce() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
		RailOrders.confirm(state, id, SETTINGS, NOW);
		assertEquals(new RailOrders.NotQuoted(), RailOrders.confirm(state, id, SETTINGS, NOW));
		assertEquals(1000 - 270, village(1).treasury.balance());
	}

	@Test
	void cannotPayKeepsTheQuote() {
		int id = order();
		RailOrders.planned(state, id, fit(1000, 0, 0), SETTINGS, NOW);
		assertEquals(new RailOrders.CannotPay(2000, 1000), RailOrders.confirm(state, id, SETTINGS, NOW));
		assertEquals(EdgeStatus.QUOTED, state.rail.edge(id).orElseThrow().status);
		assertEquals(1000, village(1).treasury.balance());
	}

	@Test
	void confirmAfterExpiryIsNotQuotedAndPaysNothing() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
		assertEquals(new RailOrders.NotQuoted(),
			RailOrders.confirm(state, id, SETTINGS, NOW + Time.DAY));
		assertEquals(EdgeStatus.QUOTED, state.rail.edge(id).orElseThrow().status);
		assertEquals(1000, village(1).treasury.balance());
	}

	@Test
	void confirmJustBeforeExpiryPays() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
		assertEquals(new RailOrders.Confirmed(270),
			RailOrders.confirm(state, id, SETTINGS, NOW + Time.DAY - 1));
	}

	@Test
	void confirmWhilePlanningIsNotQuoted() {
		int id = order();
		assertEquals(new RailOrders.NotQuoted(), RailOrders.confirm(state, id, SETTINGS, NOW));
	}

	@Test
	void cancelOfAQuoteRemovesTheEdgeAndPaysNothing() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
		RailOrders.cancel(state, id);
		assertTrue(state.rail.edge(id).isEmpty());
		assertEquals(1000, village(1).treasury.balance());
	}

	@Test
	void quoteExpiresAfterOneDay() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
		assertTrue(RailOrders.expireQuotes(state, NOW + Time.DAY - 1).isEmpty());
		assertEquals(1, RailOrders.expireQuotes(state, NOW + Time.DAY).size());
		assertTrue(state.rail.edge(id).isEmpty());
		assertTrue(village(1).chronicle.getLast().contains("expired"));
	}

	@Test
	void expiryIgnoresBuildingLines() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
		RailOrders.confirm(state, id, SETTINGS, NOW);
		assertTrue(RailOrders.expireQuotes(state, NOW + 10 * Time.DAY).isEmpty());
	}

	@Test
	void quotedLineHoldsItsStations() {
		RailOrders.planned(state, order(), fit(100, 0, 0), SETTINGS, NOW);
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeB, nodeA));
	}

	@Test
	void failedEdgeKeepsItsReason() {
		int id = order();
		RailOrders.failed(state, id, "no land route");
		assertEquals(EdgeStatus.FAILED, state.rail.edge(id).orElseThrow().status);
		assertTrue(village(1).chronicle.getLast().contains("no land route"));
		assertEquals(1000, village(1).treasury.balance());
	}

	@Test
	void plannedIsIgnoredWhenTheEdgeIsNotPlanning() {
		int id = order();
		RailOrders.failed(state, id, "no land route");
		RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
		assertEquals(EdgeStatus.FAILED, state.rail.edge(id).orElseThrow().status);
		assertEquals(1000, village(1).treasury.balance());
	}

	@Test
	void cancelWhilePlanningRemovesTheEdge() {
		int id = order();
		RailOrders.cancel(state, id);
		assertTrue(state.rail.edge(id).isEmpty());
	}

	@Test
	void cancelBeforeTheFirstTrackGivesAllCrownsBack() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
		RailOrders.confirm(state, id, SETTINGS, NOW);
		assertEquals(800, village(1).treasury.balance());
		assertEquals(200, RailOrders.cancel(state, id));
		assertEquals(1000, village(1).treasury.balance());
		assertEquals(0, RailOrders.cancel(state, id));
		assertEquals(1000, village(1).treasury.balance());
	}

	@Test
	void cancelAfterBuildingLeavesDeadTrack() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
		RailOrders.confirm(state, id, SETTINGS, NOW);
		RailEdge edge = state.rail.edge(id).orElseThrow();
		edge.builtDistance = 40;
		long before = village(1).treasury.balance();
		RailOrders.cancel(state, id);
		assertEquals(EdgeStatus.ABANDONED, edge.status);
		assertEquals(RailEdge.NONE, edge.ownerVillageId);
		assertEquals(40, edge.length(), 1e-6);
		assertEquals(40, edge.builtDistance, 1e-6);
		assertEquals(before, village(1).treasury.balance());
		RailOrders.cancel(state, id);
		assertTrue(state.rail.edge(id).isPresent());
		assertEquals(EdgeStatus.ABANDONED, state.rail.edge(id).orElseThrow().status);
	}

	private RailEdge buildingEdgeWithSpans(double built, BridgeSpan... spans) {
		int id = order();
		RailOrders.planned(state, id, fit(200, 0, 0), SETTINGS, NOW);
		RailOrders.confirm(state, id, SETTINGS, NOW);
		RailEdge edge = state.rail.edge(id).orElseThrow();
		edge.bridges = List.of(spans);
		edge.builtDistance = built;
		return edge;
	}

	private static BridgeSpan span(double from, double to) {
		return new BridgeSpan(from, to, CardinalDir.EAST, 0, BridgeStyle.SIMPLE);
	}

	@Test
	void cancelDropsSpansAfterTheCut() {
		RailEdge edge = buildingEdgeWithSpans(60, span(10, 40), span(120, 160));
		RailOrders.cancel(state, edge.id);
		assertEquals(List.of(span(10, 40)), edge.bridges);
	}

	@Test
	void cancelKeepsASpanThatTheCutGoesThrough() {
		RailEdge edge = buildingEdgeWithSpans(60, span(40, 100));
		RailOrders.cancel(state, edge.id);
		assertEquals(List.of(span(40, 100)), edge.bridges);
	}

	@Test
	void costFormulaAddsCantileverBlocks() {
		FitResult base = fit(100, 30, 10);
		FitResult withCantilever = new FitResult(base.segments(), 30, 10, 20, List.of());
		assertEquals(2 * 100 + 30 + 4 * 10 + 4 * 20, RailOrders.cost(withCantilever, SETTINGS));
	}

	@Test
	void plannedEdgeKeepsTheSpans() {
		int id = order();
		List<BridgeSpan> spans = List.of(span(10, 40));
		FitResult base = fit(100, 0, 0);
		RailOrders.planned(state, id, new FitResult(base.segments(), 0, 0, 0, spans), SETTINGS, NOW);
		assertEquals(spans, state.rail.edge(id).orElseThrow().bridges);
	}

	@Test
	void costFormula() {
		assertEquals(2 * 100 + 30 + 4 * 10, RailOrders.cost(fit(100, 30, 10), SETTINGS));
	}

	@Test
	void cancelledLineCanBeOrderedAgainAndTheDeadTrackStays() {
		int id = order();
		RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
		RailOrders.confirm(state, id, SETTINGS, NOW);
		state.rail.edge(id).orElseThrow().builtDistance = 40;
		RailOrders.cancel(state, id);
		assertInstanceOf(Ordered.class, RailOrders.orderBetween(state, 1, 1, 2));
		assertEquals(EdgeStatus.ABANDONED, state.rail.edge(id).orElseThrow().status);
		assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeA, nodeB));
	}
}
