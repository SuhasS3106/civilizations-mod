package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.concurrent.Executor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class RailRoutePlannerGameTest {
	private static final int Z = 30_000;
	private static final long COINS = 1_000_000;

	private record Line(int villageA, int villageB, int edgeId) {
	}

	private static CivServer civ(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer());
	}

	private static Village village(GameTestHelper h, int id, int x) {
		Village village = new Village(id, "Planner " + id, new Pos(x, 64, Z), 1L);
		village.status = Village.Status.RULED;
		village.treasury.deposit(COINS);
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
		civ(h).state().kingdoms.add(kingdom);
		int nodeA = node(h, a.id, baseX, CardinalDir.EAST);
		int nodeB = node(h, b.id, baseX + 200, CardinalDir.WEST);
		RailOrders.Ordered ordered = (RailOrders.Ordered) RailOrders.order(civ(h).state(), a.id, nodeA, nodeB);
		return new Line(a.id, b.id, ordered.edgeId());
	}

	private static void cleanUp(GameTestHelper h, Line line) {
		RailNetwork network = civ(h).state().rail;
		network.edges.removeIf(e -> e.id == line.edgeId);
		network.nodes.removeIf(n -> n.villageId() == line.villageA || n.villageId() == line.villageB);
		civ(h).state().villages.removeIf(v -> v.id == line.villageA || v.id == line.villageB);
		civ(h).state().kingdoms.removeIf(k -> k.id == line.villageA);
	}

	private static RailEdge edge(GameTestHelper h, Line line) {
		return civ(h).state().rail.edge(line.edgeId).orElseThrow();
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
	public void planOnFlatGroundBecomesBuilding(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		Line line = orderLine(h, 9301, 1_000);
		RailRoutePlanner.submit(h.getLevel().getServer(), civ(h), line.edgeId);
		h.runAfterDelay(5, () -> {
			try {
				RailEdge edge = edge(h, line);
				h.assertValueEqual(edge.status, EdgeStatus.BUILDING, "status");
				h.assertTrue(!edge.segments.isEmpty(), "segments");
				long balance = civ(h).state().villages.stream().filter(v -> v.id == line.villageA).findFirst()
					.orElseThrow().treasury.balance();
				h.assertTrue(balance < COINS, "the village paid");
				h.succeed();
			} finally {
				civ(h).setPlanningExecutor(old);
				cleanUp(h, line);
			}
		});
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
				h.assertValueEqual(edge(h, line).status, EdgeStatus.BUILDING, "status");
				h.succeed();
			} finally {
				civ(h).setPlanningExecutor(old);
				cleanUp(h, line);
			}
		});
	}
}
