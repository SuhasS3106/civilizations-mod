package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import java.util.List;
import java.util.function.Predicate;

public final class Lookahead {
	public static final double MARGIN = 32;

	private Lookahead() {
	}

	public static double gap(RailNetwork network, List<DirectedEdge> route, RouteChain chain, double front) {
		for (int p = chain.partAt(front); p < route.size(); p++) {
			DirectedEdge part = route.get(p);
			RailEdge edge = network.edge(part.edgeId()).orElseThrow();
			if (edge.divided) {
				return Math.max(front, chain.startOf(p) - RailMaintenance.GAP_RADIUS);
			}
			double limit = Double.POSITIVE_INFINITY;
			for (double gap : edge.gaps) {
				double along = edge.distanceOn(part.lane(), gap);
				double at = chain.startOf(p) + (part.reversed() ? edge.spline(part.lane()).length() - along : along);
				if (at >= front) {
					limit = Math.min(limit, Math.max(front, at - RailMaintenance.GAP_RADIUS));
				}
			}
			if (Double.isFinite(limit)) {
				return limit;
			}
		}
		return Double.POSITIVE_INFINITY;
	}

	public static double length(double maxSpeed, double deceleration) {
		return maxSpeed * maxSpeed / (2 * deceleration) + MARGIN;
	}

	public static double limit(RouteChain chain, List<RailEdge> parts, double front, double maxSpeed,
			double deceleration, Predicate<ChunkKey> loaded) {
		double horizon = front + length(maxSpeed, deceleration);
		double limit = Double.POSITIVE_INFINITY;
		for (int p = 0; p < parts.size(); p++) {
			RailEdge edge = parts.get(p);
			double offset = chain.startOf(p);
			double edgeLength = edge.length();
			for (int i = 0; i < edge.chunkIndex.size(); i++) {
				ChunkSpan span = edge.chunkIndex.get(i);
				double start = offset + (chain.reversed(p) ? edgeLength - span.sMax() : span.sMin());
				double end = offset + (chain.reversed(p) ? edgeLength - span.sMin() : span.sMax());
				if (end <= front || start > horizon) {
					continue;
				}
				boolean placed = edge.stampedTo.getOrDefault(i, Double.NEGATIVE_INFINITY) >= span.sMax();
				if (!placed || !loaded.test(span.chunk())) {
					limit = Math.min(limit, Math.max(front, start));
				}
			}
		}
		return limit;
	}
}
