package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.Set;

public final class RailClosedCells {
	private static final double EDGE_STEP = 8;

	private RailClosedCells() {
	}

	public static Set<Long> of(CivWorldState state, int fromNode, int toNode) {
		Set<Long> closed = new HashSet<>();
		for (Village village : state.villages) {
			village.buildings.forEach(b -> b.footprint().forEach(p -> closeAround(closed, p.x(), p.z())));
		}
		state.rail.reservedByNode.forEach((nodeId, columns) -> {
			boolean isOfAStation = state.rail.node(nodeId)
				.filter(node -> node.stationBuildingId() != RailNode.NO_STATION).isPresent();
			if (isOfAStation && nodeId != fromNode && nodeId != toNode) {
				columns.forEach(p -> closed.add(ChunkKey.ofBlock(p.x(), p.z()).packed()));
			}
		});
		for (RailEdge edge : state.rail.edges) {
			if (edge.kind == EdgeKind.THROAT && !edge.segments.isEmpty() && edge.fromNode != fromNode
					&& edge.fromNode != toNode) {
				close(closed, edge.spline());
			}
		}
		return closed;
	}

	private static void close(Set<Long> closed, RailSpline spline) {
		for (double s = 0; s < spline.length() + EDGE_STEP; s += EDGE_STEP) {
			Vec3d p = spline.sampleAt(Math.min(s, spline.length()));
			closeAround(closed, (int) Math.floor(p.x()), (int) Math.floor(p.z()));
		}
	}

	private static void closeAround(Set<Long> closed, int x, int z) {
		ChunkKey cell = ChunkKey.ofBlock(x, z);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				closed.add(new ChunkKey(cell.x() + dx, cell.z() + dz).packed());
			}
		}
	}
}
