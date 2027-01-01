package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.growth.SidingPlatforms;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.Siding;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.IntStream;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class SidingGameTest {
	private static final int VILLAGE = 9701;
	private static final int STATION = 7;
	private static final int CAMP = 8;
	private static final int X = 12_000;
	private static final int Z = 31_000;
	private static final PlayerRef RULER = new PlayerRef(new UUID(0, 79));

	private static CivServer civ(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer());
	}

	private static Building building(GameTestHelper h, int id, String definition, int x, int z) {
		int ground = new NoiseTerrainProbe(h.getLevel()).groundY(x, z) - 1;
		return new Building(id, definition, 1, new Pos(x, ground, z), 0, IntStream.range(0, 100)
			.mapToObj(i -> new Pos(x + i % 10, 0, z + i / 10)).collect(Collectors.toSet()), 0, 0);
	}

	private static Village outpost(GameTestHelper h) {
		Village village = new Village(VILLAGE, "Siding", new Pos(X, 64, Z), 1L);
		village.treasury.deposit(1_000_000);
		village.buildings.add(building(h, STATION, Building.TRAIN_STATION, X, Z));
		village.buildingEffects.put(STATION,
			civ(h).definitions().get(Building.TRAIN_STATION).orElseThrow().levels().getFirst().effects());
		village.buildings.add(building(h, CAMP,"civilizations:lumber_camp", X + 110, Z + 60));
		Kingdom kingdom = new Kingdom(VILLAGE);
		kingdom.villageIds.add(VILLAGE);
		kingdom.rulers.add(RULER);
		civ(h).state().villages.add(village);
		civ(h).state().kingdoms.add(kingdom);
		StationRail.reconcile(civ(h));
		return village;
	}

	private static void cleanUp(GameTestHelper h) {
		RailNetwork network = civ(h).state().rail;
		List<Integer> nodes = network.nodes.stream().filter(node -> node.villageId() == VILLAGE).map(node -> node.id()).toList();
		network.sidings.removeIf(siding -> network.edge(siding.edgeId()).filter(edge -> nodes.contains(edge.toNode)).isPresent());
		network.edges.removeIf(edge -> nodes.contains(edge.fromNode) || edge.stationVillageId == VILLAGE);
		network.nodes.removeIf(node -> node.villageId() == VILLAGE);
		nodes.forEach(network.reservedByNode::remove);
		civ(h).state().villages.removeIf(village -> village.id == VILLAGE);
		civ(h).state().kingdoms.removeIf(kingdom -> kingdom.id == VILLAGE);
	}

	private static RailEdge siding(GameTestHelper h) {
		RailNetwork network = civ(h).state().rail;
		return network.sidings.stream().flatMap(siding -> network.edge(siding.edgeId()).stream())
			.filter(edge -> network.villageOf(edge.toNode) == VILLAGE).findFirst().orElseThrow();
	}

	@GameTest(environment = "civilizations:rail_siding", setupTicks = 0)
	public void aCampGetsAnOfferAndAPlatformAfterTheTrack(GameTestHelper h) {
		Executor old = civ(h).planningExecutor();
		civ(h).setPlanningExecutor(Runnable::run);
		Village village = outpost(h);
		SidingOffers.tick(h.getLevel().getServer());
		h.runAfterDelay(5, () -> {
			try {
				RailEdge edge = siding(h);
				h.assertValueEqual(edge.status, EdgeStatus.QUOTED, "the offer: " + village.chronicle.peekLast());
				h.assertTrue(edge.length() <= civ(h).railSettings().maxSidingLength(), "length " + edge.length());
				RailOrders.confirm(civ(h).state(), edge.id, 1, civ(h).railSettings(), civ(h).state().lastTick);
				SidingPlatforms.tick(h.getLevel());
				h.assertTrue(village.constructionQueue.isEmpty(), "no platform before the track");
				edge.status = EdgeStatus.ACTIVE;
				edge.builtDistance = edge.length();
				SidingPlatforms.tick(h.getLevel());
				ConstructionJob job = village.constructionQueue.getFirst();
				Siding siding = civ(h).state().rail.siding(edge.id).orElseThrow();
				h.assertValueEqual(job.target.definitionId(), Building.LOADING_PLATFORM, "the order");
				h.assertValueEqual(job.target.origin(), siding.platform(), "the place of the platform");
				h.assertValueEqual(siding.platformId(), job.target.id(), "the platform of the siding");
				SidingPlatforms.tick(h.getLevel());
				h.assertValueEqual(village.constructionQueue.size(), 1, "one platform");
				h.succeed();
			} finally {
				civ(h).setPlanningExecutor(old);
				cleanUp(h);
			}
		});
	}
}
