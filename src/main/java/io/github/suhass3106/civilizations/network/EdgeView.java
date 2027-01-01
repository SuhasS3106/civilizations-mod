package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import java.util.List;

public record EdgeView(int id, EdgeKind kind, EdgeStatus status, List<CubicBezier3D> segments, double builtDistance,
		int tracks, int laying, int side, List<Integer> places, Joints joints, List<Double> gaps, boolean divided) {
	public static EdgeView of(RailEdge edge) {
		double built = edge.kind == EdgeKind.MAIN ? edge.builtDistance : edge.length();
		return new EdgeView(edge.id, edge.kind, edge.status, edge.segments, built, edge.tracks, edge.laying,
			edge.side, edge.places, edge.joints(), List.copyOf(edge.gaps), edge.divided);
	}

	public RailEdge edge() {
		RailEdge edge = new RailEdge(id, kind, RailEdge.NONE, RailEdge.NONE, segments);
		edge.status = status;
		edge.builtDistance = builtDistance;
		edge.tracks = tracks;
		edge.laying = laying;
		edge.side = side;
		edge.places = places;
		edge.setJoints(joints);
		edge.gaps.addAll(gaps);
		edge.divided = divided;
		return edge;
	}
}
