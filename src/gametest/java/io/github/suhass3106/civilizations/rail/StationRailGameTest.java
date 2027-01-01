package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class StationRailGameTest {
	private static final int STATION_ID = 7;

	private static CivServer civ(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer());
	}

	private static Village village(GameTestHelper h, int id, Pos centre) {
		Village village = new Village(id, "Rail " + id, centre, 1L);
		civ(h).state().villages.add(village);
		return village;
	}

	private static void setStation(Village village, int level) {
		village.buildings.removeIf(b -> b.id() == STATION_ID);
		village.buildings.add(new Building(STATION_ID, Building.TRAIN_STATION, level, village.centre, 0, Set.of(),
			0, 0));
	}

	private static List<RailNode> nodesOf(RailNetwork network, int villageId) {
		return network.nodes.stream().filter(n -> n.villageId() == villageId).toList();
	}

	private static List<RailEdge> retiredOf(RailNetwork network, int villageId) {
		return network.retiredThroats.stream().filter(e -> e.stationVillageId == villageId).toList();
	}

	private static void cleanUp(GameTestHelper h, int... villageIds) {
		RailNetwork network = civ(h).state().rail;
		for (int id : villageIds) {
			civ(h).state().villages.removeIf(v -> v.id == id);
			List<Integer> nodeIds = nodesOf(network, id).stream().map(RailNode::id).toList();
			network.nodes.removeIf(n -> n.villageId() == id);
			network.edges.removeIf(e -> e.stationVillageId == id);
			network.retiredThroats.removeIf(e -> e.stationVillageId == id);
			nodeIds.forEach(network.reservedByNode::remove);
		}
	}

	@GameTest(setupTicks = 0)
	public void depotGetsTwoGatesAndTwoPlatforms(GameTestHelper h) {
		Village town = village(h, 9199, new Pos(11_000, 64, 10_000));
		town.buildings.add(new Building(STATION_ID, "civilizations:rail_depot", 1, town.centre, 1, Set.of(), 0, 0));
		try {
			StationRail.reconcile(civ(h));
			RailNetwork network = civ(h).state().rail;
			h.assertValueEqual(nodesOf(network, town.id).size(), 2, "gates");
			var tracks = StationRail.throatEdges(network, town.id, STATION_ID);
			h.assertValueEqual(tracks.size(), 4, "ends of tracks");
			h.assertTrue(tracks.stream().noneMatch(edge -> edge.passing), "both platforms must take trains");
			h.succeed();
		} finally {
			cleanUp(h, town.id);
		}
	}

	@GameTest(setupTicks = 0)
	public void levelOneStationGetsTwoNodesAndTwoThroats(GameTestHelper h) {
		Village village = village(h, 9101, new Pos(10_000, 64, 10_000));
		setStation(village, 1);
		try {
			StationRail.reconcile(civ(h));
			RailNetwork network = civ(h).state().rail;
			List<RailNode> nodes = nodesOf(network, village.id);
			h.assertValueEqual(nodes.size(), 2, "nodes");
			List<RailEdge> throats = StationRail.throatEdges(network, village.id, STATION_ID);
			h.assertValueEqual(throats.size(), 2, "throat edges");
			for (RailEdge edge : throats) {
				h.assertValueEqual(edge.kind, EdgeKind.THROAT, "kind");
				h.assertValueEqual(edge.stationLevel, 1, "level");
				h.assertValueEqual(edge.builtDistance, edge.length(), "built distance");
				h.assertTrue(edge.fromNode == edge.toNode, "a throat edge starts and ends at its node");
				h.assertTrue(nodes.stream().anyMatch(n -> n.id() == edge.fromNode), "the node is a station node");
			}
			h.assertTrue(nodes.stream().allMatch(n -> network.reservedByNode.containsKey(n.id())), "reserves");
			h.succeed();
		} finally {
			cleanUp(h, village.id);
		}
	}

	@GameTest(setupTicks = 0)
	public void upgradeKeepsNodesAndReplacesThroats(GameTestHelper h) {
		Village village = village(h, 9102, new Pos(10_500, 64, 10_000));
		setStation(village, 1);
		try {
			StationRail.reconcile(civ(h));
			RailNetwork network = civ(h).state().rail;
			List<RailNode> before = nodesOf(network, village.id);
			setStation(village, 3);
			StationRail.reconcile(civ(h));
			h.assertValueEqual(nodesOf(network, village.id), before, "nodes do not move");
			List<RailEdge> throats = StationRail.throatEdges(network, village.id, STATION_ID);
			h.assertValueEqual(throats.size(), 4, "throat edges at level 3");
			h.assertTrue(throats.stream().allMatch(e -> e.stationLevel == 3), "all at level 3");
			h.assertValueEqual(retiredOf(network, village.id).size(), 2, "retired throats");
			h.succeed();
		} finally {
			cleanUp(h, village.id);
		}
	}

	@GameTest(setupTicks = 0)
	public void demolishedStationLeavesNodesWithoutStation(GameTestHelper h) {
		Village village = village(h, 9103, new Pos(11_000, 64, 10_000));
		setStation(village, 2);
		try {
			StationRail.reconcile(civ(h));
			RailNetwork network = civ(h).state().rail;
			village.buildings.removeIf(b -> b.id() == STATION_ID);
			StationRail.reconcile(civ(h));
			List<RailNode> nodes = nodesOf(network, village.id);
			h.assertValueEqual(nodes.size(), 2, "nodes stay");
			h.assertTrue(nodes.stream().allMatch(n -> n.stationBuildingId() == RailNode.NO_STATION), "no station");
			h.assertTrue(nodes.stream().noneMatch(n -> network.reservedByNode.containsKey(n.id())), "reserves gone");
			h.assertValueEqual(StationRail.throatEdges(network, village.id, STATION_ID).size(), 0, "no throats");
			h.assertValueEqual(retiredOf(network, village.id).size(), 2, "retired throats");
			h.succeed();
		} finally {
			cleanUp(h, village.id);
		}
	}

	@GameTest(setupTicks = 0)
	public void reconcileIsIdempotent(GameTestHelper h) {
		Village village = village(h, 9104, new Pos(11_500, 64, 10_000));
		setStation(village, 5);
		try {
			StationRail.reconcile(civ(h));
			RailNetwork network = civ(h).state().rail;
			List<RailNode> nodes = List.copyOf(nodesOf(network, village.id));
			List<RailEdge> throats = StationRail.throatEdges(network, village.id, STATION_ID).stream()
				.map(RailEdge::copy).toList();
			StationRail.reconcile(civ(h));
			h.assertValueEqual(nodesOf(network, village.id), nodes, "nodes");
			h.assertValueEqual(StationRail.throatEdges(network, village.id, STATION_ID), throats, "throats");
			h.assertValueEqual(throats.size(), 10, "level 5 throats");
			h.succeed();
		} finally {
			cleanUp(h, village.id);
		}
	}

	@GameTest(setupTicks = 0)
	public void sameBuildingIdInTwoVillages(GameTestHelper h) {
		Village first = village(h, 9105, new Pos(12_000, 64, 10_000));
		Village second = village(h, 9106, new Pos(12_500, 64, 10_000));
		setStation(first, 1);
		setStation(second, 1);
		try {
			StationRail.reconcile(civ(h));
			RailNetwork network = civ(h).state().rail;
			h.assertValueEqual(nodesOf(network, first.id).size(), 2, "first village nodes");
			h.assertValueEqual(nodesOf(network, second.id).size(), 2, "second village nodes");
			h.assertTrue(StationRail.throatEdges(network, first.id, STATION_ID).stream()
				.noneMatch(e -> nodesOf(network, second.id).stream().anyMatch(n -> n.id() == e.fromNode)),
				"throats of the first village use only its own nodes");
			h.succeed();
		} finally {
			cleanUp(h, first.id, second.id);
		}
	}
}
