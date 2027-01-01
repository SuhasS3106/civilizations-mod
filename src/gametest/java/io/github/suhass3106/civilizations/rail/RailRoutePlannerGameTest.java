package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.LineAction;
import io.github.suhass3106.civilizations.network.RealmPayloads.LineVerb;
import io.github.suhass3106.civilizations.realm.RailRequests;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.KingOrders;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

public final class RailRoutePlannerGameTest {
	private static final int Z = 30_000;
	private static final long COINS = 1_000_000;

	private static final PlayerRef RULER = new PlayerRef(new UUID(0, 78));

	private record Line(int villageA, int villageB, int edgeId) {
	}

	private static CivServer civ(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer());
	}

	private static Village village(GameTestHelper h, int id, int x) {
		Village village = new Village(id, "Planner " + id, new Pos(x, 64, Z), 1L);
		village.treasury.deposit(COINS);
		village.buildings.add(new Building(1, Building.TRAIN_STATION, 1, village.centre, 0, Set.of(), 0, 0));
		civ(h).state().villages.add(village);
		return village;
	}

	private static int node(GameTestHelper h, int villageId, int x, CardinalDir outward) {
		int y = new NoiseTerrainProbe(h.getLevel()).groundY(x, Z);
		RailNetwork network = civ(h).state().rail;
		int id = network.newId();
		network.nodes.add(new RailNode(id, new Vec3d(x + 0.5, y, Z + 0.5), outward, villageId, 1));
		return id;
	}

	private static Line orderLine(GameTestHelper h, int villageA, int baseX) {
		int villageB = villageA + 1;
		Village a = village(h, villageA, baseX);
		Village b = village(h, villageB, baseX + 200);
		Kingdom kingdom = new Kingdom(villageA);
		kingdom.villageIds.addAll(List.of(a.id, b.id));
		kingdom.rulers.add(RULER);
		civ(h).state().kingdoms.add(kingdom);
		int nodeA = node(h, a.id, baseX, CardinalDir.EAST);
		int nodeB = node(h, b.id, baseX + 200, CardinalDir.WEST);
		RailOrders.Ordered ordered = (RailOrders.Ordered) RailOrders.order(civ(h).state(), a.id, nodeA, nodeB);
		return new Line(a.id, b.id, ordered.edgeId());
	}

	private static void removeStations(GameTestHelper h, Set<Integer> villageIds) {
		RailNetwork network = civ(h).state().rail;
		network.edges.removeIf(e -> villageIds.contains(e.stationVillageId));
		network.nodes.removeIf(n -> villageIds.contains(n.villageId()));
	}

	private static void cleanUp(GameTestHelper h, Line line) {
		civ(h).state().rail.edges.removeIf(e -> e.id == line.edgeId);
		removeStations(h, Set.of(line.villageA, line.villageB));
		civ(h).state().villages.removeIf(v -> v.id == line.villageA || v.id == line.villageB);
		civ(h).state().kingdoms.removeIf(k -> k.id == line.villageA);
	}

	private static RailEdge edge(GameTestHelper h, Line line) {
		return civ(h).state().rail.edge(line.edgeId).orElseThrow();
	}

	private static void assertQuoted(GameTestHelper h, int edgeId, String what) {
		CivWorldState state = civ(h).state();
		RailEdge edge = state.rail.edge(edgeId).orElseThrow();
		String reason = Villages.byId(state, edge.ownerVillageId).map(v -> String.valueOf(v.chronicle.peekLast())).orElse("no owner");
		String edges = state.rail.edges.stream()
			.map(e -> e.id + " " + e.kind + " " + e.status + " of " + e.ownerVillageId + " from "
				+ (e.segments.isEmpty() ? "-" : e.spline().sampleAt(0) + " to " + e.spline().sampleAt(e.spline().length())))
			.collect(Collectors.joining("; "));
		h.assertTrue(edge.status == EdgeStatus.QUOTED, what + " is " + edge.status + ": " + reason + " | edges: " + edges
			+ " | reserved: " + state.rail.reservedByNode.keySet() + " | villages: "
			+ state.villages.stream().map(v -> v.id + "@" + v.centre.x() + "," + v.centre.z()).toList());
	}

	@GameTest(setupTicks = 0)
	public void probeReadsNoiseHeightWithoutLoading(GameTestHelper h) {
		int x = 20_000;
		int chunk = x >> 4;
		h.assertTrue(h.getLevel().getChunkSource().getChunkNow(chunk, chunk) == null, "chunk not loaded before");
		int y = new NoiseTerrainProbe(h.getLevel()).groundY(x, x);
		h.assertTrue(y > h.getLevel().getMinY() && y < h.getLevel().getMaxY(), "height in range");
		h.assertTrue(h.getLevel().getChunkSource().getChunkNow(chunk, chunk) == null, "chunk not loaded after");
		h.succeed();
	}

	@GameTest(environment = "civilizations:rail_plan", setupTicks = 0)
	public void aKingSurveysThenPaysForHisLine(GameTestHelper h) {
		CivServer server = civ(h);
		CivWorldState state = server.state();
		Village a = village(h, 9341, 8000);
		Village b = village(h, 9342, 8200);
		Kingdom king = new Kingdom(a.id);
		king.capitalId = a.id;
		king.villageIds.addAll(List.of(a.id, b.id));
		state.kingdoms.add(king);
		node(h, a.id, a.centre.x(), CardinalDir.EAST);
		node(h, b.id, b.centre.x(), CardinalDir.WEST);
		KingOrders.daily(state, 1, server.config(), server.kingdomSettings());
		Line line = new Line(a.id, b.id, state.rail.surveys.getLast());
		Executor old = server.planningExecutor();
		server.setPlanningExecutor(Runnable::run);
		try {
			RailRoutePlanner.expireQuotes(h.getLevel().getServer());
		} finally {
			server.setPlanningExecutor(old);
		}
		h.runAfterDelay(5, () -> {
			try {
				assertQuoted(h, line.edgeId, "the survey of the king");
				KingOrders.daily(state, 2, server.config(), server.kingdomSettings());
				h.assertValueEqual(edge(h, line).status, EdgeStatus.BUILDING, "the king paid");
				h.assertValueEqual(king.lastLineDay, 2L, "the date of payment");
				h.succeed();
			} finally {
				cleanUp(h, line);
			}
		});
	}

	@GameTest(environment = "civilizations:rail_plan", setupTicks = 0)
	public void planOnFlatGroundBecomesQuoted(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		Line line = orderLine(h, 7653, 1_000);
		RailRoutePlanner.submit(h.getLevel().getServer(), civ(h), line.edgeId);
		h.runAfterDelay(5, () -> {
			try {
				RailEdge edge = edge(h, line);
				h.assertValueEqual(edge.status, EdgeStatus.QUOTED, "status");
				h.assertTrue(!edge.segments.isEmpty(), "segments");
				h.assertValueEqual(edge.fromPlace, -Gate.OUTERMOST, "the place at the first gate");
				h.assertValueEqual(edge.segments.getFirst().p0(),
					Gate.position(civ(h).state().rail.node(edge.fromNode).orElseThrow(), edge.fromPlace), "the start");
				h.assertValueEqual(edge.segments.getLast().p3(),
					Gate.position(civ(h).state().rail.node(edge.toNode).orElseThrow(), edge.toPlace), "the end");
				h.assertTrue(!edge.quotes.isEmpty() && edge.quotes.getFirst().total() == edge.cost, "quote");
				h.assertValueEqual(balance(h, line.villageA), COINS, "the village did not pay");
				h.succeed();
			} finally {
				civ(h).setPlanningExecutor(old);
				cleanUp(h, line);
			}
		});
	}

	private static long balance(GameTestHelper h, int villageId) {
		return civ(h).state().villages.stream().filter(v -> v.id == villageId).findFirst()
			.orElseThrow().treasury.balance();
	}

	@GameTest(environment = "civilizations:rail_quote", setupTicks = 0)
	public void buildOnAQuoteStartsConstruction(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		Line line = orderLine(h, 9307, 5_000);
		ServerPlayer player = MockPlayers.make(h);
		civ(h).state().kingdoms.stream().filter(k -> k.id == line.villageA).findFirst().orElseThrow()
			.rulers.add(new PlayerRef(player.getUUID()));
		RailRoutePlanner.submit(h.getLevel().getServer(), civ(h), line.edgeId);
		h.runAfterDelay(5, () -> {
			try {
				assertQuoted(h, line.edgeId, "the line");
				Optional<ActionResult> result = RailRequests.lineAction(player, new LineAction(line.edgeId, LineVerb.BUILD, 1));
				h.assertTrue(result.isPresent() && result.get().ok(), "build accepted");
				h.assertValueEqual(edge(h, line).status, EdgeStatus.BUILDING, "status");
				h.assertValueEqual(balance(h, line.villageA), COINS - edge(h, line).cost, "the village paid");
				h.succeed();
			} finally {
				civ(h).setPlanningExecutor(old);
				cleanUp(h, line);
				MockPlayers.leaveAll(h.getLevel().getServer());
			}
		});
	}

	@GameTest(setupTicks = 0)
	public void buildOnAMissingLineFails(GameTestHelper h) {
		Line line = orderLine(h, 9309, 7_000);
		ServerPlayer player = MockPlayers.make(h);
		civ(h).state().kingdoms.stream().filter(k -> k.id == line.villageA).findFirst().orElseThrow()
			.rulers.add(new PlayerRef(player.getUUID()));
		try {
			Optional<ActionResult> result = RailRequests.lineAction(player, new LineAction(987_654, LineVerb.BUILD, 1));
			h.assertTrue(result.isPresent() && !result.get().ok(), "build refused");
			h.assertValueEqual(result.get().messageKey(), "civilizations.message.line_not_quoted", "message");
			h.assertValueEqual(balance(h, line.villageA), COINS, "no payment");
			h.succeed();
		} finally {
			cleanUp(h, line);
			MockPlayers.leaveAll(h.getLevel().getServer());
		}
	}

	@GameTest(environment = "civilizations:rail_late", setupTicks = 0)
	public void lateResultIsIgnored(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		Line line = orderLine(h, 9303, 2_000);
		civ(h).planningStopped().set(true);
		RailRoutePlanner.submit(h.getLevel().getServer(), civ(h), line.edgeId);
		h.runAfterDelay(5, () -> {
			try {
				h.assertValueEqual(edge(h, line).status, EdgeStatus.PLANNING, "status");
				h.succeed();
			} finally {
				civ(h).planningStopped().set(false);
				civ(h).setPlanningExecutor(old);
				cleanUp(h, line);
			}
		});
	}

	@GameTest(environment = "civilizations:rail_resume", setupTicks = 0)
	public void planningEdgesResumeOnStart(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		Line line = orderLine(h, 9305, 3_000);
		RailRoutePlanner.resume(h.getLevel().getServer());
		h.runAfterDelay(5, () -> {
			try {
				h.assertValueEqual(edge(h, line).status, EdgeStatus.QUOTED, "status");
				h.succeed();
			} finally {
				civ(h).setPlanningExecutor(old);
				cleanUp(h, line);
			}
		});
	}

	@GameTest(environment = "civilizations:rail_branch", setupTicks = 0)
	public void secondLineFromSameNodePlans(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		Village a = village(h, 9311, 4_000);
		Village b = village(h, 9312, 4_200);
		Village c = village(h, 9313, 4_200);
		Kingdom kingdom = new Kingdom(9311);
		kingdom.villageIds.addAll(List.of(a.id, b.id, c.id));
		kingdom.rulers.add(RULER);
		civ(h).state().kingdoms.add(kingdom);
		int nodeA = node(h, a.id, 4_000, CardinalDir.EAST);
		int nodeB = node(h, b.id, 4_200, CardinalDir.WEST);
		int yC = new NoiseTerrainProbe(h.getLevel()).groundY(4_150, Z + 160);
		int nodeC = civ(h).state().rail.newId();
		civ(h).state().rail.nodes.add(new RailNode(nodeC, new Vec3d(4_150.5, yC, Z + 160.5), CardinalDir.NORTH, c.id, 1));
		int first = ((RailOrders.Ordered) RailOrders.order(civ(h).state(), a.id, nodeA, nodeB)).edgeId();
		RailRoutePlanner.submit(h.getLevel().getServer(), civ(h), first);
		h.runAfterDelay(5, () -> {
			assertQuoted(h, first, "the first line");
			int second = ((RailOrders.Ordered) RailOrders.order(civ(h).state(), a.id, nodeA, nodeC)).edgeId();
			RailRoutePlanner.submit(h.getLevel().getServer(), civ(h), second);
			h.runAfterDelay(5, () -> {
				try {
					h.assertValueEqual(civ(h).state().rail.edge(second).orElseThrow().status, EdgeStatus.QUOTED, "second");
					h.succeed();
				} finally {
					civ(h).setPlanningExecutor(old);
					civ(h).state().rail.edges.removeIf(e -> e.id == first || e.id == second);
					removeStations(h, Set.of(a.id, b.id, c.id));
					civ(h).state().villages.removeIf(v -> v.id == a.id || v.id == b.id || v.id == c.id);
					civ(h).state().kingdoms.removeIf(k -> k.id == kingdom.id);
				}
			});
		});
	}

	@GameTest(environment = "civilizations:rail_cross", setupTicks = 0)
	public void aRouteCrossesTheMiddleOfAnExistingLineSafely(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		RailNetwork rail = civ(h).state().rail;
		int maxLen = civ(h).railSettings().maxRouteLength();
		double span = maxLen + 200.0;
		Village v1 = village(h, 9321, 6_000);
		Village v2 = village(h, 9322, 6_000);
		Kingdom kingdom = new Kingdom(9321);
		kingdom.villageIds.addAll(List.of(v1.id, v2.id));
		kingdom.rulers.add(RULER);
		civ(h).state().kingdoms.add(kingdom);
		RailNode barrierA = new RailNode(rail.newId(), new Vec3d(6_000 - span, 64, Z + 0.5), CardinalDir.EAST, v1.id, 1);
		RailNode barrierB = new RailNode(rail.newId(), new Vec3d(6_000 + span, 64, Z + 0.5), CardinalDir.WEST, v2.id, 1);
		RailEdge barrier = new RailEdge(rail.newId(), EdgeKind.MAIN, barrierA.id(), barrierB.id(),
			List.of(CubicBezier3D.line(barrierA.position(), barrierB.position())));
		barrier.status = EdgeStatus.ACTIVE;
		rail.nodes.addAll(List.of(barrierA, barrierB));
		rail.edges.add(barrier);
		int north = rail.newId();
		int south = rail.newId();
		int yn = new NoiseTerrainProbe(h.getLevel()).groundY(6_000, Z - 80);
		int ys = new NoiseTerrainProbe(h.getLevel()).groundY(6_000, Z + 80);
		rail.nodes.add(new RailNode(north, new Vec3d(6_000.5, yn, Z - 80.5), CardinalDir.SOUTH, v1.id, 2));
		rail.nodes.add(new RailNode(south, new Vec3d(6_000.5, ys, Z + 80.5), CardinalDir.NORTH, v2.id, 2));
		int crossing = ((RailOrders.Ordered) RailOrders.order(civ(h).state(), v1.id, north, south)).edgeId();
		RailRoutePlanner.submit(h.getLevel().getServer(), civ(h), crossing);
		h.runAfterDelay(5, () -> {
			try {
				RailEdge line = rail.edge(crossing).orElseThrow();
				h.assertValueEqual(line.status, EdgeStatus.QUOTED, "crossing status");
				h.assertTrue(LineCrossings.of(rail, crossing).areCrossedSafely(line.spline(), List.of(0.0)),
					"the new line goes through the old line");
				h.succeed();
			} finally {
				civ(h).setPlanningExecutor(old);
				rail.edges.removeIf(e -> e.id == barrier.id || e.id == crossing);
				rail.nodes.removeIf(n -> n.id() == barrierA.id() || n.id() == barrierB.id() || n.id() == north || n.id() == south);
				removeStations(h, Set.of(v1.id, v2.id));
				civ(h).state().villages.removeIf(v -> v.id == v1.id || v.id == v2.id);
				civ(h).state().kingdoms.removeIf(k -> k.id == kingdom.id);
			}
		});
	}
}
