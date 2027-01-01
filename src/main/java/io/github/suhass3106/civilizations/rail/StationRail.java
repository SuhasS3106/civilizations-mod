package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.WorldPort;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

public final class StationRail {
	private static final int INTERVAL_TICKS = 20;

	private StationRail() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(StationRail::tick);
	}

	private static void tick(MinecraftServer server) {
		if (!TickSlot.STATION_RAIL.isDue(server.getTickCount(), INTERVAL_TICKS)) {
			return;
		}
		CivServer civ = CivServer.get(server);
		if (reconcile(civ)) {
			civ.markDirty();
		}
	}

	public static boolean reconcile(CivServer civ) {
		RailNetwork network = civ.state().rail;
		boolean changed = false;
		List<Village> ruled = civ.state().villages.stream()
			.sorted(Comparator.comparingInt(v -> v.id))
			.toList();
		for (Village village : ruled) {
			List<Building> stations = village.buildings.stream()
				.filter(b -> StationPorts.isStation(civ, b))
				.sorted(Comparator.comparingInt(Building::id))
				.toList();
			for (Building station : stations) {
				changed |= ensureNodes(civ, network, village.id, station);
				changed |= ensureThroats(civ, network, village.id, station);
			}
		}
		changed |= releaseDemolished(civ, network);
		return layPlaces(network) | changed;
	}

	private static boolean layPlaces(RailNetwork network) {
		List<RailEdge> grown = Gate.layPlaces(network);
		for (RailEdge throat : grown) {
			throat.stampedTo.clear();
			ChunkIndex.reindex(throat);
		}
		return !grown.isEmpty();
	}

	public static List<RailEdge> throatEdges(RailNetwork network, int villageId, int buildingId) {
		return network.edges.stream()
			.filter(e -> e.kind == EdgeKind.THROAT && e.stationVillageId == villageId && e.stationBuildingId == buildingId)
			.toList();
	}

	private static List<RailNode> stationNodes(RailNetwork network, int villageId, int buildingId) {
		return network.nodes.stream()
			.filter(n -> n.villageId() == villageId && n.stationBuildingId() == buildingId)
			.toList();
	}

	private static boolean ensureNodes(CivServer civ, RailNetwork network, int villageId, Building station) {
		if (!stationNodes(network, villageId, station.id()).isEmpty()) {
			return false;
		}
		List<WorldPort> largest = civ.definitions().get(station.definitionId())
			.map(definition -> StationPorts.gate(civ, definition, station.rotation(), station.origin())).orElse(List.of());
		List<JunctionSpec> junctions = StationGeometry.junctions(largest);
		for (JunctionSpec junction : junctions) {
			RailNode node = new RailNode(network.newId(), junction.position(), junction.outward(), villageId,
				station.id());
			network.nodes.add(node);
			network.reservedByNode.put(node.id(), StationGeometry.reservedColumns(largest, junction));
		}
		return !junctions.isEmpty();
	}

	private static boolean ensureThroats(CivServer civ, RailNetwork network, int villageId, Building station) {
		List<RailEdge> current = throatEdges(network, villageId, station.id());
		List<WorldPort> ports = StationPorts.ports(civ, station, station.level());
		if (!current.isEmpty() && current.stream().allMatch(e -> e.stationLevel == station.level())) {
			return markPassingTracks(current, ports);
		}
		List<RailNode> nodes = stationNodes(network, villageId, station.id());
		retire(network, current);
		boolean created = false;
		for (WorldPort port : ports) {
			Optional<RailNode> node = nodes.stream().filter(n -> n.outward() == port.outward()).findFirst();
			Optional<WorldPort> otherEnd = ports.stream()
				.filter(p -> p.trackIndex() == port.trackIndex() && p.outward() == port.outward().opposite())
				.findFirst();
			if (node.isPresent() && otherEnd.isPresent()) {
				network.edges.add(throat(network, node.get(), port, otherEnd.get(), villageId, station));
				created = true;
			}
		}
		return created || !current.isEmpty();
	}

	private static boolean markPassingTracks(List<RailEdge> throats, List<WorldPort> ports) {
		boolean changed = false;
		for (WorldPort port : ports) {
			for (RailEdge throat : throats) {
				if (throat.platformTrack == port.trackIndex() && throat.passing != port.passing()) {
					throat.passing = port.passing();
					changed = true;
				}
			}
		}
		return changed;
	}

	private static RailEdge throat(RailNetwork network, RailNode node, WorldPort port, WorldPort otherEnd,
			int villageId, Building station) {
		RailEdge edge = new RailEdge(network.newId(), EdgeKind.THROAT, node.id(), node.id(),
			StationGeometry.throatSegments(port, otherEnd, new JunctionSpec(node.position(), node.outward())));
		edge.status = EdgeStatus.BUILDING;
		edge.builtDistance = edge.length();
		ChunkIndex.reindex(edge);
		edge.stationVillageId = villageId;
		edge.stationBuildingId = station.id();
		edge.stationLevel = station.level();
		edge.platformTrack = port.trackIndex();
		edge.passing = port.passing();
		return edge;
	}

	private static boolean releaseDemolished(CivServer civ, RailNetwork network) {
		boolean changed = false;
		for (RailNode node : List.copyOf(network.nodes)) {
			if (node.stationBuildingId() != RailNode.NO_STATION && !stationExists(civ, node)) {
				retire(network, throatEdges(network, node.villageId(), node.stationBuildingId()));
				network.replaceNode(node.withoutStation());
				network.reservedByNode.remove(node.id());
				changed = true;
			}
		}
		return changed;
	}

	private static boolean stationExists(CivServer civ, RailNode node) {
		return civ.state().villages.stream()
			.filter(v -> v.id == node.villageId())
			.flatMap(v -> v.buildings.stream())
			.anyMatch(b -> b.id() == node.stationBuildingId() && StationPorts.isStation(civ, b));
	}

	private static void retire(RailNetwork network, List<RailEdge> edges) {
		network.edges.removeAll(edges);
		network.retiredThroats.addAll(edges);
	}
}
