package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.RailSplineFitter;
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
			if (nodeId != fromNode && nodeId != toNode) {
				columns.forEach(p -> closed.add(ChunkKey.ofBlock(p.x(), p.z()).packed()));
			}
		});
		for (RailEdge edge : state.rail.edges) {
			if (!edge.segments.isEmpty() && !touches(edge, fromNode, toNode)) {
				closeEdge(closed, edge, fromNode, toNode);
			}
		}
		return closed;
	}

	private static boolean touches(RailEdge edge, int fromNode, int toNode) {
		return edge.kind == EdgeKind.THROAT
			&& (edge.fromNode == fromNode || edge.fromNode == toNode);
	}

	private static void closeEdge(Set<Long> closed, RailEdge edge, int fromNode, int toNode) {
		RailSpline spline = edge.spline();
		double length = spline.length();
		Set<Long> edgeClosed = new HashSet<>();
		closeRange(edgeClosed, spline, 0, length);
		if (edge.fromNode == fromNode || edge.fromNode == toNode) {
			Set<Long> leadOut = new HashSet<>();
			closeRange(leadOut, spline, 0, Math.min(length, RailSplineFitter.LEAD_OUT));
			edgeClosed.removeAll(leadOut);
		}
		if (edge.status != EdgeStatus.ABANDONED && (edge.toNode == fromNode || edge.toNode == toNode)) {
			Set<Long> leadOut = new HashSet<>();
			closeRange(leadOut, spline, Math.max(0, length - RailSplineFitter.LEAD_OUT), length);
			edgeClosed.removeAll(leadOut);
		}
		closed.addAll(edgeClosed);
	}

	private static void closeRange(Set<Long> target, RailSpline spline, double startS, double endS) {
		for (double s = startS; s <= endS; s += EDGE_STEP) {
			Vec3d p = spline.sampleAt(s);
			closeAround(target, (int) Math.floor(p.x()), (int) Math.floor(p.z()));
		}
		Vec3d end = spline.sampleAt(endS);
		closeAround(target, (int) Math.floor(end.x()), (int) Math.floor(end.z()));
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
